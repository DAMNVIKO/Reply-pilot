package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AiPlan(val displayName: String, val monthlyCredits: Long, val priceLabel: String) {
    FREE("Free", 20L, "₦0 / month"),
    STARTER("Starter", 300L, "₦15,000 / month"),
    PRO("Pro", 1500L, "₦45,000 / month");

    companion object {
        fun safeValueOf(raw: String?): AiPlan = entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class BrandingMode(val label: String) {
    DEFAULT("Default ReplyPilot"),
    AUTO_LOGO("Automatic Logo Theme"),
    MANUAL("Manual Customisation");

    companion object {
        fun safeValueOf(raw: String?): BrandingMode = entries.firstOrNull { it.name == raw } ?: DEFAULT
    }
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Default");

    companion object {
        fun safeValueOf(raw: String?): ThemeMode = entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class ReplyTone(val label: String, val instruction: String) {
    FRIENDLY("Friendly", "Warm, natural, conversational and persuasive for Nigerian buyers."),
    PROFESSIONAL("Professional", "Polite, confident, businesslike and clear."),
    SHORT("Short", "Brief, direct and helpful.");

    companion object {
        fun safeValueOf(raw: String?): ReplyTone = entries.firstOrNull { it.name == raw } ?: FRIENDLY
    }
}

enum class AppModule(val label: String) {
    CORE_OPS("Core Operations"),
    CUSTOMER_MGMT("Customer Management"),
    ORDERS("Orders"),
    STOCK("Inventory & Stock"),
    LOGISTICS("Rider Ledger"),
    INTELLIGENCE("Analytics & Profit"),
    TEAM_MGMT("Team & Leave"),
    SETTINGS_BILLING("Pricing & Settings")
}

enum class StaffRole(val label: String) {
    OWNER("Owner"),
    ADMIN("Administrator"),
    SALES_REP("Sales Representative"),
    INVENTORY_MANAGER("Inventory Manager"),
    ACCOUNTANT("Accountant"),
    DELIVERY_MANAGER("Delivery Manager");

    fun allowedModules(): Set<AppModule> = when (this) {
        OWNER -> AppModule.entries.toSet()
        ADMIN -> AppModule.entries.toSet()
        SALES_REP -> setOf(AppModule.CORE_OPS, AppModule.CUSTOMER_MGMT, AppModule.ORDERS, AppModule.TEAM_MGMT)
        INVENTORY_MANAGER -> setOf(AppModule.CORE_OPS, AppModule.STOCK, AppModule.ORDERS, AppModule.INTELLIGENCE)
        ACCOUNTANT -> setOf(AppModule.ORDERS, AppModule.LOGISTICS, AppModule.INTELLIGENCE, AppModule.SETTINGS_BILLING)
        DELIVERY_MANAGER -> setOf(AppModule.ORDERS, AppModule.LOGISTICS, AppModule.CUSTOMER_MGMT, AppModule.TEAM_MGMT)
    }

    fun permissionsSummary(): String = allowedModules().joinToString(" · ") { it.label }

    companion object {
        fun safeValueOf(raw: String?): StaffRole = entries.firstOrNull { it.name == raw } ?: SALES_REP
    }
}

enum class ExpenseCategory(val label: String) {
    INVENTORY_RESTOCK("Inventory & Restock"),
    LOGISTICS_FUEL("Dispatch & Fuel"),
    MARKETING_ADS("Marketing & Ads"),
    RENT_UTILITIES("Rent & Utilities"),
    PACKAGING_SUPPLIES("Packaging & Supplies"),
    STAFF_PAYROLL("Staff & Commission"),
    SOFTWARE_OTHER("Software & Misc");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory = entries.firstOrNull { it.name == raw } ?: SOFTWARE_OTHER
    }
}

enum class LeaveStatus(val label: String) {
    PENDING("Pending"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun safeValueOf(raw: String?): LeaveStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class StaffAvailability(val label: String) {
    AVAILABLE("Available"),
    BUSY("Busy"),
    ON_LEAVE("On Leave"),
    OFFLINE("Offline");

    companion object {
        fun safeValueOf(raw: String?): StaffAvailability = entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class ChannelType(val label: String) {
    WHATSAPP("WhatsApp"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    WEBSITE_CHAT("Website Chat");

    companion object {
        fun safeValueOf(raw: String?): ChannelType = entries.firstOrNull { it.name == raw } ?: WHATSAPP
    }
}

enum class ConversationStatus(val label: String) {
    NEW("New"),
    REPLIED("Replied"),
    AWAITING_CUSTOMER("Awaiting Customer"),
    CLOSED("Closed");

    companion object {
        fun safeValueOf(raw: String?): ConversationStatus = entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class HandoverState(val label: String) {
    AI_ASSISTED("AI Assisted"),
    HANDOVER_REQUESTED("Handover Requested"),
    HUMAN_ACTIVE("Staff Active"),
    RESOLVED("Resolved");

    companion object {
        fun safeValueOf(raw: String?): HandoverState = entries.firstOrNull { it.name == raw } ?: AI_ASSISTED
    }
}

enum class MessageSenderType {
    CUSTOMER, STAFF, AI_DRAFT, SYSTEM;

    companion object {
        fun safeValueOf(raw: String?): MessageSenderType = entries.firstOrNull { it.name == raw } ?: STAFF
    }
}

enum class DeliveryMsgStatus(val label: String) {
    LOCAL_ENTRY("Recorded Locally"),
    QUEUED("Queued"),
    SENT("Sent"),
    DELIVERED("Delivered"),
    READ("Read"),
    AWAITING_API_SETUP("Awaiting WhatsApp API Setup");

    companion object {
        fun safeValueOf(raw: String?): DeliveryMsgStatus = entries.firstOrNull { it.name == raw } ?: LOCAL_ENTRY
    }
}

enum class BuyingIntent(val label: String) {
    READY_TO_BUY("Ready to buy"),
    INTERESTED("Interested"),
    COMPARING_PRICES("Comparing prices"),
    ASKING_QUESTIONS("Asking questions"),
    NOT_INTERESTED("Not interested");

    companion object {
        fun safeValueOf(raw: String?): BuyingIntent = entries.firstOrNull { it.name == raw } ?: INTERESTED
    }
}

enum class LeadStage(val label: String) {
    NEW("New"),
    CONTACTED("Contacted"),
    INTERESTED("Interested"),
    NEGOTIATING("Negotiating"),
    WON("Won"),
    LOST("Lost");

    companion object {
        fun safeValueOf(raw: String?): LeadStage = entries.firstOrNull { it.name == raw } ?: NEW
    }
}

enum class OrderStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    PROCESSING("Processing"),
    DISPATCHED("Dispatched"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String?): OrderStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentStatus(val label: String) {
    UNPAID("Unpaid"),
    PARTIALLY_PAID("Partially Paid"),
    PAID("Paid"),
    REFUNDED("Refunded");

    companion object {
        fun safeValueOf(raw: String?): PaymentStatus = entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class PaymentMethod(val label: String) {
    BANK_TRANSFER("Bank Transfer"),
    CASH("Cash"),
    POS("POS"),
    PAY_ON_DELIVERY("Pay on Delivery"),
    ONLINE_GATEWAY("Online Checkout");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod = entries.firstOrNull { it.name == raw } ?: BANK_TRANSFER
    }
}

enum class PaymentGatewayProvider(
    val label: String,
    val checkoutPlaceholder: String,
    val publicKeyPlaceholder: String
) {
    NONE("Not Configured", "", ""),
    PAYSTACK("Paystack", "https://paystack.shop/pay/your-store", "pk_live_... or pk_test_..."),
    FLUTTERWAVE("Flutterwave", "https://flutterwave.com/pay/your-store", "FLWPUBK-...") ,
    MONNIFY("Monnify / Moniepoint", "https://checkout.monnify.com/your-store", "MK_PROD_...");

    companion object {
        fun safeValueOf(raw: String?): PaymentGatewayProvider =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class PaymentKind(val label: String) {
    PAYMENT("Payment"),
    REFUND("Refund");

    companion object {
        fun safeValueOf(raw: String?): PaymentKind = entries.firstOrNull { it.name == raw } ?: PAYMENT
    }
}

enum class RiderLedgerStatus(val label: String) {
    ASSIGNED("Assigned"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CASH_COLLECTED("Cash Collected"),
    PARTIALLY_REMITTED("Partially Remitted"),
    FULLY_REMITTED("Fully Remitted");

    companion object {
        fun safeValueOf(raw: String?): RiderLedgerStatus = entries.firstOrNull { it.name == raw } ?: ASSIGNED
    }
}

enum class RiderTrackingStatus(val label: String) {
    AVAILABLE("Available at Hub"),
    EN_ROUTE("En Route"),
    AT_DROPOFF("At Drop-off"),
    RETURNING("Returning to Hub"),
    OFF_DUTY("Off Duty");

    companion object {
        fun safeValueOf(raw: String?): RiderTrackingStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class FollowUpPriority(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High");

    companion object {
        fun safeValueOf(raw: String?): FollowUpPriority = entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class FollowUpStatus(val label: String) {
    PENDING("Pending"),
    COMPLETED("Completed"),
    OVERDUE("Overdue");

    companion object {
        fun safeValueOf(raw: String?): FollowUpStatus = entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BookingStatus(val label: String) {
    CONFIRMED("Confirmed"),
    RESCHEDULED("Rescheduled"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun safeValueOf(raw: String?): BookingStatus = entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class CartRecoveryStatus(val label: String) {
    ABANDONED("Abandoned"),
    DRAFT_READY("Draft Ready"),
    REMINDER_SENT("Reminder Sent"),
    RECOVERED("Recovered"),
    DISMISSED("Dismissed");

    companion object {
        fun safeValueOf(raw: String?): CartRecoveryStatus = entries.firstOrNull { it.name == raw } ?: ABANDONED
    }
}

enum class StockAvailability(val label: String) {
    IN_STOCK("In stock"),
    FEW_LEFT("Few left"),
    OUT_OF_STOCK("Out of stock")
}

enum class TriggerMatchType(val label: String, val helperText: String) {
    KEYWORDS("Any Keyword", "Triggers when customer message contains any keyword"),
    ALL_KEYWORDS("All Keywords", "Triggers only when all keywords appear together"),
    EXACT_PHRASE("Exact Phrase", "Triggers when message matches an exact phrase"),
    INTENT_CATEGORY("Intent & Synonyms", "Matches trigger topics and Nigerian buyer phrases");

    companion object {
        fun safeValueOf(raw: String?): TriggerMatchType =
            entries.firstOrNull { it.name == raw } ?: KEYWORDS
    }
}

enum class AutoReplyMode(val label: String, val description: String) {
    GEMINI_DYNAMIC("Gemini Dynamic Reply", "Gemini drafts a live catalog-grounded reply per customer message"),
    GEMINI_DRAFTED_STATIC("AI-Drafted Fixed Reply", "Sends your saved Gemini-crafted template immediately");

    companion object {
        fun safeValueOf(raw: String?): AutoReplyMode =
            entries.firstOrNull { it.name == raw } ?: GEMINI_DYNAMIC
    }
}

enum class BroadcastScheduleMode(val label: String, val helperText: String) {
    MANUAL_QUEUE("Instant Queue", "Launch personalized WhatsApp promo messages right away"),
    SCHEDULED_ONCE("Scheduled Drop", "Queue automatically activates on your chosen date & time"),
    WEEKLY_AUTO("Weekly Auto", "Automatically re-queues every 7 days for your tagged group"),
    MONTHLY_AUTO("Monthly Auto", "Automatically re-queues every 30 days for VIP drops");

    companion object {
        fun safeValueOf(raw: String?): BroadcastScheduleMode =
            entries.firstOrNull { it.name == raw } ?: MANUAL_QUEUE
    }
}

enum class BroadcastCampaignStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    READY("Ready to Send"),
    IN_PROGRESS("Sending Queue"),
    COMPLETED("Completed"),
    PAUSED("Paused");

    companion object {
        fun safeValueOf(raw: String?): BroadcastCampaignStatus =
            entries.firstOrNull { it.name == raw } ?: READY
    }
}

enum class WidgetPosition(val label: String, val attrValue: String) {
    BOTTOM_RIGHT("Bottom Right", "bottom-right"),
    BOTTOM_LEFT("Bottom Left", "bottom-left");

    companion object {
        fun safeValueOf(raw: String?): WidgetPosition =
            entries.firstOrNull { it.name == raw } ?: BOTTOM_RIGHT
    }
}

enum class WidgetThemeStyle(val label: String, val attrValue: String) {
    MATCH_BRAND("Match Brand", "brand"),
    LIGHT("Light", "light"),
    DARK("Dark", "dark");

    companion object {
        fun safeValueOf(raw: String?): WidgetThemeStyle =
            entries.firstOrNull { it.name == raw } ?: MATCH_BRAND
    }
}

enum class VisitorStatus(val label: String) {
    BROWSING("Browsing"),
    CHATTING("Chatting"),
    IDLE("Idle"),
    HANDED_OVER("Handed Over"),
    CONVERTED("Converted");

    companion object {
        fun safeValueOf(raw: String?): VisitorStatus =
            entries.firstOrNull { it.name == raw } ?: BROWSING
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val activeBusinessId: String? = null,
    val aiPlan: String = AiPlan.FREE.name,
    val aiCreditsUsed: Long = 0L,
    val aiCreditsLimit: Long = 20L,
    val aiCycleMonth: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun planEnum(): AiPlan = AiPlan.safeValueOf(aiPlan)
    fun remainingCredits(): Long = (aiCreditsLimit - aiCreditsUsed).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Business(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val category: String = "Automobile Spare Parts",
    val ownerName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val whatsappNumber: String? = null,
    val address: String? = null,
    val state: String? = "Lagos",
    val description: String? = null,
    val currency: String = "₦",
    val logoUrl: String? = null,
    val brandingMode: String = BrandingMode.DEFAULT.name,
    val themeMode: String = ThemeMode.LIGHT.name,
    val brandPrimaryHex: String? = "#176B4D",
    val brandSecondaryHex: String? = "#0E231D",
    val brandAccentHex: String? = "#E6F4EE",
    val defaultAiTone: String? = ReplyTone.FRIENDLY.name,
    val customBrandVoice: String? = null,
    val businessInstructions: String? = null,
    val bankName: String? = null,
    val accountName: String? = null,
    val accountNumber: String? = null,
    val acceptedPaymentMethods: List<String>? = listOf("BANK_TRANSFER", "CASH", "POS", "PAY_ON_DELIVERY"),
    val deliveryAreas: List<String>? = listOf("Lagos Island", "Lagos Mainland", "Abuja FCT", "Port Harcourt"),
    val defaultDeliveryFeeKobo: Long? = 350000L,
    val defaultDeliveryInstructions: String? = null,
    val whatsappConnected: Boolean? = false,
    val whatsappBusinessAccountId: String? = null,
    val whatsappPhoneNumberId: String? = null,
    val whatsappMetaLinkPhone: String? = null,
    val whatsappMetaLinkPrefill: String? = null,
    val whatsappMetaLinkCampaignTag: String? = null,
    val widgetIncludeWhatsappMetaLink: Boolean? = true,
    val paymentGatewayProvider: String? = PaymentGatewayProvider.NONE.name,
    val paymentGatewayEnabled: Boolean? = false,
    val paymentGatewayLiveMode: Boolean? = false,
    val paymentGatewayPublicKey: String? = null,
    val paymentGatewayMerchantId: String? = null,
    val paymentGatewayCheckoutUrl: String? = null,
    val widgetEnabled: Boolean? = false,
    val widgetWelcomeMessage: String? = "Hello! Ask us about spare parts availability, prices, and same-day dispatch.",
    val widgetAllowedDomain: String? = null,
    val widgetKey: String? = null,
    val widgetPrimaryHex: String? = null,
    val widgetPosition: String? = WidgetPosition.BOTTOM_RIGHT.name,
    val widgetThemeStyle: String? = WidgetThemeStyle.MATCH_BRAND.name,
    val widgetLauncherLabel: String? = "Chat with us",
    val widgetTitle: String? = null,
    val widgetShowBranding: Boolean? = true,
    val widgetAutoChatbotEnabled: Boolean? = true,
    val widgetHandoverKeywords: List<String>? = listOf("agent", "human", "staff", "manager", "refund", "complaint", "speak to someone"),
    val widgetHighValueThresholdKobo: Long? = 5000000L,
    val widgetOfflineGreeting: String? = "Our team is away right now. Drop your WhatsApp number and we'll follow up promptly!",
    val notifyLowStock: Boolean? = true,
    val notifyOverduePayments: Boolean? = true,
    val notifyFollowups: Boolean? = true,
    val notifyNewEnquiries: Boolean? = true,
    val notifyNewOrders: Boolean? = true,
    val notifyRiderRemittance: Boolean? = true,
    val pushWhatsappOrders: Boolean? = true,
    val pushPaymentAlerts: Boolean? = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun brandingModeEnum(): BrandingMode = BrandingMode.safeValueOf(brandingMode)
    fun themeModeEnum(): ThemeMode = ThemeMode.safeValueOf(themeMode)
    fun defaultToneEnum(): ReplyTone = ReplyTone.safeValueOf(defaultAiTone)
    fun widgetPositionEnum(): WidgetPosition = WidgetPosition.safeValueOf(widgetPosition)
    fun widgetThemeStyleEnum(): WidgetThemeStyle = WidgetThemeStyle.safeValueOf(widgetThemeStyle)
    fun paymentGatewayProviderEnum(): PaymentGatewayProvider = PaymentGatewayProvider.safeValueOf(paymentGatewayProvider)
    fun effectiveWidgetTitle(): String = widgetTitle?.takeIf { it.isNotBlank() } ?: "${name.ifBlank { "Store" }} Support"
    fun effectiveWidgetPrimaryHex(): String = widgetPrimaryHex?.takeIf { it.isNotBlank() } ?: (brandPrimaryHex ?: "#176B4D")

    fun effectiveMetaLinkPhone(): String =
        (whatsappMetaLinkPhone?.takeIf { it.isNotBlank() } ?: whatsappNumber ?: phone.orEmpty()).trim()

    fun buildWhatsAppMetaLink(customMessage: String? = null): String? {
        val rawPhone = effectiveMetaLinkPhone()
        if (rawPhone.isBlank()) return null
        val cleaned = rawPhone.replace(" ", "").replace("-", "").replace("(", "").replace(")", "")
        val e164NoPlus = when {
            cleaned.startsWith("+") -> cleaned.drop(1)
            cleaned.startsWith("0") && cleaned.length == 11 -> "234${cleaned.drop(1)}"
            else -> cleaned
        }.filter { it.isDigit() }
        if (e164NoPlus.length < 7) return null

        val basePrefill = customMessage?.trim()?.takeIf { it.isNotBlank() }
            ?: whatsappMetaLinkPrefill?.trim()?.takeIf { it.isNotBlank() }
            ?: "Hello ${name.ifBlank { "there" }}, I want to place an order."
        val campaign = whatsappMetaLinkCampaignTag?.trim()?.takeIf { it.isNotBlank() }
        val finalMsg = if (campaign != null && customMessage == null && !basePrefill.contains(campaign, ignoreCase = true)) {
            "$basePrefill [via $campaign]"
        } else {
            basePrefill
        }
        val encoded = java.net.URLEncoder.encode(finalMsg, "UTF-8").replace("+", "%20")
        return "https://wa.me/$e164NoPlus?text=$encoded"
    }

    fun buildPaymentCheckoutUrl(orderNumber: String, amountKobo: Long): String? {
        val provider = paymentGatewayProviderEnum()
        if (paymentGatewayEnabled != true || provider == PaymentGatewayProvider.NONE) return null
        val base = paymentGatewayCheckoutUrl?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val normalizedBase = if (base.startsWith("http://") || base.startsWith("https://")) base else "https://$base"
        val sep = if (normalizedBase.contains("?")) "&" else "?"
        val nairaAmount = (amountKobo.coerceAtLeast(0L) / 100L)
        val ref = java.net.URLEncoder.encode(orderNumber, "UTF-8")
        return if (nairaAmount > 0L) {
            "$normalizedBase${sep}reference=$ref&amount=$nairaAmount"
        } else {
            "$normalizedBase${sep}reference=$ref"
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WebsiteVisitor(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val visitorName: String = "",
    val sessionCode: String = "",
    val phone: String? = null,
    val currentPage: String = "/",
    val referrerSource: String? = "Direct",
    val deviceType: String? = "Mobile Web",
    val locationLabel: String? = "Lagos, NG",
    val pageViews: Long = 1L,
    val sessionMinutes: Long = 2L,
    val cartItemsCount: Long = 0L,
    val cartValueKobo: Long = 0L,
    val status: String = VisitorStatus.BROWSING.name,
    val conversationId: String? = null,
    val assignedStaffName: String? = null,
    val lastSeenIso: String? = null,
    val notes: String? = null,
    val bounced: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): VisitorStatus = VisitorStatus.safeValueOf(status)
    fun isBounced(): Boolean = bounced == true || (
        pageViews <= 1L &&
            sessionMinutes <= 1L &&
            statusEnum() != VisitorStatus.CHATTING &&
            statusEnum() != VisitorStatus.HANDED_OVER &&
            statusEnum() != VisitorStatus.CONVERTED
        )
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val email: String? = null,
    val role: String = StaffRole.SALES_REP.name,
    val availability: String = StaffAvailability.AVAILABLE.name,
    val workingHours: String? = "Mon-Sat 8:00 AM - 6:00 PM WAT",
    val leaveNote: String? = null,
    val activeWorkload: Long? = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): StaffRole = StaffRole.safeValueOf(role)
    fun availabilityEnum(): StaffAvailability = StaffAvailability.safeValueOf(availability)
}

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val phone: String = "",
    val email: String? = null,
    val whatsappContact: String? = null,
    val instagramHandle: String? = null,
    val tiktokHandle: String? = null,
    val address: String? = null,
    val state: String? = "Lagos",
    val tags: List<String>? = emptyList(),
    val privateNotes: String? = null,
    val totalOrders: Long = 0L,
    val totalSpentKobo: Long = 0L,
    val totalPaidKobo: Long = 0L,
    val outstandingBalanceKobo: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val channel: String = ChannelType.WHATSAPP.name,
    val status: String = ConversationStatus.NEW.name,
    val handoverState: String = HandoverState.AI_ASSISTED.name,
    val handoverSummary: String? = null,
    val assignedStaffId: String? = null,
    val assignedStaffName: String? = null,
    val lastMessagePreview: String? = null,
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun channelEnum(): ChannelType = ChannelType.safeValueOf(channel)
    fun statusEnum(): ConversationStatus = ConversationStatus.safeValueOf(status)
    fun handoverEnum(): HandoverState = HandoverState.safeValueOf(handoverState)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val conversationId: String = "",
    val senderType: String = MessageSenderType.STAFF.name,
    val senderName: String? = null,
    val body: String = "",
    val channel: String? = ChannelType.WHATSAPP.name,
    val deliveryStatus: String = DeliveryMsgStatus.LOCAL_ENTRY.name,
    val internalNote: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun senderEnum(): MessageSenderType = MessageSenderType.safeValueOf(senderType)
    fun deliveryEnum(): DeliveryMsgStatus = DeliveryMsgStatus.safeValueOf(deliveryStatus)
}

@Keep
@IgnoreExtraProperties
data class Lead(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val customerId: String? = null,
    val customerName: String = "",
    val phone: String = "",
    val sourceChannel: String = ChannelType.WHATSAPP.name,
    val interestDescription: String? = null,
    val buyingIntent: String = BuyingIntent.INTERESTED.name,
    val estimatedValueKobo: Long = 0L,
    val stage: String = LeadStage.NEW.name,
    val nextFollowUpDate: String? = null,
    val assignedStaffName: String? = null,
    val tags: List<String>? = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun stageEnum(): LeadStage = LeadStage.safeValueOf(stage)
    fun intentEnum(): BuyingIntent = BuyingIntent.safeValueOf(buyingIntent)
    fun channelEnum(): ChannelType = ChannelType.safeValueOf(sourceChannel)
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val sku: String = "",
    val description: String? = null,
    val category: String = "Engine & Drivetrain",
    val sellingPriceKobo: Long = 0L,
    val costPriceKobo: Long = 0L,
    val availableQty: Long = 0L,
    val lowStockThreshold: Long = 3L,
    val imageUrl: String? = null,
    val publicListingEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun availability(): StockAvailability = when {
        availableQty <= 0L -> StockAvailability.OUT_OF_STOCK
        availableQty <= lowStockThreshold -> StockAvailability.FEW_LEFT
        else -> StockAvailability.IN_STOCK
    }
}

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val productId: String = "",
    val productName: String = "",
    val deltaQty: Long = 0L,
    val previousQty: Long = 0L,
    val newQty: Long = 0L,
    val reason: String = "",
    val referenceOrderId: String? = null,
    val performedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val productName: String = "",
    val quantity: Long = 1L,
    val unitPriceKobo: Long = 0L,
    val costPriceKobo: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "productName" to productName,
        "quantity" to quantity,
        "unitPriceKobo" to unitPriceKobo,
        "costPriceKobo" to costPriceKobo
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): OrderLineItem = OrderLineItem(
            productId = map["productId"] as? String ?: "",
            productName = map["productName"] as? String ?: "",
            quantity = (map["quantity"] as? Number)?.toLong() ?: 1L,
            unitPriceKobo = (map["unitPriceKobo"] as? Number)?.toLong() ?: 0L,
            costPriceKobo = (map["costPriceKobo"] as? Number)?.toLong() ?: 0L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val orderNumber: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val itemsSummary: String? = null,
    val items: List<Map<String, Any>>? = emptyList(),
    val deductedItems: List<Map<String, Any>>? = emptyList(),
    val subtotalKobo: Long? = 0L,
    val discountKobo: Long? = 0L,
    val deliveryFeeKobo: Long? = 0L,
    val deliveryExpenseKobo: Long? = 0L,
    val totalKobo: Long = 0L,
    val amountPaidKobo: Long = 0L,
    val outstandingKobo: Long = 0L,
    val orderStatus: String = OrderStatus.PENDING.name,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val paymentMethod: String = PaymentMethod.BANK_TRANSFER.name,
    val deliveryAddress: String? = null,
    val deliveryState: String? = "Lagos",
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val deliveryStatus: String? = "PENDING_DISPATCH",
    val courierName: String? = null,
    val courierPhone: String? = null,
    val trackingToken: String? = null,
    val assignedStaffName: String? = null,
    val stockDeducted: Boolean = false,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun orderStatusEnum(): OrderStatus = OrderStatus.safeValueOf(orderStatus)
    fun paymentStatusEnum(): PaymentStatus = PaymentStatus.safeValueOf(paymentStatus)
    fun paymentMethodEnum(): PaymentMethod = PaymentMethod.safeValueOf(paymentMethod)
    fun parsedItems(): List<OrderLineItem> = items.orEmpty().map { OrderLineItem.fromMap(it) }
    fun parsedDeductedItems(): List<OrderLineItem> = deductedItems.orEmpty().map { OrderLineItem.fromMap(it) }

    fun isActiveDispatch(riderNameOverride: String? = null): Boolean {
        val activeRider = (riderNameOverride ?: courierName)?.trim()
        if (activeRider.isNullOrEmpty()) return false
        val st = orderStatusEnum()
        if (st == OrderStatus.COMPLETED || st == OrderStatus.CANCELLED) return false
        val del = deliveryStatus?.trim()?.uppercase().orEmpty()
        if (del in setOf("DELIVERED", "CASH_COLLECTED", "PARTIALLY_REMITTED", "FULLY_REMITTED", "CANCELLED")) {
            return false
        }
        return del in setOf("DISPATCHED", "ASSIGNED", "EN_ROUTE", "AT_DROPOFF", "IN_TRANSIT", "OUT_FOR_DELIVERY") ||
            st == OrderStatus.DISPATCHED
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val orderId: String = "",
    val orderNumber: String = "",
    val customerId: String? = null,
    val customerName: String = "",
    val amountKobo: Long = 0L,
    val method: String = PaymentMethod.BANK_TRANSFER.name,
    val kind: String = PaymentKind.PAYMENT.name,
    val reference: String? = null,
    val recordedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun methodEnum(): PaymentMethod = PaymentMethod.safeValueOf(method)
    fun kindEnum(): PaymentKind = PaymentKind.safeValueOf(kind)
}

@Keep
@IgnoreExtraProperties
data class Rider(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val riderCode: String = "",
    val name: String = "",
    val phone: String = "",
    val active: Boolean = true,
    val hubArea: String? = "Lagos Mainland",
    val dispatchCity: String? = null,
    val currentZone: String? = null,
    val trackingStatus: String = RiderTrackingStatus.AVAILABLE.name,
    val vehicleType: String? = "Dispatch Bike",
    val vehiclePlate: String? = null,
    val speedKmh: Long? = 0L,
    val lastPingMillis: Long? = null,
    val currentLat: Double? = 6.5244,
    val currentLng: Double? = 3.3792,
    val notes: String? = null,
    val expectedCashKobo: Long = 0L,
    val collectedCashKobo: Long = 0L,
    val remittedCashKobo: Long = 0L,
    val outstandingBalanceKobo: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun trackingStatusEnum(): RiderTrackingStatus = RiderTrackingStatus.safeValueOf(trackingStatus)
}

@Keep
@IgnoreExtraProperties
data class DeliveryRecord(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val orderId: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val deliveryAddress: String? = null,
    val deliveryCity: String? = null,
    val deliveryZone: String? = null,
    val deliveryLat: Double? = null,
    val deliveryLng: Double? = null,
    val riderId: String = "",
    val riderName: String = "",
    val riderPhone: String? = null,
    val expectedCashKobo: Long = 0L,
    val actualCollectedKobo: Long = 0L,
    val remittedAmountKobo: Long = 0L,
    val outstandingRiderBalanceKobo: Long = 0L,
    val ledgerStatus: String = RiderLedgerStatus.ASSIGNED.name,
    val etaMinutes: Long? = null,
    val dispatchedAtMillis: Long? = null,
    val deliveredAtMillis: Long? = null,
    val trackingNote: String? = null,
    val collectedAtMillis: Long? = null,
    val remittedAtMillis: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): RiderLedgerStatus = RiderLedgerStatus.safeValueOf(ledgerStatus)
    fun isOverdueRemittance(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val collectedAt = collectedAtMillis ?: return false
        return outstandingRiderBalanceKobo > 0L && (nowMillis - collectedAt) > 24L * 60L * 60L * 1000L
    }
}

@Keep
@IgnoreExtraProperties
data class FollowUp(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val customerId: String? = null,
    val customerName: String = "",
    val title: String = "",
    val description: String? = null,
    val dueDateIso: String = "",
    val dueTime: String? = "10:00",
    val priority: String = FollowUpPriority.MEDIUM.name,
    val assignedStaffName: String? = null,
    val status: String = FollowUpStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun priorityEnum(): FollowUpPriority = FollowUpPriority.safeValueOf(priority)
    fun statusEnum(): FollowUpStatus = FollowUpStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class QuickReply(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = "General",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val serviceName: String = "",
    val durationMinutes: Long = 60L,
    val bookingDateIso: String = "",
    val slotTime: String = "",
    val staffName: String? = null,
    val status: String = BookingStatus.CONFIRMED.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): BookingStatus = BookingStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class CartRecovery(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String? = null,
    val itemsSummary: String = "",
    val estimatedValueKobo: Long = 0L,
    val recoveryStatus: String = CartRecoveryStatus.ABANDONED.name,
    val recoveredOrderId: String? = null,
    val consentGiven: Boolean = true,
    val lastActivityIso: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): CartRecoveryStatus = CartRecoveryStatus.safeValueOf(recoveryStatus)
}

@Keep
@IgnoreExtraProperties
data class AiUsageLog(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val feature: String = "AI_DRAFTER",
    val creditsUsed: Long = 1L,
    val modelUsed: String = "gemini-4-hydrogen",
    val promptSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AutoReplyRule(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val ruleName: String = "",
    val triggerKeywords: List<String> = emptyList(),
    val matchType: String = TriggerMatchType.KEYWORDS.name,
    val replyMode: String = AutoReplyMode.GEMINI_DYNAMIC.name,
    val tone: String = ReplyTone.FRIENDLY.name,
    val aiInstruction: String? = null,
    val responseTemplate: String = "",
    val enabled: Boolean = true,
    val onlyAfterHours: Boolean = false,
    val handoverAfterReply: Boolean = false,
    val priority: Long = 10L,
    val triggerCount: Long = 0L,
    val lastTriggeredIso: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun matchTypeEnum(): TriggerMatchType = TriggerMatchType.safeValueOf(matchType)
    fun replyModeEnum(): AutoReplyMode = AutoReplyMode.safeValueOf(replyMode)
    fun toneEnum(): ReplyTone = ReplyTone.safeValueOf(tone)
}

@Keep
@IgnoreExtraProperties
data class BusinessExpense(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val category: String = ExpenseCategory.SOFTWARE_OTHER.name,
    val amountKobo: Long = 0L,
    val expenseDateIso: String = "",
    val notes: String? = null,
    val recordedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): ExpenseCategory = ExpenseCategory.safeValueOf(category)
}

@Keep
@IgnoreExtraProperties
data class LeaveRequest(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val staffId: String = "",
    val staffName: String = "",
    val startDateIso: String = "",
    val endDateIso: String = "",
    val reason: String = "",
    val status: String = LeaveStatus.PENDING.name,
    val reviewedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): LeaveStatus = LeaveStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class DevicePushToken(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val userId: String = "",
    val token: String = "",
    val platform: String = "ANDROID",
    val deviceLabel: String? = null,
    val whatsappOrdersEnabled: Boolean = true,
    val paymentAlertsEnabled: Boolean = true,
    val notificationsPermitted: Boolean = true,
    val appVersion: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BroadcastCampaign(
    @DocumentId val id: String = "",
    val businessId: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val campaignName: String = "",
    val targetTag: String = "VIP",
    val discountLabel: String = "",
    val promoCode: String? = null,
    val expiryDateIso: String? = null,
    val featuredProductName: String? = null,
    val messageTemplate: String = "",
    val tone: String = ReplyTone.FRIENDLY.name,
    val scheduleMode: String = BroadcastScheduleMode.MANUAL_QUEUE.name,
    val status: String = BroadcastCampaignStatus.READY.name,
    val scheduledAtMillis: Long? = null,
    val targetCount: Long = 0L,
    val sentCount: Long = 0L,
    val skippedCount: Long = 0L,
    val dispatchedCustomerIds: List<String> = emptyList(),
    val optedOutCustomerIds: List<String> = emptyList(),
    val lastDispatchedAtMillis: Long? = null,
    val autoLogToInbox: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toneEnum(): ReplyTone = ReplyTone.safeValueOf(tone)
    fun scheduleModeEnum(): BroadcastScheduleMode = BroadcastScheduleMode.safeValueOf(scheduleMode)
    fun statusEnum(): BroadcastCampaignStatus = BroadcastCampaignStatus.safeValueOf(status)
}

