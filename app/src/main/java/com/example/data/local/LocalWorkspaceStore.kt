package com.example.data.local

import com.example.core.DateFormatters
import com.example.core.NigerianGeo
import com.example.data.model.AiPlan
import com.example.data.model.AiUsageLog
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.BrandingMode
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.BuyingIntent
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.Customer
import com.example.data.model.DeliveryMsgStatus
import com.example.data.model.DeliveryRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.data.model.HandoverState
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.MessageSenderType
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.QuickReply
import com.example.data.model.ReplyTone
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.StockMovement
import com.example.data.model.ThemeMode
import com.example.data.model.TriggerMatchType
import com.example.data.model.UserAccount
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

class LocalWorkspaceStore(private val guestUid: String) {

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"

    private val _userAccount = MutableStateFlow(
        UserAccount(
            id = guestUid,
            userId = guestUid,
            fullName = "Local Business Owner",
            email = "Device Mode (Not synced to cloud)",
            aiPlan = AiPlan.FREE.name,
            aiCreditsUsed = 0L,
            aiCreditsLimit = AiPlan.FREE.monthlyCredits,
            aiCycleMonth = DateFormatters.currentMonthKey()
        )
    )
    val userAccount: StateFlow<UserAccount?> = _userAccount.asStateFlow()

    private val _businesses = MutableStateFlow<List<Business>>(emptyList())
    val businesses: StateFlow<List<Business>> = _businesses.asStateFlow()

    private val _staff = MutableStateFlow<List<StaffMember>>(emptyList())
    val staff: StateFlow<List<StaffMember>> = _staff.asStateFlow()

    private val _customers = MutableStateFlow<List<Customer>>(emptyList())
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _leads = MutableStateFlow<List<Lead>>(emptyList())
    val leads: StateFlow<List<Lead>> = _leads.asStateFlow()

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products.asStateFlow()

    private val _stockMovements = MutableStateFlow<List<StockMovement>>(emptyList())
    val stockMovements: StateFlow<List<StockMovement>> = _stockMovements.asStateFlow()

    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val orders: StateFlow<List<Order>> = _orders.asStateFlow()

    private val _payments = MutableStateFlow<List<PaymentRecord>>(emptyList())
    val payments: StateFlow<List<PaymentRecord>> = _payments.asStateFlow()

    private val _riders = MutableStateFlow<List<Rider>>(emptyList())
    val riders: StateFlow<List<Rider>> = _riders.asStateFlow()

    private val _deliveries = MutableStateFlow<List<DeliveryRecord>>(emptyList())
    val deliveries: StateFlow<List<DeliveryRecord>> = _deliveries.asStateFlow()

    private val _followUps = MutableStateFlow<List<FollowUp>>(emptyList())
    val followUps: StateFlow<List<FollowUp>> = _followUps.asStateFlow()

    private val _quickReplies = MutableStateFlow<List<QuickReply>>(emptyList())
    val quickReplies: StateFlow<List<QuickReply>> = _quickReplies.asStateFlow()

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _carts = MutableStateFlow<List<CartRecovery>>(emptyList())
    val carts: StateFlow<List<CartRecovery>> = _carts.asStateFlow()

    private val _aiUsage = MutableStateFlow<List<AiUsageLog>>(emptyList())
    val aiUsage: StateFlow<List<AiUsageLog>> = _aiUsage.asStateFlow()

    private val _autoReplyRules = MutableStateFlow<List<AutoReplyRule>>(emptyList())
    val autoReplyRules: StateFlow<List<AutoReplyRule>> = _autoReplyRules.asStateFlow()

    private val _expenses = MutableStateFlow<List<BusinessExpense>>(emptyList())
    val expenses: StateFlow<List<BusinessExpense>> = _expenses.asStateFlow()

    private val _leaveRequests = MutableStateFlow<List<LeaveRequest>>(emptyList())
    val leaveRequests: StateFlow<List<LeaveRequest>> = _leaveRequests.asStateFlow()

    private val _websiteVisitors = MutableStateFlow<List<WebsiteVisitor>>(emptyList())
    val websiteVisitors: StateFlow<List<WebsiteVisitor>> = _websiteVisitors.asStateFlow()

    private val _broadcastCampaigns = MutableStateFlow<List<BroadcastCampaign>>(emptyList())
    val broadcastCampaigns: StateFlow<List<BroadcastCampaign>> = _broadcastCampaigns.asStateFlow()

    fun switchActiveBusiness(businessId: String) {
        _userAccount.update { it.copy(activeBusinessId = businessId, updatedAt = Timestamp.now()) }
    }

    fun switchAiPlan(plan: AiPlan) {
        _userAccount.update {
            it.copy(
                aiPlan = plan.name,
                aiCreditsLimit = maxOf(plan.monthlyCredits, it.aiCreditsUsed).coerceIn(20L, 100_000L),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun topUpAiCredits(business: Business?, credits: Long, sourceLabel: String) {
        val safeAdd = credits.coerceAtLeast(1L)
        _userAccount.update {
            val nextLimit = (it.aiCreditsLimit + safeAdd).coerceIn(20L, 100_000L)
            it.copy(aiCreditsLimit = nextLimit, updatedAt = Timestamp.now())
        }
        if (business != null) {
            _aiUsage.update { list ->
                list + AiUsageLog(
                    id = newId("ai"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    feature = "CREDIT_TOP_UP",
                    creditsUsed = 0L,
                    modelUsed = "Google Play Billing",
                    promptSummary = "Added +$safeAdd AI credits ($sourceLabel)".take(300),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun consumeAiCredit(business: Business, feature: String, modelUsed: String, promptSummary: String?): Result<Unit> {
        val current = _userAccount.value
        if (current.remainingCredits() <= 0L) {
            return Result.failure(IllegalStateException("Monthly AI credits exhausted for ${current.planEnum().displayName} plan."))
        }
        _userAccount.update { it.copy(aiCreditsUsed = it.aiCreditsUsed + 1L, updatedAt = Timestamp.now()) }
        _aiUsage.update { list ->
            list + AiUsageLog(
                id = newId("ai"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                feature = feature,
                creditsUsed = 1L,
                modelUsed = modelUsed,
                promptSummary = promptSummary?.take(300),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    fun createBusinessWithDefaults(
        ownerName: String,
        businessName: String,
        category: String,
        email: String,
        whatsappNumber: String,
        address: String,
        state: String,
        currency: String,
        defaultTone: ReplyTone,
        logoUrl: String?,
        brandingMode: BrandingMode,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String
    ): String {
        val bizId = newId("local_biz")
        val normalizedPhone = NigerianGeo.normalizeNigerianPhone(whatsappNumber)
        val biz = Business(
            id = bizId,
            ownerId = guestUid,
            memberUids = listOf(guestUid),
            name = businessName.trim().take(140),
            category = category.trim().take(80),
            ownerName = ownerName.trim().take(120),
            email = email.trim().take(180),
            phone = normalizedPhone.take(40),
            whatsappNumber = normalizedPhone.take(40),
            address = address.trim().take(300),
            state = state.take(60),
            currency = currency.ifBlank { "₦" }.take(10),
            logoUrl = logoUrl?.take(1000),
            brandingMode = brandingMode.name,
            themeMode = ThemeMode.LIGHT.name,
            brandPrimaryHex = primaryHex,
            brandSecondaryHex = secondaryHex,
            brandAccentHex = accentHex,
            defaultAiTone = defaultTone.name,
            deliveryAreas = listOf(state, "Lagos Mainland", "Lagos Island", "Abuja FCT"),
            widgetKey = "rp_local_${bizId.takeLast(8)}",
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _businesses.update { it + biz }
        _staff.update {
            it + StaffMember(
                id = newId("staff"),
                businessId = bizId,
                ownerId = guestUid,
                memberUids = listOf(guestUid),
                name = ownerName.trim().ifBlank { "Business Owner" }.take(120),
                email = email.trim().take(180),
                role = StaffRole.OWNER.name,
                availability = StaffAvailability.AVAILABLE.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        val defaults = listOf(
            Triple(
                "Bank Details",
                "Payments",
                "Please make your bank transfer to ${businessName.trim()}. Once paid, send your transfer receipt here so we can confirm and dispatch immediately."
            ),
            Triple(
                "Delivery Rates",
                "Logistics",
                "Same-day dispatch is available within $state from ₦3,500, and next-day interstate park/waybill delivery across Nigeria. Share your delivery address for exact confirmation."
            ),
            Triple(
                "Ordering Policy",
                "Policy",
                "Orders are reserved upon payment confirmation or verified Pay on Delivery booking."
            )
        )
        _quickReplies.update { current ->
            current + defaults.map { (title, cat, body) ->
                QuickReply(
                    id = newId("qr"),
                    businessId = bizId,
                    ownerId = guestUid,
                    memberUids = listOf(guestUid),
                    title = title,
                    category = cat,
                    body = body,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        }
        _userAccount.update {
            it.copy(
                activeBusinessId = bizId,
                fullName = ownerName.trim().ifBlank { "Local Business Owner" }.take(120),
                updatedAt = Timestamp.now()
            )
        }
        return bizId
    }

    @Suppress("UNCHECKED_CAST")
    fun updateBusinessSettings(businessId: String, updates: Map<String, Any?>) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id != businessId) b else b.copy(
                    name = (updates["name"] as? String) ?: b.name,
                    ownerName = if ("ownerName" in updates) updates["ownerName"] as? String else b.ownerName,
                    phone = if ("phone" in updates) updates["phone"] as? String else b.phone,
                    whatsappNumber = if ("whatsappNumber" in updates) updates["whatsappNumber"] as? String else b.whatsappNumber,
                    address = if ("address" in updates) updates["address"] as? String else b.address,
                    state = if ("state" in updates) updates["state"] as? String else b.state,
                    logoUrl = if ("logoUrl" in updates) updates["logoUrl"] as? String else b.logoUrl,
                    themeMode = (updates["themeMode"] as? String) ?: b.themeMode,
                    brandingMode = (updates["brandingMode"] as? String) ?: b.brandingMode,
                    brandPrimaryHex = if ("brandPrimaryHex" in updates) updates["brandPrimaryHex"] as? String else b.brandPrimaryHex,
                    brandSecondaryHex = if ("brandSecondaryHex" in updates) updates["brandSecondaryHex"] as? String else b.brandSecondaryHex,
                    brandAccentHex = if ("brandAccentHex" in updates) updates["brandAccentHex"] as? String else b.brandAccentHex,
                    whatsappBusinessAccountId = if ("whatsappBusinessAccountId" in updates) updates["whatsappBusinessAccountId"] as? String else b.whatsappBusinessAccountId,
                    whatsappPhoneNumberId = if ("whatsappPhoneNumberId" in updates) updates["whatsappPhoneNumberId"] as? String else b.whatsappPhoneNumberId,
                    whatsappConnected = (updates["whatsappConnected"] as? Boolean) ?: b.whatsappConnected,
                    whatsappMetaLinkPhone = if ("whatsappMetaLinkPhone" in updates) updates["whatsappMetaLinkPhone"] as? String else b.whatsappMetaLinkPhone,
                    whatsappMetaLinkPrefill = if ("whatsappMetaLinkPrefill" in updates) updates["whatsappMetaLinkPrefill"] as? String else b.whatsappMetaLinkPrefill,
                    whatsappMetaLinkCampaignTag = if ("whatsappMetaLinkCampaignTag" in updates) updates["whatsappMetaLinkCampaignTag"] as? String else b.whatsappMetaLinkCampaignTag,
                    widgetIncludeWhatsappMetaLink = (updates["widgetIncludeWhatsappMetaLink"] as? Boolean) ?: b.widgetIncludeWhatsappMetaLink,
                    paymentGatewayProvider = if ("paymentGatewayProvider" in updates) updates["paymentGatewayProvider"] as? String else b.paymentGatewayProvider,
                    paymentGatewayEnabled = (updates["paymentGatewayEnabled"] as? Boolean) ?: b.paymentGatewayEnabled,
                    paymentGatewayLiveMode = (updates["paymentGatewayLiveMode"] as? Boolean) ?: b.paymentGatewayLiveMode,
                    paymentGatewayPublicKey = if ("paymentGatewayPublicKey" in updates) updates["paymentGatewayPublicKey"] as? String else b.paymentGatewayPublicKey,
                    paymentGatewayMerchantId = if ("paymentGatewayMerchantId" in updates) updates["paymentGatewayMerchantId"] as? String else b.paymentGatewayMerchantId,
                    paymentGatewayCheckoutUrl = if ("paymentGatewayCheckoutUrl" in updates) updates["paymentGatewayCheckoutUrl"] as? String else b.paymentGatewayCheckoutUrl,
                    defaultAiTone = if ("defaultAiTone" in updates) updates["defaultAiTone"] as? String else b.defaultAiTone,
                    customBrandVoice = if ("customBrandVoice" in updates) updates["customBrandVoice"] as? String else b.customBrandVoice,
                    businessInstructions = if ("businessInstructions" in updates) updates["businessInstructions"] as? String else b.businessInstructions,
                    bankName = if ("bankName" in updates) updates["bankName"] as? String else b.bankName,
                    accountName = if ("accountName" in updates) updates["accountName"] as? String else b.accountName,
                    accountNumber = if ("accountNumber" in updates) updates["accountNumber"] as? String else b.accountNumber,
                    defaultDeliveryFeeKobo = if ("defaultDeliveryFeeKobo" in updates) (updates["defaultDeliveryFeeKobo"] as? Number)?.toLong() else b.defaultDeliveryFeeKobo,
                    deliveryAreas = if ("deliveryAreas" in updates) updates["deliveryAreas"] as? List<String> else b.deliveryAreas,
                    widgetEnabled = (updates["widgetEnabled"] as? Boolean) ?: b.widgetEnabled,
                    widgetAllowedDomain = if ("widgetAllowedDomain" in updates) updates["widgetAllowedDomain"] as? String else b.widgetAllowedDomain,
                    widgetWelcomeMessage = if ("widgetWelcomeMessage" in updates) updates["widgetWelcomeMessage"] as? String else b.widgetWelcomeMessage,
                    widgetKey = if ("widgetKey" in updates) updates["widgetKey"] as? String else b.widgetKey,
                    widgetPrimaryHex = if ("widgetPrimaryHex" in updates) updates["widgetPrimaryHex"] as? String else b.widgetPrimaryHex,
                    widgetPosition = if ("widgetPosition" in updates) updates["widgetPosition"] as? String else b.widgetPosition,
                    widgetThemeStyle = if ("widgetThemeStyle" in updates) updates["widgetThemeStyle"] as? String else b.widgetThemeStyle,
                    widgetLauncherLabel = if ("widgetLauncherLabel" in updates) updates["widgetLauncherLabel"] as? String else b.widgetLauncherLabel,
                    widgetTitle = if ("widgetTitle" in updates) updates["widgetTitle"] as? String else b.widgetTitle,
                    widgetShowBranding = (updates["widgetShowBranding"] as? Boolean) ?: b.widgetShowBranding,
                    widgetAutoChatbotEnabled = (updates["widgetAutoChatbotEnabled"] as? Boolean) ?: b.widgetAutoChatbotEnabled,
                    widgetHandoverKeywords = if ("widgetHandoverKeywords" in updates) updates["widgetHandoverKeywords"] as? List<String> else b.widgetHandoverKeywords,
                    widgetHighValueThresholdKobo = if ("widgetHighValueThresholdKobo" in updates) (updates["widgetHighValueThresholdKobo"] as? Number)?.toLong() else b.widgetHighValueThresholdKobo,
                    widgetOfflineGreeting = if ("widgetOfflineGreeting" in updates) updates["widgetOfflineGreeting"] as? String else b.widgetOfflineGreeting,
                    notifyLowStock = (updates["notifyLowStock"] as? Boolean) ?: b.notifyLowStock,
                    notifyOverduePayments = (updates["notifyOverduePayments"] as? Boolean) ?: b.notifyOverduePayments,
                    notifyFollowups = (updates["notifyFollowups"] as? Boolean) ?: b.notifyFollowups,
                    notifyNewEnquiries = (updates["notifyNewEnquiries"] as? Boolean) ?: b.notifyNewEnquiries,
                    notifyNewOrders = (updates["notifyNewOrders"] as? Boolean) ?: b.notifyNewOrders,
                    notifyRiderRemittance = (updates["notifyRiderRemittance"] as? Boolean) ?: b.notifyRiderRemittance,
                    pushWhatsappOrders = (updates["pushWhatsappOrders"] as? Boolean) ?: b.pushWhatsappOrders,
                    pushPaymentAlerts = (updates["pushPaymentAlerts"] as? Boolean) ?: b.pushPaymentAlerts,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun saveCustomer(
        business: Business,
        customerId: String?,
        name: String,
        phone: String,
        email: String?,
        whatsapp: String?,
        instagram: String?,
        tiktok: String?,
        address: String?,
        state: String?,
        tags: List<String>,
        notes: String?
    ): String {
        val norm = NigerianGeo.normalizeNigerianPhone(phone)
        if (customerId.isNullOrBlank()) {
            val id = newId("cust")
            _customers.update {
                it + Customer(
                    id = id,
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    name = name.trim(),
                    phone = norm,
                    email = email,
                    whatsappContact = whatsapp?.let { w -> NigerianGeo.normalizeNigerianPhone(w) },
                    instagramHandle = instagram,
                    tiktokHandle = tiktok,
                    address = address,
                    state = state,
                    tags = tags,
                    privateNotes = notes,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            return id
        }
        _customers.update { list ->
            list.map { c ->
                if (c.id != customerId) c else c.copy(
                    name = name.trim(),
                    phone = norm,
                    email = email,
                    whatsappContact = whatsapp?.let { w -> NigerianGeo.normalizeNigerianPhone(w) },
                    instagramHandle = instagram,
                    tiktokHandle = tiktok,
                    address = address,
                    state = state,
                    tags = tags,
                    privateNotes = notes,
                    updatedAt = Timestamp.now()
                )
            }
        }
        return customerId
    }

    fun createConversation(
        business: Business,
        customerId: String?,
        customerName: String,
        customerPhone: String?,
        channel: ChannelType,
        initialMessage: String,
        assignee: StaffMember?
    ) {
        val convId = newId("conv")
        val conv = Conversation(
            id = convId,
            businessId = business.id,
            ownerId = business.ownerId,
            memberUids = business.memberUids,
            customerId = customerId,
            customerName = customerName.trim(),
            customerPhone = customerPhone,
            channel = channel.name,
            status = ConversationStatus.NEW.name,
            handoverState = if (assignee != null) HandoverState.HUMAN_ACTIVE.name else HandoverState.AI_ASSISTED.name,
            assignedStaffId = assignee?.id,
            assignedStaffName = assignee?.name,
            lastMessagePreview = initialMessage.trim().take(480),
            unreadCount = 1L,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val msg = ChatMessage(
            id = newId("msg"),
            businessId = business.id,
            ownerId = business.ownerId,
            memberUids = business.memberUids,
            conversationId = convId,
            senderType = MessageSenderType.CUSTOMER.name,
            senderName = customerName.trim(),
            body = initialMessage.trim(),
            channel = channel.name,
            deliveryStatus = DeliveryMsgStatus.LOCAL_ENTRY.name,
            internalNote = false,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _conversations.update { it + conv }
        _messages.update { it + msg }
    }

    fun sendMessage(
        business: Business,
        conversation: Conversation,
        body: String,
        internalNote: Boolean,
        deliveryStatusOverride: DeliveryMsgStatus? = null
    ) {
        val resolvedStatus = deliveryStatusOverride ?: if (!internalNote && conversation.channelEnum() == ChannelType.WHATSAPP && business.whatsappConnected != true) {
            DeliveryMsgStatus.AWAITING_API_SETUP
        } else {
            DeliveryMsgStatus.LOCAL_ENTRY
        }
        val msg = ChatMessage(
            id = newId("msg"),
            businessId = business.id,
            ownerId = business.ownerId,
            memberUids = business.memberUids,
            conversationId = conversation.id,
            senderType = MessageSenderType.STAFF.name,
            senderName = business.ownerName ?: "Staff",
            body = body.trim(),
            channel = conversation.channel,
            deliveryStatus = resolvedStatus.name,
            internalNote = internalNote,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _messages.update { it + msg }
        _conversations.update { list ->
            list.map { c ->
                if (c.id != conversation.id) c else c.copy(
                    lastMessagePreview = (if (internalNote) "[Note] ${body.trim()}" else body.trim()).take(480),
                    status = if (!internalNote) ConversationStatus.REPLIED.name else c.status,
                    unreadCount = 0L,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun updateConversationWorkflow(
        conversationId: String,
        status: ConversationStatus? = null,
        handoverState: HandoverState? = null,
        handoverSummary: String? = null,
        assignedStaffId: String? = null,
        assignedStaffName: String? = null
    ) {
        _conversations.update { list ->
            list.map { c ->
                if (c.id != conversationId) c else c.copy(
                    status = status?.name ?: c.status,
                    handoverState = handoverState?.name ?: c.handoverState,
                    handoverSummary = handoverSummary ?: c.handoverSummary,
                    assignedStaffId = assignedStaffId ?: c.assignedStaffId,
                    assignedStaffName = assignedStaffName ?: c.assignedStaffName,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun saveLead(
        business: Business,
        leadId: String?,
        customerId: String?,
        customerName: String,
        phone: String,
        sourceChannel: ChannelType,
        interest: String,
        buyingIntent: BuyingIntent,
        estimatedValueKobo: Long,
        stage: LeadStage,
        nextFollowUpDate: String?,
        assignedStaffName: String?,
        tags: List<String>
    ) {
        if (leadId.isNullOrBlank()) {
            _leads.update {
                it + Lead(
                    id = newId("lead"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    customerId = customerId,
                    customerName = customerName.trim(),
                    phone = NigerianGeo.normalizeNigerianPhone(phone),
                    sourceChannel = sourceChannel.name,
                    interestDescription = interest,
                    buyingIntent = buyingIntent.name,
                    estimatedValueKobo = estimatedValueKobo,
                    stage = stage.name,
                    nextFollowUpDate = nextFollowUpDate,
                    assignedStaffName = assignedStaffName,
                    tags = tags,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _leads.update { list ->
                list.map { l ->
                    if (l.id != leadId) l else l.copy(
                        customerId = customerId ?: l.customerId,
                        customerName = customerName.trim(),
                        phone = NigerianGeo.normalizeNigerianPhone(phone),
                        sourceChannel = sourceChannel.name,
                        interestDescription = interest,
                        buyingIntent = buyingIntent.name,
                        estimatedValueKobo = estimatedValueKobo,
                        stage = stage.name,
                        nextFollowUpDate = nextFollowUpDate,
                        assignedStaffName = assignedStaffName,
                        tags = tags,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun updateLeadStage(leadId: String, stage: LeadStage) {
        _leads.update { list -> list.map { if (it.id == leadId) it.copy(stage = stage.name, updatedAt = Timestamp.now()) else it } }
    }

    fun saveProduct(
        business: Business,
        productId: String?,
        name: String,
        sku: String,
        description: String?,
        category: String,
        sellingPriceKobo: Long,
        costPriceKobo: Long,
        availableQty: Long,
        lowStockThreshold: Long,
        publicListingEnabled: Boolean,
        imageUrl: String? = null
    ): String {
        val cleanImageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000)
        if (productId.isNullOrBlank()) {
            val id = newId("prod")
            _products.update {
                it + Product(
                    id = id,
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    name = name.trim(),
                    sku = sku.trim().uppercase(),
                    description = description,
                    category = category.ifBlank { "General" },
                    sellingPriceKobo = sellingPriceKobo.coerceAtLeast(0L),
                    costPriceKobo = costPriceKobo.coerceAtLeast(0L),
                    availableQty = availableQty.coerceAtLeast(0L),
                    lowStockThreshold = lowStockThreshold.coerceAtLeast(0L),
                    imageUrl = cleanImageUrl,
                    publicListingEnabled = publicListingEnabled,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            return id
        } else {
            _products.update { list ->
                list.map { p ->
                    if (p.id != productId) p else p.copy(
                        name = name.trim(),
                        sku = sku.trim().uppercase(),
                        description = description,
                        category = category.ifBlank { "General" },
                        sellingPriceKobo = sellingPriceKobo.coerceAtLeast(0L),
                        costPriceKobo = costPriceKobo.coerceAtLeast(0L),
                        lowStockThreshold = lowStockThreshold.coerceAtLeast(0L),
                        imageUrl = cleanImageUrl ?: p.imageUrl,
                        publicListingEnabled = publicListingEnabled,
                        updatedAt = Timestamp.now()
                    )
                }
            }
            return productId
        }
    }

    fun adjustStock(business: Business, productId: String, deltaQty: Long, reason: String) {
        val target = _products.value.firstOrNull { it.id == productId } ?: return
        val next = (target.availableQty + deltaQty).coerceAtLeast(0L)
        _products.update { list -> list.map { if (it.id == productId) it.copy(availableQty = next, updatedAt = Timestamp.now()) else it } }
        _stockMovements.update {
            it + StockMovement(
                id = newId("move"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                productId = productId,
                productName = target.name,
                deltaQty = deltaQty,
                previousQty = target.availableQty,
                newQty = next,
                reason = reason,
                performedByName = business.ownerName ?: "Owner",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun createOrder(
        business: Business,
        customerId: String?,
        customerName: String,
        customerPhone: String,
        lineItems: List<OrderLineItem>,
        discountKobo: Long,
        deliveryFeeKobo: Long,
        deliveryExpenseKobo: Long,
        paymentMethod: PaymentMethod,
        initialPaymentKobo: Long,
        deliveryAddress: String?,
        deliveryState: String?,
        courierName: String?,
        notes: String?
    ): String {
        val subtotal = lineItems.sumOf { it.unitPriceKobo * it.quantity }
        val total = (subtotal - discountKobo + deliveryFeeKobo).coerceAtLeast(0L)
        val paid = initialPaymentKobo.coerceIn(0L, total)
        val outstanding = (total - paid).coerceAtLeast(0L)
        val payStatus = when {
            total == 0L || paid >= total -> PaymentStatus.PAID
            paid > 0L -> PaymentStatus.PARTIALLY_PAID
            else -> PaymentStatus.UNPAID
        }
        val orderId = newId("ord")
        val orderNum = "RP-${(1000..9999).random()}"
        val (lat, lng) = NigerianGeo.coordinatesForState(deliveryState ?: business.state)
        _orders.update {
            it + Order(
                id = orderId,
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                orderNumber = orderNum,
                customerId = customerId,
                customerName = customerName.trim(),
                customerPhone = NigerianGeo.normalizeNigerianPhone(customerPhone),
                itemsSummary = lineItems.joinToString(", ") { li -> "${li.quantity}x ${li.productName}" },
                items = lineItems.map { li -> li.toMap() },
                subtotalKobo = subtotal,
                discountKobo = discountKobo,
                deliveryFeeKobo = deliveryFeeKobo,
                deliveryExpenseKobo = deliveryExpenseKobo,
                totalKobo = total,
                amountPaidKobo = paid,
                outstandingKobo = outstanding,
                orderStatus = OrderStatus.PENDING.name,
                paymentStatus = payStatus.name,
                paymentMethod = paymentMethod.name,
                deliveryAddress = deliveryAddress,
                deliveryState = deliveryState,
                deliveryLat = lat,
                deliveryLng = lng,
                courierName = courierName,
                notes = notes,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        if (paid > 0L) {
            _payments.update {
                it + PaymentRecord(
                    id = newId("pay"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    orderId = orderId,
                    orderNumber = orderNum,
                    customerId = customerId,
                    customerName = customerName.trim(),
                    amountKobo = paid,
                    method = paymentMethod.name,
                    kind = PaymentKind.PAYMENT.name,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        }
        return orderId
    }

    fun transitionOrderStatus(orderId: String, targetStatus: OrderStatus) {
        _orders.update { list -> list.map { if (it.id == orderId) it.copy(orderStatus = targetStatus.name, updatedAt = Timestamp.now()) else it } }
    }

    fun deleteOrder(orderId: String) {
        _orders.update { list -> list.filterNot { it.id == orderId } }
    }

    fun recordPayment(business: Business, orderId: String, amountKobo: Long, method: PaymentMethod, kind: PaymentKind, ref: String?) {
        val ord = _orders.value.firstOrNull { it.id == orderId } ?: return
        val delta = if (kind == PaymentKind.PAYMENT) amountKobo else -amountKobo
        val nextPaid = (ord.amountPaidKobo + delta).coerceIn(0L, ord.totalKobo)
        val nextOut = (ord.totalKobo - nextPaid).coerceAtLeast(0L)
        val payStatus = when {
            nextOut == 0L -> PaymentStatus.PAID
            nextPaid > 0L -> PaymentStatus.PARTIALLY_PAID
            else -> PaymentStatus.UNPAID
        }
        _orders.update { list ->
            list.map { if (it.id == orderId) it.copy(amountPaidKobo = nextPaid, outstandingKobo = nextOut, paymentStatus = payStatus.name, updatedAt = Timestamp.now()) else it }
        }
        _payments.update {
            it + PaymentRecord(
                id = newId("pay"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                orderId = orderId,
                orderNumber = ord.orderNumber,
                customerId = ord.customerId,
                customerName = ord.customerName,
                amountKobo = amountKobo,
                method = method.name,
                kind = kind.name,
                reference = ref,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun saveRider(
        business: Business,
        name: String,
        phone: String,
        hubArea: String,
        notes: String?,
        dispatchCity: String? = null,
        vehicleType: String? = "Dispatch Bike",
        vehiclePlate: String? = null,
        trackingStatus: RiderTrackingStatus = RiderTrackingStatus.AVAILABLE,
        speedKmh: Long = 0L
    ): Rider {
        val resolvedCity = com.example.core.DispatchGeoEngine.normalizeCityName(dispatchCity ?: hubArea.ifBlank { business.state })
        val (lat, lng) = com.example.core.DispatchGeoEngine.coordinatesForZoneOrCity(hubArea, resolvedCity)
        val created = Rider(
            id = newId("rider"),
            businessId = business.id,
            ownerId = business.ownerId,
            memberUids = business.memberUids,
            riderCode = "RD-${(100..999).random()}",
            name = name.trim(),
            phone = NigerianGeo.normalizeNigerianPhone(phone),
            active = trackingStatus != RiderTrackingStatus.OFF_DUTY,
            hubArea = hubArea,
            dispatchCity = resolvedCity,
            currentZone = hubArea.ifBlank { resolvedCity },
            trackingStatus = trackingStatus.name,
            vehicleType = vehicleType,
            vehiclePlate = vehiclePlate?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            speedKmh = speedKmh,
            lastPingMillis = System.currentTimeMillis(),
            currentLat = lat,
            currentLng = lng,
            notes = notes,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _riders.update { it + created }
        return created
    }

    fun updateRiderTelemetry(
        riderId: String,
        dispatchCity: String,
        currentZone: String,
        lat: Double,
        lng: Double,
        trackingStatus: RiderTrackingStatus,
        speedKmh: Long,
        vehiclePlate: String?
    ) {
        val nowMs = System.currentTimeMillis()
        _riders.update { list ->
            list.map { r ->
                if (r.id != riderId) r else r.copy(
                    dispatchCity = com.example.core.DispatchGeoEngine.normalizeCityName(dispatchCity),
                    currentZone = currentZone.trim(),
                    currentLat = lat,
                    currentLng = lng,
                    trackingStatus = trackingStatus.name,
                    active = trackingStatus != RiderTrackingStatus.OFF_DUTY,
                    speedKmh = speedKmh.coerceIn(0L, 200L),
                    vehiclePlate = vehiclePlate?.trim()?.uppercase()?.takeIf { it.isNotBlank() } ?: r.vehiclePlate,
                    lastPingMillis = nowMs,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun assignDeliveryToRider(
        business: Business,
        order: Order,
        rider: Rider,
        deliveryCityOverride: String? = null,
        deliveryZoneOverride: String? = null
    ) {
        val expected = order.outstandingKobo.coerceAtLeast(order.totalKobo)
        val resolvedCity = com.example.core.DispatchGeoEngine.normalizeCityName(
            deliveryCityOverride ?: order.deliveryState ?: com.example.core.DispatchGeoEngine.resolveCityForRider(rider)
        )
        val (resolvedLat, resolvedLng, matchedZone) = if (!deliveryZoneOverride.isNullOrBlank()) {
            val (zLat, zLng) = com.example.core.DispatchGeoEngine.coordinatesForZoneOrCity(deliveryZoneOverride, resolvedCity)
            Triple(zLat, zLng, deliveryZoneOverride)
        } else {
            com.example.core.DispatchGeoEngine.resolveCoordinatesForAddress(order.deliveryAddress, resolvedCity)
        }
        val finalLat = order.deliveryLat ?: resolvedLat
        val finalLng = order.deliveryLng ?: resolvedLng
        val distanceKm = com.example.core.DispatchGeoEngine.haversineDistanceKm(
            rider.currentLat ?: finalLat,
            rider.currentLng ?: finalLng,
            finalLat,
            finalLng
        )
        val etaMins = com.example.core.DispatchGeoEngine.estimateEtaMinutes(distanceKm, rider.speedKmh, resolvedCity).toLong()
        val nowMs = System.currentTimeMillis()

        _deliveries.update {
            it + DeliveryRecord(
                id = newId("del"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                orderId = order.id,
                orderNumber = order.orderNumber,
                customerName = order.customerName,
                deliveryAddress = order.deliveryAddress ?: "$matchedZone, $resolvedCity",
                deliveryCity = resolvedCity,
                deliveryZone = matchedZone,
                deliveryLat = finalLat,
                deliveryLng = finalLng,
                riderId = rider.id,
                riderName = rider.name,
                riderPhone = rider.phone.trim().takeIf { it.isNotBlank() },
                expectedCashKobo = expected,
                outstandingRiderBalanceKobo = 0L,
                ledgerStatus = RiderLedgerStatus.DISPATCHED.name,
                etaMinutes = etaMins,
                dispatchedAtMillis = nowMs,
                trackingNote = "Dispatched to $matchedZone ($resolvedCity)",
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        _riders.update { list ->
            list.map {
                if (it.id == rider.id) it.copy(
                    expectedCashKobo = it.expectedCashKobo + expected,
                    trackingStatus = RiderTrackingStatus.EN_ROUTE.name,
                    lastPingMillis = nowMs,
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
        _orders.update { list ->
            list.map {
                if (it.id == order.id) it.copy(
                    deliveryStatus = "DISPATCHED",
                    courierName = rider.name,
                    courierPhone = rider.phone.trim().takeIf { p -> p.isNotBlank() },
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
    }

    fun updateDeliveryTracking(
        delivery: DeliveryRecord,
        targetStatus: RiderLedgerStatus,
        trackingNote: String?,
        etaMinutes: Long?
    ) {
        val nowMs = System.currentTimeMillis()
        _deliveries.update { list ->
            list.map { d ->
                if (d.id != delivery.id) d else d.copy(
                    ledgerStatus = targetStatus.name,
                    etaMinutes = if (targetStatus == RiderLedgerStatus.DELIVERED) 0L else (etaMinutes ?: d.etaMinutes),
                    dispatchedAtMillis = if (targetStatus == RiderLedgerStatus.DISPATCHED && d.dispatchedAtMillis == null) nowMs else d.dispatchedAtMillis,
                    deliveredAtMillis = if (targetStatus == RiderLedgerStatus.DELIVERED) nowMs else d.deliveredAtMillis,
                    trackingNote = trackingNote?.trim()?.takeIf { it.isNotBlank() } ?: d.trackingNote,
                    updatedAt = Timestamp.now()
                )
            }
        }
        _riders.update { list ->
            list.map { r ->
                if (r.id != delivery.riderId) r else r.copy(
                    trackingStatus = when (targetStatus) {
                        RiderLedgerStatus.DISPATCHED -> RiderTrackingStatus.EN_ROUTE.name
                        RiderLedgerStatus.DELIVERED -> RiderTrackingStatus.RETURNING.name
                        RiderLedgerStatus.FULLY_REMITTED -> RiderTrackingStatus.AVAILABLE.name
                        else -> r.trackingStatus
                    },
                    currentLat = if (targetStatus == RiderLedgerStatus.DELIVERED && delivery.deliveryLat != null) delivery.deliveryLat else r.currentLat,
                    currentLng = if (targetStatus == RiderLedgerStatus.DELIVERED && delivery.deliveryLng != null) delivery.deliveryLng else r.currentLng,
                    currentZone = if (targetStatus == RiderLedgerStatus.DELIVERED && delivery.deliveryZone != null) delivery.deliveryZone else r.currentZone,
                    lastPingMillis = nowMs,
                    updatedAt = Timestamp.now()
                )
            }
        }
        if (delivery.orderId.isNotBlank()) {
            _orders.update { list ->
                list.map { o ->
                    if (o.id != delivery.orderId) o else o.copy(
                        deliveryStatus = targetStatus.name,
                        courierName = delivery.riderName.ifBlank { o.courierName },
                        courierPhone = delivery.riderPhone ?: o.courierPhone,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun updateDeliveryCash(delivery: DeliveryRecord, collectedKobo: Long, remittedKobo: Long) {
        val nextCollected = delivery.actualCollectedKobo + collectedKobo
        val nextRemitted = delivery.remittedAmountKobo + remittedKobo
        val nextOut = (nextCollected - nextRemitted).coerceAtLeast(0L)
        val status = when {
            nextCollected > 0L && nextOut == 0L -> RiderLedgerStatus.FULLY_REMITTED
            nextRemitted > 0L -> RiderLedgerStatus.PARTIALLY_REMITTED
            nextCollected > 0L -> RiderLedgerStatus.CASH_COLLECTED
            else -> delivery.statusEnum()
        }
        _deliveries.update { list ->
            list.map {
                if (it.id == delivery.id) it.copy(
                    actualCollectedKobo = nextCollected,
                    remittedAmountKobo = nextRemitted,
                    outstandingRiderBalanceKobo = nextOut,
                    ledgerStatus = status.name,
                    collectedAtMillis = if (collectedKobo > 0L && it.collectedAtMillis == null) System.currentTimeMillis() else it.collectedAtMillis,
                    remittedAtMillis = if (remittedKobo > 0L) System.currentTimeMillis() else it.remittedAtMillis,
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
        _riders.update { list ->
            list.map {
                if (it.id == delivery.riderId) it.copy(
                    collectedCashKobo = it.collectedCashKobo + collectedKobo,
                    remittedCashKobo = it.remittedCashKobo + remittedKobo,
                    outstandingBalanceKobo = (it.outstandingBalanceKobo + collectedKobo - remittedKobo).coerceAtLeast(0L),
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
    }

    fun saveFollowUp(
        business: Business,
        followUpId: String?,
        customerName: String,
        title: String,
        description: String?,
        dueDateIso: String,
        dueTime: String,
        priority: FollowUpPriority,
        status: FollowUpStatus
    ) {
        if (followUpId.isNullOrBlank()) {
            _followUps.update {
                it + FollowUp(
                    id = newId("fu"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    customerName = customerName.trim(),
                    title = title.trim(),
                    description = description,
                    dueDateIso = dueDateIso,
                    dueTime = dueTime,
                    priority = priority.name,
                    assignedStaffName = business.ownerName,
                    status = status.name,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _followUps.update { list ->
                list.map { f ->
                    if (f.id != followUpId) f else f.copy(
                        customerName = customerName.trim(),
                        title = title.trim(),
                        description = description,
                        dueDateIso = dueDateIso,
                        dueTime = dueTime,
                        priority = priority.name,
                        status = status.name,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun saveQuickReply(business: Business, replyId: String?, title: String, category: String, body: String) {
        if (replyId.isNullOrBlank()) {
            _quickReplies.update {
                it + QuickReply(
                    id = newId("qr"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    title = title.trim(),
                    category = category.ifBlank { "General" },
                    body = body.trim(),
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _quickReplies.update { list ->
                list.map { q -> if (q.id == replyId) q.copy(title = title.trim(), category = category, body = body.trim(), updatedAt = Timestamp.now()) else q }
            }
        }
    }

    fun saveStaff(
        business: Business,
        staffId: String?,
        name: String,
        email: String?,
        role: StaffRole,
        availability: StaffAvailability,
        workingHours: String,
        leaveNote: String?
    ) {
        if (staffId.isNullOrBlank()) {
            _staff.update {
                it + StaffMember(
                    id = newId("staff"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    name = name.trim(),
                    email = email,
                    role = role.name,
                    availability = availability.name,
                    workingHours = workingHours,
                    leaveNote = leaveNote,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _staff.update { list ->
                list.map { s ->
                    if (s.id != staffId) s else s.copy(
                        name = name.trim(),
                        email = email,
                        role = role.name,
                        availability = availability.name,
                        workingHours = workingHours,
                        leaveNote = leaveNote,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun createBooking(
        business: Business,
        customerName: String,
        customerPhone: String?,
        serviceName: String,
        durationMinutes: Long,
        bookingDateIso: String,
        slotTime: String,
        staffName: String?,
        notes: String?
    ): Result<Unit> {
        val conflict = _bookings.value.any { b ->
            b.bookingDateIso == bookingDateIso.trim() &&
                b.slotTime == slotTime.trim() &&
                b.statusEnum() != BookingStatus.CANCELLED &&
                (staffName.isNullOrBlank() || b.staffName.equals(staffName, ignoreCase = true))
        }
        if (conflict) {
            return Result.failure(IllegalStateException("Double booking prevented: $slotTime on $bookingDateIso is already reserved."))
        }
        _bookings.update {
            it + Booking(
                id = newId("bk"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                customerName = customerName.trim(),
                customerPhone = customerPhone,
                serviceName = serviceName.trim(),
                durationMinutes = durationMinutes,
                bookingDateIso = bookingDateIso.trim(),
                slotTime = slotTime.trim(),
                staffName = staffName,
                status = BookingStatus.CONFIRMED.name,
                notes = notes,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        return Result.success(Unit)
    }

    fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        _bookings.update { list -> list.map { if (it.id == bookingId) it.copy(status = status.name, updatedAt = Timestamp.now()) else it } }
    }

    fun saveCartRecovery(business: Business, customerName: String, phone: String?, itemsSummary: String, valueKobo: Long, consent: Boolean) {
        _carts.update {
            it + CartRecovery(
                id = newId("cart"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                customerName = customerName.trim(),
                customerPhone = phone,
                itemsSummary = itemsSummary.trim(),
                estimatedValueKobo = valueKobo,
                recoveryStatus = CartRecoveryStatus.ABANDONED.name,
                consentGiven = consent,
                lastActivityIso = DateFormatters.todayIso(),
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun updateCartStatus(cartId: String, status: CartRecoveryStatus, recoveredOrderId: String? = null) {
        _carts.update { list ->
            list.map {
                if (it.id == cartId) it.copy(
                    recoveryStatus = status.name,
                    recoveredOrderId = recoveredOrderId ?: it.recoveredOrderId,
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
    }

    fun updateStaffAvailability(staffId: String, availability: StaffAvailability, leaveNote: String? = null) {
        _staff.update { list ->
            list.map { s ->
                if (s.id != staffId) s else s.copy(
                    availability = availability.name,
                    leaveNote = leaveNote ?: s.leaveNote,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun saveExpense(
        business: Business,
        expenseId: String?,
        title: String,
        category: ExpenseCategory,
        amountKobo: Long,
        expenseDateIso: String,
        notes: String?,
        recordedByName: String
    ) {
        if (expenseId.isNullOrBlank()) {
            _expenses.update {
                it + BusinessExpense(
                    id = newId("exp"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    title = title.trim(),
                    category = category.name,
                    amountKobo = amountKobo.coerceAtLeast(0L),
                    expenseDateIso = expenseDateIso.trim(),
                    notes = notes?.trim()?.takeIf { s -> s.isNotBlank() },
                    recordedByName = recordedByName,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _expenses.update { list ->
                list.map { e ->
                    if (e.id != expenseId) e else e.copy(
                        title = title.trim(),
                        category = category.name,
                        amountKobo = amountKobo.coerceAtLeast(0L),
                        expenseDateIso = expenseDateIso.trim(),
                        notes = notes?.trim()?.takeIf { s -> s.isNotBlank() },
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun saveLeaveRequest(
        business: Business,
        staffId: String,
        staffName: String,
        startDateIso: String,
        endDateIso: String,
        reason: String
    ) {
        _leaveRequests.update {
            it + LeaveRequest(
                id = newId("lv"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                staffId = staffId,
                staffName = staffName.trim(),
                startDateIso = startDateIso.trim(),
                endDateIso = endDateIso.trim(),
                reason = reason.trim(),
                status = LeaveStatus.PENDING.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun updateLeaveRequestStatus(leaveId: String, staffId: String, status: LeaveStatus, reviewedByName: String) {
        _leaveRequests.update { list ->
            list.map { l ->
                if (l.id != leaveId) l else l.copy(
                    status = status.name,
                    reviewedByName = reviewedByName,
                    updatedAt = Timestamp.now()
                )
            }
        }
        if (status == LeaveStatus.APPROVED && staffId.isNotBlank()) {
            updateStaffAvailability(staffId, StaffAvailability.ON_LEAVE, "Approved leave")
        }
    }

    fun saveAutoReplyRule(
        business: Business,
        ruleId: String?,
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        replyMode: AutoReplyMode,
        tone: ReplyTone,
        aiInstruction: String?,
        responseTemplate: String,
        enabled: Boolean,
        onlyAfterHours: Boolean,
        handoverAfterReply: Boolean,
        priority: Long
    ) {
        val cleanKeywords = triggerKeywords.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(25)
        if (ruleId.isNullOrBlank()) {
            _autoReplyRules.update {
                it + AutoReplyRule(
                    id = newId("rule"),
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    ruleName = ruleName.trim().take(140),
                    triggerKeywords = cleanKeywords,
                    matchType = matchType.name,
                    replyMode = replyMode.name,
                    tone = tone.name,
                    aiInstruction = aiInstruction?.trim()?.takeIf { s -> s.isNotBlank() },
                    responseTemplate = responseTemplate.trim().take(2500),
                    enabled = enabled,
                    onlyAfterHours = onlyAfterHours,
                    handoverAfterReply = handoverAfterReply,
                    priority = priority.coerceIn(1L, 100L),
                    triggerCount = 0L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _autoReplyRules.update { list ->
                list.map { r ->
                    if (r.id != ruleId) r else r.copy(
                        ruleName = ruleName.trim().take(140),
                        triggerKeywords = cleanKeywords,
                        matchType = matchType.name,
                        replyMode = replyMode.name,
                        tone = tone.name,
                        aiInstruction = aiInstruction?.trim()?.takeIf { s -> s.isNotBlank() },
                        responseTemplate = responseTemplate.trim().take(2500),
                        enabled = enabled,
                        onlyAfterHours = onlyAfterHours,
                        handoverAfterReply = handoverAfterReply,
                        priority = priority.coerceIn(1L, 100L),
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }
    }

    fun toggleAutoReplyRule(ruleId: String, enabled: Boolean) {
        _autoReplyRules.update { list ->
            list.map { if (it.id == ruleId) it.copy(enabled = enabled, updatedAt = Timestamp.now()) else it }
        }
    }

    fun incrementAutoReplyTrigger(ruleId: String) {
        _autoReplyRules.update { list ->
            list.map {
                if (it.id == ruleId) it.copy(
                    triggerCount = it.triggerCount + 1L,
                    lastTriggeredIso = DateFormatters.todayIso(),
                    updatedAt = Timestamp.now()
                ) else it
            }
        }
    }

    fun saveBroadcastCampaign(
        business: Business,
        campaignId: String?,
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        expiryDateIso: String?,
        featuredProductName: String?,
        messageTemplate: String,
        tone: ReplyTone,
        scheduleMode: BroadcastScheduleMode,
        status: BroadcastCampaignStatus,
        scheduledAtMillis: Long?,
        targetCount: Long,
        autoLogToInbox: Boolean
    ): String {
        val cleanName = campaignName.trim().take(140)
        val cleanTag = targetTag.trim().ifBlank { "ALL_CUSTOMERS" }.take(60)
        val cleanDiscount = discountLabel.trim().take(80)
        val cleanCode = promoCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(32)
        val cleanExpiry = expiryDateIso?.trim()?.takeIf { it.isNotBlank() }?.take(40)
        val cleanProduct = featuredProductName?.trim()?.takeIf { it.isNotBlank() }?.take(160)
        val cleanTemplate = messageTemplate.trim().take(2500)
        val cleanTargetCount = targetCount.coerceIn(0L, 50000L)

        if (campaignId.isNullOrBlank()) {
            val id = newId("bcamp")
            _broadcastCampaigns.update {
                it + BroadcastCampaign(
                    id = id,
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    campaignName = cleanName,
                    targetTag = cleanTag,
                    discountLabel = cleanDiscount,
                    promoCode = cleanCode,
                    expiryDateIso = cleanExpiry,
                    featuredProductName = cleanProduct,
                    messageTemplate = cleanTemplate,
                    tone = tone.name,
                    scheduleMode = scheduleMode.name,
                    status = status.name,
                    scheduledAtMillis = scheduledAtMillis,
                    targetCount = cleanTargetCount,
                    sentCount = 0L,
                    skippedCount = 0L,
                    dispatchedCustomerIds = emptyList(),
                    optedOutCustomerIds = emptyList(),
                    autoLogToInbox = autoLogToInbox,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            return id
        } else {
            _broadcastCampaigns.update { list ->
                list.map { c ->
                    if (c.id != campaignId) c else c.copy(
                        campaignName = cleanName,
                        targetTag = cleanTag,
                        discountLabel = cleanDiscount,
                        promoCode = cleanCode,
                        expiryDateIso = cleanExpiry,
                        featuredProductName = cleanProduct,
                        messageTemplate = cleanTemplate,
                        tone = tone.name,
                        scheduleMode = scheduleMode.name,
                        status = status.name,
                        scheduledAtMillis = scheduledAtMillis,
                        targetCount = cleanTargetCount,
                        autoLogToInbox = autoLogToInbox,
                        updatedAt = Timestamp.now()
                    )
                }
            }
            return campaignId
        }
    }

    fun recordBroadcastDispatchStep(
        campaignId: String,
        dispatchedCustomerIds: List<String>,
        optedOutCustomerIds: List<String>,
        sentCount: Long,
        skippedCount: Long,
        targetCount: Long,
        newStatus: BroadcastCampaignStatus,
        nextScheduledAtMillis: Long?
    ) {
        _broadcastCampaigns.update { list ->
            list.map { c ->
                if (c.id != campaignId) c else c.copy(
                    dispatchedCustomerIds = dispatchedCustomerIds.distinct().take(500),
                    optedOutCustomerIds = optedOutCustomerIds.distinct().take(500),
                    sentCount = sentCount.coerceIn(0L, 50000L),
                    skippedCount = skippedCount.coerceIn(0L, 50000L),
                    targetCount = targetCount.coerceIn(0L, 50000L),
                    status = newStatus.name,
                    lastDispatchedAtMillis = System.currentTimeMillis(),
                    scheduledAtMillis = nextScheduledAtMillis,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun updateBroadcastCampaignStatus(
        campaignId: String,
        status: BroadcastCampaignStatus,
        scheduledAtMillis: Long? = null,
        resetProgress: Boolean = false
    ) {
        _broadcastCampaigns.update { list ->
            list.map { c ->
                if (c.id != campaignId) c else c.copy(
                    status = status.name,
                    scheduledAtMillis = scheduledAtMillis,
                    dispatchedCustomerIds = if (resetProgress) emptyList() else c.dispatchedCustomerIds,
                    sentCount = if (resetProgress) 0L else c.sentCount,
                    skippedCount = if (resetProgress) 0L else c.skippedCount,
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun logBroadcastMessageToInbox(
        business: Business,
        customer: Customer,
        renderedMessage: String
    ) {
        val convId = newId("conv")
        val cleanName = customer.name.trim().ifBlank { "WhatsApp Customer" }.take(140)
        val cleanPhone = (customer.whatsappContact?.takeIf { it.isNotBlank() } ?: customer.phone).trim().take(40)
        _conversations.update {
            it + Conversation(
                id = convId,
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                customerId = customer.id.takeIf { id -> id.isNotBlank() },
                customerName = cleanName,
                customerPhone = cleanPhone.takeIf { ph -> ph.isNotBlank() },
                channel = ChannelType.WHATSAPP.name,
                status = ConversationStatus.REPLIED.name,
                handoverState = HandoverState.AI_ASSISTED.name,
                lastMessagePreview = renderedMessage.take(240),
                unreadCount = 0L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        _messages.update {
            it + ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.STAFF.name,
                senderName = "${business.name} (WA Broadcast)",
                body = renderedMessage.take(4000),
                channel = ChannelType.WHATSAPP.name,
                deliveryStatus = DeliveryMsgStatus.SENT.name,
                internalNote = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun logAutoReplySimulationToInbox(
        business: Business,
        customerName: String,
        incomingMessage: String,
        autoReplyText: String,
        handoverRequested: Boolean
    ) {
        val convId = newId("conv")
        val cleanName = customerName.trim().ifBlank { "WhatsApp Enquiry" }.take(140)
        _conversations.update {
            it + Conversation(
                id = convId,
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                customerName = cleanName,
                channel = ChannelType.WHATSAPP.name,
                status = ConversationStatus.REPLIED.name,
                handoverState = if (handoverRequested) HandoverState.HANDOVER_REQUESTED.name else HandoverState.AI_ASSISTED.name,
                lastMessagePreview = autoReplyText.trim().take(480),
                unreadCount = 0L,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        _messages.update {
            it + ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.CUSTOMER.name,
                senderName = cleanName,
                body = incomingMessage.trim(),
                channel = ChannelType.WHATSAPP.name,
                deliveryStatus = DeliveryMsgStatus.LOCAL_ENTRY.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            ) + ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.AI_DRAFT.name,
                senderName = "ReplyPilot Auto-Reply",
                body = autoReplyText.trim(),
                channel = ChannelType.WHATSAPP.name,
                deliveryStatus = if (business.whatsappConnected == true) DeliveryMsgStatus.LOCAL_ENTRY.name else DeliveryMsgStatus.AWAITING_API_SETUP.name,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
    }

    fun seedStarterStoreData(business: Business) {
        if (_products.value.any { it.businessId == business.id } || _orders.value.any { it.businessId == business.id }) {
            return
        }
        val p1Id = saveProduct(
            business = business,
            productId = null,
            name = "Toyota Camry 2015 Front Brake Pads (Original)",
            sku = "BRK-CAM-15",
            description = "OEM ceramic front brake pads for Toyota Camry 2012-2017",
            category = "Brakes & Suspension",
            sellingPriceKobo = 2850000L,
            costPriceKobo = 1950000L,
            availableQty = 18L,
            lowStockThreshold = 4L,
            publicListingEnabled = true
        )
        val p2Id = saveProduct(
            business = business,
            productId = null,
            name = "Synthetic Oil Filter + 5W-30 4L Pack",
            sku = "ENG-OIL-530",
            description = "Full synthetic engine service kit for Japanese & Korean sedans",
            category = "Engine & Drivetrain",
            sellingPriceKobo = 2200000L,
            costPriceKobo = 1500000L,
            availableQty = 3L,
            lowStockThreshold = 5L,
            publicListingEnabled = true
        )
        val p3Id = saveProduct(
            business = business,
            productId = null,
            name = "Lexus RX350 Shock Absorber Pair",
            sku = "SUS-RX-350",
            description = "Heavy-duty Nigerian road grade front struts",
            category = "Brakes & Suspension",
            sellingPriceKobo = 9500000L,
            costPriceKobo = 7200000L,
            availableQty = 6L,
            lowStockThreshold = 2L,
            publicListingEnabled = true
        )

        val c1 = saveCustomer(
            business = business,
            customerId = null,
            name = "Tunde Adeyemi",
            phone = "+2348034451120",
            email = "tunde.adeyemi@example.ng",
            whatsapp = "+2348034451120",
            instagram = "@tunde_autos",
            tiktok = null,
            address = "14 Allen Avenue, Ikeja",
            state = "Lagos",
            tags = listOf("VIP", "Repeat Buyer"),
            notes = "Prefers same-day Ikeja dispatch before 4 PM"
        )
        val c2 = saveCustomer(
            business = business,
            customerId = null,
            name = "Amaka Nwosu",
            phone = "+2348097782234",
            email = null,
            whatsapp = "+2348097782234",
            instagram = "@amaka_drives",
            tiktok = null,
            address = "Plot 8 Admiralty Way, Lekki Phase 1",
            state = "Lagos",
            tags = listOf("Lekki"),
            notes = "Often pays 50% deposit before dispatch"
        )

        createConversation(
            business = business,
            customerId = c1,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            channel = ChannelType.WHATSAPP,
            initialMessage = "Good afternoon! Do you have original Camry 2015 brake pads in stock? How much to deliver to Ikeja today?",
            assignee = null
        )
        createConversation(
            business = business,
            customerId = c2,
            customerName = "Amaka Nwosu",
            customerPhone = "+2348097782234",
            channel = ChannelType.INSTAGRAM,
            initialMessage = "Please send your GTBank details so I can complete the transfer for the Lexus RX350 shock absorbers.",
            assignee = null
        )
        createConversation(
            business = business,
            customerId = null,
            customerName = "Ibrahim Musa",
            customerPhone = "+2348051129944",
            channel = ChannelType.TIKTOK,
            initialMessage = "Can you waybill engine oil kit to Abuja Wuse 2 tomorrow morning?",
            assignee = null
        )

        saveLead(
            business = business,
            leadId = null,
            customerId = null,
            customerName = "Ibrahim Musa",
            phone = "+2348051129944",
            sourceChannel = ChannelType.TIKTOK,
            interest = "2x Synthetic Oil Filter + 5W-30 4L Pack (Abuja waybill)",
            buyingIntent = BuyingIntent.READY_TO_BUY,
            estimatedValueKobo = 4400000L,
            stage = LeadStage.NEGOTIATING,
            nextFollowUpDate = DateFormatters.todayIso(),
            assignedStaffName = business.ownerName,
            tags = listOf("Abuja", "Waybill")
        )
        saveLead(
            business = business,
            leadId = null,
            customerId = null,
            customerName = "Kemi Balogun",
            phone = "+2348123349012",
            sourceChannel = ChannelType.WEBSITE_CHAT,
            interest = "Checking price for Lexus RX350 suspension parts",
            buyingIntent = BuyingIntent.COMPARING_PRICES,
            estimatedValueKobo = 9500000L,
            stage = LeadStage.CONTACTED,
            nextFollowUpDate = DateFormatters.todayIso(),
            assignedStaffName = business.ownerName,
            tags = listOf("Website")
        )

        createOrder(
            business = business,
            customerId = c1,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            lineItems = listOf(
                OrderLineItem(productId = p1Id, productName = "Toyota Camry 2015 Front Brake Pads", quantity = 1L, unitPriceKobo = 2850000L, costPriceKobo = 1950000L),
                OrderLineItem(productId = p2Id, productName = "Synthetic Oil Filter + 5W-30 4L Pack", quantity = 1L, unitPriceKobo = 2200000L, costPriceKobo = 1500000L)
            ),
            discountKobo = 0L,
            deliveryFeeKobo = 350000L,
            deliveryExpenseKobo = 250000L,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            initialPaymentKobo = 5400000L,
            deliveryAddress = "14 Allen Avenue, Ikeja",
            deliveryState = "Lagos",
            courierName = "Dispatch Rider",
            notes = "Same-day Ikeja delivery"
        )
        createOrder(
            business = business,
            customerId = c2,
            customerName = "Amaka Nwosu",
            customerPhone = "+2348097782234",
            lineItems = listOf(
                OrderLineItem(productId = p3Id, productName = "Lexus RX350 Shock Absorber Pair", quantity = 1L, unitPriceKobo = 9500000L, costPriceKobo = 7200000L)
            ),
            discountKobo = 0L,
            deliveryFeeKobo = 500000L,
            deliveryExpenseKobo = 350000L,
            paymentMethod = PaymentMethod.PAY_ON_DELIVERY,
            initialPaymentKobo = 4000000L,
            deliveryAddress = "Plot 8 Admiralty Way, Lekki Phase 1",
            deliveryState = "Lagos",
            courierName = "POD Rider",
            notes = "Collect ₦60,000 balance on delivery"
        )

        createOrder(
            business = business,
            customerId = null,
            customerName = "Ibrahim Musa",
            customerPhone = "+2348051129944",
            lineItems = listOf(
                OrderLineItem(productId = p2Id, productName = "Synthetic Oil Filter + 5W-30 4L Pack", quantity = 2L, unitPriceKobo = 2200000L, costPriceKobo = 1500000L)
            ),
            discountKobo = 0L,
            deliveryFeeKobo = 450000L,
            deliveryExpenseKobo = 300000L,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            initialPaymentKobo = 4850000L,
            deliveryAddress = "Plot 142 Adetokunbo Ademola Crescent, Wuse II, Abuja",
            deliveryState = "Abuja FCT",
            courierName = "Musa Abdullahi",
            notes = "Express Wuse II / Maitama rider dispatch"
        )

        val lagosRider1 = saveRider(
            business = business,
            name = "Sadiq Bello",
            phone = "+2348062210099",
            hubArea = "Ikeja Mainland Hub",
            notes = "Express dispatch bike",
            dispatchCity = "Lagos",
            vehicleType = "Dispatch Bike",
            vehiclePlate = "LAG-482-QA",
            trackingStatus = RiderTrackingStatus.EN_ROUTE,
            speedKmh = 34L
        )
        saveRider(
            business = business,
            name = "Chinedu Okeke",
            phone = "+2348037718820",
            hubArea = "Victoria Island Hub",
            notes = "Island / Lekki corridor",
            dispatchCity = "Lagos",
            vehicleType = "Dispatch Bike",
            vehiclePlate = "LAG-719-RP",
            trackingStatus = RiderTrackingStatus.AVAILABLE,
            speedKmh = 0L
        )
        val abujaRider1 = saveRider(
            business = business,
            name = "Musa Abdullahi",
            phone = "+2348091124455",
            hubArea = "Wuse II Hub",
            notes = "Abuja FCT metro rider",
            dispatchCity = "Abuja FCT",
            vehicleType = "Dispatch Bike",
            vehiclePlate = "ABJ-305-FC",
            trackingStatus = RiderTrackingStatus.EN_ROUTE,
            speedKmh = 42L
        )
        saveRider(
            business = business,
            name = "Aisha Yakubu",
            phone = "+2348149902211",
            hubArea = "Garki Area 11 Hub",
            notes = "Garki & Asokoro mini-van courier",
            dispatchCity = "Abuja FCT",
            vehicleType = "Mini Van",
            vehiclePlate = "ABJ-814-MV",
            trackingStatus = RiderTrackingStatus.AT_DROPOFF,
            speedKmh = 18L
        )

        val lagosPodOrder = _orders.value.firstOrNull { it.businessId == business.id && it.customerName == "Amaka Nwosu" }
        if (lagosPodOrder != null) {
            assignDeliveryToRider(business, lagosPodOrder, lagosRider1, "Lagos", "Lekki Phase 1")
            updateRiderTelemetry(
                riderId = lagosRider1.id,
                dispatchCity = "Lagos",
                currentZone = "Yaba / Sabo",
                lat = 6.5095,
                lng = 3.3711,
                trackingStatus = RiderTrackingStatus.EN_ROUTE,
                speedKmh = 34L,
                vehiclePlate = "LAG-482-QA"
            )
        }
        val abujaOrder = _orders.value.firstOrNull { it.businessId == business.id && it.customerName == "Ibrahim Musa" }
        if (abujaOrder != null) {
            assignDeliveryToRider(business, abujaOrder, abujaRider1, "Abuja FCT", "Maitama District")
            updateRiderTelemetry(
                riderId = abujaRider1.id,
                dispatchCity = "Abuja FCT",
                currentZone = "Wuse II Hub",
                lat = 9.0765,
                lng = 7.4760,
                trackingStatus = RiderTrackingStatus.EN_ROUTE,
                speedKmh = 42L,
                vehiclePlate = "ABJ-305-FC"
            )
        }

        saveFollowUp(
            business = business,
            followUpId = null,
            customerName = "Amaka Nwosu",
            title = "Confirm ₦60,000 POD balance & rider drop-off",
            description = "Verify Sadiq arrived at Lekki Phase 1 and collect transfer/cash receipt.",
            dueDateIso = DateFormatters.todayIso(),
            dueTime = "16:30",
            priority = FollowUpPriority.HIGH,
            status = FollowUpStatus.PENDING
        )

        com.example.core.AutoReplyMatcher.starterPresets(business.name, business.state ?: "Lagos")
            .take(3)
            .forEach { preset ->
                saveAutoReplyRule(
                    business = business,
                    ruleId = null,
                    ruleName = preset.ruleName,
                    triggerKeywords = preset.keywords,
                    matchType = preset.matchType,
                    replyMode = preset.replyMode,
                    tone = preset.tone,
                    aiInstruction = preset.aiInstruction,
                    responseTemplate = preset.defaultTemplate,
                    enabled = true,
                    onlyAfterHours = preset.onlyAfterHours,
                    handoverAfterReply = preset.handoverAfterReply,
                    priority = preset.priority
                )
            }

        com.example.core.BroadcastCampaignEngine.starterPresets(business.name)
            .take(2)
            .forEach { preset ->
                val matchingCount = com.example.core.BroadcastCampaignEngine.countEligibleWhatsAppRecipients(
                    customers = _customers.value.filter { it.businessId == business.id },
                    targetTag = preset.targetTag
                ).toLong()
                saveBroadcastCampaign(
                    business = business,
                    campaignId = null,
                    campaignName = preset.campaignName,
                    targetTag = preset.targetTag,
                    discountLabel = preset.discountLabel,
                    promoCode = preset.promoCode,
                    expiryDateIso = DateFormatters.todayIso(),
                    featuredProductName = "Synthetic Oil Filter + 5W-30 4L Pack",
                    messageTemplate = preset.messageTemplate,
                    tone = preset.tone,
                    scheduleMode = preset.scheduleMode,
                    status = BroadcastCampaignStatus.READY,
                    scheduledAtMillis = null,
                    targetCount = matchingCount,
                    autoLogToInbox = true
                )
            }

        // Starter booking, cart recovery, website chat enquiry, expense, & sales rep
        saveStaff(
            business = business,
            staffId = null,
            name = "Ngozi Okafor",
            email = "ngozi@replypilot.demo",
            role = StaffRole.SALES_REP,
            availability = StaffAvailability.AVAILABLE,
            workingHours = "Mon-Sat 8:30 AM - 5:30 PM WAT",
            leaveNote = null
        )
        createConversation(
            business = business,
            customerId = null,
            customerName = "Kemi Balogun (Web)",
            customerPhone = "+2348123349012",
            channel = ChannelType.WEBSITE_CHAT,
            initialMessage = "Hi, can I confirm if Lexus RX350 shock absorbers are original before coming for fitment?",
            assignee = null
        )
        createBooking(
            business = business,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            serviceName = "Front Brake Pads Inspection & Fitment",
            durationMinutes = 45L,
            bookingDateIso = DateFormatters.todayIso(),
            slotTime = "14:00",
            staffName = business.ownerName ?: "Owner",
            notes = "Customer driving in from Allen Avenue"
        )
        saveCartRecovery(
            business = business,
            customerName = "Kemi Balogun",
            phone = "+2348123349012",
            itemsSummary = "1x Lexus RX350 Shock Absorber Pair",
            valueKobo = 9500000L,
            consent = true
        )
        saveExpense(
            business = business,
            expenseId = null,
            title = "Weekly Dispatch Rider Fuel & Packaging",
            category = ExpenseCategory.LOGISTICS_FUEL,
            amountKobo = 850000L,
            expenseDateIso = DateFormatters.todayIso(),
            notes = "Fuel top-up and waybill cartons for Lagos & Abuja parcels",
            recordedByName = business.ownerName ?: "Owner"
        )
        val kemiWebConvId = _conversations.value.lastOrNull {
            it.businessId == business.id && it.channelEnum() == ChannelType.WEBSITE_CHAT
        }?.id
        saveWebsiteVisitor(
            business = business,
            visitorId = null,
            visitorName = "Kemi Balogun",
            sessionCode = "WEB-9042",
            phone = "+2348123349012",
            currentPage = "/products/lexus-rx350-shocks",
            referrerSource = "Instagram Bio Link",
            deviceType = "Mobile Safari",
            locationLabel = "Lekki Phase 1, Lagos",
            pageViews = 6L,
            sessionMinutes = 7L,
            cartItemsCount = 1L,
            cartValueKobo = 9500000L,
            status = VisitorStatus.CHATTING,
            conversationId = kemiWebConvId,
            assignedStaffName = null,
            notes = "Asking about original Lexus RX350 shocks & workshop fitment."
        )
        saveWebsiteVisitor(
            business = business,
            visitorId = null,
            visitorName = "Chuka Eze",
            sessionCode = "WEB-4821",
            phone = "+2348035550192",
            currentPage = "/checkout/shipping",
            referrerSource = "Google Search",
            deviceType = "Android Chrome",
            locationLabel = "Ikeja GRA, Lagos",
            pageViews = 5L,
            sessionMinutes = 9L,
            cartItemsCount = 2L,
            cartValueKobo = 5050000L,
            status = VisitorStatus.BROWSING,
            conversationId = null,
            assignedStaffName = null,
            notes = "High-intent cart on checkout page for 4+ mins."
        )
        saveWebsiteVisitor(
            business = business,
            visitorId = null,
            visitorName = "Damilola Adebayo",
            sessionCode = "WEB-3318",
            phone = null,
            currentPage = "/products/camry-2015-brake-pads",
            referrerSource = "WhatsApp Broadcast",
            deviceType = "Desktop Chrome",
            locationLabel = "Victoria Island, Lagos",
            pageViews = 3L,
            sessionMinutes = 3L,
            cartItemsCount = 1L,
            cartValueKobo = 2850000L,
            status = VisitorStatus.IDLE,
            conversationId = null,
            assignedStaffName = null,
            notes = "Viewing Camry 2015 OEM brake pad warranty details."
        )
        saveWebsiteVisitor(
            business = business,
            visitorId = null,
            visitorName = "Tunde Adeyemi",
            sessionCode = "WEB-7710",
            phone = "+2348034451120",
            currentPage = "/orders/ORD-1001",
            referrerSource = "Direct Bookmark",
            deviceType = "Android Chrome",
            locationLabel = "Ikeja, Lagos",
            pageViews = 8L,
            sessionMinutes = 11L,
            cartItemsCount = 2L,
            cartValueKobo = 5400000L,
            status = VisitorStatus.CONVERTED,
            conversationId = null,
            assignedStaffName = business.ownerName,
            bounced = false,
            notes = "Completed Camry brake pads + engine oil kit checkout."
        )
        saveWebsiteVisitor(
            business = business,
            visitorId = null,
            visitorName = "Guest Visitor #19",
            sessionCode = "WEB-1904",
            phone = null,
            currentPage = "/catalog",
            referrerSource = "TikTok Bio",
            deviceType = "Mobile Safari",
            locationLabel = "Surulere, Lagos",
            pageViews = 1L,
            sessionMinutes = 0L,
            cartItemsCount = 0L,
            cartValueKobo = 0L,
            status = VisitorStatus.IDLE,
            conversationId = null,
            assignedStaffName = null,
            bounced = true,
            notes = "Single-page storefront bounce after viewing catalog."
        )
    }

    fun saveWebsiteVisitor(
        business: Business,
        visitorId: String?,
        visitorName: String,
        sessionCode: String,
        phone: String?,
        currentPage: String,
        referrerSource: String?,
        deviceType: String?,
        locationLabel: String?,
        pageViews: Long,
        sessionMinutes: Long,
        cartItemsCount: Long,
        cartValueKobo: Long,
        status: VisitorStatus,
        conversationId: String?,
        assignedStaffName: String?,
        bounced: Boolean? = null,
        notes: String?
    ): String {
        val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }
        val resolvedBounced = bounced ?: (pageViews.coerceAtLeast(1L) <= 1L && sessionMinutes <= 1L && cartItemsCount == 0L && status == VisitorStatus.IDLE)
        if (visitorId.isNullOrBlank()) {
            val id = newId("vis")
            _websiteVisitors.update {
                it + WebsiteVisitor(
                    id = id,
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    visitorName = visitorName.trim().ifBlank { "Storefront Visitor" }.take(140),
                    sessionCode = sessionCode.trim().ifBlank { "WEB-${(1000..9999).random()}" }.take(60),
                    phone = cleanPhone,
                    currentPage = currentPage.trim().ifBlank { "/" }.take(300),
                    referrerSource = referrerSource?.trim()?.takeIf { s -> s.isNotBlank() },
                    deviceType = deviceType?.trim()?.takeIf { s -> s.isNotBlank() },
                    locationLabel = locationLabel?.trim()?.takeIf { s -> s.isNotBlank() },
                    pageViews = pageViews.coerceAtLeast(1L),
                    sessionMinutes = sessionMinutes.coerceAtLeast(0L),
                    cartItemsCount = cartItemsCount.coerceAtLeast(0L),
                    cartValueKobo = cartValueKobo.coerceAtLeast(0L),
                    status = status.name,
                    conversationId = conversationId,
                    assignedStaffName = assignedStaffName,
                    lastSeenIso = DateFormatters.todayIso(),
                    bounced = resolvedBounced,
                    notes = notes?.trim()?.takeIf { s -> s.isNotBlank() },
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
            return id
        } else {
            _websiteVisitors.update { list ->
                list.map { v ->
                    if (v.id != visitorId) v else v.copy(
                        visitorName = visitorName.trim().ifBlank { v.visitorName },
                        sessionCode = sessionCode.trim().ifBlank { v.sessionCode },
                        phone = cleanPhone ?: v.phone,
                        currentPage = currentPage.trim().ifBlank { v.currentPage },
                        referrerSource = referrerSource?.trim()?.takeIf { s -> s.isNotBlank() } ?: v.referrerSource,
                        deviceType = deviceType?.trim()?.takeIf { s -> s.isNotBlank() } ?: v.deviceType,
                        locationLabel = locationLabel?.trim()?.takeIf { s -> s.isNotBlank() } ?: v.locationLabel,
                        pageViews = pageViews.coerceAtLeast(1L),
                        sessionMinutes = sessionMinutes.coerceAtLeast(0L),
                        cartItemsCount = cartItemsCount.coerceAtLeast(0L),
                        cartValueKobo = cartValueKobo.coerceAtLeast(0L),
                        status = status.name,
                        conversationId = conversationId ?: v.conversationId,
                        assignedStaffName = assignedStaffName ?: v.assignedStaffName,
                        lastSeenIso = DateFormatters.todayIso(),
                        bounced = bounced ?: resolvedBounced,
                        notes = notes?.trim()?.takeIf { s -> s.isNotBlank() } ?: v.notes,
                        updatedAt = Timestamp.now()
                    )
                }
            }
            return visitorId
        }
    }

    fun updateWebsiteVisitorLink(
        visitorId: String,
        status: VisitorStatus,
        conversationId: String? = null,
        assignedStaffName: String? = null
    ) {
        _websiteVisitors.update { list ->
            list.map { v ->
                if (v.id != visitorId) v else v.copy(
                    status = status.name,
                    conversationId = conversationId ?: v.conversationId,
                    assignedStaffName = assignedStaffName ?: v.assignedStaffName,
                    lastSeenIso = DateFormatters.todayIso(),
                    updatedAt = Timestamp.now()
                )
            }
        }
    }

    fun recordWebsiteChatTurn(
        business: Business,
        existingConversation: Conversation?,
        visitorId: String?,
        visitorName: String,
        visitorPhone: String?,
        visitorIncomingMessage: String?,
        botReplyBody: String?,
        systemNoteBody: String?,
        targetHandoverState: HandoverState,
        handoverSummary: String?,
        assignedStaff: StaffMember?,
        visitorTargetStatus: VisitorStatus
    ): String {
        val convId = existingConversation?.id ?: newId("conv")
        val cleanName = visitorName.trim().ifBlank { "Website Visitor" }.take(140)
        val cleanPhone = visitorPhone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }
        val preview = (botReplyBody ?: visitorIncomingMessage ?: systemNoteBody ?: "Website chat update").trim().take(480)
        val convStatus = if (botReplyBody != null) ConversationStatus.REPLIED else ConversationStatus.NEW

        if (existingConversation == null) {
            _conversations.update {
                it + Conversation(
                    id = convId,
                    businessId = business.id,
                    ownerId = business.ownerId,
                    memberUids = business.memberUids,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    channel = ChannelType.WEBSITE_CHAT.name,
                    status = convStatus.name,
                    handoverState = targetHandoverState.name,
                    handoverSummary = handoverSummary,
                    assignedStaffId = assignedStaff?.id,
                    assignedStaffName = assignedStaff?.name,
                    lastMessagePreview = preview,
                    unreadCount = if (targetHandoverState == HandoverState.HANDOVER_REQUESTED) 1L else 0L,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            }
        } else {
            _conversations.update { list ->
                list.map { c ->
                    if (c.id != convId) c else c.copy(
                        status = convStatus.name,
                        handoverState = targetHandoverState.name,
                        handoverSummary = handoverSummary ?: c.handoverSummary,
                        assignedStaffId = assignedStaff?.id ?: c.assignedStaffId,
                        assignedStaffName = assignedStaff?.name ?: c.assignedStaffName,
                        lastMessagePreview = preview,
                        unreadCount = if (targetHandoverState == HandoverState.HANDOVER_REQUESTED) 1L else 0L,
                        updatedAt = Timestamp.now()
                    )
                }
            }
        }

        val addedMessages = mutableListOf<ChatMessage>()
        if (!visitorIncomingMessage.isNullOrBlank()) {
            addedMessages += ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.CUSTOMER.name,
                senderName = cleanName,
                body = visitorIncomingMessage.trim(),
                channel = ChannelType.WEBSITE_CHAT.name,
                deliveryStatus = DeliveryMsgStatus.LOCAL_ENTRY.name,
                internalNote = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        if (!botReplyBody.isNullOrBlank()) {
            addedMessages += ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.AI_DRAFT.name,
                senderName = "ReplyPilot Web Bot",
                body = botReplyBody.trim(),
                channel = ChannelType.WEBSITE_CHAT.name,
                deliveryStatus = DeliveryMsgStatus.LOCAL_ENTRY.name,
                internalNote = false,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        if (!systemNoteBody.isNullOrBlank()) {
            addedMessages += ChatMessage(
                id = newId("msg"),
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                conversationId = convId,
                senderType = MessageSenderType.SYSTEM.name,
                senderName = "Handover Automation",
                body = systemNoteBody.trim(),
                channel = ChannelType.WEBSITE_CHAT.name,
                deliveryStatus = DeliveryMsgStatus.LOCAL_ENTRY.name,
                internalNote = true,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
        }
        if (addedMessages.isNotEmpty()) {
            _messages.update { it + addedMessages }
        }
        if (!visitorId.isNullOrBlank()) {
            updateWebsiteVisitorLink(
                visitorId = visitorId,
                status = visitorTargetStatus,
                conversationId = convId,
                assignedStaffName = assignedStaff?.name ?: existingConversation?.assignedStaffName
            )
        }
        return convId
    }

    fun deleteItem(subcollection: String, docId: String) {
        when (subcollection) {
            "customers" -> _customers.update { list -> list.filterNot { it.id == docId } }
            "leads" -> _leads.update { list -> list.filterNot { it.id == docId } }
            "products" -> _products.update { list -> list.filterNot { it.id == docId } }
            "riders" -> _riders.update { list -> list.filterNot { it.id == docId } }
            "followups" -> _followUps.update { list -> list.filterNot { it.id == docId } }
            "quick_replies" -> _quickReplies.update { list -> list.filterNot { it.id == docId } }
            "staff" -> _staff.update { list -> list.filterNot { it.id == docId } }
            "auto_reply_rules" -> _autoReplyRules.update { list -> list.filterNot { it.id == docId } }
            "expenses" -> _expenses.update { list -> list.filterNot { it.id == docId } }
            "leave_requests" -> _leaveRequests.update { list -> list.filterNot { it.id == docId } }
            "bookings" -> _bookings.update { list -> list.filterNot { it.id == docId } }
            "carts" -> _carts.update { list -> list.filterNot { it.id == docId } }
            "website_visitors" -> _websiteVisitors.update { list -> list.filterNot { it.id == docId } }
            "broadcast_campaigns" -> _broadcastCampaigns.update { list -> list.filterNot { it.id == docId } }
        }
    }

    fun clearAllData() {
        _businesses.value = emptyList()
        _staff.value = emptyList()
        _customers.value = emptyList()
        _conversations.value = emptyList()
        _messages.value = emptyList()
        _leads.value = emptyList()
        _products.value = emptyList()
        _stockMovements.value = emptyList()
        _orders.value = emptyList()
        _payments.value = emptyList()
        _riders.value = emptyList()
        _deliveries.value = emptyList()
        _followUps.value = emptyList()
        _quickReplies.value = emptyList()
        _bookings.value = emptyList()
        _carts.value = emptyList()
        _aiUsage.value = emptyList()
        _autoReplyRules.value = emptyList()
        _expenses.value = emptyList()
        _leaveRequests.value = emptyList()
        _websiteVisitors.value = emptyList()
        _broadcastCampaigns.value = emptyList()
        _userAccount.update {
            UserAccount(
                id = guestUid,
                userId = guestUid,
                fullName = "Local Business Owner",
                email = "Device Mode (Not synced to cloud)",
                aiPlan = AiPlan.FREE.name,
                aiCreditsUsed = 0L,
                aiCreditsLimit = AiPlan.FREE.monthlyCredits,
                aiCycleMonth = DateFormatters.currentMonthKey()
            )
        }
    }
}
