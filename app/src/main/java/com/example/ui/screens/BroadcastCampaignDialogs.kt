package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BroadcastCampaignEngine
import com.example.core.BroadcastRecipient
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.core.TagAudienceSummary
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.repository.BroadcastCampaignCopyGeneration
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ResponsiveFieldPair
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
import com.example.ui.viewmodel.UiState

private enum class ScheduleDelayPreset(val label: String, val offsetMillis: Long) {
    IN_1_HOUR("In 1 hour", 60L * 60L * 1000L),
    TOMORROW("In 24 hours", 24L * 60L * 60L * 1000L),
    IN_3_DAYS("In 3 days", 3L * 24L * 60L * 60L * 1000L)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BroadcastCampaignEditorDialog(
    business: Business,
    existing: BroadcastCampaign?,
    customers: List<Customer>,
    products: List<Product>,
    tagSummaries: List<TagAudienceSummary>,
    aiDraftState: UiState<BroadcastCampaignCopyGeneration>?,
    isExpanded: Boolean,
    onDismiss: () -> Unit,
    onGenerateWithGemini: (
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        featuredProductName: String?,
        expiryDateIso: String?,
        tone: ReplyTone
    ) -> Unit,
    onClearAiDraftState: () -> Unit,
    onSave: (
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
        scheduledAtMillis: Long?,
        autoLogToInbox: Boolean
    ) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var campaignName by remember(existing) { mutableStateOf(existing?.campaignName.orEmpty()) }
    var targetTag by remember(existing, tagSummaries) {
        mutableStateOf(
            existing?.targetTag
                ?: tagSummaries.firstOrNull { it.tagKey != BroadcastCampaignEngine.TAG_ALL_TAGGED && it.tagKey != BroadcastCampaignEngine.TAG_ALL_CUSTOMERS }?.tagKey
                ?: BroadcastCampaignEngine.TAG_ALL_TAGGED
        )
    }
    var customTagInput by remember(existing) { mutableStateOf("") }
    var discountLabel by remember(existing) { mutableStateOf(existing?.discountLabel ?: "15% OFF") }
    var promoCode by remember(existing) { mutableStateOf(existing?.promoCode ?: "VIP15") }
    var expiryDateIso by remember(existing) { mutableStateOf(existing?.expiryDateIso ?: DateFormatters.todayIso()) }
    var featuredProductName by remember(existing) {
        mutableStateOf(existing?.featuredProductName ?: products.firstOrNull()?.name.orEmpty())
    }
    var productExpanded by remember { mutableStateOf(false) }
    var tone by remember(existing) { mutableStateOf(existing?.toneEnum() ?: business.defaultToneEnum()) }
    var scheduleMode by remember(existing) { mutableStateOf(existing?.scheduleModeEnum() ?: BroadcastScheduleMode.MANUAL_QUEUE) }
    var delayPreset by remember { mutableStateOf(ScheduleDelayPreset.IN_1_HOUR) }
    var messageTemplate by remember(existing) {
        mutableStateOf(
            existing?.messageTemplate
                ?: "Hi {{first_name}}! Enjoy {{discount}} on {{product}} at ${business.name} until {{expiry}}. Use promo code {{code}} on WhatsApp to order now!"
        )
    }
    var autoLogToInbox by remember(existing) { mutableStateOf(existing?.autoLogToInbox ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(aiDraftState) {
        if (aiDraftState is UiState.Success) {
            messageTemplate = aiDraftState.data.suggestedMessage
            if (discountLabel.isBlank()) {
                discountLabel = aiDraftState.data.suggestedDiscountLabel
            }
            if (promoCode.isBlank()) {
                promoCode = aiDraftState.data.suggestedPromoCode
            }
        }
    }

    val effectiveTag = customTagInput.trim().ifBlank { targetTag.trim() }.ifBlank { BroadcastCampaignEngine.TAG_ALL_CUSTOMERS }
    val matchingCustomers = remember(customers, effectiveTag) {
        BroadcastCampaignEngine.filterMatchingCustomers(customers, effectiveTag)
    }
    val eligibleWhatsAppCount = remember(customers, effectiveTag) {
        BroadcastCampaignEngine.countEligibleWhatsAppRecipients(customers, effectiveTag)
    }
    val sampleCustomer = matchingCustomers.firstOrNull() ?: Customer(name = "Chidi Okafor", phone = "+2348030000000")
    val livePreview = remember(messageTemplate, business, sampleCustomer, discountLabel, promoCode, expiryDateIso, featuredProductName) {
        BroadcastCampaignEngine.renderPersonalizedPromoMessage(
            template = messageTemplate.ifBlank { "Hi {{first_name}}, enjoy {{discount}}!" },
            business = business,
            customer = sampleCustomer,
            discountLabel = discountLabel,
            promoCode = promoCode,
            expiryDateIso = expiryDateIso,
            featuredProductName = featuredProductName
        )
    }

    AdaptiveFormModal(
        title = if (existing == null) "New WhatsApp Broadcast" else "Edit Broadcast Campaign",
        onDismiss = {
            onClearAiDraftState()
            onDismiss()
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        campaignName.isBlank() -> validationError = "Enter a campaign title."
                        messageTemplate.isBlank() -> validationError = "Enter or generate a WhatsApp promo message."
                        else -> {
                            val scheduledMillis = when (scheduleMode) {
                                BroadcastScheduleMode.MANUAL_QUEUE -> null
                                BroadcastScheduleMode.SCHEDULED_ONCE -> existing?.scheduledAtMillis
                                    ?: (System.currentTimeMillis() + delayPreset.offsetMillis)
                                BroadcastScheduleMode.WEEKLY_AUTO -> existing?.scheduledAtMillis
                                    ?: BroadcastCampaignEngine.computeNextRecurringMillis(scheduleMode, System.currentTimeMillis())
                                BroadcastScheduleMode.MONTHLY_AUTO -> existing?.scheduledAtMillis
                                    ?: BroadcastCampaignEngine.computeNextRecurringMillis(scheduleMode, System.currentTimeMillis())
                            }
                            onClearAiDraftState()
                            onSave(
                                existing?.id,
                                campaignName,
                                effectiveTag,
                                discountLabel,
                                promoCode,
                                expiryDateIso,
                                featuredProductName,
                                messageTemplate,
                                tone,
                                scheduleMode,
                                scheduledMillis,
                                autoLogToInbox
                            )
                        }
                    }
                },
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("broadcast_save_button")
            ) {
                Text(if (existing == null) "Save Campaign" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onClearAiDraftState()
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    ) {
        OutlinedTextField(
            value = campaignName,
            onValueChange = {
                campaignName = it
                validationError = null
            },
            label = { Text("Campaign Title *") },
            placeholder = { Text("e.g. VIP Weekend 15% Discount") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("broadcast_name_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Target Customer Tag Group", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            StatusPill(
                label = "$eligibleWhatsAppCount WA ready",
                containerColor = if (eligibleWhatsAppCount > 0) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (eligibleWhatsAppCount > 0) StatusSuccess else StatusWarning
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tagSummaries.forEach { tagSummary ->
                val selected = customTagInput.isBlank() && targetTag.equals(tagSummary.tagKey, ignoreCase = true)
                FilterChip(
                    selected = selected,
                    onClick = {
                        customTagInput = ""
                        targetTag = tagSummary.tagKey
                    },
                    shape = CircleShape,
                    label = { Text("${tagSummary.displayName} (${tagSummary.validWhatsAppCount})") },
                    modifier = Modifier.testTag("broadcast_tag_chip_${tagSummary.tagKey.lowercase().replace(" ", "_")}")
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = customTagInput,
            onValueChange = { customTagInput = it },
            label = { Text("Or enter custom customer tag (optional)") },
            placeholder = { Text("e.g. Wholesale, Abuja, Gold") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("broadcast_custom_tag_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(
                    value = discountLabel,
                    onValueChange = { discountLabel = it },
                    label = { Text("Discount / Offer") },
                    placeholder = { Text("e.g. 15% OFF or Free Delivery") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = mod.testTag("broadcast_discount_input")
                )
            },
            secondField = { mod ->
                OutlinedTextField(
                    value = promoCode,
                    onValueChange = { promoCode = it.uppercase() },
                    label = { Text("Promo Code") },
                    placeholder = { Text("e.g. VIP15") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = mod.testTag("broadcast_promo_code_input")
                )
            }
        )

        Spacer(modifier = Modifier.height(10.dp))
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(
                    value = expiryDateIso,
                    onValueChange = { expiryDateIso = it },
                    label = { Text("Offer Expiry (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = mod
                )
            },
            secondField = { mod ->
                ExposedDropdownMenuBox(
                    expanded = productExpanded,
                    onExpandedChange = { productExpanded = it },
                    modifier = mod
                ) {
                    OutlinedTextField(
                        value = featuredProductName.ifBlank { "All Store Products" },
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Featured Product") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = productExpanded,
                        onDismissRequest = { productExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Store Products") },
                            onClick = {
                                featuredProductName = ""
                                productExpanded = false
                            }
                        )
                        products.take(25).forEach { prod ->
                            DropdownMenuItem(
                                text = { Text(prod.name) },
                                onClick = {
                                    featuredProductName = prod.name
                                    productExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text("Message Tone", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ReplyTone.entries.forEach { t ->
                FilterChip(
                    selected = tone == t,
                    onClick = { tone = t },
                    shape = CircleShape,
                    label = { Text(t.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Automation & Schedule", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BroadcastScheduleMode.entries.forEach { mode ->
                FilterChip(
                    selected = scheduleMode == mode,
                    onClick = { scheduleMode = mode },
                    shape = CircleShape,
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("broadcast_schedule_${mode.name.lowercase()}")
                )
            }
        }
        Text(
            text = scheduleMode.helperText,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (scheduleMode == BroadcastScheduleMode.SCHEDULED_ONCE) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ScheduleDelayPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = delayPreset == preset,
                        onClick = { delayPreset = preset },
                        shape = CircleShape,
                        label = { Text(preset.label) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("WhatsApp Promo Message *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = {
                    onGenerateWithGemini(
                        campaignName.ifBlank { "${BroadcastCampaignEngine.displayTagLabel(effectiveTag)} Promo" },
                        BroadcastCampaignEngine.displayTagLabel(effectiveTag),
                        discountLabel,
                        promoCode.ifBlank { null },
                        featuredProductName.ifBlank { null },
                        expiryDateIso.ifBlank { null },
                        tone
                    )
                },
                enabled = aiDraftState !is UiState.Loading,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("broadcast_generate_ai_button")
            ) {
                if (aiDraftState is UiState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Drafting...")
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Draft with Gemini AI")
                }
            }
        }

        if (aiDraftState is UiState.Error) {
            Text(
                text = aiDraftState.message,
                style = MaterialTheme.typography.bodySmall,
                color = StatusDanger,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("{{first_name}}", "{{discount}}", "{{code}}", "{{expiry}}", "{{product}}").forEach { tokenTag ->
                FilterChip(
                    selected = false,
                    onClick = { messageTemplate = "$messageTemplate $tokenTag".trim() },
                    shape = CircleShape,
                    label = { Text(tokenTag, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = messageTemplate,
            onValueChange = {
                messageTemplate = it
                validationError = null
            },
            label = { Text("Promo Message Template") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("broadcast_message_input")
        )

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.subtleSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Live Preview for ${sampleCustomer.name}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.primaryBrand
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = livePreview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Log sent promos to Inbox", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Creates an outbound WhatsApp record per dispatched buyer.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
            Switch(
                checked = autoLogToInbox,
                onCheckedChange = { autoLogToInbox = it }
            )
        }

        if (validationError != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(validationError!!, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BroadcastQueueRunnerDialog(
    campaign: BroadcastCampaign,
    business: Business,
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onSendNextRecipient: (BroadcastRecipient) -> Unit,
    onSkipRecipient: (BroadcastRecipient, Boolean) -> Unit,
    onResetQueue: () -> Unit,
    cloudApiReady: Boolean = false,
    isDispatching: Boolean = false
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val queue = remember(campaign, business, customers) {
        BroadcastCampaignEngine.buildDispatchQueue(campaign, business, customers)
    }
    val nextRecipient = queue.firstOrNull()
    val totalTarget = (campaign.dispatchedCustomerIds.size + queue.size).coerceAtLeast(1)
    val completedSteps = campaign.dispatchedCustomerIds.size
    val progress = (completedSteps.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = {
            Column {
                Text(campaign.campaignName, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Audience: ${BroadcastCampaignEngine.displayTagLabel(campaign.targetTag)} · Sent ${campaign.sentCount} · Skipped ${campaign.skippedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = ChannelWhatsApp
                )
                Text(
                    text = if (nextRecipient != null) {
                        "${queue.size} recipient(s) remaining in queue"
                    } else {
                        "All matching contacts have been processed"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (nextRecipient != null) tokens.primaryBrand else StatusSuccess
                )

                if (nextRecipient != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.subtleSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nextRecipient.customer.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${nextRecipient.rawPhone} (+${nextRecipient.e164Digits})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                }
                                StatusPill(
                                    label = "Next Up",
                                    containerColor = StatusInfoContainer,
                                    contentColor = StatusInfo
                                )
                            }

                            if (nextRecipient.customer.tags.orEmpty().isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    nextRecipient.customer.tags.orEmpty().forEach { tag ->
                                        StatusPill(
                                            label = tag,
                                            containerColor = tokens.accentSoft,
                                            contentColor = tokens.primaryBrand
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = tokens.cardBorder)
                            Text(
                                text = nextRecipient.renderedMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Text(
                        text = if (cloudApiReady) {
                            "Meta Cloud API is active: tapping Send dispatches live via Graph API, with automatic WhatsApp app fallback if delivery fails."
                        } else {
                            "Android & WhatsApp require your tap to send each personalized chat. Tapping below opens WhatsApp pre-filled and advances this queue."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                SystemActions.copyToClipboard(context, "Promo Message", nextRecipient.renderedMessage)
                            },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("broadcast_copy_recipient_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = { onSkipRecipient(nextRecipient, false) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("broadcast_skip_recipient_button")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Skip")
                        }
                    }
                    OutlinedButton(
                        onClick = { onSkipRecipient(nextRecipient, true) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("broadcast_optout_recipient_button")
                    ) {
                        Icon(Icons.Rounded.DoNotDisturbOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Customer Opted Out")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StatusSuccessContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusSuccess)
                                Text(
                                    text = "Broadcast Batch Complete",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusSuccess
                                )
                            }
                            Text(
                                text = "Delivered ${campaign.sentCount} personalized WhatsApp promos (${campaign.skippedCount} skipped, ${campaign.optedOutCustomerIds.size} opted out).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            campaign.scheduledAtMillis?.takeIf { it > System.currentTimeMillis() }?.let { nextRun ->
                                Text(
                                    text = "Next recurring drop queued for ${DateFormatters.formatEpochMillis(nextRun)}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StatusSuccess
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (nextRecipient != null) {
                Button(
                    onClick = {
                        if (!cloudApiReady) {
                            SystemActions.openUrl(context, nextRecipient.whatsappUrl)
                        }
                        onSendNextRecipient(nextRecipient)
                    },
                    enabled = !isDispatching,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = ChannelWhatsApp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("broadcast_send_next_button")
                ) {
                    if (isDispatching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending…")
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (cloudApiReady) "Send via Cloud API & Next" else "Send in WhatsApp & Next")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onResetQueue,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("broadcast_reset_queue_button")
                ) {
                    Text("Re-Run Queue")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("broadcast_close_runner_button")
            ) {
                Text("Close")
            }
        }
    )
}
