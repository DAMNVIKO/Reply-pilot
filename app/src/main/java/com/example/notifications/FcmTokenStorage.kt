package com.example.notifications

import android.content.Context
import java.security.MessageDigest

object FcmTokenStorage {
    private const val PREFS_NAME = "replypilot_fcm_prefs"
    private const val KEY_TOKEN = "fcm_token"
    private const val KEY_LAST_SYNC_MILLIS = "fcm_last_sync_millis"
    private const val KEY_LAST_BUSINESS_ID = "fcm_last_business_id"
    private const val KEY_LAST_UID = "fcm_last_uid"
    private const val KEY_LAST_OWNER_ID = "fcm_last_owner_id"
    private const val KEY_PREF_WA_ORDERS_PREFIX = "pref_wa_orders_"
    private const val KEY_PREF_PAYMENT_ALERTS_PREFIX = "pref_pay_alerts_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveToken(context: Context, token: String) {
        val clean = token.trim()
        if (clean.isBlank()) return
        prefs(context).edit().putString(KEY_TOKEN, clean).apply()
    }

    fun getToken(context: Context): String? =
        prefs(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun markSynced(
        context: Context,
        token: String,
        businessId: String,
        uid: String,
        ownerId: String
    ) {
        prefs(context).edit()
            .putString(KEY_TOKEN, token.trim())
            .putLong(KEY_LAST_SYNC_MILLIS, System.currentTimeMillis())
            .putString(KEY_LAST_BUSINESS_ID, businessId)
            .putString(KEY_LAST_UID, uid)
            .putString(KEY_LAST_OWNER_ID, ownerId)
            .apply()
    }

    fun getLastSyncedMillis(context: Context): Long =
        prefs(context).getLong(KEY_LAST_SYNC_MILLIS, 0L)

    fun getLastBusinessId(context: Context): String? =
        prefs(context).getString(KEY_LAST_BUSINESS_ID, null)?.takeIf { it.isNotBlank() }

    fun saveCategoryPreferences(
        context: Context,
        businessId: String,
        whatsappOrdersEnabled: Boolean,
        paymentAlertsEnabled: Boolean
    ) {
        prefs(context).edit()
            .putBoolean("$KEY_PREF_WA_ORDERS_PREFIX$businessId", whatsappOrdersEnabled)
            .putBoolean("$KEY_PREF_PAYMENT_ALERTS_PREFIX$businessId", paymentAlertsEnabled)
            .apply()
    }

    fun isCategoryEnabled(
        context: Context,
        businessId: String?,
        category: PushAlertCategory
    ): Boolean {
        if (businessId.isNullOrBlank()) return true
        val p = prefs(context)
        return when (category) {
            PushAlertCategory.WHATSAPP_ORDER -> p.getBoolean("$KEY_PREF_WA_ORDERS_PREFIX$businessId", true)
            PushAlertCategory.PAYMENT_ALERT -> p.getBoolean("$KEY_PREF_PAYMENT_ALERTS_PREFIX$businessId", true)
            PushAlertCategory.GENERAL -> true
        }
    }

    fun clearSyncMetadata(context: Context) {
        prefs(context).edit()
            .remove(KEY_LAST_SYNC_MILLIS)
            .remove(KEY_LAST_BUSINESS_ID)
            .remove(KEY_LAST_UID)
            .remove(KEY_LAST_OWNER_ID)
            .apply()
    }

    fun deterministicTokenDocId(uid: String, token: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$uid:$token".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return "fcm_$hex"
    }
}
