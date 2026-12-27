package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.WhatsAppAutoReplyManager
import com.example.notifications.WhatsAppLiveConfig
import com.example.notifications.WhatsAppLiveReplyLogEntry
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChannelWhatsApp
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val COOLDOWN_PRESETS = listOf(
    30 to "30s",
    60 to "1m",
    300 to "5m",
    900 to "15m"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsAppLiveResponderCard(
    cloudApiConnected: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onStatusMessage: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = LocalBrandTokens.current

    val initialConfig = remember { WhatsAppAutoReplyManager.loadConfig(context) }
    var enabled by remember { mutableStateOf(initialConfig.enabled) }
    var smartFallbackEnabled by remember { mutableStateOf(initialConfig.smartFallbackEnabled) }
    var ignoreGroupChats by remember { mutableStateOf(initialConfig.ignoreGroupChats) }
    var cooldownSeconds by remember { mutableIntStateOf(initialConfig.cooldownSeconds) }
    var customFallbackMessage by remember { mutableStateOf(initialConfig.customFallbackMessage) }
    var inlineFeedback by remember { mutableStateOf<String?>(null) }

    val liveLogs by WhatsAppAutoReplyManager.logsFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        WhatsAppAutoReplyManager.loadLogs(context)
    }

    fun persistConfig(feedback: String) {
        val saved = WhatsAppAutoReplyManager.saveConfig(
            context,
            WhatsAppLiveConfig(
                enabled = enabled,
                smartFallbackEnabled = smartFallbackEnabled,
                ignoreGroupChats = ignoreGroupChats,
                cooldownSeconds = cooldownSeconds,
                customFallbackMessage = customFallbackMessage
            )
        )
        enabled = saved.enabled
        smartFallbackEnabled = saved.smartFallbackEnabled
        ignoreGroupChats = saved.ignoreGroupChats
        cooldownSeconds = saved.cooldownSeconds
        customFallbackMessage = saved.customFallbackMessage
        inlineFeedback = feedback
        onStatusMessage?.invoke(feedback)
    }

    ReplyPilotCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_whatsapp_auto_reply_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = ChannelWhatsApp,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Cloud API & In-App Auto-Responder",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        label = if (cloudApiConnected) "Cloud API Linked" else "Cloud API Setup Needed",
                        containerColor = if (cloudApiConnected) StatusSuccessContainer else StatusWarningContainer,
                        contentColor = if (cloudApiConnected) StatusSuccess else StatusWarning
                    )
                    StatusPill(
                        label = when {
                            enabled && cloudApiConnected -> "24/7 Cloud + In-App Active"
                            enabled -> "In-App & Simulator Active"
                            else -> "Paused"
                        },
                        containerColor = if (enabled) tokens.accentSoft else StatusInfoContainer,
                        contentColor = if (enabled) tokens.primaryBrand else StatusInfo
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = { checked ->
                    enabled = checked
                    val msg = if (checked && !cloudApiConnected) {
                        "Auto-responder preferences saved. Link your Meta WhatsApp Cloud API in Settings for 24/7 unattended webhook replies."
                    } else if (checked) {
                        "WhatsApp Cloud API & in-app auto-responder enabled."
                    } else {
                        "WhatsApp auto-responder paused."
                    }
                    persistConfig(msg)
                },
                modifier = Modifier.testTag("live_wa_enable_switch")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Play-compliant automation powered by your official Meta WhatsApp Cloud API webhook for offline 24/7 replies, plus Gemini AI and your cached store catalog for instant in-app responses.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onOpenSettings,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("live_wa_cloud_settings_button")
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (cloudApiConnected) "Manage Cloud API Credentials" else "Connect Meta WhatsApp Cloud API")
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = tokens.cardBorder)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Smart Catalog & Store Fallback",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Answer product price, stock, delivery, or bank enquiries even if no custom rule matches.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Switch(
                checked = smartFallbackEnabled,
                onCheckedChange = { smartFallbackEnabled = it },
                modifier = Modifier.testTag("live_wa_fallback_switch")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ignore Group Threads",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Only auto-reply to 1-to-1 WhatsApp customer messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Switch(
                checked = ignoreGroupChats,
                onCheckedChange = { ignoreGroupChats = it },
                modifier = Modifier.testTag("live_wa_ignore_groups_switch")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Per-Customer Reply Cooldown",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            COOLDOWN_PRESETS.forEach { (seconds, label) ->
                FilterChip(
                    selected = cooldownSeconds == seconds,
                    onClick = { cooldownSeconds = seconds },
                    shape = CircleShape,
                    label = { Text(label) },
                    modifier = Modifier.testTag("live_wa_cooldown_$seconds")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = customFallbackMessage,
            onValueChange = { customFallbackMessage = it },
            label = { Text("Custom After-Hours / Fallback Greeting (Optional)") },
            placeholder = { Text("Hi! Thanks for messaging our store. We will confirm your order shortly.") },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("live_wa_fallback_message_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { persistConfig("Cloud API & in-app auto-responder settings saved.") },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("live_wa_save_config_button")
        ) {
            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save Responder Settings")
        }

        if (!inlineFeedback.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = StatusSuccessContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("live_wa_feedback_banner")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = StatusSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = inlineFeedback.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusSuccess
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = tokens.cardBorder)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Auto-Reply History (${liveLogs.size})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (liveLogs.isNotEmpty()) {
                TextButton(
                    onClick = {
                        WhatsAppAutoReplyManager.clearLogs(context)
                        inlineFeedback = "Auto-reply history cleared."
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("live_wa_clear_logs_button")
                ) {
                    Text("Clear Log")
                }
            }
        }

        if (liveLogs.isEmpty()) {
            Text(
                text = "No WhatsApp auto-replies recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText,
                modifier = Modifier.testTag("live_wa_empty_logs_text")
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                liveLogs.take(6).forEach { entry ->
                    LiveReplyLogRow(entry = entry)
                }
            }
        }
    }
}

@Composable
private fun LiveReplyLogRow(entry: WhatsAppLiveReplyLogEntry) {
    val tokens = LocalBrandTokens.current
    val timeLabel = remember(entry.timestampMillis) {
        SimpleDateFormat("HH:mm, dd MMM", Locale.getDefault()).format(Date(entry.timestampMillis))
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_wa_log_item_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.sender,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                StatusPill(
                    label = entry.replySource,
                    containerColor = if (entry.dispatchedViaNotification) StatusSuccessContainer else StatusWarningContainer,
                    contentColor = if (entry.dispatchedViaNotification) StatusSuccess else StatusDanger
                )
            }
            Text(
                text = "Customer: ${entry.incomingMessage}",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Replied: ${entry.replySent}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.matchedRuleName} · $timeLabel",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText
            )
        }
    }
}
