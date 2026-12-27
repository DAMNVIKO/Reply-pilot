package com.example.data.repository

import android.util.Log
import com.example.core.PickedDocumentPayload
import com.example.core.SupportedDocumentMimeTypes
import com.example.data.model.Business
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

data class DocumentExtractedField(
    val label: String,
    val value: String
)

data class DocumentAnalysisResult(
    val documentTitle: String,
    val documentType: String,
    val executiveSummary: String,
    val keyPoints: List<String>,
    val extractedFields: List<DocumentExtractedField>,
    val suggestedAction: String,
    val extractedContextText: String,
    val modelUsed: String
)

data class DocumentQaResult(
    val answer: String,
    val modelUsed: String
)

class DocumentAiAnalyzer {

    private companion object {
        const val TAG = "DocumentAiAnalyzer"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand",
            "resource exhausted", "resource_exhausted", "quota",
            "rate limit", "too many requests", "deadline exceeded"
        )
    }

    private val documentSchema = Schema.obj(
        properties = mapOf(
            "documentTitle" to Schema.string(description = "Descriptive title of the analyzed document."),
            "documentType" to Schema.string(description = "Category such as Invoice, Supplier Quote, Price Sheet, Sales Deck, Contract, or Report."),
            "executiveSummary" to Schema.string(description = "Concise 2 to 4 sentence summary of the document grounded strictly in its contents."),
            "keyPoints" to Schema.array(
                items = Schema.string(description = "Key takeaway or line-item insight from the file."),
                description = "4 to 8 key bullet points extracted from the file."
            ),
            "extractedFields" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Field name such as Total Amount, Vendor, Due Date, or SKU Count."),
                        "value" to Schema.string(description = "Extracted value exactly as shown in the document.")
                    )
                ),
                description = "Structured key-value records extracted from the document."
            ),
            "suggestedAction" to Schema.string(description = "Practical next step for this business owner inside ReplyPilot.")
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = documentSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun qaConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryDocModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDocModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryQaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = qaConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackQaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = qaConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private fun isUnsupportedMime400(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg) return false
        return e is ServerException && (
            msg.contains("unsupported mime") ||
                msg.contains("mime type") ||
                msg.contains("invalid argument") ||
                msg.contains("400")
            )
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
            Log.w(TAG, "Primary document model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary document model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    private suspend fun streamWithPayload(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        payload: PickedDocumentPayload,
        prompt: String
    ): Pair<String, String> {
        val rawContent = buildInlineContent(payload.bytes, payload.mimeType, prompt)
        return try {
            runWithFallback(primary, fallback) { model, modelName ->
                val sb = StringBuilder()
                model.generateContentStream(rawContent).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString() to modelName
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val extracted = payload.extractedTextFallback
            if (extracted.isNullOrBlank() || !isUnsupportedMime400(e)) {
                throw e
            }
            Log.w(TAG, "Retrying Office OpenXML document (${payload.mimeType}) using extracted text inlineData", e)
            val textContent = buildInlineContent(
                bytes = extracted.toByteArray(Charsets.UTF_8),
                mimeType = SupportedDocumentMimeTypes.TEXT,
                prompt = "[Parsed content from ${payload.fileName} (${payload.mimeType})]\n$prompt"
            )
            runWithFallback(primary, fallback) { model, modelName ->
                val sb = StringBuilder()
                model.generateContentStream(textContent).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString() to modelName
            }
        }
    }

    private fun buildInlineContent(bytes: ByteArray, mimeType: String, prompt: String): Content = content {
        inlineData(bytes, mimeType)
        text(prompt)
    }

    suspend fun analyzeDocument(
        business: Business,
        payload: PickedDocumentPayload,
        customFocus: String?
    ): DocumentAnalysisResult {
        val focusNote = customFocus?.takeIf { it.isNotBlank() }
            ?: "Summarize key points, prices, dates, quantities, terms, and structured business data."
        val prompt = """
            You are ReplyPilot's business document analyst for "${business.name}" (${business.category}, currency ${business.currency}).
            Analyze the attached file "${payload.fileName}" (${SupportedDocumentMimeTypes.shortLabel(payload.mimeType, payload.fileName)}).
            Focus: $focusNote

            MANDATORY RULES:
            1. Ground every summary point and extracted field strictly in the attached document. Do not fabricate numbers or terms.
            2. Extract up to 8 clear key-value fields (e.g., Total Value, Supplier/Customer, Reference #, Due Date, Delivery Area, Item Count, Payment Terms).
            3. Suggest one concrete ReplyPilot next step (e.g., updating Stock prices, sending an Order quote, or scheduling a Follow-up).
        """.trimIndent()

        val (jsonRaw, modelUsed) = streamWithPayload(primaryDocModel, fallbackDocModel, payload, prompt)
        if (jsonRaw.isBlank()) {
            throw IllegalStateException("Gemini returned an empty document analysis.")
        }

        val json = JSONObject(jsonRaw)
        val kpArr = json.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (kpArr != null) {
                for (i in 0 until kpArr.length()) {
                    val item = kpArr.optString(i).trim()
                    if (item.isNotBlank()) add(item)
                }
            }
        }
        val fieldsArr = json.optJSONArray("extractedFields")
        val fields = buildList {
            if (fieldsArr != null) {
                for (i in 0 until fieldsArr.length()) {
                    val obj = fieldsArr.optJSONObject(i) ?: continue
                    val label = obj.optString("label").trim()
                    val value = obj.optString("value").trim()
                    if (label.isNotBlank() && value.isNotBlank()) {
                        add(DocumentExtractedField(label, value))
                    }
                }
            }
        }

        val summary = json.optString("executiveSummary").trim()
        val title = json.optString("documentTitle").trim().ifBlank { payload.fileName }
        val docType = json.optString("documentType").trim().ifBlank {
            SupportedDocumentMimeTypes.shortLabel(payload.mimeType, payload.fileName)
        }
        val action = json.optString("suggestedAction").trim()
        val cachedContext = payload.extractedTextFallback
            ?: buildString {
                appendLine("Title: $title ($docType)")
                appendLine("Summary: $summary")
                keyPoints.forEach { appendLine("- $it") }
                fields.forEach { appendLine("${it.label}: ${it.value}") }
            }

        return DocumentAnalysisResult(
            documentTitle = title,
            documentType = docType,
            executiveSummary = summary,
            keyPoints = keyPoints,
            extractedFields = fields,
            suggestedAction = action,
            extractedContextText = cachedContext.take(60_000),
            modelUsed = modelUsed
        )
    }

    suspend fun askDocumentQuestion(
        business: Business,
        payload: PickedDocumentPayload?,
        cachedContextText: String?,
        fileName: String,
        question: String,
        priorQa: List<Pair<String, String>>
    ): DocumentQaResult {
        val historyBlock = if (priorQa.isEmpty()) {
            "None"
        } else {
            priorQa.takeLast(4).joinToString("\n") { (q, a) -> "Q: $q\nA: $a" }
        }
        val prompt = """
            You are ReplyPilot's grounded document Q&A assistant for "${business.name}".
            Answer the user's question strictly using facts from "$fileName".
            If the answer is not present in the document, clearly state that the document does not specify it.

            Prior Q&A:
            $historyBlock

            Current Question:
            $question
        """.trimIndent()

        val (answer, modelUsed) = if (payload != null) {
            streamWithPayload(primaryQaModel, fallbackQaModel, payload, prompt)
        } else {
            val ctx = cachedContextText?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Please re-upload the document or select an analyzed file first.")
            val contentWithCachedText = buildInlineContent(
                bytes = ctx.toByteArray(Charsets.UTF_8),
                mimeType = SupportedDocumentMimeTypes.TEXT,
                prompt = "[Saved context for $fileName]\n$prompt"
            )
            runWithFallback(primaryQaModel, fallbackQaModel) { model, modelName ->
                val sb = StringBuilder()
                model.generateContentStream(contentWithCachedText).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString() to modelName
            }
        }

        val clean = answer.trim()
        if (clean.isBlank()) {
            throw IllegalStateException("Gemini returned an empty answer.")
        }
        return DocumentQaResult(answer = clean, modelUsed = modelUsed)
    }
}
