package com.example.core

import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.HandoverState
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import kotlin.math.roundToInt

data class HandoverEvaluationResult(
    val shouldHandover: Boolean,
    val targetState: HandoverState,
    val reason: String,
    val matchedTriggers: List<String> = emptyList()
)

data class WidgetSwatchOption(
    val name: String,
    val hex: String
)

data class VisitorFunnelStage(
    val label: String,
    val hint: String,
    val count: Int,
    val stepRatePct: Int,
    val overallRatePct: Int
)

data class AnalyticsBreakdownItem(
    val label: String,
    val count: Int,
    val sharePct: Int
)

data class VisitorAnalyticsSummary(
    val totalVisitors: Int,
    val activeSessionsCount: Int,
    val chattingCount: Int,
    val handedOverCount: Int,
    val convertedCount: Int,
    val bouncedCount: Int,
    val bounceRatePct: Int,
    val avgPagesPerSession: Double,
    val avgSessionMinutes: Double,
    val cartEngagementCount: Int,
    val totalCartValueKobo: Long,
    val overallConversionRatePct: Int,
    val funnelStages: List<VisitorFunnelStage>,
    val referrerBreakdown: List<AnalyticsBreakdownItem>,
    val deviceBreakdown: List<AnalyticsBreakdownItem>,
    val topPages: List<AnalyticsBreakdownItem>
)

object WebsiteChatEngine {

    val defaultHandoverKeywords: List<String> = listOf(
        "agent",
        "human",
        "staff",
        "manager",
        "refund",
        "complaint",
        "speak to someone"
    )

    val presetWidgetColors: List<WidgetSwatchOption> = listOf(
        WidgetSwatchOption("Emerald", "#176B4D"),
        WidgetSwatchOption("Teal", "#0F766E"),
        WidgetSwatchOption("Cobalt", "#1D4ED8"),
        WidgetSwatchOption("Indigo", "#6D28D9"),
        WidgetSwatchOption("Amber", "#B45309"),
        WidgetSwatchOption("Crimson", "#BE123C"),
        WidgetSwatchOption("Obsidian", "#111827")
    )

    private val highValueNegotiationCues = listOf(
        "discount",
        "wholesale",
        "bulk",
        "last price",
        "invoice",
        "negotiate",
        "transfer",
        "urgent",
        "confirm before paying"
    )

    fun parseKeywordsInput(raw: String): List<String> =
        raw.split(",", "\n", ";")
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(25)

    fun evaluateHandoverPolicy(
        business: Business,
        message: String,
        cartValueKobo: Long = 0L,
        aiRequestedEscalation: Boolean = false,
        aiEscalationReason: String? = null
    ): HandoverEvaluationResult {
        val normMsg = AutoReplyMatcher.normalize(message)
        val keywords = (business.widgetHandoverKeywords ?: defaultHandoverKeywords)
            .map { AutoReplyMatcher.normalize(it) }
            .filter { it.isNotBlank() }

        val matchedKeywords = if (normMsg.isBlank()) {
            emptyList()
        } else {
            keywords.filter { kw -> normMsg.contains(kw) }
        }

        if (business.widgetAutoChatbotEnabled == false) {
            return HandoverEvaluationResult(
                shouldHandover = true,
                targetState = HandoverState.HANDOVER_REQUESTED,
                reason = "Website auto-chatbot is paused — routed directly to live staff queue.",
                matchedTriggers = matchedKeywords
            )
        }

        if (matchedKeywords.isNotEmpty()) {
            return HandoverEvaluationResult(
                shouldHandover = true,
                targetState = HandoverState.HANDOVER_REQUESTED,
                reason = "Escalation trigger matched (${matchedKeywords.joinToString(", ")}) — handed over to staff.",
                matchedTriggers = matchedKeywords
            )
        }

        val threshold = business.widgetHighValueThresholdKobo ?: 5_000_000L
        if (threshold > 0L && cartValueKobo >= threshold) {
            val matchedVipCues = highValueNegotiationCues.filter { cue -> normMsg.contains(cue) }
            if (matchedVipCues.isNotEmpty()) {
                return HandoverEvaluationResult(
                    shouldHandover = true,
                    targetState = HandoverState.HANDOVER_REQUESTED,
                    reason = "High-value cart (${CurrencyFormat.formatNaira(cartValueKobo, business.currency)}) triggered VIP staff handover (${matchedVipCues.first()}).",
                    matchedTriggers = matchedVipCues
                )
            }
        }

        if (aiRequestedEscalation) {
            return HandoverEvaluationResult(
                shouldHandover = true,
                targetState = HandoverState.HANDOVER_REQUESTED,
                reason = aiEscalationReason?.takeIf { it.isNotBlank() }
                    ?: "Chatbot requested human verification for catalog, pricing, or order specifics.",
                matchedTriggers = listOf("ai_escalation")
            )
        }

        return HandoverEvaluationResult(
            shouldHandover = false,
            targetState = HandoverState.AI_ASSISTED,
            reason = "Handled autonomously by Website Chatbot.",
            matchedTriggers = emptyList()
        )
    }

    fun pickBalancedStaffAssignee(
        staffMembers: List<StaffMember>,
        conversations: List<Conversation>
    ): StaffMember? {
        val available = staffMembers.filter { it.availabilityEnum() == StaffAvailability.AVAILABLE }
        if (available.isEmpty()) return null
        return available.minWithOrNull(
            compareBy<StaffMember> { member ->
                val openAssigned = conversations.count { conv ->
                    conv.assignedStaffId == member.id &&
                        conv.handoverEnum() != HandoverState.RESOLVED &&
                        conv.statusEnum() != ConversationStatus.CLOSED
                }.toLong()
                (member.activeWorkload ?: 0L) + openAssigned
            }.thenBy { it.name.lowercase() }
        )
    }

    fun buildEmbedSnippet(business: Business): String {
        val key = business.widgetKey ?: "rp_live_${business.id.take(8)}"
        val color = business.effectiveWidgetPrimaryHex().replace("\"", "")
        val position = business.widgetPositionEnum().attrValue
        val theme = business.widgetThemeStyleEnum().attrValue
        val title = business.effectiveWidgetTitle().replace("\"", "'")
        val launcher = (business.widgetLauncherLabel ?: "Chat with us").replace("\"", "'")
        val showBrand = if (business.widgetShowBranding != false) "true" else "false"
        val waMetaLink = if (business.widgetIncludeWhatsappMetaLink != false) {
            business.buildWhatsAppMetaLink()
        } else {
            null
        }
        return buildString {
            append("<script src=\"https://replypilot.app/widget.js\" ")
            append("data-key=\"$key\" ")
            append("data-color=\"$color\" ")
            append("data-position=\"$position\" ")
            append("data-theme=\"$theme\" ")
            append("data-title=\"$title\" ")
            append("data-launcher=\"$launcher\" ")
            append("data-branding=\"$showBrand\" ")
            if (!waMetaLink.isNullOrBlank()) {
                append("data-wa-link=\"$waMetaLink\" ")
            }
            append("async></script>")
        }
    }

    fun resolveVisitorConversation(
        visitor: WebsiteVisitor,
        conversations: List<Conversation>
    ): Conversation? {
        val directId = visitor.conversationId
        if (!directId.isNullOrBlank()) {
            conversations.firstOrNull { it.id == directId }?.let { return it }
        }
        return conversations.firstOrNull { conv ->
            conv.customerName.equals(visitor.visitorName, ignoreCase = true) ||
                (!visitor.phone.isNullOrBlank() && conv.customerPhone == visitor.phone)
        }
    }

    fun computeVisitorAnalytics(
        visitors: List<WebsiteVisitor>,
        webConversations: List<Conversation>
    ): VisitorAnalyticsSummary {
        val total = visitors.size
        val activeSessions = visitors.count { v ->
            val st = v.statusEnum()
            !v.isBounced() && (st == VisitorStatus.BROWSING || st == VisitorStatus.CHATTING || st == VisitorStatus.HANDED_OVER)
        }
        val chattingCount = visitors.count { it.statusEnum() == VisitorStatus.CHATTING }
        val handedOverCount = visitors.count { it.statusEnum() == VisitorStatus.HANDED_OVER }
        val convertedCount = visitors.count { it.statusEnum() == VisitorStatus.CONVERTED }
        val bouncedCount = visitors.count { it.isBounced() }
        val bounceRatePct = if (total == 0) 0 else ((bouncedCount * 100.0) / total).roundToInt()

        val avgPages = if (total == 0) 0.0 else visitors.sumOf { it.pageViews }.toDouble() / total
        val avgMinutes = if (total == 0) 0.0 else visitors.sumOf { it.sessionMinutes }.toDouble() / total
        val cartVisitors = visitors.filter { it.cartItemsCount > 0L || it.cartValueKobo > 0L }
        val totalCartValueKobo = visitors.sumOf { it.cartValueKobo }

        // Conversion funnel stages computed strictly from tracked storefront sessions & linked web threads
        val stage1Count = total
        val stage2Count = visitors.count { !it.isBounced() && (it.pageViews >= 2L || it.sessionMinutes >= 2L) }
        val stage3Count = visitors.count { v ->
            val st = v.statusEnum()
            v.cartItemsCount > 0L ||
                v.cartValueKobo > 0L ||
                st == VisitorStatus.CHATTING ||
                st == VisitorStatus.HANDED_OVER ||
                st == VisitorStatus.CONVERTED ||
                resolveVisitorConversation(v, webConversations) != null
        }
        val stage4Count = visitors.count { v ->
            val st = v.statusEnum()
            st == VisitorStatus.CONVERTED || st == VisitorStatus.HANDED_OVER
        }

        fun pct(num: Int, denom: Int): Int =
            if (denom <= 0) 0 else ((num * 100.0) / denom).roundToInt().coerceIn(0, 100)

        val funnelStages = listOf(
            VisitorFunnelStage(
                label = "Storefront Sessions",
                hint = "All tracked visitors landing on storefront",
                count = stage1Count,
                stepRatePct = if (stage1Count > 0) 100 else 0,
                overallRatePct = if (stage1Count > 0) 100 else 0
            ),
            VisitorFunnelStage(
                label = "Engaged Multi-Page",
                hint = "2+ pages or 2+ mins without bouncing",
                count = stage2Count,
                stepRatePct = pct(stage2Count, stage1Count),
                overallRatePct = pct(stage2Count, stage1Count)
            ),
            VisitorFunnelStage(
                label = "Chat or Cart Intent",
                hint = "Started chat widget or added item to cart",
                count = stage3Count,
                stepRatePct = pct(stage3Count, stage2Count),
                overallRatePct = pct(stage3Count, stage1Count)
            ),
            VisitorFunnelStage(
                label = "Handed Over / Converted",
                hint = "Qualified to staff or converted to lead/order",
                count = stage4Count,
                stepRatePct = pct(stage4Count, stage3Count),
                overallRatePct = pct(stage4Count, stage1Count)
            )
        )

        fun breakdown(selector: (WebsiteVisitor) -> String): List<AnalyticsBreakdownItem> {
            if (total == 0) return emptyList()
            return visitors
                .groupingBy { selector(it).ifBlank { "Unknown" } }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(5)
                .map { (label, count) ->
                    AnalyticsBreakdownItem(
                        label = label,
                        count = count,
                        sharePct = pct(count, total)
                    )
                }
        }

        return VisitorAnalyticsSummary(
            totalVisitors = total,
            activeSessionsCount = activeSessions,
            chattingCount = chattingCount,
            handedOverCount = handedOverCount,
            convertedCount = convertedCount,
            bouncedCount = bouncedCount,
            bounceRatePct = bounceRatePct,
            avgPagesPerSession = avgPages,
            avgSessionMinutes = avgMinutes,
            cartEngagementCount = cartVisitors.size,
            totalCartValueKobo = totalCartValueKobo,
            overallConversionRatePct = pct(stage4Count, stage1Count),
            funnelStages = funnelStages,
            referrerBreakdown = breakdown { it.referrerSource ?: "Direct" },
            deviceBreakdown = breakdown { it.deviceType ?: "Mobile Web" },
            topPages = breakdown { it.currentPage }
        )
    }
}
