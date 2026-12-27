package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.LogoBrandingEngine
import com.example.data.model.Business
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import com.example.data.model.WidgetPosition
import com.example.data.model.WidgetThemeStyle
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WebsiteBotTurnResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorefrontWidgetLivePreviewCard(
    business: Business,
    previewEnabled: Boolean,
    allowedDomain: String,
    primaryHex: String,
    position: WidgetPosition,
    themeStyle: WidgetThemeStyle,
    title: String,
    launcherLabel: String,
    welcomeMessage: String,
    offlineGreeting: String,
    showBranding: Boolean,
    includeWhatsappMetaLink: Boolean = true,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    var previewExpanded by remember { mutableStateOf(true) }
    val previewWaLink = remember(business) { business.buildWhatsAppMetaLink() }

    val accentColor = remember(primaryHex, tokens.primaryBrand) {
        LogoBrandingEngine.parseHexColor(primaryHex, tokens.primaryBrand)
    }
    val onAccentColor = remember(accentColor) {
        LogoBrandingEngine.accessibleOnColor(accentColor)
    }

    val isDarkWidget = when (themeStyle) {
        WidgetThemeStyle.DARK -> true
        WidgetThemeStyle.LIGHT -> false
        WidgetThemeStyle.MATCH_BRAND -> false
    }
    val widgetCardBg = when {
        isDarkWidget -> Color(0xFF131D1A)
        themeStyle == WidgetThemeStyle.MATCH_BRAND -> tokens.subtleSurface
        else -> Color.White
    }
    val widgetTextColor = if (isDarkWidget) Color(0xFFF3F7F5) else Color(0xFF12201C)
    val widgetMutedColor = if (isDarkWidget) Color(0xFFA3B3AC) else Color(0xFF5D6C66)
    val bubbleBg = if (isDarkWidget) Color(0xFF1E2D28) else accentColor.copy(alpha = 0.11f)
    val storefrontUrl = "https://${allowedDomain.trim().ifBlank { "store.mybusiness.ng" }}"

    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_widget_live_preview")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Live Storefront Widget Preview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${position.label} · ${themeStyle.label} theme · ${if (previewEnabled) "Online" else "Paused"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            OutlinedButton(
                onClick = { previewExpanded = !previewExpanded },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("toggle_widget_preview_mode")
            ) {
                Icon(
                    imageVector = if (previewExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (previewExpanded) "Minimize" else "Open Chat")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Simulated storefront browser viewport
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(1.dp, tokens.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Browser address bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = StatusSuccess,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = storefrontUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    StatusPill(
                        label = if (previewEnabled) "Widget Live" else "Widget Paused",
                        containerColor = if (previewEnabled) StatusSuccessContainer else StatusWarningContainer,
                        contentColor = if (previewEnabled) StatusSuccess else StatusWarning
                    )
                }
                HorizontalDivider(color = tokens.cardBorder)

                // Storefront body + widget overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    // Mock merchant storefront backdrop
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = if (previewExpanded) 18.dp else 52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = tokens.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = business.name.ifBlank { "Merchant Storefront" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.mutedText
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, tokens.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Storefront Catalog Item",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Same-day dispatch · Pay on delivery or transfer",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.mutedText
                                    )
                                }
                                StatusPill(
                                    label = "In Cart",
                                    containerColor = accentColor.copy(alpha = 0.14f),
                                    contentColor = accentColor
                                )
                            }
                        }
                    }

                    // Positioned chat widget card or launcher pill
                    val overlayAlign = if (position == WidgetPosition.BOTTOM_LEFT) {
                        Alignment.BottomStart
                    } else {
                        Alignment.BottomEnd
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp),
                        contentAlignment = overlayAlign
                    ) {
                        if (previewExpanded) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = widgetCardBg,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .fillMaxWidth()
                                    .testTag("widget_preview_expanded_card")
                            ) {
                                Column {
                                    // Header bar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(accentColor)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (previewEnabled) Color(0xFF86EFAC) else Color(0xFFFDE68A)
                                                    )
                                            )
                                            Column {
                                                Text(
                                                    text = title.ifBlank { business.effectiveWidgetTitle() },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = onAccentColor,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (previewEnabled) "AI & Team usually reply in <1m" else "Offline — leave a note",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = onAccentColor.copy(alpha = 0.85f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { previewExpanded = false },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Minimize widget preview",
                                                tint = onAccentColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    // Messages area
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(
                                                topStart = 4.dp,
                                                topEnd = 12.dp,
                                                bottomEnd = 12.dp,
                                                bottomStart = 12.dp
                                            ),
                                            color = bubbleBg
                                        ) {
                                            Text(
                                                text = if (previewEnabled) {
                                                    welcomeMessage.ifBlank { "Hello! How can we help today?" }
                                                } else {
                                                    offlineGreeting.ifBlank { "Leave your WhatsApp number and we'll follow up." }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = widgetTextColor,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }

                                        // Quick suggestion chips inside widget
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
                                                color = Color.Transparent
                                            ) {
                                                Text(
                                                    text = "Ask for price or talk to agent",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = accentColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                            if (includeWhatsappMetaLink && previewWaLink != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                                                    border = BorderStroke(1.dp, Color(0xFF16A34A).copy(alpha = 0.4f)),
                                                    modifier = Modifier.testTag("widget_preview_wa_link_pill")
                                                ) {
                                                    Text(
                                                        text = "WhatsApp Meta Link →",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = Color(0xFF15803D),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Fake input bar
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isDarkWidget) Color(0xFF0E1614) else MaterialTheme.colorScheme.background,
                                            border = BorderStroke(1.dp, widgetMutedColor.copy(alpha = 0.25f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Type a message...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = widgetMutedColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }

                                        if (showBranding) {
                                            Text(
                                                text = "Powered by ReplyPilot",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = widgetMutedColor,
                                                modifier = Modifier.align(Alignment.CenterHorizontally)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                onClick = { previewExpanded = true },
                                shape = RoundedCornerShape(28.dp),
                                color = accentColor,
                                shadowElevation = 6.dp,
                                modifier = Modifier.testTag("widget_preview_launcher_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubble,
                                        contentDescription = "Open chat widget",
                                        tint = onAccentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (previewEnabled) {
                                            launcherLabel.ifBlank { "Chat with us" }
                                        } else {
                                            "Leave a message"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = onAccentColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatbotHandoverTesterCard(
    business: Business,
    visitors: List<WebsiteVisitor>,
    selectedVisitorId: String?,
    onSelectVisitorId: (String?) -> Unit,
    botTestState: UiState<WebsiteBotTurnResult>?,
    onRunBotTurn: (visitor: WebsiteVisitor?, customerName: String, customerPhone: String?, message: String) -> Unit,
    onClearTestState: () -> Unit,
    onJumpToThread: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val selectedVisitor = remember(visitors, selectedVisitorId) {
        visitors.firstOrNull { it.id == selectedVisitorId }
    }
    var customName by remember { mutableStateOf("Website Shopper") }
    var customPhone by remember { mutableStateOf("+234") }
    var testMessage by remember { mutableStateOf("") }

    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("website_chatbot_tester_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SmartToy,
                contentDescription = null,
                tint = tokens.primaryBrand,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Test Chatbot & Automated Handover",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Run a storefront message through Gemini triage, escalation keywords, and load-balanced staff routing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Simulate as visitor:", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedVisitor == null,
                onClick = { onSelectVisitorId(null) },
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                label = { Text("New Visitor") }
            )
            visitors.take(5).forEach { visitor ->
                FilterChip(
                    selected = selectedVisitor?.id == visitor.id,
                    onClick = { onSelectVisitorId(visitor.id) },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = {
                        val cartSuffix = if (visitor.cartValueKobo > 0L) {
                            " (${CurrencyFormat.formatNaira(visitor.cartValueKobo, business.currency)})"
                        } else ""
                        Text("${visitor.visitorName}$cartSuffix")
                    }
                )
            }
        }

        if (selectedVisitor == null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Visitor Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customPhone,
                    onValueChange = { customPhone = it },
                    label = { Text("Phone / WhatsApp") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                "Do you have Camry brake pads in stock?" to "Stock Q&A",
                "Connect me to a human agent please" to "Agent Handover",
                "Can I get wholesale discount on my cart?" to "VIP Cart Check",
                "I want a refund on my order" to "Refund Escalation"
            ).forEach { (promptText, chipLabel) ->
                FilterChip(
                    selected = testMessage == promptText,
                    onClick = { testMessage = promptText },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(chipLabel) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = testMessage,
            onValueChange = { testMessage = it },
            label = { Text("Incoming Website Visitor Message *") },
            placeholder = { Text("e.g. How much is delivery to Lekki Phase 1?") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("website_bot_test_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onRunBotTurn(
                        selectedVisitor,
                        selectedVisitor?.visitorName ?: customName,
                        selectedVisitor?.phone ?: customPhone.trim().ifBlank { null },
                        testMessage.trim()
                    )
                },
                enabled = testMessage.isNotBlank() && botTestState !is UiState.Loading,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("run_website_bot_test_button")
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Run Chatbot Turn")
            }
            if (botTestState != null) {
                TextButton(
                    onClick = onClearTestState,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Clear")
                }
            }
        }

        when (botTestState) {
            is UiState.Loading -> {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Text("Evaluating handover rules & Gemini response...", style = MaterialTheme.typography.bodySmall)
                }
            }
            is UiState.Error -> {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = StatusDangerContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = botTestState.message,
                        color = StatusDanger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            is UiState.Success<WebsiteBotTurnResult> -> {
                val res = botTestState.data
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = if (res.handedOver) StatusWarningContainer else StatusSuccessContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("website_bot_test_result")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (res.handedOver) "Auto-Handover Triggered" else "Handled by Website Chatbot",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (res.handedOver) StatusWarning else StatusSuccess
                            )
                            StatusPill(
                                label = if (res.usedGemini) (res.modelUsed ?: "Gemini AI") else "Policy / Rule",
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = res.handoverReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (res.assignedStaffName != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SupportAgent,
                                    contentDescription = null,
                                    tint = StatusWarning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Assigned to available staff: ${res.assignedStaffName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = res.botReply,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        if (!res.conversationId.isNullOrBlank()) {
                            TextButton(
                                onClick = { onJumpToThread(res.conversationId) },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Inspect Logged Thread Below")
                            }
                        }
                    }
                }
            }
            null -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackVisitorDialog(
    initialVisitor: WebsiteVisitor?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    var name by remember(initialVisitor) { mutableStateOf(initialVisitor?.visitorName.orEmpty()) }
    var sessionCode by remember(initialVisitor) {
        mutableStateOf(
            initialVisitor?.sessionCode?.takeIf { it.isNotBlank() }
                ?: "VIS-${(1000..9999).random()}"
        )
    }
    var phone by remember(initialVisitor) { mutableStateOf(initialVisitor?.phone ?: "+234") }
    var currentPage by remember(initialVisitor) { mutableStateOf(initialVisitor?.currentPage ?: "/products/brake-pads") }
    var locationLabel by remember(initialVisitor) { mutableStateOf(initialVisitor?.locationLabel ?: "Lagos, NG") }
    var deviceType by remember(initialVisitor) { mutableStateOf(initialVisitor?.deviceType ?: "Mobile Web") }
    var referrerSource by remember(initialVisitor) { mutableStateOf(initialVisitor?.referrerSource ?: "Direct") }
    var pageViewsText by remember(initialVisitor) { mutableStateOf((initialVisitor?.pageViews ?: 3L).toString()) }
    var sessionMinutesText by remember(initialVisitor) { mutableStateOf((initialVisitor?.sessionMinutes ?: 4L).toString()) }
    var cartItemsText by remember(initialVisitor) { mutableStateOf((initialVisitor?.cartItemsCount ?: 0L).toString()) }
    var cartValueNairaText by remember(initialVisitor) {
        mutableStateOf(
            CurrencyFormat.koboToEditableNaira(initialVisitor?.cartValueKobo ?: 0L)
        )
    }
    var status by remember(initialVisitor) { mutableStateOf(initialVisitor?.statusEnum() ?: VisitorStatus.BROWSING) }
    var notes by remember(initialVisitor) { mutableStateOf(initialVisitor?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text(if (initialVisitor == null) "Track Storefront Visitor" else "Update Visitor Session", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Visitor Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("visitor_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sessionCode,
                        onValueChange = { sessionCode = it },
                        label = { Text("Session ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone / WhatsApp") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = currentPage,
                    onValueChange = { currentPage = it },
                    label = { Text("Current Storefront Path *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("visitor_page_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("/", "/products/brake-pads", "/cart", "/checkout").forEach { path ->
                        FilterChip(
                            selected = currentPage == path,
                            onClick = { currentPage = path },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(path) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = locationLabel,
                        onValueChange = { locationLabel = it },
                        label = { Text("Location") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = referrerSource,
                        onValueChange = { referrerSource = it },
                        label = { Text("Referrer") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Mobile Web", "Desktop Web", "Android Chrome").forEach { dev ->
                        FilterChip(
                            selected = deviceType == dev,
                            onClick = { deviceType = dev },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(dev) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pageViewsText,
                        onValueChange = { pageViewsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Page Views") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sessionMinutesText,
                        onValueChange = { sessionMinutesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Session (min)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cartItemsText,
                        onValueChange = { cartItemsText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Cart Items") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cartValueNairaText,
                        onValueChange = { cartValueNairaText = it },
                        label = { Text("Cart Value ($currencySymbol)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("visitor_cart_value_input")
                    )
                }
                Text("Session Status", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VisitorStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            label = { Text(st.label) }
                        )
                    }
                    FilterChip(
                        selected = pageViewsText == "1" && sessionMinutesText == "0" && status == VisitorStatus.IDLE,
                        onClick = {
                            pageViewsText = "1"
                            sessionMinutesText = "0"
                            cartItemsText = "0"
                            cartValueNairaText = "0"
                            status = VisitorStatus.IDLE
                            if (notes.isBlank()) notes = "Single-page bounce exit"
                        },
                        shape = CircleShape,
                        label = { Text("Single-Page Bounce") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("visitor_preset_bounce")
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Browsing / Intent Notes") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialVisitor?.id,
                        name.trim(),
                        sessionCode.trim().ifBlank { "VIS-${(1000..9999).random()}" },
                        phone.trim().takeIf { it.isNotBlank() && it != "+234" },
                        currentPage.trim().ifBlank { "/" },
                        referrerSource.trim().ifBlank { "Direct" },
                        deviceType.trim().ifBlank { "Mobile Web" },
                        locationLabel.trim().ifBlank { "Nigeria" },
                        pageViewsText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L,
                        sessionMinutesText.toLongOrNull()?.coerceAtLeast(1L) ?: 1L,
                        cartItemsText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        CurrencyFormat.parseNairaInputToKobo(cartValueNairaText),
                        status,
                        notes.trim().ifBlank { null }
                    )
                },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("save_visitor_session_button")
            ) {
                Text(if (initialVisitor == null) "Track Visitor" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shape = CircleShape, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Cancel")
            }
        }
    )
}
