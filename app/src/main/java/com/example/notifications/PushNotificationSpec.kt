package com.example.notifications

import android.content.Intent
import com.example.core.CurrencyFormat
import com.example.ui.navigation.Routes

enum class PushAlertCategory(val label: String, val channelId: String) {
    WHATSAPP_ORDER("WhatsApp Order Updates", PushNotificationConstants.CHANNEL_WHATSAPP_ORDERS),
    PAYMENT_ALERT("Payment & Transfer Alerts", PushNotificationConstants.CHANNEL_PAYMENT_ALERTS),
    GENERAL("Workspace Alerts", PushNotificationConstants.CHANNEL_GENERAL_ALERTS)
}

object PushNotificationConstants {
    const val CHANNEL_WHATSAPP_ORDERS = "whatsapp_order_updates"
    const val CHANNEL_PAYMENT_ALERTS = "payment_alerts"
    const val CHANNEL_GENERAL_ALERTS = "general_workspace_alerts"

    const val EXTRA_NAV_ROUTE = "replypilot_extra_nav_route"
    const val EXTRA_BUSINESS_ID = "replypilot_extra_business_id"
    const val EXTRA_ENTITY_ID = "replypilot_extra_entity_id"
    const val EXTRA_PUSH_CATEGORY = "replypilot_extra_push_category"
    const val EXTRA_DEEP_LINK_NONCE = "replypilot_extra_deep_link_nonce"

    val ALLOWED_PUSH_ROUTES: Set<String> = setOf(
        Routes.DASHBOARD,
        Routes.INBOX,
        Routes.WEBSITE_CHAT,
        Routes.ORDERS,
        Routes.ORDER_RECOVERY,
        Routes.BOOKINGS,
        Routes.FOLLOW_UPS,
        Routes.RIDER_LEDGER,
        Routes.RIDER_TRACKING,
        Routes.PROFIT_TRACKER,
        Routes.NOTIFICATIONS
    )
}

data class ParsedPushPayload(
    val category: PushAlertCategory,
    val channelId: String,
    val title: String,
    val body: String,
    val targetRoute: String,
    val businessId: String?,
    val entityId: String?
)

data class PushDeepLink(
    val route: String,
    val businessId: String?,
    val entityId: String?,
    val category: PushAlertCategory,
    val nonce: Long
)

object PushPayloadParser {

    fun parse(
        data: Map<String, String>,
        notificationTitle: String? = null,
        notificationBody: String? = null
    ): ParsedPushPayload {
        val rawType = (data["type"]
            ?: data["alertCategory"]
            ?: data["category"]
            ?: data["event"]
            ?: "")
            .trim()
            .lowercase()

        val category = classifyCategory(rawType, data)
        val channelId = category.channelId

        val rawRoute = data["route"]?.trim()
        val defaultRoute = when (category) {
            PushAlertCategory.PAYMENT_ALERT -> {
                if (rawType.contains("rider") || rawType.contains("remittance")) {
                    Routes.RIDER_LEDGER
                } else {
                    Routes.ORDERS
                }
            }
            PushAlertCategory.WHATSAPP_ORDER -> {
                val hasConversation = !data["conversationId"].isNullOrBlank()
                val hasOrder = !data["orderId"].isNullOrBlank() || !data["orderNumber"].isNullOrBlank()
                if (hasConversation && !hasOrder) Routes.INBOX else Routes.ORDERS
            }
            PushAlertCategory.GENERAL -> Routes.NOTIFICATIONS
        }
        val resolvedRoute = if (rawRoute != null && rawRoute in PushNotificationConstants.ALLOWED_PUSH_ROUTES) {
            rawRoute
        } else {
            defaultRoute
        }

        val orderNumber = data["orderNumber"]?.trim()?.takeIf { it.isNotBlank() }
        val customerName = data["customerName"]?.trim()?.takeIf { it.isNotBlank() }
        val paymentMethod = data["paymentMethod"]?.trim()?.takeIf { it.isNotBlank() }
        val currency = data["currency"]?.trim()?.takeIf { it.isNotBlank() } ?: "₦"
        val formattedAmount = data["amountKobo"]?.toLongOrNull()?.takeIf { it > 0L }?.let {
            CurrencyFormat.formatNaira(it, currency)
        } ?: data["amountFormatted"]?.trim()?.takeIf { it.isNotBlank() }

        val title = notificationTitle?.trim()?.takeIf { it.isNotBlank() }
            ?: data["title"]?.trim()?.takeIf { it.isNotBlank() }
            ?: buildDefaultTitle(category, orderNumber, formattedAmount)

        val body = notificationBody?.trim()?.takeIf { it.isNotBlank() }
            ?: data["body"]?.trim()?.takeIf { it.isNotBlank() }
            ?: data["message"]?.trim()?.takeIf { it.isNotBlank() }
            ?: buildDefaultBody(category, orderNumber, customerName, formattedAmount, paymentMethod)

        val businessId = data["businessId"]?.trim()?.takeIf { it.isNotBlank() }
        val entityId = (data["orderId"]
            ?: data["paymentId"]
            ?: data["conversationId"]
            ?: data["entityId"]
            ?: orderNumber)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        return ParsedPushPayload(
            category = category,
            channelId = channelId,
            title = title,
            body = body,
            targetRoute = resolvedRoute,
            businessId = businessId,
            entityId = entityId
        )
    }

    private fun classifyCategory(rawType: String, data: Map<String, String>): PushAlertCategory {
        if (rawType.contains("payment") ||
            rawType.contains("transfer") ||
            rawType.contains("paystack") ||
            rawType.contains("flutterwave") ||
            rawType.contains("monnify") ||
            rawType.contains("remittance") ||
            rawType.contains("paid") ||
            rawType.contains("refund") ||
            !data["paymentId"].isNullOrBlank()
        ) {
            return PushAlertCategory.PAYMENT_ALERT
        }

        if (rawType.contains("whatsapp") ||
            rawType.contains("order") ||
            rawType.contains("dispatch") ||
            rawType.contains("delivery") ||
            !data["orderId"].isNullOrBlank() ||
            !data["orderNumber"].isNullOrBlank()
        ) {
            return PushAlertCategory.WHATSAPP_ORDER
        }

        return PushAlertCategory.GENERAL
    }

    private fun buildDefaultTitle(
        category: PushAlertCategory,
        orderNumber: String?,
        formattedAmount: String?
    ): String = when (category) {
        PushAlertCategory.WHATSAPP_ORDER -> {
            if (orderNumber != null) "WhatsApp Order $orderNumber" else "New WhatsApp Order Update"
        }
        PushAlertCategory.PAYMENT_ALERT -> {
            if (formattedAmount != null) "Payment Alert: $formattedAmount Received" else "New Payment Alert"
        }
        PushAlertCategory.GENERAL -> "ReplyPilot Workspace Alert"
    }

    private fun buildDefaultBody(
        category: PushAlertCategory,
        orderNumber: String?,
        customerName: String?,
        formattedAmount: String?,
        paymentMethod: String?
    ): String = when (category) {
        PushAlertCategory.WHATSAPP_ORDER -> buildString {
            append(customerName ?: "A customer")
            if (orderNumber != null) append(" updated order $orderNumber") else append(" placed or confirmed a WhatsApp order")
            if (formattedAmount != null) append(" ($formattedAmount)")
            append(". Tap to review and dispatch.")
        }
        PushAlertCategory.PAYMENT_ALERT -> buildString {
            if (formattedAmount != null) append("$formattedAmount confirmed") else append("Payment confirmed")
            if (paymentMethod != null) append(" via $paymentMethod")
            if (customerName != null) append(" from $customerName")
            if (orderNumber != null) append(" for $orderNumber")
            append(". Tap to inspect order balance.")
        }
        PushAlertCategory.GENERAL -> "Tap to open ReplyPilot notifications."
    }

    fun extractDeepLink(intent: Intent?): PushDeepLink? {
        if (intent == null) return null
        val route = intent.getStringExtra(PushNotificationConstants.EXTRA_NAV_ROUTE)?.trim()
            ?: return null
        if (route !in PushNotificationConstants.ALLOWED_PUSH_ROUTES) return null

        val catRaw = intent.getStringExtra(PushNotificationConstants.EXTRA_PUSH_CATEGORY)
        val category = PushAlertCategory.entries.firstOrNull { it.name == catRaw }
            ?: PushAlertCategory.GENERAL

        return PushDeepLink(
            route = route,
            businessId = intent.getStringExtra(PushNotificationConstants.EXTRA_BUSINESS_ID)?.takeIf { it.isNotBlank() },
            entityId = intent.getStringExtra(PushNotificationConstants.EXTRA_ENTITY_ID)?.takeIf { it.isNotBlank() },
            category = category,
            nonce = intent.getLongExtra(PushNotificationConstants.EXTRA_DEEP_LINK_NONCE, System.currentTimeMillis())
        )
    }

    fun clearDeepLinkExtras(intent: Intent?) {
        intent ?: return
        intent.removeExtra(PushNotificationConstants.EXTRA_NAV_ROUTE)
        intent.removeExtra(PushNotificationConstants.EXTRA_BUSINESS_ID)
        intent.removeExtra(PushNotificationConstants.EXTRA_ENTITY_ID)
        intent.removeExtra(PushNotificationConstants.EXTRA_PUSH_CATEGORY)
        intent.removeExtra(PushNotificationConstants.EXTRA_DEEP_LINK_NONCE)
    }
}
