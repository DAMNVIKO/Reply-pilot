package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DateFormatters
import com.example.core.WhatsAppCloudClient
import com.example.data.model.Business
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.Customer
import com.example.data.model.DeliveryMsgStatus
import com.example.data.model.HandoverState
import com.example.data.model.MessageSenderType
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.PaymentMethod
import com.example.data.model.Product
import com.example.data.model.QuickReply
import com.example.data.model.StaffMember
import com.example.data.repository.InboxOrderExtraction
import com.example.data.repository.ReceiptVerificationResult
import com.example.ui.viewmodel.InboxCreatedOrderOutcome
import com.example.ui.viewmodel.UiState
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ChannelTag
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LocalShellChromeController
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChannelInstagram
import com.example.ui.theme.ChannelTikTok
import com.example.ui.theme.ChannelWebsite
import com.example.ui.theme.ChannelWhatsApp
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InboxScreen(
    business: Business,
    conversations: List<Conversation>,
    messages: List<ChatMessage>,
    customers: List<Customer>,
    quickReplies: List<QuickReply>,
    staffMembers: List<StaffMember>,
    pendingDraft: String?,
    isExpanded: Boolean,
    onConsumeDraft: () -> String?,
    onCreateConversation: (String, String?, ChannelType, String, Boolean) -> Unit,
    onSendMessage: (Conversation, String, Boolean) -> Unit,
    onUpdateStatus: (Conversation, ConversationStatus) -> Unit,
    onTriggerHandover: (Conversation, HandoverState, String?) -> Unit,
    onOpenAiDrafter: (Conversation) -> Unit,
    onOpenAutoReplyRules: () -> Unit = {},
    onOpenWebsiteChat: () -> Unit = {},
    products: List<Product> = emptyList(),
    orderExtractState: UiState<InboxOrderExtraction>? = null,
    createdOrderOutcome: InboxCreatedOrderOutcome? = null,
    isSavingOrder: Boolean = false,
    onExtractOrderFromConversation: (Conversation) -> Unit = {},
    onCreateOrderFromInbox: (
        conversation: Conversation,
        customerName: String,
        customerPhone: String,
        lineItems: List<OrderLineItem>,
        discountKobo: Long,
        deliveryFeeKobo: Long,
        paymentMethod: PaymentMethod,
        deliveryAddress: String?,
        deliveryState: String?,
        notes: String?
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onClearInboxOrderStates: () -> Unit = {},
    orders: List<Order> = emptyList(),
    receiptVerifyState: UiState<ReceiptVerificationResult>? = null,
    onVerifyReceiptUri: (android.net.Uri, Order?) -> Unit = { _, _ -> },
    onConfirmVerifiedReceipt: (Order, Long, PaymentMethod, String?, Boolean, Conversation) -> Unit = { _, _, _, _, _, _ -> },
    onClearReceiptVerifyState: () -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val adaptive = LocalAdaptiveLayout.current
    val setShellChromeHidden = LocalShellChromeController.current
    val cloudApiReady = remember(business, context) {
        WhatsAppCloudClient.isCloudApiReady(context, business)
    }

    var searchQuery by remember { mutableStateOf("") }
    var channelFilter by remember { mutableStateOf<ChannelType?>(null) }
    var selectedConvId by remember { mutableStateOf<String?>(null) }
    var showNewConvDialog by remember { mutableStateOf(false) }
    var orderModalConv by remember { mutableStateOf<Conversation?>(null) }
    var receiptModalConv by remember { mutableStateOf<Conversation?>(null) }
    var localOrderReplyDraft by remember { mutableStateOf<String?>(null) }

    val filtered = remember(conversations, searchQuery, channelFilter) {
        conversations.filter { conv ->
            val matchChan = channelFilter == null || conv.channelEnum() == channelFilter
            val q = searchQuery.trim().lowercase()
            val matchText = q.isEmpty() ||
                conv.customerName.lowercase().contains(q) ||
                conv.lastMessagePreview.orEmpty().lowercase().contains(q) ||
                conv.customerPhone.orEmpty().contains(q)
            matchChan && matchText
        }
    }

    val selectedConv = remember(conversations, selectedConvId) {
        conversations.firstOrNull { it.id == selectedConvId }
    }
    val useSplitPane = adaptive.supportsMultiColumn || isExpanded
    val isMobileFullScreenChat = !useSplitPane && selectedConv != null

    DisposableEffect(isMobileFullScreenChat) {
        setShellChromeHidden(isMobileFullScreenChat)
        onDispose { setShellChromeHidden(false) }
    }

    if (isMobileFullScreenChat) {
        BackHandler { selectedConvId = null }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                horizontal = when {
                    isMobileFullScreenChat -> 0.dp
                    adaptive.isExpanded || isExpanded -> 28.dp
                    adaptive.isMedium -> 20.dp
                    else -> 16.dp
                }
            )
    ) {
        if (useSplitPane || selectedConv == null) {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Inbox",
                subtitle = "WhatsApp, Instagram, TikTok, and Website Chat threads",
                primaryActionLabel = "New Enquiry",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = { showNewConvDialog = true },
                secondaryActionLabel = "Website Chat",
                onSecondaryAction = onOpenWebsiteChat
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Live WhatsApp Cloud API Status Notice
            Surface(
                color = if (cloudApiReady) StatusSuccessContainer else StatusInfoContainer,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.85.dp, (if (cloudApiReady) StatusSuccess else StatusInfo).copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (cloudApiReady) {
                        "Live WhatsApp Cloud API Active — replies dispatch directly via Meta Graph API (with WhatsApp app fallback)."
                    } else {
                        "WhatsApp replies save locally and open pre-filled in WhatsApp app. Add your Meta Cloud API token in Settings for silent direct dispatch."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (cloudApiReady) StatusSuccess else StatusInfo,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenAutoReplyRules,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("inbox_open_auto_reply_rules_button")
            ) {
                Icon(Icons.Rounded.Quickreply, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage WhatsApp AI Auto-Reply Rules", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search customer name, phone, or message...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedBorderColor = tokens.primaryBrand,
                    unfocusedBorderColor = tokens.cardBorder.copy(alpha = 0.7f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("inbox_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = channelFilter == null,
                    onClick = { channelFilter = null },
                    shape = CircleShape,
                    label = { Text("All Channels") }
                )
                ChannelType.entries.forEach { ch ->
                    FilterChip(
                        selected = channelFilter == ch,
                        onClick = { channelFilter = if (channelFilter == ch) null else ch },
                        shape = CircleShape,
                        label = { Text(ch.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (useSplitPane) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.weight(if (adaptive.isMedium) 0.43f else 0.38f).fillMaxHeight()) {
                    ConversationListPane(
                        conversations = filtered,
                        selectedId = selectedConvId,
                        onSelect = { selectedConvId = it },
                        onNew = { showNewConvDialog = true }
                    )
                }
                Box(modifier = Modifier.weight(if (adaptive.isMedium) 0.57f else 0.62f).fillMaxHeight()) {
                    if (selectedConv != null) {
                        ConversationDetailPane(
                            conversation = selectedConv,
                            messages = messages.filter { it.conversationId == selectedConv.id },
                            customer = customers.firstOrNull { it.id == selectedConv.customerId },
                            quickReplies = quickReplies,
                            pendingDraft = localOrderReplyDraft ?: pendingDraft,
                            isFullScreenMobile = false,
                            onBack = {},
                            onConsumeDraft = {
                                val local = localOrderReplyDraft
                                if (!local.isNullOrBlank()) {
                                    localOrderReplyDraft = null
                                    local
                                } else {
                                    onConsumeDraft()
                                }
                            },
                            onSendMessage = onSendMessage,
                            onUpdateStatus = onUpdateStatus,
                            onTriggerHandover = onTriggerHandover,
                            onOpenAiDrafter = onOpenAiDrafter,
                            onOpenAiOrder = { conv ->
                                onClearInboxOrderStates()
                                orderModalConv = conv
                                onExtractOrderFromConversation(conv)
                            },
                            onOpenVerifyReceipt = { conv ->
                                onClearReceiptVerifyState()
                                receiptModalConv = conv
                            }
                        )
                    } else {
                        EmptyStatePanel(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = "Select a conversation",
                            message = "Choose a thread on the left to read history, assign staff, or send a reply."
                        )
                    }
                }
            }
        } else {
            if (selectedConv != null) {
                ConversationDetailPane(
                    conversation = selectedConv,
                    messages = messages.filter { it.conversationId == selectedConv.id },
                    customer = customers.firstOrNull { it.id == selectedConv.customerId },
                    quickReplies = quickReplies,
                    pendingDraft = localOrderReplyDraft ?: pendingDraft,
                    isFullScreenMobile = true,
                    onBack = { selectedConvId = null },
                    onConsumeDraft = {
                        val local = localOrderReplyDraft
                        if (!local.isNullOrBlank()) {
                            localOrderReplyDraft = null
                            local
                        } else {
                            onConsumeDraft()
                        }
                    },
                    onSendMessage = onSendMessage,
                    onUpdateStatus = onUpdateStatus,
                    onTriggerHandover = onTriggerHandover,
                    onOpenAiDrafter = onOpenAiDrafter,
                    onOpenAiOrder = { conv ->
                        onClearInboxOrderStates()
                        orderModalConv = conv
                        onExtractOrderFromConversation(conv)
                    },
                    onOpenVerifyReceipt = { conv ->
                        onClearReceiptVerifyState()
                        receiptModalConv = conv
                    }
                )
            } else {
                ConversationListPane(
                    conversations = filtered,
                    selectedId = null,
                    onSelect = { selectedConvId = it },
                    onNew = { showNewConvDialog = true }
                )
            }
        }
    }

    if (showNewConvDialog) {
        NewConversationDialog(
            staffAvailableCount = staffMembers.size,
            onDismiss = { showNewConvDialog = false },
            onCreate = { name, phone, ch, msg, autoAssign ->
                onCreateConversation(name, phone, ch, msg, autoAssign)
                showNewConvDialog = false
            }
        )
    }

    orderModalConv?.let { conv ->
        InboxAiOrderDialog(
            business = business,
            conversation = conv,
            products = products,
            extractState = orderExtractState,
            createdOutcome = createdOrderOutcome,
            isSavingOrder = isSavingOrder,
            onDismiss = {
                onClearInboxOrderStates()
                orderModalConv = null
            },
            onRetryExtract = { onExtractOrderFromConversation(conv) },
            onCreateOrder = { cName, cPhone, items, discountKobo, deliveryFeeKobo, method, address, state, notes ->
                onCreateOrderFromInbox(
                    conv,
                    cName,
                    cPhone,
                    items,
                    discountKobo,
                    deliveryFeeKobo,
                    method,
                    address,
                    state,
                    notes
                )
            },
            onInsertMessageIntoReply = { msg ->
                localOrderReplyDraft = msg
                onClearInboxOrderStates()
                orderModalConv = null
            }
        )
    }

    receiptModalConv?.let { conv ->
        InboxReceiptVerifyDialog(
            business = business,
            conversation = conv,
            orders = orders,
            receiptVerifyState = receiptVerifyState,
            onPickReceiptUri = onVerifyReceiptUri,
            onClearState = onClearReceiptVerifyState,
            onConfirmPayment = { order, amountKobo, method, ref, notify ->
                onConfirmVerifiedReceipt(order, amountKobo, method, ref, notify, conv)
            },
            onDismiss = {
                onClearReceiptVerifyState()
                receiptModalConv = null
            }
        )
    }
}

@Composable
private fun ConversationListPane(
    conversations: List<Conversation>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onNew: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    if (conversations.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Rounded.ChatBubbleOutline,
            title = "No conversations yet",
            message = "Record an incoming WhatsApp, Instagram, TikTok, or Website Chat enquiry to start managing replies.",
            actionLabel = "Add Conversation",
            onAction = onNew
        )
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(conversations, key = { it.id }) { conv ->
            val selected = conv.id == selectedId
            val isNew = conv.statusEnum() == ConversationStatus.NEW || conv.unreadCount > 0L
            val initials = conv.customerName.trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { "C" }
            val avatarTint = when (conv.channelEnum()) {
                ChannelType.WHATSAPP -> ChannelWhatsApp
                ChannelType.INSTAGRAM -> ChannelInstagram
                ChannelType.TIKTOK -> ChannelTikTok
                ChannelType.WEBSITE_CHAT -> ChannelWebsite
            }
            ReplyPilotCard(
                onClick = { onSelect(conv.id) },
                accentStripColor = if (selected || isNew) avatarTint else null,
                borderColor = when {
                    selected -> tokens.primaryBrand
                    isNew -> tokens.primaryBrand.copy(alpha = 0.45f)
                    else -> tokens.cardBorder
                },
                containerColor = if (selected) tokens.accentSoft.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surfaceContainerLowest,
                contentPadding = PaddingValues(15.dp),
                modifier = Modifier.fillMaxWidth().testTag("conv_card_${conv.id}")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.size(46.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(avatarTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = avatarTint
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(avatarTint)
                                .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = conv.customerName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (selected || isNew) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isNew) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(tokens.primaryBrand)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            ChannelTag(channel = conv.channelEnum())
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = conv.lastMessagePreview ?: "No messages yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isNew) MaterialTheme.colorScheme.onSurface else tokens.mutedText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    label = conv.statusEnum().label,
                                    containerColor = tokens.accentSoft,
                                    contentColor = tokens.primaryBrand
                                )
                                StatusPill(
                                    label = conv.handoverEnum().label,
                                    containerColor = if (conv.handoverEnum() == HandoverState.HANDOVER_REQUESTED) StatusWarningContainer else tokens.subtleSurface,
                                    contentColor = if (conv.handoverEnum() == HandoverState.HANDOVER_REQUESTED) StatusWarning else tokens.mutedText
                                )
                            }
                            if (!conv.assignedStaffName.isNullOrBlank()) {
                                Text(
                                    text = conv.assignedStaffName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConversationDetailPane(
    conversation: Conversation,
    messages: List<ChatMessage>,
    customer: Customer?,
    quickReplies: List<QuickReply>,
    pendingDraft: String?,
    isFullScreenMobile: Boolean,
    onBack: () -> Unit,
    onConsumeDraft: () -> String?,
    onSendMessage: (Conversation, String, Boolean) -> Unit,
    onUpdateStatus: (Conversation, ConversationStatus) -> Unit,
    onTriggerHandover: (Conversation, HandoverState, String?) -> Unit,
    onOpenAiDrafter: (Conversation) -> Unit,
    onOpenAiOrder: (Conversation) -> Unit,
    onOpenVerifyReceipt: (Conversation) -> Unit = {}
) {
    val tokens = LocalBrandTokens.current
    var composerText by remember(conversation.id) { mutableStateOf("") }
    var internalNote by remember(conversation.id) { mutableStateOf(false) }
    var showQuickReplies by remember { mutableStateOf(false) }
    var showStatusMenu by remember { mutableStateOf(false) }

    LaunchedEffect(pendingDraft, conversation.id) {
        if (!pendingDraft.isNullOrBlank()) {
            onConsumeDraft()?.let { composerText = it }
        }
    }

    val initials = conversation.customerName.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "C" }
    val channelTint = when (conversation.channelEnum()) {
        ChannelType.WHATSAPP -> ChannelWhatsApp
        ChannelType.INSTAGRAM -> ChannelInstagram
        ChannelType.TIKTOK -> ChannelTikTok
        ChannelType.WEBSITE_CHAT -> ChannelWebsite
    }

    val detailInner: @Composable ColumnScope.() -> Unit = {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = if (isFullScreenMobile) 2.dp else 0.dp,
            shadowElevation = if (isFullScreenMobile) 2.dp else 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (isFullScreenMobile) it.statusBarsPadding() else it }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isFullScreenMobile) 10.dp else 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFullScreenMobile) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("inbox_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Inbox")
                        }
                    }
                    Box(modifier = Modifier.size(44.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(channelTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = channelTint
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(channelTint)
                                .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${conversation.channelEnum().label} · ${conversation.customerPhone ?: customer?.phone ?: "Verified contact"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box {
                        OutlinedButton(
                            onClick = { showStatusMenu = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(conversation.statusEnum().label, style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(expanded = showStatusMenu, onDismissRequest = { showStatusMenu = false }) {
                            ConversationStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.label) },
                                    onClick = {
                                        showStatusMenu = false
                                        onUpdateStatus(conversation, st)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Handover State Machine & 1-Tap AI Order Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onOpenAiOrder(conversation) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inbox_ai_create_order_button")
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Order", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onOpenVerifyReceipt(conversation) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inbox_verify_receipt_button")
                    ) {
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Verify Receipt", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onOpenAiDrafter(conversation) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("AI Draft", style = MaterialTheme.typography.labelMedium)
                    }
                    StatusPill(
                        label = conversation.handoverEnum().label,
                        containerColor = if (conversation.handoverEnum() == HandoverState.HUMAN_ACTIVE) StatusSuccessContainer else StatusInfoContainer,
                        contentColor = if (conversation.handoverEnum() == HandoverState.HUMAN_ACTIVE) StatusSuccess else StatusInfo
                    )
                    TextButton(
                        onClick = {
                            val next = when (conversation.handoverEnum()) {
                                HandoverState.AI_ASSISTED -> HandoverState.HANDOVER_REQUESTED
                                HandoverState.HANDOVER_REQUESTED -> HandoverState.HUMAN_ACTIVE
                                HandoverState.HUMAN_ACTIVE -> HandoverState.RESOLVED
                                HandoverState.RESOLVED -> HandoverState.AI_ASSISTED
                            }
                            onTriggerHandover(conversation, next, "Handover transitioned by staff")
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            when (conversation.handoverEnum()) {
                                HandoverState.AI_ASSISTED -> "Request Handover"
                                HandoverState.HANDOVER_REQUESTED -> "Accept Handover"
                                HandoverState.HUMAN_ACTIVE -> "Mark Resolved"
                                HandoverState.RESOLVED -> "Reopen AI"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))

        // WhatsApp-inspired Chat Canvas with subtle wallpaper dots & asymmetric bubbles
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(tokens.chatCanvas)
                .drawBehind {
                    val step = 34.dp.toPx()
                    val dotRadius = 1.6.dp.toPx()
                    val patternColor = tokens.chatCanvasPattern.copy(alpha = 0.55f)
                    var y = step / 2f
                    var rowIdx = 0
                    while (y < size.height) {
                        var x = if (rowIdx % 2 == 0) step / 2f else step
                        while (x < size.width) {
                            drawCircle(
                                color = patternColor,
                                radius = dotRadius,
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        y += step
                        rowIdx++
                    }
                }
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isFullScreenMobile) 12.dp else 16.dp)
                    .testTag("inbox_messages_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.5.dp, tokens.cardBorder.copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = tokens.mutedText,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${conversation.channelEnum().label} chat · AI orders & drafts enabled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText
                                )
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isCustomer = msg.senderEnum() == MessageSenderType.CUSTOMER
                    val bg = when {
                        msg.internalNote -> tokens.chatBubbleNote
                        isCustomer -> tokens.chatBubbleIncoming
                        else -> tokens.chatBubbleOutgoing
                    }
                    val bubbleShape = when {
                        msg.internalNote -> RoundedCornerShape(18.dp)
                        isCustomer -> RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
                        else -> RoundedCornerShape(topStart = 20.dp, topEnd = 4.dp, bottomEnd = 20.dp, bottomStart = 20.dp)
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = when {
                            msg.internalNote -> Alignment.CenterHorizontally
                            isCustomer -> Alignment.Start
                            else -> Alignment.End
                        }
                    ) {
                        Surface(
                            color = bg,
                            shape = bubbleShape,
                            border = when {
                                msg.internalNote -> BorderStroke(1.dp, StatusWarning.copy(alpha = 0.35f))
                                isCustomer -> BorderStroke(0.5.dp, tokens.cardBorder.copy(alpha = 0.65f))
                                else -> null
                            },
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth(if (isFullScreenMobile) 0.84f else 0.74f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                if (msg.internalNote || !isCustomer) {
                                    val senderLabel = when {
                                        msg.internalNote -> "Internal Staff Note"
                                        !msg.senderName.isNullOrBlank() -> msg.senderName
                                        msg.senderEnum() == MessageSenderType.AI_DRAFT -> "AI Assistant"
                                        msg.senderEnum() == MessageSenderType.SYSTEM -> "System"
                                        else -> "Staff"
                                    }
                                    Text(
                                        text = senderLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (msg.internalNote) StatusWarning else tokens.primaryBrand
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateFormatters.formatTimestamp(msg.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.mutedText
                                    )
                                    if (!isCustomer && !msg.internalNote) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        val delivery = msg.deliveryEnum()
                                        val tickIcon = when (delivery) {
                                            DeliveryMsgStatus.SENT -> Icons.Rounded.Done
                                            DeliveryMsgStatus.DELIVERED, DeliveryMsgStatus.READ -> Icons.Rounded.DoneAll
                                            DeliveryMsgStatus.QUEUED, DeliveryMsgStatus.LOCAL_ENTRY, DeliveryMsgStatus.AWAITING_API_SETUP -> Icons.Rounded.Schedule
                                        }
                                        val tickTint = when (delivery) {
                                            DeliveryMsgStatus.READ -> tokens.chatReadTick
                                            DeliveryMsgStatus.AWAITING_API_SETUP -> StatusWarning
                                            else -> tokens.mutedText
                                        }
                                        Icon(
                                            imageVector = tickIcon,
                                            contentDescription = delivery.label,
                                            tint = tickTint,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modern WhatsApp-style Pill Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = if (isFullScreenMobile) 3.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .let { if (isFullScreenMobile) it.navigationBarsPadding().imePadding() else it }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = internalNote,
                        onClick = { internalNote = !internalNote },
                        shape = CircleShape,
                        label = { Text("Internal note", style = MaterialTheme.typography.labelMedium) }
                    )
                    Box {
                        OutlinedButton(
                            onClick = { showQuickReplies = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Quick Reply (${quickReplies.size})", style = MaterialTheme.typography.labelMedium)
                        }
                        DropdownMenu(expanded = showQuickReplies, onDismissRequest = { showQuickReplies = false }) {
                            quickReplies.forEach { qr ->
                                DropdownMenuItem(
                                    text = { Text("${qr.title} (${qr.category})") },
                                    onClick = {
                                        showQuickReplies = false
                                        composerText = qr.body
                                    }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = composerText,
                        onValueChange = { composerText = it },
                        placeholder = {
                            Text(
                                if (internalNote) "Write private staff note..." else "Message ${conversation.customerName}..."
                            )
                        },
                        shape = CircleShape,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedBorderColor = tokens.primaryBrand,
                            unfocusedBorderColor = tokens.cardBorder.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.weight(1f).testTag("inbox_composer_input"),
                        maxLines = 4
                    )
                    Button(
                        onClick = {
                            if (composerText.isNotBlank()) {
                                onSendMessage(conversation, composerText.trim(), internalNote)
                                composerText = ""
                            }
                        },
                        enabled = composerText.isNotBlank(),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primaryBrand,
                            contentColor = tokens.onPrimaryBrand
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(50.dp).testTag("inbox_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
                    }
                }
            }
        }
    }

    if (isFullScreenMobile) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(tokens.chatCanvas)
                .testTag("inbox_mobile_fullscreen_detail")
        ) {
            detailInner()
        }
    } else {
        ReplyPilotCard(
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            detailInner()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewConversationDialog(
    staffAvailableCount: Int,
    onDismiss: () -> Unit,
    onCreate: (String, String?, ChannelType, String, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+234") }
    var channel by remember { mutableStateOf(ChannelType.WHATSAPP) }
    var message by remember { mutableStateOf("") }
    var autoAssign by remember { mutableStateOf(staffAvailableCount > 0) }

    AdaptiveFormModal(
        title = "New Customer Enquiry",
        subtitle = "Log an incoming message across WhatsApp, IG, TikTok, or Website",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = { onCreate(name.trim(), phone.trim(), channel, message.trim(), autoAssign) },
                enabled = name.isNotBlank() && message.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Create Thread") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Customer name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone (+234...)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChannelType.entries.forEach { ch ->
                FilterChip(
                    selected = channel == ch,
                    onClick = { channel = ch },
                    shape = CircleShape,
                    label = { Text(ch.label) }
                )
            }
        }
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Customer's message") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = autoAssign, onCheckedChange = { autoAssign = it })
            Text("Smart-assign available staff", style = MaterialTheme.typography.bodySmall)
        }
    }
}
