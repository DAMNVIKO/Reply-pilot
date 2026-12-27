package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.CurrencyFormat
import com.example.core.PickedDocumentPayload
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.ChannelType
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiDraftResult(
    val suggestedReply: String,
    val buyingIntent: BuyingIntent,
    val intentExplanation: String,
    val modelUsed: String
)

data class AutoReplyTemplateGeneration(
    val suggestedResponse: String,
    val suggestedKeywords: List<String>,
    val modelUsed: String
)

data class AutoReplySimulationAiResult(
    val replyText: String,
    val detectedIntent: BuyingIntent,
    val modelUsed: String
)

data class WebsiteChatAiResult(
    val replyText: String,
    val shouldEscalate: Boolean,
    val escalationReason: String,
    val detectedIntent: BuyingIntent,
    val modelUsed: String
)

data class BroadcastCampaignCopyGeneration(
    val suggestedMessage: String,
    val suggestedDiscountLabel: String,
    val suggestedPromoCode: String,
    val modelUsed: String
)

data class ExtractedOrderLineItem(
    val productId: String?,
    val productName: String,
    val quantity: Long,
    val unitPriceKobo: Long,
    val costPriceKobo: Long
)

data class InboxOrderExtraction(
    val customerName: String,
    val customerPhone: String,
    val lineItems: List<ExtractedOrderLineItem>,
    val suggestedDiscountKobo: Long,
    val deliveryFeeKobo: Long,
    val deliveryAddress: String,
    val deliveryState: String,
    val paymentMethod: PaymentMethod,
    val notes: String,
    val confidenceSummary: String,
    val modelUsed: String
)

data class ReceiptVerificationResult(
    val isValidReceipt: Boolean,
    val amountNaira: Long,
    val amountKobo: Long,
    val senderName: String,
    val bankOrProvider: String,
    val paymentMethod: PaymentMethod,
    val referenceNumber: String,
    val transactionDate: String,
    val confidenceSummary: String,
    val modelUsed: String
)

data class ProductPhotoAnalysisResult(
    val suggestedName: String,
    val suggestedCategory: String,
    val suggestedSku: String,
    val suggestedDescription: String,
    val suggestedPriceNaira: Long,
    val suggestedPriceKobo: Long,
    val modelUsed: String
)

interface AiProviderAdapter {
    suspend fun generateSalesReply(
        business: Business,
        products: List<Product>,
        customerName: String?,
        conversationText: String,
        additionalContext: String?,
        channel: ChannelType,
        tone: ReplyTone
    ): AiDraftResult

    suspend fun generateBusinessReport(
        business: Business,
        metricsSummary: String
    ): String

    suspend fun generateFollowUpDraft(
        business: Business,
        customerName: String,
        reason: String,
        tone: ReplyTone
    ): String

    suspend fun generateAutoReplyTemplate(
        business: Business,
        products: List<Product>,
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        tone: ReplyTone,
        aiInstruction: String?
    ): AutoReplyTemplateGeneration

    suspend fun generateDynamicAutoReply(
        business: Business,
        products: List<Product>,
        rule: AutoReplyRule,
        incomingMessage: String,
        customerName: String?
    ): AutoReplySimulationAiResult

    suspend fun generateWebsiteChatReply(
        business: Business,
        products: List<Product>,
        visitorName: String,
        currentPage: String,
        cartSummary: String?,
        conversationHistory: String,
        incomingMessage: String
    ): WebsiteChatAiResult

    suspend fun analyzeDocument(
        business: Business,
        payload: PickedDocumentPayload,
        customFocus: String?
    ): DocumentAnalysisResult

    suspend fun askDocumentQuestion(
        business: Business,
        payload: PickedDocumentPayload?,
        cachedContextText: String?,
        fileName: String,
        question: String,
        priorQa: List<Pair<String, String>>
    ): DocumentQaResult

    suspend fun generateBroadcastCampaignCopy(
        business: Business,
        products: List<Product>,
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        featuredProductName: String?,
        expiryDateIso: String?,
        tone: ReplyTone
    ): BroadcastCampaignCopyGeneration

    suspend fun extractOrderFromConversation(
        business: Business,
        products: List<Product>,
        customerName: String,
        customerPhone: String?,
        conversationTranscript: String
    ): InboxOrderExtraction

    suspend fun verifyPaymentReceipt(
        business: Business,
        receiptBitmap: Bitmap,
        expectedOrderNumber: String? = null,
        expectedAmountNaira: Long? = null
    ): ReceiptVerificationResult {
        throw NotImplementedError("verifyPaymentReceipt is not implemented by this adapter.")
    }

    suspend fun analyzeProductPhoto(
        business: Business,
        productBitmap: Bitmap
    ): ProductPhotoAnalysisResult {
        throw NotImplementedError("analyzeProductPhoto is not implemented by this adapter.")
    }
}

class FirebaseGeminiAiRepository : AiProviderAdapter {

    private val documentAiAnalyzer by lazy { DocumentAiAnalyzer() }

    private companion object {
        const val TAG = "AiRepository"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private val draftSchema = Schema.obj(
        properties = mapOf(
            "suggestedReply" to Schema.string(
                description = "The customer-ready reply message tailored to the Nigerian business, tone, and channel."
            ),
            "buyingIntent" to Schema.enumeration(
                values = BuyingIntent.entries.map { it.name },
                description = "Buying intent classification of the customer enquiry."
            ),
            "intentExplanation" to Schema.string(
                description = "One-sentence explanation of why the enquiry fits this buying intent."
            )
        )
    )

    private fun draftGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = draftSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textGenerationConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val autoReplyTemplateSchema = Schema.obj(
        properties = mapOf(
            "suggestedResponse" to Schema.string(
                description = "A concise, customer-ready WhatsApp auto-reply message grounded in the business settings and verified inventory catalog."
            ),
            "suggestedKeywords" to Schema.array(
                items = Schema.string(
                    description = "Short lowercase customer trigger phrase or keyword"
                ),
                description = "4 to 8 realistic customer WhatsApp trigger words or short phrases matching this rule."
            )
        )
    )

    private fun autoReplyGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = autoReplyTemplateSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val websiteChatSchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Helpful, concise storefront widget reply to the website visitor."
            ),
            "shouldEscalate" to Schema.boolean(
                description = "True if human staff should take over (missing product info, refund/complaint, bespoke order, or customer asks for a person)."
            ),
            "escalationReason" to Schema.string(
                description = "Short reason for escalation or empty string if chatbot can resolve cleanly."
            ),
            "buyingIntent" to Schema.enumeration(
                values = BuyingIntent.entries.map { it.name },
                description = "Visitor buying intent classification."
            )
        )
    )

    private fun websiteChatGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = websiteChatSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val broadcastCampaignSchema = Schema.obj(
        properties = mapOf(
            "suggestedMessage" to Schema.string(
                description = "High-converting WhatsApp promotional broadcast template using {{first_name}}, {{discount}}, {{code}}, and {{expiry}} placeholders plus a polite opt-out footer."
            ),
            "suggestedDiscountLabel" to Schema.string(
                description = "Short punchy discount headline like 15% OFF or ₦5,000 OFF."
            ),
            "suggestedPromoCode" to Schema.string(
                description = "Uppercase alphanumeric promo code up to 16 characters."
            )
        )
    )

    private fun broadcastGenerationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = broadcastCampaignSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val inboxOrderExtractionSchema = Schema.obj(
        properties = mapOf(
            "customerName" to Schema.string(description = "Buyer full name extracted from chat or thread header."),
            "customerPhone" to Schema.string(description = "Buyer phone number if mentioned in chat or empty string."),
            "lineItems" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "matchedSkuOrName" to Schema.string(description = "Exact catalog product name or SKU if matched, otherwise requested item description."),
                        "quantity" to Schema.integer(description = "Positive integer quantity requested by buyer."),
                        "agreedUnitPriceNaira" to Schema.integer(description = "Whole Naira unit price from catalog or agreed quote (0 if unknown).")
                    )
                ),
                description = "Products or items the buyer wants to purchase."
            ),
            "suggestedDiscountNaira" to Schema.integer(description = "Discount amount in whole Naira if agreed in chat, otherwise 0."),
            "deliveryFeeNaira" to Schema.integer(description = "Delivery fee in whole Naira based on business default fee unless pickup is requested (0 for pickup)."),
            "deliveryAddress" to Schema.string(description = "Delivery street/landmark address mentioned in chat, or empty string."),
            "deliveryState" to Schema.string(description = "Nigerian state or city for delivery (e.g., Lagos, Abuja FCT) or empty string."),
            "paymentMethod" to Schema.enumeration(
                values = PaymentMethod.entries.map { it.name },
                description = "Preferred payment method inferred from conversation and business gateway availability."
            ),
            "notes" to Schema.string(description = "Short operational note summarizing buyer preferences or urgency."),
            "confidenceSummary" to Schema.string(description = "One-sentence summary of what was extracted from the chat.")
        )
    )

    private fun orderExtractionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = inboxOrderExtractionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = draftGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDraftModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = draftGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryAutoReplyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = autoReplyGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAutoReplyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = autoReplyGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = textGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = textGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryWebsiteChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = websiteChatGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackWebsiteChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = websiteChatGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryBroadcastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = broadcastGenerationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackBroadcastModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = broadcastGenerationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryOrderExtractionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = orderExtractionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackOrderExtractionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = orderExtractionConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "isValidReceipt" to Schema.boolean(description = "True if image appears to be a genuine bank transfer alert, POS slip, or payment confirmation receipt."),
            "amountNaira" to Schema.integer(description = "Whole Naira amount transferred or paid (e.g., 28500 for ₦28,500.00). 0 if unreadable."),
            "senderName" to Schema.string(description = "Sender / payer account name on receipt, or empty string if absent."),
            "bankOrProvider" to Schema.string(description = "Bank, fintech, or payment provider (e.g., GTBank, OPay, Moniepoint, Paystack, PalmPay)."),
            "paymentMethod" to Schema.enumeration(
                values = PaymentMethod.entries.map { it.name },
                description = "Matched PaymentMethod for this receipt."
            ),
            "referenceNumber" to Schema.string(description = "Session ID, transaction reference, or RRN shown on the slip."),
            "transactionDate" to Schema.string(description = "Transaction date/time text as displayed on the receipt."),
            "confidenceSummary" to Schema.string(description = "One-sentence verification note for the merchant.")
        )
    )

    private fun receiptConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = receiptSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = receiptConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackReceiptModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = receiptConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val productPhotoSchema = Schema.obj(
        properties = mapOf(
            "suggestedName" to Schema.string(description = "Clear merchant product title suitable for Nigerian retail / WhatsApp catalog."),
            "suggestedCategory" to Schema.string(description = "Concise product category matching the store niche."),
            "suggestedSku" to Schema.string(description = "Short uppercase SKU code up to 16 chars (e.g., BRK-TY-01)."),
            "suggestedDescription" to Schema.string(description = "1-2 concise sentences covering visible product condition, key specs, or compatibility."),
            "suggestedPriceNaira" to Schema.integer(description = "Estimated typical retail price in whole Naira if clearly identifiable, or 0 if merchant should set price.")
        )
    )

    private fun productPhotoConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = productPhotoSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryProductPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = productPhotoConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackProductPhotoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = productPhotoConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    override suspend fun generateSalesReply(
        business: Business,
        products: List<Product>,
        customerName: String?,
        conversationText: String,
        additionalContext: String?,
        channel: ChannelType,
        tone: ReplyTone
    ): AiDraftResult {
        val catalogLines = if (products.isEmpty()) {
            "No products are currently saved in inventory. Do not invent prices or stock availability."
        } else {
            products.take(40).joinToString("\n") { p ->
                "- ${p.name} (SKU: ${p.sku}, Category: ${p.category}): Price ${
                    CurrencyFormat.formatNaira(p.sellingPriceKobo, business.currency)
                }, Status: ${p.availability().label}"
            }
        }

        val bankLine = if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
            "Bank Transfer Details: ${business.bankName}, ${business.accountName.orEmpty()}, ${business.accountNumber}."
        } else {
            "Bank details not configured yet."
        }

        val prompt = """
            You are ReplyPilot, an AI sales assistant for "${business.name}" (${business.category}) in ${business.state ?: "Nigeria"}.
            Channel: ${channel.label}
            Requested Tone: ${tone.label} — ${tone.instruction}
            Custom Brand Voice: ${business.customBrandVoice.orEmpty().ifBlank { "Natural, trustworthy Nigerian SME sales style." }}
            Business Instructions: ${business.businessInstructions.orEmpty().ifBlank { "None" }}
            Accepted Payment Methods: ${business.acceptedPaymentMethods.orEmpty().joinToString(", ")}
            Delivery Areas: ${business.deliveryAreas.orEmpty().joinToString(", ")}
            Default Delivery Fee: ${
                business.defaultDeliveryFeeKobo?.let { CurrencyFormat.formatNaira(it, business.currency) } ?: "To be confirmed"
            }
            $bankLine

            VERIFIED INVENTORY CATALOG:
            $catalogLines

            STRICT ACCURACY RULES (MANDATORY):
            1. NEVER invent product availability, exact stock counts, prices, discounts, delivery fees, payment confirmations, or delivery promises that are not in the verified catalog or business settings above.
            2. If a requested item or detail is missing or out of stock, clearly state that the business owner will confirm availability/pricing shortly.
            3. Do not mention exact stock numbers to customers; only mention "in stock", "few left", or "currently out of stock".
            4. Keep currency in ${business.currency} (Nigerian Naira).

            Customer Name: ${customerName?.takeIf { it.isNotBlank() } ?: "Customer"}
            Additional Owner Context: ${additionalContext?.takeIf { it.isNotBlank() } ?: "None"}

            Customer Enquiry / Conversation:
            $conversationText
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryDraftModel, fallbackDraftModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }

        val json = JSONObject(jsonRaw)
        val reply = json.getString("suggestedReply").trim()
        val intentRaw = json.optString("buyingIntent", BuyingIntent.INTERESTED.name)
        val explanation = json.optString("intentExplanation", "Classified based on customer enquiry.")

        return AiDraftResult(
            suggestedReply = reply,
            buyingIntent = BuyingIntent.safeValueOf(intentRaw),
            intentExplanation = explanation,
            modelUsed = modelUsed
        )
    }

    override suspend fun generateBusinessReport(
        business: Business,
        metricsSummary: String
    ): String {
        val prompt = """
            You are an operations and sales coach for "${business.name}" (${business.category}) in Nigeria.
            Review the business metrics below and provide a concise, actionable 4-point coaching brief covering:
            1. Revenue vs. cash collection health
            2. Stock & restock priorities
            3. Lead pipeline & follow-up opportunities
            4. Rider remittance or delivery efficiency
            Only cite figures present in the summary. Do not fabricate statistics.

            METRICS SUMMARY:
            $metricsSummary
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }.ifBlank { throw IllegalStateException("AI returned an empty coaching report.") }
    }

    override suspend fun generateFollowUpDraft(
        business: Business,
        customerName: String,
        reason: String,
        tone: ReplyTone
    ): String {
        val prompt = """
            Write a polite WhatsApp follow-up message from "${business.name}" (${business.category}) to $customerName.
            Tone: ${tone.label} — ${tone.instruction}
            Follow-up context: $reason
            Do not invent prices, discounts, or delivery fees. Return only the message text.
        """.trimIndent()

        return runWithFallback(primaryTextModel, fallbackTextModel) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString().trim()
        }.ifBlank { throw IllegalStateException("AI returned an empty follow-up draft.") }
    }

    private fun buildBusinessCatalogBlock(business: Business, products: List<Product>): String {
        val catalogLines = if (products.isEmpty()) {
            "No products are currently saved in inventory. Do not invent prices or stock availability."
        } else {
            products.take(40).joinToString("\n") { p ->
                "- ${p.name} (SKU: ${p.sku}, Category: ${p.category}): Price ${
                    CurrencyFormat.formatNaira(p.sellingPriceKobo, business.currency)
                }, Status: ${p.availability().label}"
            }
        }
        val bankLine = if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
            "Bank Transfer Details: ${business.bankName}, ${business.accountName.orEmpty()}, ${business.accountNumber}."
        } else {
            "Bank details not configured yet."
        }
        val deliveryFee = business.defaultDeliveryFeeKobo?.let {
            CurrencyFormat.formatNaira(it, business.currency)
        } ?: "To be confirmed"

        return """
            Business: "${business.name}" (${business.category}) in ${business.state ?: "Nigeria"}
            Custom Brand Voice: ${business.customBrandVoice.orEmpty().ifBlank { "Natural, trustworthy Nigerian SME sales style." }}
            Business Instructions: ${business.businessInstructions.orEmpty().ifBlank { "None" }}
            Accepted Payment Methods: ${business.acceptedPaymentMethods.orEmpty().joinToString(", ")}
            Delivery Areas: ${business.deliveryAreas.orEmpty().joinToString(", ")}
            Default Delivery Fee: $deliveryFee
            $bankLine

            VERIFIED INVENTORY CATALOG:
            $catalogLines

            STRICT ACCURACY RULES (MANDATORY):
            1. NEVER invent product availability, exact stock counts, prices, discounts, delivery fees, payment confirmations, or delivery promises that are not in the verified catalog or business settings above.
            2. If a requested item or detail is missing or out of stock, clearly state that the team will confirm availability/pricing shortly.
            3. Never expose exact unit stock counts; only mention "in stock", "few left", or "currently out of stock".
            4. Keep currency in ${business.currency} (Nigerian Naira).
        """.trimIndent()
    }

    override suspend fun generateAutoReplyTemplate(
        business: Business,
        products: List<Product>,
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        tone: ReplyTone,
        aiInstruction: String?
    ): AutoReplyTemplateGeneration {
        val contextBlock = buildBusinessCatalogBlock(business, products)
        val prompt = """
            You are creating an automated WhatsApp Business reply rule for a Nigerian SME.
            $contextBlock

            Rule Name: $ruleName
            Match Strategy: ${matchType.label} (${matchType.helperText})
            Current Trigger Keywords: ${triggerKeywords.joinToString(", ").ifBlank { "None yet" }}
            Requested Tone: ${tone.label} — ${tone.instruction}
            Merchant AI Guidance: ${aiInstruction.orEmpty().ifBlank { "Write a helpful, conversion-focused WhatsApp auto-reply." }}

            Generate:
            1. "suggestedResponse": Ready-to-send WhatsApp auto-reply copy matching the rule and grounded in verified business details.
            2. "suggestedKeywords": 4 to 8 short lowercase WhatsApp trigger phrases/keywords Nigerian buyers commonly send for this scenario.
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryAutoReplyModel, fallbackAutoReplyModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty auto-reply suggestion.")
        }

        val json = JSONObject(jsonRaw)
        val suggestedResponse = json.getString("suggestedResponse").trim()
        val kwArray = json.optJSONArray("suggestedKeywords")
        val keywords = buildList {
            if (kwArray != null) {
                for (i in 0 until kwArray.length()) {
                    val kw = kwArray.optString(i).trim()
                    if (kw.isNotBlank()) add(kw)
                }
            }
        }
        return AutoReplyTemplateGeneration(
            suggestedResponse = suggestedResponse,
            suggestedKeywords = keywords,
            modelUsed = modelUsed
        )
    }

    override suspend fun generateDynamicAutoReply(
        business: Business,
        products: List<Product>,
        rule: AutoReplyRule,
        incomingMessage: String,
        customerName: String?
    ): AutoReplySimulationAiResult {
        val contextBlock = buildBusinessCatalogBlock(business, products)
        val tone = rule.toneEnum()
        val prompt = """
            You are ReplyPilot's WhatsApp Auto-Reply responder for "${business.name}".
            An incoming WhatsApp customer message matched the merchant's rule "${rule.ruleName}".
            $contextBlock

            Matched Rule Instructions: ${rule.aiInstruction.orEmpty().ifBlank { "Follow the rule template and business catalog accurately." }}
            Baseline Rule Template: ${rule.responseTemplate}
            Requested Tone: ${tone.label} — ${tone.instruction}
            Handover After Reply: ${if (rule.handoverAfterReply) "Yes — let the customer know a team member can step in if needed." else "No"}
            Customer Name: ${customerName?.takeIf { it.isNotBlank() } ?: "Customer"}

            Incoming WhatsApp Message:
            $incomingMessage

            Craft the exact WhatsApp reply to send back and classify the customer's buyingIntent.
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryDraftModel, fallbackDraftModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty dynamic auto-reply.")
        }

        val json = JSONObject(jsonRaw)
        val replyText = json.getString("suggestedReply").trim()
        val intentRaw = json.optString("buyingIntent", BuyingIntent.ASKING_QUESTIONS.name)
        return AutoReplySimulationAiResult(
            replyText = replyText,
            detectedIntent = BuyingIntent.safeValueOf(intentRaw),
            modelUsed = modelUsed
        )
    }

    override suspend fun generateWebsiteChatReply(
        business: Business,
        products: List<Product>,
        visitorName: String,
        currentPage: String,
        cartSummary: String?,
        conversationHistory: String,
        incomingMessage: String
    ): WebsiteChatAiResult {
        val contextBlock = buildBusinessCatalogBlock(business, products)
        val prompt = """
            You are ReplyPilot's live storefront Website Chat concierge for "${business.name}".
            $contextBlock

            Visitor Name: ${visitorName.ifBlank { "Storefront Visitor" }}
            Current Storefront Page: ${currentPage.ifBlank { "/" }}
            Visitor Cart Context: ${cartSummary?.takeIf { it.isNotBlank() } ?: "No active cart items"}
            Configured Handover Keywords: ${(business.widgetHandoverKeywords ?: emptyList()).joinToString(", ")}

            Recent Thread History:
            ${conversationHistory.ifBlank { "First message in session." }}

            Latest Visitor Message:
            $incomingMessage

            Respond politely and concisely for a website chat widget.
            Set shouldEscalate=true ONLY when the visitor asks for a human/agent, reports a complaint/refund/damaged item, negotiates custom bulk discounts, or asks about specific unverified stock/custom fitment that staff must confirm.
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryWebsiteChatModel, fallbackWebsiteChatModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty website chat reply.")
        }

        val json = JSONObject(jsonRaw)
        return WebsiteChatAiResult(
            replyText = json.getString("replyText").trim(),
            shouldEscalate = json.optBoolean("shouldEscalate", false),
            escalationReason = json.optString("escalationReason", "").trim(),
            detectedIntent = BuyingIntent.safeValueOf(json.optString("buyingIntent", BuyingIntent.ASKING_QUESTIONS.name)),
            modelUsed = modelUsed
        )
    }

    override suspend fun analyzeDocument(
        business: Business,
        payload: PickedDocumentPayload,
        customFocus: String?
    ): DocumentAnalysisResult = documentAiAnalyzer.analyzeDocument(business, payload, customFocus)

    override suspend fun askDocumentQuestion(
        business: Business,
        payload: PickedDocumentPayload?,
        cachedContextText: String?,
        fileName: String,
        question: String,
        priorQa: List<Pair<String, String>>
    ): DocumentQaResult = documentAiAnalyzer.askDocumentQuestion(
        business = business,
        payload = payload,
        cachedContextText = cachedContextText,
        fileName = fileName,
        question = question,
        priorQa = priorQa
    )

    override suspend fun generateBroadcastCampaignCopy(
        business: Business,
        products: List<Product>,
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        featuredProductName: String?,
        expiryDateIso: String?,
        tone: ReplyTone
    ): BroadcastCampaignCopyGeneration {
        val contextBlock = buildBusinessCatalogBlock(business, products)
        val prompt = """
            You are crafting a targeted WhatsApp Business promotional broadcast campaign for "${business.name}".
            $contextBlock

            Campaign Title: ${campaignName.ifBlank { "Customer Promo Drop" }}
            Targeted Customer Tag Group: $targetTag
            Merchant Offer / Discount: ${discountLabel.ifBlank { "Exclusive Customer Offer" }}
            Promo Code (if provided): ${promoCode?.takeIf { it.isNotBlank() } ?: "Suggest a crisp uppercase code"}
            Featured Product: ${featuredProductName?.takeIf { it.isNotBlank() } ?: "General store catalog"}
            Offer Expiry Date: ${expiryDateIso?.takeIf { it.isNotBlank() } ?: "This weekend"}
            Requested Tone: ${tone.label} — ${tone.instruction}

            Write a concise, persuasive WhatsApp promotional template tailored to "$targetTag" buyers.
            Include placeholders {{first_name}}, {{discount}}, {{code}}, and {{expiry}} cleanly, plus a short "Reply STOP to opt out." footer.
            Never invent products or unverified base prices outside the verified catalog above.
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryBroadcastModel, fallbackBroadcastModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty campaign draft.")
        }

        val json = JSONObject(jsonRaw)
        val cleanCode = json.optString("suggestedPromoCode", promoCode.orEmpty())
            .trim()
            .uppercase()
            .replace(" ", "")
            .take(24)
            .ifBlank { promoCode?.trim().orEmpty().ifBlank { "PROMO10" } }

        return BroadcastCampaignCopyGeneration(
            suggestedMessage = json.getString("suggestedMessage").trim(),
            suggestedDiscountLabel = json.optString("suggestedDiscountLabel", discountLabel).trim()
                .ifBlank { discountLabel.ifBlank { "10% OFF" } },
            suggestedPromoCode = cleanCode,
            modelUsed = modelUsed
        )
    }

    override suspend fun extractOrderFromConversation(
        business: Business,
        products: List<Product>,
        customerName: String,
        customerPhone: String?,
        conversationTranscript: String
    ): InboxOrderExtraction {
        val contextBlock = buildBusinessCatalogBlock(business, products)
        val gatewayNote = if (business.paymentGatewayEnabled == true && !business.paymentGatewayCheckoutUrl.isNullOrBlank()) {
            "Online Checkout Gateway (${business.paymentGatewayProviderEnum().label}) is ENABLED."
        } else {
            "Online Checkout Gateway is not enabled; Bank Transfer or Pay on Delivery is preferred."
        }
        val prompt = """
            You are extracting a structured sales order from a customer chat thread for "${business.name}".
            $contextBlock
            $gatewayNote

            Known Thread Customer Name: ${customerName.ifBlank { "Customer" }}
            Known Thread Customer Phone: ${customerPhone?.takeIf { it.isNotBlank() } ?: "Not provided"}

            CONVERSATION TRANSCRIPT:
            $conversationTranscript

            EXTRACTION RULES:
            1. Match requested items directly to exact catalog product names or SKUs whenever possible.
            2. Use whole Naira numbers (for example, 28500 for ₦28,500 — never kobo).
            3. Default deliveryFeeNaira to ${((business.defaultDeliveryFeeKobo ?: 0L) / 100L)} unless the buyer specifies store pickup (0) or another agreed fee.
            4. Prefer ONLINE_GATEWAY if Online Checkout Gateway is enabled and buyer wants to pay online/by link/card; otherwise BANK_TRANSFER or PAY_ON_DELIVERY based on the chat.
            5. Never invent items or quantities not grounded in the conversation.
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryOrderExtractionModel, fallbackOrderExtractionModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(content { text(prompt) }).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty order extraction.")
        }

        val json = JSONObject(jsonRaw)
        val itemsJson = json.optJSONArray("lineItems")
        val extractedItems = buildList {
            if (itemsJson != null) {
                for (i in 0 until itemsJson.length()) {
                    val obj = itemsJson.optJSONObject(i) ?: continue
                    val rawName = obj.optString("matchedSkuOrName", "").trim()
                    if (rawName.isBlank()) continue
                    val qty = obj.optLong("quantity", 1L).coerceIn(1L, 999L)
                    val quotedNaira = obj.optLong("agreedUnitPriceNaira", 0L).coerceAtLeast(0L)
                    val catalogProduct = matchCatalogProduct(rawName, products)
                    val unitKobo = if (catalogProduct != null && catalogProduct.sellingPriceKobo > 0L) {
                        catalogProduct.sellingPriceKobo
                    } else {
                        quotedNaira * 100L
                    }
                    add(
                        ExtractedOrderLineItem(
                            productId = catalogProduct?.id,
                            productName = catalogProduct?.name ?: rawName,
                            quantity = qty,
                            unitPriceKobo = unitKobo,
                            costPriceKobo = catalogProduct?.costPriceKobo ?: 0L
                        )
                    )
                }
            }
        }

        val extractedName = json.optString("customerName", "").trim().ifBlank { customerName }
        val extractedPhone = json.optString("customerPhone", "").trim().ifBlank { customerPhone.orEmpty() }
        val discountKobo = json.optLong("suggestedDiscountNaira", 0L).coerceAtLeast(0L) * 100L
        val deliveryFeeKobo = json.optLong("deliveryFeeNaira", (business.defaultDeliveryFeeKobo ?: 0L) / 100L)
            .coerceAtLeast(0L) * 100L
        val address = json.optString("deliveryAddress", "").trim()
        val state = json.optString("deliveryState", "").trim().ifBlank { business.state ?: "Lagos" }
        val method = PaymentMethod.safeValueOf(json.optString("paymentMethod", ""))
        val notes = json.optString("notes", "").trim()
        val confidence = json.optString("confidenceSummary", "Order details extracted from conversation.")
            .trim()
            .ifBlank { "Order details extracted from conversation." }

        return InboxOrderExtraction(
            customerName = extractedName,
            customerPhone = extractedPhone,
            lineItems = extractedItems,
            suggestedDiscountKobo = discountKobo,
            deliveryFeeKobo = deliveryFeeKobo,
            deliveryAddress = address,
            deliveryState = state,
            paymentMethod = method,
            notes = notes,
            confidenceSummary = confidence,
            modelUsed = modelUsed
        )
    }

    private fun matchCatalogProduct(query: String, products: List<Product>): Product? {
        val q = query.trim().lowercase()
        if (q.isBlank() || products.isEmpty()) return null
        products.firstOrNull { it.sku.equals(q, ignoreCase = true) || it.name.equals(q, ignoreCase = true) }?.let { return it }
        products.firstOrNull {
            it.name.lowercase().contains(q) || q.contains(it.name.lowercase()) ||
                (it.sku.isNotBlank() && q.contains(it.sku.lowercase()))
        }?.let { return it }

        val queryTokens = q.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }.toSet()
        if (queryTokens.isEmpty()) return null
        return products.maxByOrNull { product ->
            val pTokens = "${product.name} ${product.sku} ${product.category}"
                .lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 }
                .toSet()
            queryTokens.intersect(pTokens).size
        }?.takeIf { best ->
            val pTokens = "${best.name} ${best.sku} ${best.category}"
                .lowercase()
                .split(Regex("[^a-z0-9]+"))
                .filter { it.length >= 3 }
                .toSet()
            queryTokens.intersect(pTokens).isNotEmpty()
        }
    }

    override suspend fun verifyPaymentReceipt(
        business: Business,
        receiptBitmap: Bitmap,
        expectedOrderNumber: String?,
        expectedAmountNaira: Long?
    ): ReceiptVerificationResult {
        val prompt = """
            You are verifying a payment receipt or bank transfer screenshot for "${business.name}" (${business.currency}).
            Merchant Settlement Bank: ${business.bankName.orEmpty().ifBlank { "Any Nigerian bank" }} (${business.accountNumber.orEmpty()})
            Expected Order Reference (if known): ${expectedOrderNumber ?: "Match amount & sender cleanly"}
            Expected Order Amount (if known): ${expectedAmountNaira?.let { "${business.currency}$it" } ?: "Not specified"}

            Inspect the image carefully:
            1. Extract exact whole Naira amount (e.g., 28500 for ₦28,500.00; round to nearest whole Naira, never kobo).
            2. Extract payer/sender name, bank or fintech name (GTBank, OPay, Moniepoint, Paystack, Kuda, Access, etc.), transaction reference/session ID, and date/time.
            3. Set isValidReceipt=false if the image is blurry/unreadable, failed/reversed, or not a payment confirmation.
            4. Explain verification clearly in confidenceSummary (noting whether it matches any expected amount/account).
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(
                content {
                    image(receiptBitmap)
                    text(prompt)
                }
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty receipt verification response.")
        }

        val json = JSONObject(jsonRaw)
        val amountNaira = json.optLong("amountNaira", 0L).coerceAtLeast(0L)
        return ReceiptVerificationResult(
            isValidReceipt = json.optBoolean("isValidReceipt", false),
            amountNaira = amountNaira,
            amountKobo = amountNaira * 100L,
            senderName = json.optString("senderName", "").trim(),
            bankOrProvider = json.optString("bankOrProvider", "").trim(),
            paymentMethod = PaymentMethod.safeValueOf(json.optString("paymentMethod", PaymentMethod.BANK_TRANSFER.name)),
            referenceNumber = json.optString("referenceNumber", "").trim(),
            transactionDate = json.optString("transactionDate", "").trim(),
            confidenceSummary = json.optString("confidenceSummary", "Receipt inspected by Gemini Vision.").trim(),
            modelUsed = modelUsed
        )
    }

    override suspend fun analyzeProductPhoto(
        business: Business,
        productBitmap: Bitmap
    ): ProductPhotoAnalysisResult {
        val prompt = """
            You are assisting "${business.name}" (${business.category} in ${business.state ?: "Nigeria"}) catalog a product from a photo.
            Examine the attached product photo and suggest:
            1. suggestedName: crisp, buyer-friendly product name.
            2. suggestedCategory: matching store category (e.g., "${business.category}", "Accessories", "Electronics").
            3. suggestedSku: short uppercase alphanumeric SKU (max 16 chars).
            4. suggestedDescription: 1-2 concise sentences describing visible specs, finish, or usage.
            5. suggestedPriceNaira: reasonable Nigerian market price estimate in whole Naira (or 0 if uncertain).
        """.trimIndent()

        val (jsonRaw, modelUsed) = runWithFallback(primaryProductPhotoModel, fallbackProductPhotoModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(
                content {
                    image(productBitmap)
                    text(prompt)
                }
            ).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to modelName
        }

        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty product analysis.")
        }

        val json = JSONObject(jsonRaw)
        val priceNaira = json.optLong("suggestedPriceNaira", 0L).coerceAtLeast(0L)
        val cleanSku = json.optString("suggestedSku", "ITEM-01")
            .trim()
            .uppercase()
            .replace(" ", "-")
            .take(24)
            .ifBlank { "SKU-${System.currentTimeMillis() % 10000}" }
        return ProductPhotoAnalysisResult(
            suggestedName = json.optString("suggestedName", "").trim().ifBlank { "New Store Item" },
            suggestedCategory = json.optString("suggestedCategory", business.category).trim().ifBlank { business.category },
            suggestedSku = cleanSku,
            suggestedDescription = json.optString("suggestedDescription", "").trim(),
            suggestedPriceNaira = priceNaira,
            suggestedPriceKobo = priceNaira * 100L,
            modelUsed = modelUsed
        )
    }
}
