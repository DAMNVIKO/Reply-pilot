package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Unsubscribe
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.Conversation
import com.example.data.model.DeliveryRecord
import com.example.data.model.DevicePushToken
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpStatus
import com.example.data.model.HandoverState
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.notifications.PushAlertCategory
import com.example.notifications.PushNotificationManager
import com.example.security.CompliancePreferences
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.FcmRegistrationUiState

private data class WorkspaceAlert(
    val id: String,
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val tint: Color,
    val actionLabel: String,
    val targetRoute: String
)

fun countWorkspaceAlerts(
    business: Business,
    products: List<Product>,
    orders: List<Order>,
    followUps: List<FollowUp>,
    conversations: List<Conversation>,
    deliveries: List<DeliveryRecord>,
    leaveRequests: List<LeaveRequest>
): Int {
    val todayIso = DateFormatters.todayIso()
    var count = 0
    if (business.notifyLowStock != false && products.any { it.availableQty <= it.lowStockThreshold }) count++
    if (business.notifyOverduePayments != false && orders.any { it.orderStatusEnum() != OrderStatus.CANCELLED && it.outstandingKobo > 0L }) count++
    if (business.notifyFollowups != false && followUps.any { it.statusEnum() != FollowUpStatus.COMPLETED && it.dueDateIso <= todayIso }) count++
    if (business.notifyNewEnquiries != false && conversations.any { it.handoverEnum() == HandoverState.HANDOVER_REQUESTED }) count++
    if (business.notifyRiderRemittance != false && deliveries.any { it.isOverdueRemittance() }) count++
    if (leaveRequests.any { it.statusEnum() == LeaveStatus.PENDING }) count++
    return count
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsScreen(
    business: Business,
    products: List<Product>,
    orders: List<Order>,
    followUps: List<FollowUp>,
    conversations: List<Conversation>,
    deliveries: List<DeliveryRecord>,
    leaveRequests: List<LeaveRequest>,
    isExpanded: Boolean,
    fcmUiState: FcmRegistrationUiState = FcmRegistrationUiState(),
    registeredDevices: List<DevicePushToken> = emptyList(),
    isCloudAuthenticated: Boolean = true,
    compliancePreferences: CompliancePreferences = CompliancePreferences(),
    onSyncFcmToken: () -> Unit = {},
    onUpdatePushPreferences: (Boolean?, Boolean?) -> Unit = { _, _ -> },
    onSendTestPushPreview: (PushAlertCategory) -> Unit = {},
    onUpdateSettings: (Map<String, Any?>, String) -> Unit,
    onUnsubscribeMarketing: () -> Unit = {},
    onToggleMarketingOptIn: (Boolean) -> Unit = {},
    onOpenLegalPrivacy: () -> Unit = {},
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalBrandTokens.current
    val todayIso = remember { DateFormatters.todayIso() }
    val cur = business.currency

    var notificationsPermitted by remember {
        mutableStateOf(PushNotificationManager.areNotificationsPermitted(context))
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsPermitted = PushNotificationManager.areNotificationsPermitted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsPermitted = granted && PushNotificationManager.areNotificationsPermitted(context)
        if (granted) {
            permissionDeniedOnce = false
            onSyncFcmToken()
        } else {
            permissionDeniedOnce = true
        }
    }

    val alerts = remember(business, products, orders, followUps, conversations, deliveries, leaveRequests, todayIso) {
        buildList {
            if (business.notifyLowStock != false) {
                val lowSkus = products.filter { it.availableQty <= it.lowStockThreshold }
                if (lowSkus.isNotEmpty()) {
                    add(
                        WorkspaceAlert(
                            id = "alert_stock",
                            title = "${lowSkus.size} Low or Out-of-Stock SKU${if (lowSkus.size == 1) "" else "s"}",
                            detail = lowSkus.take(2).joinToString(", ") { "${it.name} (${it.availableQty} left)" },
                            icon = Icons.Rounded.Inventory2,
                            tint = StatusDanger,
                            actionLabel = "Restock",
                            targetRoute = Routes.STOCK
                        )
                    )
                }
            }
            if (business.notifyOverduePayments != false) {
                val unpaid = orders.filter { it.orderStatusEnum() != OrderStatus.CANCELLED && it.outstandingKobo > 0L }
                if (unpaid.isNotEmpty()) {
                    val totalOut = unpaid.sumOf { it.outstandingKobo }
                    add(
                        WorkspaceAlert(
                            id = "alert_unpaid",
                            title = "${unpaid.size} Order${if (unpaid.size == 1) "" else "s"} with Unpaid Balance",
                            detail = "${CurrencyFormat.formatNaira(totalOut, cur)} outstanding across active orders",
                            icon = Icons.Rounded.ReceiptLong,
                            tint = StatusWarning,
                            actionLabel = "Collect",
                            targetRoute = Routes.ORDERS
                        )
                    )
                }
            }
            if (business.notifyFollowups != false) {
                val due = followUps.filter { it.statusEnum() != FollowUpStatus.COMPLETED && it.dueDateIso <= todayIso }
                if (due.isNotEmpty()) {
                    add(
                        WorkspaceAlert(
                            id = "alert_followups",
                            title = "${due.size} Follow-up Reminder${if (due.size == 1) "" else "s"} Due",
                            detail = due.first().let { "${it.customerName}: ${it.title}" },
                            icon = Icons.Rounded.NotificationsActive,
                            tint = tokens.onAccentSoft,
                            actionLabel = "Review",
                            targetRoute = Routes.FOLLOW_UPS
                        )
                    )
                }
            }
            if (business.notifyNewEnquiries != false) {
                val handovers = conversations.filter { it.handoverEnum() == HandoverState.HANDOVER_REQUESTED }
                if (handovers.isNotEmpty()) {
                    add(
                        WorkspaceAlert(
                            id = "alert_handover",
                            title = "${handovers.size} Chat${if (handovers.size == 1) "" else "s"} Requesting Staff Handover",
                            detail = handovers.first().customerName,
                            icon = Icons.Rounded.SupportAgent,
                            tint = StatusInfo,
                            actionLabel = "Reply",
                            targetRoute = Routes.INBOX
                        )
                    )
                }
            }
            if (business.notifyRiderRemittance != false) {
                val overdue = deliveries.filter { it.isOverdueRemittance() }
                if (overdue.isNotEmpty()) {
                    val held = overdue.sumOf { it.outstandingRiderBalanceKobo }
                    add(
                        WorkspaceAlert(
                            id = "alert_rider",
                            title = "${overdue.size} Overdue Rider Remittance${if (overdue.size == 1) "" else "s"} (>24h)",
                            detail = "${CurrencyFormat.formatNaira(held, cur)} cash awaiting remittance",
                            icon = Icons.Rounded.LocalShipping,
                            tint = StatusDanger,
                            actionLabel = "Reconcile",
                            targetRoute = Routes.RIDER_LEDGER
                        )
                    )
                }
            }
            val pendingLeaves = leaveRequests.filter { it.statusEnum() == LeaveStatus.PENDING }
            if (pendingLeaves.isNotEmpty()) {
                add(
                    WorkspaceAlert(
                        id = "alert_leave",
                        title = "${pendingLeaves.size} Pending Staff Leave Request${if (pendingLeaves.size == 1) "" else "s"}",
                        detail = pendingLeaves.first().let { "${it.staffName} (${it.startDateIso} - ${it.endDateIso})" },
                        icon = Icons.Rounded.EventBusy,
                        tint = StatusWarning,
                        actionLabel = "Approve",
                        targetRoute = Routes.STAFF_LEAVE
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Notifications",
                subtitle = "Real-time FCM mobile push alerts, operational warnings, and alert preferences"
            )
        }

        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("fcm_push_notifications_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mobile Push Notifications (FCM)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Real-time WhatsApp order updates & payment transfer alerts on mobile",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    val (pillText, pillBg, pillFg) = when {
                        !notificationsPermitted -> Triple("Permission Needed", StatusWarningContainer, StatusWarning)
                        !isCloudAuthenticated -> Triple("Device Mode", StatusInfoContainer, StatusInfo)
                        fcmUiState.isSyncedToCloud -> Triple("Cloud Push Active", StatusSuccessContainer, StatusSuccess)
                        else -> Triple("Ready to Sync", StatusInfoContainer, StatusInfo)
                    }
                    StatusPill(label = pillText, containerColor = pillBg, contentColor = pillFg)
                }

                if (!notificationsPermitted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = StatusWarningContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.NotificationsOff, contentDescription = null, tint = StatusWarning)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Allow Android notifications so WhatsApp orders and payment alerts appear immediately even when ReplyPilot is in the background.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    Button(
                                        onClick = {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("fcm_enable_permission_button")
                                    ) {
                                        Text("Enable Push Permission")
                                    }
                                }
                                if (permissionDeniedOnce || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    OutlinedButton(
                                        onClick = { PushNotificationManager.openAppNotificationSettings(context) },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("fcm_open_system_settings_button")
                                    ) {
                                        Text("App Notification Settings")
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                PreferenceToggleRowWithSubtitle(
                    title = "WhatsApp Order Updates (FCM)",
                    subtitle = "High-priority alerts for new WhatsApp orders, confirmations, and dispatch changes",
                    checked = business.pushWhatsappOrders != false,
                    testTag = "fcm_toggle_whatsapp_orders",
                    onCheckedChange = { enabled -> onUpdatePushPreferences(enabled, null) }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                PreferenceToggleRowWithSubtitle(
                    title = "Payment & Transfer Alerts (FCM)",
                    subtitle = "High-priority alerts for Paystack, Flutterwave, Monnify, bank transfers & rider cash",
                    checked = business.pushPaymentAlerts != false,
                    testTag = "fcm_toggle_payment_alerts",
                    onCheckedChange = { enabled -> onUpdatePushPreferences(null, enabled) }
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isCloudAuthenticated) {
                                "Registered Team Devices: ${registeredDevices.size}"
                            } else {
                                "Cloud token sync paused in Device Mode"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        val tokenPreview = fcmUiState.token?.let { t ->
                            if (t.length > 24) "${t.take(14)}...${t.takeLast(8)}" else t
                        } ?: "Pending Firebase Play Services registration"
                        Text(
                            text = "Device Token: $tokenPreview",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = tokens.mutedText
                        )
                        if (!fcmUiState.lastError.isNullOrBlank()) {
                            Text(
                                text = fcmUiState.lastError,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusDanger
                            )
                        }
                    }
                    if (!fcmUiState.token.isNullOrBlank()) {
                        IconButton(
                            onClick = {
                                SystemActions.copyToClipboard(context, "ReplyPilot FCM Token", fcmUiState.token)
                            },
                            modifier = Modifier.testTag("fcm_copy_token_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy FCM token")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSyncFcmToken,
                        enabled = !fcmUiState.isSyncing,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("fcm_sync_token_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (fcmUiState.isSyncing) "Syncing..." else "Sync FCM Token")
                    }
                    OutlinedButton(
                        onClick = { onSendTestPushPreview(PushAlertCategory.WHATSAPP_ORDER) },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("fcm_preview_whatsapp_order_button")
                    ) {
                        Icon(Icons.Rounded.MarkChatUnread, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview WhatsApp Order")
                    }
                    OutlinedButton(
                        onClick = { onSendTestPushPreview(PushAlertCategory.PAYMENT_ALERT) },
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("fcm_preview_payment_alert_button")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview Payment Alert")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Backend Webhook Note: Client channels, runtime permission, deep links, and Firestore device token sync (/businesses/{id}/device_tokens) are active. Live remote pushes when closed require your Cloud Function / Meta WhatsApp & Paystack webhooks to dispatch via FCM HTTP v1.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
            }
        }

        item {
            Text(
                text = "Active Workspace Alerts (${alerts.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (alerts.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.NotificationsNone,
                    title = "All caught up",
                    message = "No low-stock warnings, overdue rider cash, pending handovers, or follow-ups require attention right now."
                )
            }
        } else {
            items(alerts, key = { it.id }) { alert ->
                ReplyPilotCard(
                    accentStripColor = alert.tint,
                    modifier = Modifier.fillMaxWidth().testTag(alert.id)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(alert.icon, contentDescription = null, tint = alert.tint, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(alert.detail, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { onNavigate(alert.targetRoute) },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(alert.actionLabel)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("notification_preferences_card")) {
                Text(
                    text = "Workspace Alert Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                PreferenceToggleRow("Low stock alerts", business.notifyLowStock != false) {
                    onUpdateSettings(mapOf("notifyLowStock" to it), "Low stock alert preference saved.")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                PreferenceToggleRow("Overdue & unpaid order alerts", business.notifyOverduePayments != false) {
                    onUpdateSettings(mapOf("notifyOverduePayments" to it), "Payment alert preference saved.")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                PreferenceToggleRow("Follow-up reminder alerts", business.notifyFollowups != false) {
                    onUpdateSettings(mapOf("notifyFollowups" to it), "Follow-up alert preference saved.")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                PreferenceToggleRow("Inbox & handover request alerts", business.notifyNewEnquiries != false) {
                    onUpdateSettings(mapOf("notifyNewEnquiries" to it), "Enquiry alert preference saved.")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                PreferenceToggleRow("New order alerts", business.notifyNewOrders != false) {
                    onUpdateSettings(mapOf("notifyNewOrders" to it), "Order alert preference saved.")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                PreferenceToggleRow("Rider remittance alerts (>24h)", business.notifyRiderRemittance != false) {
                    onUpdateSettings(mapOf("notifyRiderRemittance" to it), "Rider alert preference saved.")
                }
            }
        }

        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("notifications_marketing_unsubscribe_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Optional Product Tips & Marketing",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (compliancePreferences.marketingOptIn) {
                                "Opted in to optional product tips. Unsubscribe anytime with one tap."
                            } else {
                                "Unsubscribed — you will not receive promotional emails or marketing tips."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Switch(
                        checked = compliancePreferences.marketingOptIn,
                        onCheckedChange = onToggleMarketingOptIn,
                        modifier = Modifier.testTag("notifications_marketing_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onUnsubscribeMarketing,
                        enabled = compliancePreferences.marketingOptIn,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notifications_unsubscribe_button")
                    ) {
                        Icon(Icons.Rounded.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (compliancePreferences.marketingOptIn) "Unsubscribe Now" else "Unsubscribed")
                    }
                    TextButton(
                        onClick = onOpenLegalPrivacy,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notifications_open_legal_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Privacy & Legal Center")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun PreferenceToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PreferenceToggleRowWithSubtitle(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalBrandTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
