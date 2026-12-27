package com.example.core

import android.content.Context
import android.net.Uri
import com.example.data.model.Business
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class WhatsAppDispatchResult(
    val dispatchedViaCloudApi: Boolean,
    val messageId: String? = null,
    val fallbackReason: String? = null,
    val whatsappUrl: String
)

object WhatsAppCloudClient {
    private const val PREFS_NAME = "replypilot_wa_cloud_creds"
    private const val KEY_TOKEN_PREFIX = "wa_token_"
    private const val GRAPH_API_VERSION = "v21.0"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    fun saveAccessToken(context: Context, businessId: String, token: String?) {
        if (businessId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = token?.trim().orEmpty()
        prefs.edit().apply {
            if (clean.isBlank()) remove(KEY_TOKEN_PREFIX + businessId)
            else putString(KEY_TOKEN_PREFIX + businessId, clean)
        }.apply()
    }

    fun loadAccessToken(context: Context, businessId: String): String {
        if (businessId.isBlank()) return ""
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TOKEN_PREFIX + businessId, "")?.trim().orEmpty()
    }

    fun hasToken(context: Context, businessId: String): Boolean =
        loadAccessToken(context, businessId).isNotBlank()

    fun clearAll(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun isCloudApiReady(context: Context, business: Business?): Boolean {
        if (business == null) return false
        return business.whatsappConnected == true &&
            !business.whatsappPhoneNumberId.isNullOrBlank() &&
            hasToken(context, business.id)
    }

    fun toE164Digits(rawPhone: String?): String {
        val normalized = NigerianGeo.normalizeNigerianPhone(rawPhone.orEmpty())
        return normalized.filter { it.isDigit() }
    }

    fun buildWaMeUrl(rawPhone: String?, messageBody: String): String {
        val digits = toE164Digits(rawPhone)
        val encoded = Uri.encode(messageBody)
        return if (digits.isNotBlank()) {
            "https://wa.me/$digits?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
    }

    fun buildCloudTextPayloadJson(recipientDigits: String, messageBody: String): String {
        val body = JSONObject()
            .put("messaging_product", "whatsapp")
            .put("recipient_type", "individual")
            .put("to", recipientDigits)
            .put("type", "text")
            .put(
                "text",
                JSONObject()
                    .put("preview_url", false)
                    .put("body", messageBody.take(4096))
            )
        return body.toString()
    }

    suspend fun sendTextMessage(
        context: Context,
        business: Business,
        recipientPhone: String?,
        messageBody: String
    ): WhatsAppDispatchResult = withContext(Dispatchers.IO) {
        val fallbackUrl = buildWaMeUrl(recipientPhone, messageBody)
        val digits = toE164Digits(recipientPhone)
        if (digits.length < 7) {
            return@withContext WhatsAppDispatchResult(
                dispatchedViaCloudApi = false,
                fallbackReason = "Recipient phone number is missing or invalid.",
                whatsappUrl = fallbackUrl
            )
        }

        val phoneNumberId = business.whatsappPhoneNumberId?.trim().orEmpty()
        val accessToken = loadAccessToken(context, business.id)
        if (business.whatsappConnected != true || phoneNumberId.isBlank() || accessToken.isBlank()) {
            val missingReason = when {
                phoneNumberId.isBlank() -> "Meta Phone Number ID not configured"
                accessToken.isBlank() -> "Meta Cloud API access token not saved on this device"
                else -> "WhatsApp Cloud API toggle is off"
            }
            return@withContext WhatsAppDispatchResult(
                dispatchedViaCloudApi = false,
                fallbackReason = missingReason,
                whatsappUrl = fallbackUrl
            )
        }

        val endpoint = "https://graph.facebook.com/$GRAPH_API_VERSION/$phoneNumberId/messages"
        val jsonPayload = buildCloudTextPayloadJson(digits, messageBody)
        val request = Request.Builder()
            .url(endpoint)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val parsed = runCatching { JSONObject(rawBody) }.getOrNull()
                    val msgId = parsed?.optJSONArray("messages")?.optJSONObject(0)?.optString("id")
                    WhatsAppDispatchResult(
                        dispatchedViaCloudApi = true,
                        messageId = msgId?.takeIf { it.isNotBlank() },
                        whatsappUrl = fallbackUrl
                    )
                } else {
                    val apiError = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                    WhatsAppDispatchResult(
                        dispatchedViaCloudApi = false,
                        fallbackReason = apiError ?: "Meta Cloud API returned HTTP ${response.code}",
                        whatsappUrl = fallbackUrl
                    )
                }
            }
        }.getOrElse { err ->
            WhatsAppDispatchResult(
                dispatchedViaCloudApi = false,
                fallbackReason = err.localizedMessage ?: "Network error contacting Meta Graph API",
                whatsappUrl = fallbackUrl
            )
        }
    }
}
