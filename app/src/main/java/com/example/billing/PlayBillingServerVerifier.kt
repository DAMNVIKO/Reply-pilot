package com.example.billing

import android.content.Context
import com.example.core.CustomerPortalLinks
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PlayServerVerifyResult(
    val verifiedByServer: Boolean,
    val backendDeployed: Boolean,
    val message: String
)

object PlayBillingServerVerifier {
    private const val PREFS_NAME = "replypilot_billing_server"
    private const val KEY_ENDPOINT_OVERRIDE = "verify_play_endpoint"
    const val DEFAULT_VERIFY_URL = "${CustomerPortalLinks.FUNCTIONS_BASE_URL}/verifyPlayPurchase"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun getVerifyEndpoint(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ENDPOINT_OVERRIDE, null)?.trim()?.takeIf { it.isNotBlank() }
            ?: DEFAULT_VERIFY_URL
    }

    fun buildVerificationPayloadJson(
        packageName: String,
        productId: String,
        purchaseToken: String,
        orderId: String?,
        isSubscription: Boolean
    ): String {
        return JSONObject()
            .put("packageName", packageName)
            .put("productId", productId)
            .put("purchaseToken", purchaseToken)
            .put("orderId", orderId.orEmpty())
            .put("isSubscription", isSubscription)
            .toString()
    }

    suspend fun verifyPurchaseWithBackend(
        context: Context,
        productId: String,
        purchaseToken: String,
        orderId: String?,
        isSubscription: Boolean
    ): PlayServerVerifyResult = withContext(Dispatchers.IO) {
        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return@withContext PlayServerVerifyResult(
                verifiedByServer = false,
                backendDeployed = false,
                message = "Purchase unlocked on device (sign in with Google for cloud receipt verification)."
            )

        val idToken = runCatching { currentUser.getIdToken(false).await().token }.getOrNull()
        if (idToken.isNullOrBlank()) {
            return@withContext PlayServerVerifyResult(
                verifiedByServer = false,
                backendDeployed = false,
                message = "Purchase unlocked on device (Firebase session token pending)."
            )
        }

        val endpoint = getVerifyEndpoint(context)
        val payload = buildVerificationPayloadJson(
            packageName = context.packageName,
            productId = productId,
            purchaseToken = purchaseToken,
            orderId = orderId,
            isSubscription = isSubscription
        )
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $idToken")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val parsed = runCatching { JSONObject(raw) }.getOrNull()
                when {
                    response.isSuccessful && parsed?.optBoolean("verified", false) == true -> {
                        PlayServerVerifyResult(
                            verifiedByServer = true,
                            backendDeployed = true,
                            message = parsed.optString("message", "Verified by Firebase Cloud Function.")
                        )
                    }
                    response.code == 404 -> {
                        PlayServerVerifyResult(
                            verifiedByServer = false,
                            backendDeployed = false,
                            message = "Play Billing unlocked on device · deploy Cloud Functions for server verification."
                        )
                    }
                    else -> {
                        val msg = parsed?.optString("error")?.takeIf { it.isNotBlank() }
                            ?: "Server audit HTTP ${response.code}"
                        PlayServerVerifyResult(
                            verifiedByServer = false,
                            backendDeployed = true,
                            message = "Unlocked locally ($msg)"
                        )
                    }
                }
            }
        }.getOrElse {
            PlayServerVerifyResult(
                verifiedByServer = false,
                backendDeployed = false,
                message = "Play Billing unlocked on device (offline server verification deferred)."
            )
        }
    }
}
