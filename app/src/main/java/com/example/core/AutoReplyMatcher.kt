package com.example.core

import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType

data class RuleMatchResult(
    val rule: AutoReplyRule,
    val matchedTriggers: List<String>
)

data class AutoReplyStarterPreset(
    val ruleName: String,
    val keywords: List<String>,
    val matchType: TriggerMatchType,
    val replyMode: AutoReplyMode,
    val tone: ReplyTone,
    val aiInstruction: String,
    val defaultTemplate: String,
    val onlyAfterHours: Boolean = false,
    val handoverAfterReply: Boolean = false,
    val priority: Long = 10L
)

object AutoReplyMatcher {

    private val punctuationTrimRegex = Regex("^[\\p{Punct}\\s]+|[\\p{Punct}\\s]+$")
    private val multiSpaceRegex = Regex("\\s+")

    private val intentSynonymousPhrases: Map<String, List<String>> = mapOf(
        "price" to listOf("price", "how much", "cost", "rate", "amount", "last price", "quote", "naira", "₦"),
        "stock" to listOf("available", "in stock", "still have", "do you have", "dey", "get am", "stock"),
        "delivery" to listOf("delivery", "dispatch", "waybill", "rider", "ship", "park", "how long", "lekki", "ikeja", "abuja", "interstate"),
        "payment" to listOf("bank", "account", "transfer", "pay", "pos", "pod", "pay on delivery", "receipt"),
        "location" to listOf("address", "where", "location", "shop", "store", "branch", "directions", "open"),
        "hours" to listOf("open", "close", "closed", "weekend", "saturday", "sunday", "working hours", "after hours")
    )

    fun normalize(text: String): String =
        text.trim()
            .lowercase()
            .replace(multiSpaceRegex, " ")

    private fun stripEdgePunctuation(text: String): String =
        normalize(text).replace(punctuationTrimRegex, "")

    fun evaluateRule(rule: AutoReplyRule, message: String): List<String> {
        val normMsg = normalize(message)
        if (normMsg.isBlank()) return emptyList()
        val keywords = rule.triggerKeywords.map { normalize(it) }.filter { it.isNotBlank() }
        if (keywords.isEmpty()) return emptyList()

        return when (rule.matchTypeEnum()) {
            TriggerMatchType.KEYWORDS -> {
                keywords.filter { kw -> normMsg.contains(kw) }
            }
            TriggerMatchType.ALL_KEYWORDS -> {
                if (keywords.all { kw -> normMsg.contains(kw) }) keywords else emptyList()
            }
            TriggerMatchType.EXACT_PHRASE -> {
                val strippedMsg = stripEdgePunctuation(normMsg)
                keywords.filter { kw -> strippedMsg == stripEdgePunctuation(kw) }
            }
            TriggerMatchType.INTENT_CATEGORY -> {
                val matched = mutableListOf<String>()
                for (kw in keywords) {
                    if (normMsg.contains(kw)) {
                        matched += kw
                        continue
                    }
                    val expanded = intentSynonymousPhrases.entries
                        .filter { (topic, _) -> kw.contains(topic) || topic.contains(kw) }
                        .flatMap { it.value }
                    if (expanded.any { phrase -> normMsg.contains(phrase) }) {
                        matched += kw
                    }
                }
                matched.distinct()
            }
        }
    }

    fun findBestMatch(
        message: String,
        rules: List<AutoReplyRule>,
        simulateAfterHours: Boolean = false
    ): RuleMatchResult? {
        if (message.isBlank()) return null
        val orderedCandidates = rules
            .filter { it.enabled && (!it.onlyAfterHours || simulateAfterHours) }
            .sortedWith(
                compareBy<AutoReplyRule> { it.priority.coerceIn(1L, 100L) }
                    .thenBy { it.ruleName.lowercase() }
            )

        for (rule in orderedCandidates) {
            val hits = evaluateRule(rule, message)
            if (hits.isNotEmpty()) {
                return RuleMatchResult(rule = rule, matchedTriggers = hits)
            }
        }
        return null
    }

    fun parseKeywordsInput(raw: String): List<String> =
        raw.split(",", "\n", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .take(25)

    fun starterPresets(businessName: String, state: String): List<AutoReplyStarterPreset> {
        val cleanBiz = businessName.ifBlank { "our store" }
        val cleanState = state.ifBlank { "Lagos" }
        return listOf(
            AutoReplyStarterPreset(
                ruleName = "Price & Stock Availability",
                keywords = listOf("price", "how much", "available", "in stock"),
                matchType = TriggerMatchType.INTENT_CATEGORY,
                replyMode = AutoReplyMode.GEMINI_DYNAMIC,
                tone = ReplyTone.FRIENDLY,
                aiInstruction = "Confirm whether the requested product is in stock or few left, quote the verified Naira price, and ask for delivery area.",
                defaultTemplate = "Hello! Thank you for messaging $cleanBiz. Please share the exact item name or vehicle model so we can confirm availability and Naira pricing right away.",
                priority = 1L
            ),
            AutoReplyStarterPreset(
                ruleName = "Delivery & Dispatch Rates",
                keywords = listOf("delivery", "dispatch", "waybill", "how long"),
                matchType = TriggerMatchType.INTENT_CATEGORY,
                replyMode = AutoReplyMode.GEMINI_DYNAMIC,
                tone = ReplyTone.PROFESSIONAL,
                aiInstruction = "Share configured delivery areas, default delivery fee in Naira, and same-day dispatch cutoff details.",
                defaultTemplate = "We offer same-day dispatch within $cleanState and interstate waybill across Nigeria. Share your street/bus stop and phone number so we can confirm the dispatch fee.",
                priority = 5L
            ),
            AutoReplyStarterPreset(
                ruleName = "Bank Transfer & Payment Info",
                keywords = listOf("account", "bank transfer", "pay", "payment"),
                matchType = TriggerMatchType.KEYWORDS,
                replyMode = AutoReplyMode.GEMINI_DRAFTED_STATIC,
                tone = ReplyTone.PROFESSIONAL,
                aiInstruction = "Provide our configured Nigerian NUBAN bank transfer details and ask the customer to send their transfer receipt.",
                defaultTemplate = "Thank you for your order with $cleanBiz! Please pay via Bank Transfer to our business account configured in Settings and reply with your receipt for immediate confirmation.",
                handoverAfterReply = true,
                priority = 10L
            ),
            AutoReplyStarterPreset(
                ruleName = "After-Hours Auto-Response",
                keywords = listOf("hello", "hi", "good evening", "open"),
                matchType = TriggerMatchType.KEYWORDS,
                replyMode = AutoReplyMode.GEMINI_DRAFTED_STATIC,
                tone = ReplyTone.FRIENDLY,
                aiInstruction = "Warmly greet customers messaging outside working hours and promise priority follow-up at 8:00 AM WAT.",
                defaultTemplate = "Hello! Thank you for reaching out to $cleanBiz after business hours. Our sales team resumes at 8:00 AM WAT (Mon–Sat) and will respond to your message first thing.",
                onlyAfterHours = true,
                priority = 20L
            )
        )
    }
}
