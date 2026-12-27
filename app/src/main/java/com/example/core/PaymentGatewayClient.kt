package com.example.core

import android.content.Context
import android.net.Uri
import com.example.data.model.Business
import com.example.data.model.PaymentGatewayProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object CustomerPortalLinks {
    const val HOSTING_BASE_URL = "https://gen-lang-client-0964631349.web.app"
    const val FUNCTIONS_BASE_URL = "https://us-central1-gen-lang-client-0964631349.cloudfunctions.net"

    fun trackingDocId(businessId: String, token: String): String {
        val cleanBiz = businessId.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        val cleanTok = token.trim().replace(Regex("[^a-zA-Z0-9_-]"), "")
        return "${cleanBiz}_${cleanTok}".take(120)
    }

    fun buildTrackingPortalUrl(businessId: String, token: String): String {
        return "$HOSTING_BASE_URL/track?biz=${Uri.encode(businessId.trim())}&token=${Uri.encode(token.trim())}"
    }
}

data class GatewayVerifyResult(
    val verifiedPaid: Boolean,
    val amountKobo: Long = 0L,
    val currency: String = "NGN",
    val channel: String = "",
    val reference: String = "",
    val paidAtIso: String = "",
    val statusMessage: String = ""
)

data class GatewayInitResult(
    val success: Boolean,
    val authorizationUrl: String? = null,
    val reference: String? = null,
    val errorMessage: String? = null
)

object PaymentGatewayClient {
    private const val PREFS_NAME = "replypilot_gateway_secrets"
    private const val KEY_SECRET_PREFIX = "gateway_secret_"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    fun saveSecretKey(context: Context, businessId: String, secretKey: String?) {
        if (businessId.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = secretKey?.trim().orEmpty()
        prefs.edit().apply {
            if (clean.isBlank()) remove(KEY_SECRET_PREFIX + businessId)
            else putString(KEY_SECRET_PREFIX + businessId, clean)
        }.apply()
    }

    fun loadSecretKey(context: Context, businessId: String): String {
        if (businessId.isBlank()) return ""
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SECRET_PREFIX + businessId, "")?.trim().orEmpty()
    }

    fun hasSecretKey(context: Context, businessId: String): Boolean =
        loadSecretKey(context, businessId).isNotBlank()

    fun clearAll(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun parsePaystackVerifyJson(rawJson: String): GatewayVerifyResult {
        return runCatching {
            val root = JSONObject(rawJson)
            val apiStatus = root.optBoolean("status", false)
            val apiMessage = root.optString("message", "")
            val data = root.optJSONObject("data")
            if (!apiStatus || data == null) {
                return@runCatching GatewayVerifyResult(
                    verifiedPaid = false,
                    statusMessage = apiMessage.ifBlank { "Paystack could not find that reference." }
                )
            }
            val txStatus = data.optString("status", "").lowercase()
            val amountKobo = data.optLong("amount", 0L).coerceAtLeast(0L)
            val currency = data.optString("currency", "NGN").ifBlank { "NGN" }
            val channel = data.optString("channel", "").ifBlank { "online" }
            val ref = data.optString("reference", "")
            val paidAt = data.optString("paid_at", "")
            val paid = txStatus == "success" && amountKobo > 0L
            GatewayVerifyResult(
                verifiedPaid = paid,
                amountKobo = amountKobo,
                currency = currency,
                channel = channel,
                reference = ref,
                paidAtIso = paidAt,
                statusMessage = if (paid) {
                    "Paystack verified ${CurrencyFormat.formatNaira(amountKobo)} via $channel ($ref)"
                } else {
                    "Paystack status is \"$txStatus\" (${data.optString("gateway_response", apiMessage)})"
                }
            )
        }.getOrElse {
            GatewayVerifyResult(verifiedPaid = false, statusMessage = "Unable to parse Paystack verification response.")
        }
    }

    fun parseFlutterwaveVerifyJson(rawJson: String): GatewayVerifyResult {
        return runCatching {
            val root = JSONObject(rawJson)
            val apiStatus = root.optString("status", "").lowercase()
            val apiMessage = root.optString("message", "")
            val data = root.optJSONObject("data")
            if (apiStatus != "success" || data == null) {
                return@runCatching GatewayVerifyResult(
                    verifiedPaid = false,
                    statusMessage = apiMessage.ifBlank { "Flutterwave could not verify that reference." }
                )
            }
            val txStatus = data.optString("status", "").lowercase()
            val amountNaira = data.optDouble("amount", 0.0).coerceAtLeast(0.0)
            val amountKobo = kotlin.math.round(amountNaira * 100.0).toLong()
            val currency = data.optString("currency", "NGN").ifBlank { "NGN" }
            val channel = data.optString("payment_type", "").ifBlank { "card" }
            val ref = data.optString("tx_ref", "")
            val paidAt = data.optString("created_at", "")
            val paid = txStatus == "successful" && amountKobo > 0L
            GatewayVerifyResult(
                verifiedPaid = paid,
                amountKobo = amountKobo,
                currency = currency,
                channel = channel,
                reference = ref,
                paidAtIso = paidAt,
                statusMessage = if (paid) {
                    "Flutterwave verified ${CurrencyFormat.formatNaira(amountKobo)} via $channel ($ref)"
                } else {
                    "Flutterwave transaction status: \"$txStatus\""
                }
            )
        }.getOrElse {
            GatewayVerifyResult(verifiedPaid = false, statusMessage = "Unable to parse Flutterwave verification response.")
        }
    }

    fun parsePaystackInitJson(rawJson: String): GatewayInitResult {
        return runCatching {
            val root = JSONObject(rawJson)
            val status = root.optBoolean("status", false)
            val msg = root.optString("message", "")
            val data = root.optJSONObject("data")
            val authUrl = data?.optString("authorization_url")?.takeIf { it.isNotBlank() }
            val ref = data?.optString("reference")?.takeIf { it.isNotBlank() }
            if (status && authUrl != null) {
                GatewayInitResult(success = true, authorizationUrl = authUrl, reference = ref)
            } else {
                GatewayInitResult(success = false, errorMessage = msg.ifBlank { "Paystack rejected checkout initialization." })
            }
        }.getOrElse {
            GatewayInitResult(success = false, errorMessage = "Invalid Paystack initialize response.")
        }
    }

    suspend fun verifyTransactionReference(
        context: Context,
        business: Business,
        reference: String
    ): GatewayVerifyResult = withContext(Dispatchers.IO) {
        val cleanRef = reference.trim()
        if (cleanRef.isBlank()) {
            return@withContext GatewayVerifyResult(verifiedPaid = false, statusMessage = "Enter a payment reference first.")
        }
        val secretKey = loadSecretKey(context, business.id)
        val provider = business.paymentGatewayProviderEnum()
        if (secretKey.isBlank()) {
            return@withContext GatewayVerifyResult(
                verifiedPaid = false,
                statusMessage = "Add your ${if (provider == PaymentGatewayProvider.NONE) "Paystack / Flutterwave" else provider.label} Secret Key in Settings -> Payments to enable instant reference verification."
            )
        }

        val url = when {
            provider == PaymentGatewayProvider.FLUTTERWAVE || secretKey.startsWith("FLWSECK", ignoreCase = true) ->
                "https://api.flutterwave.com/v3/transactions/verify_by_reference?tx_ref=${Uri.encode(cleanRef)}"
            else ->
                "https://api.paystack.co/transaction/verify/${Uri.encode(cleanRef)}"
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $secretKey")
            .get()
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (url.contains("flutterwave.com")) {
                    parseFlutterwaveVerifyJson(rawBody)
                } else {
                    parsePaystackVerifyJson(rawBody)
                }
            }
        }.getOrElse { err ->
            GatewayVerifyResult(
                verifiedPaid = false,
                statusMessage = err.localizedMessage ?: "Network error contacting payment gateway."
            )
        }
    }

    suspend fun initializePaystackCheckout(
        context: Context,
        business: Business,
        orderNumber: String,
        amountKobo: Long,
        customerEmail: String?
    ): GatewayInitResult = withContext(Dispatchers.IO) {
        val secretKey = loadSecretKey(context, business.id)
        if (secretKey.isBlank()) {
            return@withContext GatewayInitResult(
                success = false,
                errorMessage = "Save your Paystack Secret Key in Settings -> Payments to generate dynamic checkout links."
            )
        }
        val safeEmail = customerEmail?.trim()?.takeIf { it.contains("@") }
            ?: business.email?.trim()?.takeIf { it.contains("@") }
            ?: "customer@replypilot.app"
        val uniqueRef = "${orderNumber.replace(Regex("[^a-zA-Z0-9_-]"), "")}_${System.currentTimeMillis().toString().takeLast(6)}"
        val payload = JSONObject()
            .put("email", safeEmail)
            .put("amount", amountKobo.coerceAtLeast(10_000L))
            .put("reference", uniqueRef)
            .put("currency", "NGN")
            .put("metadata", JSONObject().put("orderNumber", orderNumber).put("businessId", business.id))
            .toString()

        val request = Request.Builder()
            .url("https://api.paystack.co/transaction/initialize")
            .addHeader("Authorization", "Bearer $secretKey")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        runCatching {
            httpClient.newCall(request).execute().use { response ->
                parsePaystackInitJson(response.body?.string().orEmpty())
            }
        }.getOrElse { err ->
            GatewayInitResult(
                success = false,
                errorMessage = err.localizedMessage ?: "Unable to connect to Paystack."
            )
        }
    }
}
