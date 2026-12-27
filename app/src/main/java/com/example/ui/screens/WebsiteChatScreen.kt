package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.WebsiteChatEngine
import com.example.data.model.Business
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.HandoverState
import com.example.data.model.MessageSenderType
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveTwoColumnGrid
import com.example.ui.components.SegmentedTabStrip
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChannelWebsite
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusPurpleContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WebsiteBotTurnResult

private enum class WebsiteChatTab(val label: String) {
    VISITORS("Live Visitors"),
    CHATS("Chats & Handover"),
    ANALYTICS("Visitor Analytics"),
    STYLER("Widget Styling")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsiteChatScreen(
    business: Business,
    visitors: List<WebsiteVisitor>,
    conversations: List<Conversation>,
    messages: List<ChatMessage>,
    staffMembers: List<StaffMember>,
    botTestState: UiState<WebsiteBotTurnResult>?,
    isExpanded: Boolean,
    onSaveVisitor: (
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
        notes: String?
    ) -> Unit,
    onDeleteVisitor: (WebsiteVisitor) -> Unit,
    onStartProactiveChat: (visitor: WebsiteVisitor, openingMessage: String) -> Unit,
    onFlagVisitorCart: (WebsiteVisitor) -> Unit,
    onConvertVisitorToLead: (WebsiteVisitor) -> Unit,
    onCreateVisitorChat: (customerName: String, phone: String?, message: String, autoAssign: Boolean) -> Unit,
    onSendReply: (Conversation, String) -> Unit,
    onTriggerHandover: (Conversation, HandoverState, String?) -> Unit,
    onUpdateStatus: (Conversation, ConversationStatus) -> Unit,
    onUpdateWidgetSettings: (Map<String, Any?>, String) -> Unit,
    onProcessVisitorMessage: (
        visitor: WebsiteVisitor?,
        customerName: String,
        customerPhone: String?,
        existingConversation: Conversation?,
        incomingMessage: String
    ) -> Unit,
    onClearBotTestState: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenOrderRecovery: () -> Unit,
    onOpenStaffLeave: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var activeTab by remember { mutableStateOf(WebsiteChatTab.VISITORS) }

    // Widget styling state
    var enabled by remember(business.id, business.widgetEnabled) { mutableStateOf(business.widgetEnabled == true) }
    var domain by remember(business.id, business.widgetAllowedDomain) { mutableStateOf(business.widgetAllowedDomain.orEmpty()) }
    var welcome by remember(business.id, business.widgetWelcomeMessage) {
        mutableStateOf(
            business.widgetWelcomeMessage
                ?: "Hello! Welcome to ${business.name}. Ask about products, prices, or dispatch!"
        )
    }
    var primaryHex by remember(business.id, business.widgetPrimaryHex, business.brandPrimaryHex) {
        mutableStateOf(business.effectiveWidgetPrimaryHex())
    }
    var position by remember(business.id, business.widgetPosition) { mutableStateOf(business.widgetPositionEnum()) }
    var themeStyle by remember(business.id, business.widgetThemeStyle) { mutableStateOf(business.widgetThemeStyleEnum()) }
    var widgetTitle by remember(business.id, business.widgetTitle, business.name) {
        mutableStateOf(business.effectiveWidgetTitle())
    }
    var launcherLabel by remember(business.id, business.widgetLauncherLabel) {
        mutableStateOf(business.widgetLauncherLabel ?: "Chat with us")
    }
    var showBranding by remember(business.id, business.widgetShowBranding) {
        mutableStateOf(business.widgetShowBranding != false)
    }
    var includeWhatsappMetaLink by remember(business.id, business.widgetIncludeWhatsappMetaLink) {
        mutableStateOf(business.widgetIncludeWhatsappMetaLink != false)
    }

    // Handover automation policy state
    var autoChatbotEnabled by remember(business.id, business.widgetAutoChatbotEnabled) {
        mutableStateOf(business.widgetAutoChatbotEnabled != false)
    }
    var handoverKeywordsInput by remember(business.id, business.widgetHandoverKeywords) {
        mutableStateOf((business.widgetHandoverKeywords ?: WebsiteChatEngine.defaultHandoverKeywords).joinToString(", "))
    }
    var vipThresholdNairaInput by remember(business.id, business.widgetHighValueThresholdKobo) {
        mutableStateOf(CurrencyFormat.koboToEditableNaira(business.widgetHighValueThresholdKobo ?: 5_000_000L))
    }
    var offlineGreeting by remember(business.id, business.widgetOfflineGreeting) {
        mutableStateOf(
            business.widgetOfflineGreeting
                ?: "Our team is away right now. Drop your WhatsApp number and we'll follow up promptly!"
        )
    }

    // Filters & selections
    var visitorSearch by remember { mutableStateOf("") }
    var visitorStatusFilter by remember { mutableStateOf<VisitorStatus?>(null) }
    var editingVisitor by remember { mutableStateOf<WebsiteVisitor?>(null) }
    var showVisitorDialog by remember { mutableStateOf(false) }

    var threadSearch by remember { mutableStateOf("") }
    var handoverFilter by remember { mutableStateOf<HandoverState?>(null) }
    var selectedThreadId by remember { mutableStateOf<String?>(null) }
    var testerVisitorId by remember { mutableStateOf<String?>(null) }
    var quickReplyText by remember { mutableStateOf("") }
    var showCaptureDialog by remember { mutableStateOf(false) }

    val webThreads = remember(conversations) {
        conversations.filter { it.channelEnum() == ChannelType.WEBSITE_CHAT }
    }
    val filteredVisitors = remember(visitors, visitorSearch, visitorStatusFilter) {
        val q = visitorSearch.trim().lowercase()
        visitors.filter { v ->
            val matchStatus = visitorStatusFilter == null || v.statusEnum() == visitorStatusFilter
            val matchQuery = q.isEmpty() ||
                v.visitorName.lowercase().contains(q) ||
                v.currentPage.lowercase().contains(q) ||
                v.locationLabel.orEmpty().lowercase().contains(q) ||
                v.sessionCode.lowercase().contains(q)
            matchStatus && matchQuery
        }
    }
    val filteredThreads = remember(webThreads, threadSearch, handoverFilter) {
        val q = threadSearch.trim().lowercase()
        webThreads.filter { conv ->
            val matchHandover = handoverFilter == null || conv.handoverEnum() == handoverFilter
            val matchText = q.isEmpty() ||
                conv.customerName.lowercase().contains(q) ||
                conv.lastMessagePreview.orEmpty().lowercase().contains(q)
            matchHandover && matchText
        }
    }
    val activeThread = remember(webThreads, selectedThreadId) {
        webThreads.firstOrNull { it.id == selectedThreadId } ?: webThreads.firstOrNull()
    }
    val openCartsCount = remember(visitors) {
        visitors.count { it.cartItemsCount > 0L || it.cartValueKobo > 0L }
    }
    val availableStaffCount = remember(staffMembers) {
        staffMembers.count { it.availabilityEnum() == StaffAvailability.AVAILABLE }
    }
    val handoverRequests = remember(webThreads) {
        webThreads.count { it.handoverEnum() == HandoverState.HANDOVER_REQUESTED }
    }
    val analyticsSummary = remember(visitors, webThreads) {
        WebsiteChatEngine.computeVisitorAnalytics(visitors, webThreads)
    }
    val widgetKey = business.widgetKey ?: "rp_live_${business.id.take(8)}"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Website Chat",
                subtitle = "Track live storefront visitors, style your website widget, and automate AI-to-staff handover",
                primaryActionLabel = "Track Visitor",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingVisitor = null
                    showVisitorDialog = true
                },
                secondaryActionLabel = "Open Full Inbox",
                onSecondaryAction = onOpenInbox
            )
        }

        item {
            Surface(
                color = StatusInfoContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Website Embed vs Live Sync: Visitor sessions, chatbot handover rules, and widget styling persist in your workspace and sync with Inbox, Order Recovery, and Leads. To receive live traffic from a public website, embed the snippet under Widget Styling & Embed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusInfo,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // KPI Row (Uniform 2-col phone / 4-col tablet)
        item {
            ResponsiveTwoColumnGrid(
                isExpanded = isExpanded,
                items = listOf(
                    { mod ->
                        KpiMetricCard(
                            label = "Live Visitors",
                            value = visitors.size.toString(),
                            hint = "${analyticsSummary.activeSessionsCount} active · ${analyticsSummary.bounceRatePct}% bounce",
                            icon = Icons.Rounded.Visibility,
                            iconTint = ChannelWebsite,
                            iconContainer = ChannelWebsite.copy(alpha = 0.14f),
                            onClick = { activeTab = WebsiteChatTab.VISITORS },
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Open Carts",
                            value = openCartsCount.toString(),
                            hint = "Eligible for recovery",
                            icon = Icons.Rounded.ShoppingCart,
                            iconTint = StatusPurple,
                            iconContainer = StatusPurpleContainer,
                            onClick = {
                                activeTab = WebsiteChatTab.VISITORS
                                visitorStatusFilter = null
                            },
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Handovers",
                            value = handoverRequests.toString(),
                            hint = "Awaiting staff reply",
                            icon = Icons.Rounded.SupportAgent,
                            iconTint = StatusWarning,
                            iconContainer = StatusWarningContainer,
                            onClick = {
                                activeTab = WebsiteChatTab.CHATS
                                handoverFilter = HandoverState.HANDOVER_REQUESTED
                            },
                            modifier = mod
                        )
                    },
                    { mod ->
                        KpiMetricCard(
                            label = "Staff Online",
                            value = availableStaffCount.toString(),
                            hint = "Available for handover",
                            icon = Icons.Rounded.CheckCircle,
                            iconTint = StatusSuccess,
                            iconContainer = StatusSuccessContainer,
                            onClick = onOpenStaffLeave,
                            modifier = mod
                        )
                    }
                )
            )
        }

        // 4-tab segmented strip
        item {
            SegmentedTabStrip(
                tabs = listOf(
                    "Live Visitors (${visitors.size})",
                    "Chats & Handover (${webThreads.size})",
                    "Visitor Analytics",
                    "Widget Styling"
                ),
                selectedIndex = activeTab.ordinal,
                onSelect = { idx -> activeTab = WebsiteChatTab.entries[idx] },
                testTags = listOf(
                    "website_tab_visitors",
                    "website_tab_chats",
                    "website_tab_analytics",
                    "website_tab_styler"
                )
            )
        }

        when (activeTab) {
            WebsiteChatTab.VISITORS -> {
                item {
                    OutlinedTextField(
                        value = visitorSearch,
                        onValueChange = { visitorSearch = it },
                        placeholder = { Text("Search visitors by name, page path, city, or session ID...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("website_visitor_search_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = visitorStatusFilter == null,
                            onClick = { visitorStatusFilter = null },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text("All (${visitors.size})") }
                        )
                        VisitorStatus.entries.forEach { st ->
                            FilterChip(
                                selected = visitorStatusFilter == st,
                                onClick = { visitorStatusFilter = if (visitorStatusFilter == st) null else st },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                label = { Text(st.label) }
                            )
                        }
                    }
                }

                if (filteredVisitors.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Visibility,
                            title = "No tracked storefront visitors",
                            message = "Log a live visitor session to test proactive outreach, cart recovery handoffs, and automated chatbot escalation.",
                            actionLabel = "Track Visitor",
                            onAction = {
                                editingVisitor = null
                                showVisitorDialog = true
                            }
                        )
                    }
                } else {
                    items(filteredVisitors, key = { it.id }) { visitor ->
                        val linkedConv = WebsiteChatEngine.resolveVisitorConversation(visitor, webThreads)
                        VisitorTrackingCard(
                            visitor = visitor,
                            currency = business.currency,
                            hasLinkedThread = linkedConv != null,
                            onProactiveChatOrOpen = {
                                if (linkedConv != null) {
                                    selectedThreadId = linkedConv.id
                                    activeTab = WebsiteChatTab.CHATS
                                } else {
                                    onStartProactiveChat(visitor, welcome)
                                    activeTab = WebsiteChatTab.CHATS
                                }
                            },
                            onSimulateBot = {
                                testerVisitorId = visitor.id
                                activeTab = WebsiteChatTab.CHATS
                            },
                            onRecoverCart = { onFlagVisitorCart(visitor) },
                            onOpenOrderRecovery = onOpenOrderRecovery,
                            onConvertToLead = { onConvertVisitorToLead(visitor) },
                            onEdit = {
                                editingVisitor = visitor
                                showVisitorDialog = true
                            },
                            onDelete = { onDeleteVisitor(visitor) }
                        )
                    }
                }
            }

            WebsiteChatTab.CHATS -> {
                item {
                    HandoverPolicyCard(
                        currency = business.currency,
                        autoChatbotEnabled = autoChatbotEnabled,
                        onAutoChatbotChange = { autoChatbotEnabled = it },
                        keywordsInput = handoverKeywordsInput,
                        onKeywordsChange = { handoverKeywordsInput = it },
                        vipThresholdNaira = vipThresholdNairaInput,
                        onVipThresholdChange = { vipThresholdNairaInput = it },
                        offlineGreeting = offlineGreeting,
                        onOfflineGreetingChange = { offlineGreeting = it },
                        availableStaffCount = availableStaffCount,
                        onOpenStaffLeave = onOpenStaffLeave,
                        onSavePolicy = {
                            onUpdateWidgetSettings(
                                mapOf(
                                    "widgetAutoChatbotEnabled" to autoChatbotEnabled,
                                    "widgetHandoverKeywords" to WebsiteChatEngine.parseKeywordsInput(handoverKeywordsInput),
                                    "widgetHighValueThresholdKobo" to CurrencyFormat.parseNairaInputToKobo(vipThresholdNairaInput),
                                    "widgetOfflineGreeting" to offlineGreeting.trim().ifBlank { null }
                                ),
                                "Automated chatbot handover rules saved."
                            )
                        }
                    )
                }

                item {
                    ChatbotHandoverTesterCard(
                        business = business,
                        visitors = visitors,
                        selectedVisitorId = testerVisitorId,
                        onSelectVisitorId = { testerVisitorId = it },
                        botTestState = botTestState,
                        onRunBotTurn = { visitor, name, phone, msg ->
                            val existingConv = visitor?.let { WebsiteChatEngine.resolveVisitorConversation(it, webThreads) }
                            onProcessVisitorMessage(visitor, name, phone, existingConv, msg)
                        },
                        onClearTestState = onClearBotTestState,
                        onJumpToThread = { convId -> selectedThreadId = convId }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Website Conversations (${filteredThreads.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { showCaptureDialog = true },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Capture Thread")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = threadSearch,
                        onValueChange = { threadSearch = it },
                        placeholder = { Text("Search website visitors or enquiry text...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("website_chat_search_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = handoverFilter == null,
                            onClick = { handoverFilter = null },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text("All (${webThreads.size})") }
                        )
                        HandoverState.entries.forEach { state ->
                            FilterChip(
                                selected = handoverFilter == state,
                                onClick = { handoverFilter = if (handoverFilter == state) null else state },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                label = { Text(state.label) }
                            )
                        }
                    }
                }

                if (filteredThreads.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Language,
                            title = "No website chat conversations",
                            message = "Run a chatbot turn above, start proactive outreach from Live Visitors, or capture a new web enquiry.",
                            actionLabel = "Capture Visitor Chat",
                            onAction = { showCaptureDialog = true }
                        )
                    }
                } else {
                    items(filteredThreads, key = { it.id }) { conv ->
                        val isSelected = activeThread?.id == conv.id
                        val threadMessages = messages.filter { it.conversationId == conv.id }
                        WebsiteThreadCard(
                            conv = conv,
                            isSelected = isSelected,
                            threadMessages = threadMessages,
                            quickReplyText = if (isSelected) quickReplyText else "",
                            onQuickReplyChange = { quickReplyText = it },
                            onSelect = { selectedThreadId = conv.id },
                            onSendReply = {
                                if (quickReplyText.isNotBlank()) {
                                    onSendReply(conv, quickReplyText.trim())
                                    quickReplyText = ""
                                }
                            },
                            onAssignStaffHandover = {
                                onTriggerHandover(conv, HandoverState.HUMAN_ACTIVE, "Staff took over website chat")
                            },
                            onMarkResolved = {
                                onTriggerHandover(conv, HandoverState.RESOLVED, "Resolved from Website Chat")
                                onUpdateStatus(conv, ConversationStatus.CLOSED)
                            },
                            onOpenInbox = onOpenInbox
                        )
                    }
                }
            }

            WebsiteChatTab.ANALYTICS -> {
                item {
                    val resolvedThreadsCount = webThreads.count {
                        it.handoverEnum() == HandoverState.RESOLVED || it.statusEnum() == ConversationStatus.CLOSED
                    }
                    WebsiteChatAnalyticsPanel(
                        business = business,
                        summary = analyticsSummary,
                        webThreadsTotal = webThreads.size,
                        webThreadsResolved = resolvedThreadsCount,
                        isExpanded = isExpanded,
                        onTrackVisitorClick = {
                            editingVisitor = null
                            showVisitorDialog = true
                        },
                        onFilterActiveVisitors = {
                            activeTab = WebsiteChatTab.VISITORS
                            visitorStatusFilter = null
                        },
                        onOpenCarts = onOpenOrderRecovery
                    )
                }
            }

            WebsiteChatTab.STYLER -> {
                item {
                    WebsiteWidgetStylerSection(
                        business = business,
                        isExpanded = isExpanded,
                        enabled = enabled,
                        onEnabledChange = { enabled = it },
                        domain = domain,
                        onDomainChange = { domain = it },
                        welcome = welcome,
                        onWelcomeChange = { welcome = it },
                        offlineGreeting = offlineGreeting,
                        primaryHex = primaryHex,
                        onPrimaryHexChange = { primaryHex = it },
                        position = position,
                        onPositionChange = { position = it },
                        themeStyle = themeStyle,
                        onThemeStyleChange = { themeStyle = it },
                        widgetTitle = widgetTitle,
                        onWidgetTitleChange = { widgetTitle = it },
                        launcherLabel = launcherLabel,
                        onLauncherLabelChange = { launcherLabel = it },
                        showBranding = showBranding,
                        onShowBrandingChange = { showBranding = it },
                        includeWhatsappMetaLink = includeWhatsappMetaLink,
                        onIncludeWhatsappMetaLinkChange = { includeWhatsappMetaLink = it },
                        onSaveWidgetConfig = {
                            onUpdateWidgetSettings(
                                mapOf(
                                    "widgetEnabled" to enabled,
                                    "widgetAllowedDomain" to domain.trim().ifBlank { null },
                                    "widgetWelcomeMessage" to welcome.trim().ifBlank { null },
                                    "widgetKey" to widgetKey,
                                    "widgetPrimaryHex" to primaryHex.trim().ifBlank { null },
                                    "widgetPosition" to position.name,
                                    "widgetThemeStyle" to themeStyle.name,
                                    "widgetTitle" to widgetTitle.trim().ifBlank { null },
                                    "widgetLauncherLabel" to launcherLabel.trim().ifBlank { null },
                                    "widgetShowBranding" to showBranding,
                                    "widgetIncludeWhatsappMetaLink" to includeWhatsappMetaLink
                                ),
                                "Website widget styling and configuration saved."
                            )
                        }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showVisitorDialog) {
        TrackVisitorDialog(
            initialVisitor = editingVisitor,
            currencySymbol = business.currency,
            onDismiss = { showVisitorDialog = false },
            onSave = { id, vName, code, phone, page, ref, dev, loc, views, mins, cartItems, cartKobo, status, notes ->
                onSaveVisitor(id, vName, code, phone, page, ref, dev, loc, views, mins, cartItems, cartKobo, status, notes)
                showVisitorDialog = false
            }
        )
    }

    if (showCaptureDialog) {
        CaptureVisitorChatDialog(
            onDismiss = { showCaptureDialog = false },
            onSave = { name, phone, msg, autoAssign ->
                onCreateVisitorChat(name, phone, msg, autoAssign)
                showCaptureDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisitorTrackingCard(
    visitor: WebsiteVisitor,
    currency: String,
    hasLinkedThread: Boolean,
    onProactiveChatOrOpen: () -> Unit,
    onSimulateBot: () -> Unit,
    onRecoverCart: () -> Unit,
    onOpenOrderRecovery: () -> Unit,
    onConvertToLead: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val (pillBg, pillFg) = when (visitor.statusEnum()) {
        VisitorStatus.HANDED_OVER -> StatusWarningContainer to StatusWarning
        VisitorStatus.CHATTING -> StatusSuccessContainer to StatusSuccess
        VisitorStatus.CONVERTED -> StatusPurpleContainer to StatusPurple
        VisitorStatus.IDLE -> StatusInfoContainer to StatusInfo
        VisitorStatus.BROWSING -> tokens.accentSoft to tokens.onAccentSoft
    }

    ReplyPilotCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("website_visitor_card_${visitor.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(visitor.visitorName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = listOfNotNull(
                        visitor.sessionCode.takeIf { it.isNotBlank() },
                        visitor.locationLabel,
                        visitor.deviceType,
                        visitor.referrerSource
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
            }
            StatusPill(label = visitor.statusEnum().label, containerColor = pillBg, contentColor = pillFg)
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                label = "Viewing: ${visitor.currentPage}",
                containerColor = tokens.subtleSurface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
            StatusPill(
                label = "${visitor.pageViews} views · ${visitor.sessionMinutes}m",
                containerColor = tokens.subtleSurface,
                contentColor = tokens.mutedText
            )
            if (visitor.cartItemsCount > 0L || visitor.cartValueKobo > 0L) {
                StatusPill(
                    label = "Cart: ${visitor.cartItemsCount} item(s) · ${CurrencyFormat.formatNaira(visitor.cartValueKobo, currency)}",
                    containerColor = StatusWarningContainer,
                    contentColor = StatusWarning
                )
            }
            if (!visitor.assignedStaffName.isNullOrBlank()) {
                StatusPill(
                    label = "Staff: ${visitor.assignedStaffName}",
                    containerColor = StatusInfoContainer,
                    contentColor = StatusInfo
                )
            }
        }

        if (!visitor.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(visitor.notes, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onProactiveChatOrOpen,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("visitor_proactive_chat_${visitor.id}")
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hasLinkedThread) "Open Thread" else "Proactive Chat")
            }
            OutlinedButton(
                onClick = onSimulateBot,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("visitor_simulate_bot_${visitor.id}")
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Simulate Bot")
            }
            if (visitor.cartValueKobo > 0L || visitor.cartItemsCount > 0L) {
                OutlinedButton(
                    onClick = onRecoverCart,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("visitor_recover_cart_${visitor.id}")
                ) {
                    Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recover Cart")
                }
            }
            OutlinedButton(
                onClick = onConvertToLead,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("visitor_create_lead_${visitor.id}")
            ) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Create Lead")
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("visitor_edit_${visitor.id}")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit visitor ${visitor.visitorName}")
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("visitor_delete_${visitor.id}")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "Delete visitor ${visitor.visitorName}", tint = StatusDanger)
            }
            if (visitor.cartValueKobo > 0L) {
                TextButton(
                    onClick = onOpenOrderRecovery,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) { Text("Order Recovery →") }
            }
        }
    }
}

@Composable
private fun HandoverPolicyCard(
    currency: String,
    autoChatbotEnabled: Boolean,
    onAutoChatbotChange: (Boolean) -> Unit,
    keywordsInput: String,
    onKeywordsChange: (String) -> Unit,
    vipThresholdNaira: String,
    onVipThresholdChange: (String) -> Unit,
    offlineGreeting: String,
    onOfflineGreetingChange: (String) -> Unit,
    availableStaffCount: Int,
    onOpenStaffLeave: () -> Unit,
    onSavePolicy: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("website_handover_policy_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "Automated Chatbot & Handover Rules",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (autoChatbotEnabled) {
                            "AI greets visitors first and auto-hands over on escalation cues"
                        } else {
                            "Chatbot paused — all new chats route straight to staff queue"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            Switch(
                checked = autoChatbotEnabled,
                onCheckedChange = onAutoChatbotChange,
                modifier = Modifier.testTag("website_auto_chatbot_switch")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = keywordsInput,
            onValueChange = onKeywordsChange,
            label = { Text("Escalation Trigger Keywords (comma-separated)") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_handover_keywords_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = vipThresholdNaira,
            onValueChange = { vipThresholdNaira -> onVipThresholdChange(vipThresholdNaira.filter { ch -> ch.isDigit() || ch == ',' }) },
            label = { Text("VIP Cart Handover Threshold ($currency) — escalates bulk/discount enquiries") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_vip_threshold_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = offlineGreeting,
            onValueChange = onOfflineGreetingChange,
            label = { Text("Offline / Queue Handover Greeting") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("widget_offline_greeting_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$availableStaffCount AVAILABLE staff eligible for load-balanced routing",
                style = MaterialTheme.typography.labelMedium,
                color = if (availableStaffCount > 0) StatusSuccess else StatusWarning,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onOpenStaffLeave,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Staff Status")
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onSavePolicy,
            shape = CircleShape,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("save_handover_policy_button")
        ) {
            Text("Save Handover Policy")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WebsiteThreadCard(
    conv: Conversation,
    isSelected: Boolean,
    threadMessages: List<ChatMessage>,
    quickReplyText: String,
    onQuickReplyChange: (String) -> Unit,
    onSelect: () -> Unit,
    onSendReply: () -> Unit,
    onAssignStaffHandover: () -> Unit,
    onMarkResolved: () -> Unit,
    onOpenInbox: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth().testTag("website_thread_card_${conv.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(conv.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = listOfNotNull(conv.customerPhone, conv.assignedStaffName?.let { "Assigned: $it" })
                        .joinToString(" · ")
                        .ifBlank { "Unassigned visitor" },
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
            }
            StatusPill(
                label = conv.handoverEnum().label,
                containerColor = if (conv.handoverEnum() == HandoverState.HANDOVER_REQUESTED) StatusWarningContainer else tokens.accentSoft,
                contentColor = if (conv.handoverEnum() == HandoverState.HANDOVER_REQUESTED) StatusWarning else tokens.onAccentSoft
            )
        }
        if (!conv.handoverSummary.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = tokens.subtleSurface,
                border = BorderStroke(1.dp, tokens.cardBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = conv.handoverSummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = conv.lastMessagePreview ?: "New visitor chat started",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (conv.handoverEnum() != HandoverState.HUMAN_ACTIVE) {
                OutlinedButton(
                    onClick = onAssignStaffHandover,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Assign Staff Handover")
                }
            }
            if (conv.handoverEnum() != HandoverState.RESOLVED) {
                OutlinedButton(
                    onClick = onMarkResolved,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Mark Resolved")
                }
            }
            TextButton(
                onClick = onOpenInbox,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("View in Inbox")
            }
        }

        if (isSelected) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            threadMessages.takeLast(6).forEach { msg ->
                val sender = msg.senderEnum()
                val bubbleColor = when (sender) {
                    MessageSenderType.CUSTOMER -> tokens.subtleSurface
                    MessageSenderType.AI_DRAFT -> StatusInfoContainer
                    MessageSenderType.SYSTEM -> StatusWarningContainer
                    MessageSenderType.STAFF -> tokens.accentSoft
                }
                val senderLabel = when (sender) {
                    MessageSenderType.CUSTOMER -> conv.customerName
                    MessageSenderType.SYSTEM -> "Handover Log"
                    else -> msg.senderName ?: "Staff"
                }
                Surface(
                    color = bubbleColor,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        text = "$senderLabel: ${msg.body}",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickReplyText,
                    onValueChange = onQuickReplyChange,
                    placeholder = { Text("Reply to ${conv.customerName}...") },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).testTag("website_reply_input_${conv.id}")
                )
                Button(
                    onClick = onSendReply,
                    enabled = quickReplyText.isNotBlank(),
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("website_reply_send_${conv.id}")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                }
            }
        }
    }
}

@Composable
private fun CaptureVisitorChatDialog(
    onDismiss: () -> Unit,
    onSave: (String, String?, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var message by remember { mutableStateOf("") }
    var autoAssign by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Capture Website Visitor Chat", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Visitor Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("WhatsApp / Phone") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Visitor Message / Question *") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = autoAssign, onCheckedChange = { autoAssign = it })
                    Text("Auto-assign to available staff", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), phone.trim().ifBlank { null }, message.trim(), autoAssign) },
                enabled = name.isNotBlank() && message.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Create Web Thread")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
