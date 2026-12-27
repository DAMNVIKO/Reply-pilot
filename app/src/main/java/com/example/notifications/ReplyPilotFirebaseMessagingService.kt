package com.example.notifications

import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.data.model.Business
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ReplyPilotFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        PushNotificationManager.ensureNotificationChannels(applicationContext)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token refreshed.")
        FcmTokenStorage.saveToken(applicationContext, token)

        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        serviceScope.launch {
            syncRefreshedTokenToFirestore(uid = uid, token = token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val payload = PushPayloadParser.parse(
            data = message.data,
            notificationTitle = message.notification?.title,
            notificationBody = message.notification?.body
        )
        PushNotificationManager.showPushNotification(
            context = applicationContext,
            payload = payload,
            respectCategoryPreference = true
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun syncRefreshedTokenToFirestore(uid: String, token: String) {
        try {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)

            val preferredBizId = FcmTokenStorage.getLastBusinessId(applicationContext)
                ?: db.collection("users").document(uid).get().await().getString("activeBusinessId")

            val businessSnap = if (!preferredBizId.isNullOrBlank()) {
                db.collection("businesses").document(preferredBizId).get().await()
                    .takeIf { it.exists() }
            } else {
                db.collection("businesses")
                    .whereArrayContains("memberUids", uid)
                    .limit(1)
                    .get()
                    .await()
                    .documents
                    .firstOrNull()
            } ?: return

            val business = businessSnap.toObject(Business::class.java)?.copy(id = businessSnap.id) ?: return
            if (uid !in business.memberUids) return

            val docId = FcmTokenStorage.deterministicTokenDocId(uid, token)
            val tokenRef = db.collection("businesses").document(business.id)
                .collection("device_tokens").document(docId)
            val existing = tokenRef.get().await()

            val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(100).ifBlank { "Android Device" }
            val waEnabled = business.pushWhatsappOrders != false
            val payEnabled = business.pushPaymentAlerts != false
            val permitted = PushNotificationManager.areNotificationsPermitted(applicationContext)

            if (existing.exists()) {
                tokenRef.update(
                    mapOf(
                        "token" to token,
                        "deviceLabel" to deviceLabel,
                        "whatsappOrdersEnabled" to waEnabled,
                        "paymentAlertsEnabled" to payEnabled,
                        "notificationsPermitted" to permitted,
                        "appVersion" to BuildConfig.VERSION_NAME.take(40),
                        "memberUids" to business.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                tokenRef.set(
                    mapOf(
                        "businessId" to business.id,
                        "ownerId" to business.ownerId,
                        "memberUids" to business.memberUids,
                        "userId" to uid,
                        "token" to token,
                        "platform" to "ANDROID",
                        "deviceLabel" to deviceLabel,
                        "whatsappOrdersEnabled" to waEnabled,
                        "paymentAlertsEnabled" to payEnabled,
                        "notificationsPermitted" to permitted,
                        "appVersion" to BuildConfig.VERSION_NAME.take(40),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            FcmTokenStorage.markSynced(applicationContext, token, business.id, uid, business.ownerId)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to sync refreshed FCM token in background", e)
        }
    }

    private companion object {
        const val TAG = "ReplyPilotFcmService"
    }
}
