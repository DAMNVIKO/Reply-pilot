package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.BroadcastCampaignEngine
import com.example.core.BroadcastRecipient
import com.example.core.BroadcastStarterPreset
import com.example.core.DateFormatters
import com.example.core.WhatsAppCloudClient
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.repository.BroadcastCampaignCopyGeneration
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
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
import com.example.ui.viewmodel.UiState

private enum class CampaignStatusFilter(val label: String) {
    ALL("All"),
    ACTIVE("Ready & Active"),
    SCHEDULED("Scheduled"),
    COMPLETED("Completed"),
    PAUSED("Paused")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BroadcastCampaignsScreen(
    business: Business,
    campaigns: List<BroadcastCampaign>,
    customers: List<Customer>,
    products: List<Product>,
    aiDraftState: UiState<BroadcastCampaignCopyGeneration>?,
    isExpanded: Boolean,
    onSaveCampaign: (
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
    ) -> Unit,
    onInstallPreset: (BroadcastStarterPreset) -> Unit,
    onGenerateCopyWithGemini: (
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        featuredProductName: String?,
        expiryDateIso: String?,
        tone: ReplyTone
    ) -> Unit,
    onClearAiDraftState: () -> Unit,
    onRecordRecipientSent: (BroadcastCampaign, BroadcastRecipient) -> Unit,
    onRecordRecipientSkipped: (BroadcastCampaign, BroadcastRecipient, Boolean) -> Unit,
    onTogglePause: (BroadcastCampaign) -> Unit,
    onResetQueue: (BroadcastCampaign) -> Unit,
    onDeleteCampaign: (BroadcastCampaign) -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenSettings: () -> Unit,
    isDispatchingCloudWa: Boolean = false,
    onSendViaCloudApi: ((BroadcastCampaign, BroadcastRecipient) -> Unit)? = null
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val cloudApiReady = remember(business, context) {
        WhatsAppCloudClient.isCloudApiReady(context, business)
    }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(CampaignStatusFilter.ALL) }
    var selectedTagFilter by remember { mutableStateOf<String?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<BroadcastCampaign?>(null) }
    var runningCampaignId by remember { mutableStateOf<String?>(null) }

    val tagSummaries = remember(customers) {
        BroadcastCampaignEngine.collectAvailableTagSummaries(customers)
    }
    val starterPresets = remember(business.name) {
        BroadcastCampaignEngine.starterPresets(business.name)
    }

    val runningCampaign = remember(campaigns, runningCampaignId) {
        runningCampaignId?.let { id -> campaigns.firstOrNull { it.id == id } }
    }

    val filteredCampaigns = remember(campaigns, searchQuery, statusFilter, selectedTagFilter) {
        val q = searchQuery.trim().lowercase()
        campaigns.filter { c ->
            val st = c.statusEnum()
            val matchesStatus = when (statusFilter) {
                CampaignStatusFilter.ALL -> true
                CampaignStatusFilter.ACTIVE -> st == BroadcastCampaignStatus.READY || st == BroadcastCampaignStatus.IN_PROGRESS || st == BroadcastCampaignStatus.DRAFT
                CampaignStatusFilter.SCHEDULED -> st == BroadcastCampaignStatus.SCHEDULED
                CampaignStatusFilter.COMPLETED -> st == BroadcastCampaignStatus.COMPLETED
                CampaignStatusFilter.PAUSED -> st == BroadcastCampaignStatus.PAUSED
            }
            val matchesTag = selectedTagFilter.isNullOrBlank() || c.targetTag.equals(selectedTagFilter, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                c.campaignName.lowercase().contains(q) ||
                c.targetTag.lowercase().contains(q) ||
                c.discountLabel.lowercase().contains(q) ||
                c.promoCode.orEmpty().lowercase().contains(q) ||
                c.messageTemplate.lowercase().contains(q)
            matchesStatus && matchesTag && matchesQuery
        }
    }

    val totalSent = remember(campaigns) { campaigns.sumOf { it.sentCount } }
    val activeCount = remember(campaigns) {
        campaigns.count {
            it.statusEnum() == BroadcastCampaignStatus.READY ||
                it.statusEnum() == BroadcastCampaignStatus.IN_PROGRESS ||
                it.statusEnum() == BroadcastCampaignStatus.SCHEDULED
        }
    }
    val totalTaggedWa = remember(tagSummaries) {
        tagSummaries.firstOrNull { it.tagKey == BroadcastCampaignEngine.TAG_ALL_TAGGED }?.validWhatsAppCount ?: 0
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp)
            .testTag("broadcast_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "WhatsApp Broadcasts",
                subtitle = "Targeted promo & discount campaigns for tagged customer groups",
                primaryActionLabel = "New Broadcast",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingCampaign = null
                    showEditorDialog = true
                },
                secondaryActionLabel = "Customer Tags",
                onSecondaryAction = onOpenCustomers,
                modifier = Modifier.testTag("broadcast_header")
            )
        }

        // Honest Android / WhatsApp Broadcast Mechanics Card
        item {
            ReplyPilotCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = ChannelWhatsApp,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "Segmented WhatsApp Promo Automation",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    cloudApiReady -> "Live Meta Cloud API ready · Send promos directly with automatic WhatsApp app fallback"
                                    business.whatsappConnected == true -> "Meta Cloud IDs linked · Add access token in Settings for direct Cloud API dispatch"
                                    else -> "Segments tagged buyers, drafts promos with Gemini AI & launches 1-tap pre-filled WhatsApp chats"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    StatusPill(
                        label = "$totalTaggedWa Tagged WA",
                        containerColor = StatusSuccessContainer,
                        contentColor = StatusSuccess
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BroadcastMetricChip(label = "Campaigns", value = "${campaigns.size}")
                    BroadcastMetricChip(label = "Active / Queued", value = "$activeCount")
                    BroadcastMetricChip(label = "Promos Sent", value = "$totalSent")
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("WhatsApp API Settings")
                    }
                }
            }
        }

        // Tag Audience Segments
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Audience Segments by Tag",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTagFilter == null,
                            onClick = { selectedTagFilter = null },
                            shape = CircleShape,
                            label = { Text("All Segments") }
                        )
                    }
                    items(tagSummaries, key = { it.tagKey }) { tag ->
                        FilterChip(
                            selected = selectedTagFilter.equals(tag.tagKey, ignoreCase = true),
                            onClick = {
                                selectedTagFilter = if (selectedTagFilter.equals(tag.tagKey, ignoreCase = true)) null else tag.tagKey
                            },
                            shape = CircleShape,
                            leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("${tag.displayName} · ${tag.validWhatsAppCount}") },
                            modifier = Modifier.testTag("audience_filter_${tag.tagKey.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }
        }

        // Starter Templates
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1-Tap Promo Templates",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(starterPresets, key = { it.campaignName }) { preset ->
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = androidx.compose.foundation.BorderStroke(0.85.dp, tokens.cardBorder),
                            modifier = Modifier.width(256.dp)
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
                                    StatusPill(
                                        label = preset.targetTag,
                                        containerColor = tokens.accentSoft,
                                        contentColor = tokens.primaryBrand
                                    )
                                    StatusPill(
                                        label = preset.discountLabel,
                                        containerColor = StatusWarningContainer,
                                        contentColor = StatusWarning
                                    )
                                }
                                Text(
                                    text = preset.campaignName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Code: ${preset.promoCode} · ${preset.scheduleMode.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                                OutlinedButton(
                                    onClick = { onInstallPreset(preset) },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("install_preset_${preset.promoCode.lowercase()}")
                                ) {
                                    Text("Use Template")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search & Status Filter
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search campaigns, customer tags, or promo codes...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = tokens.cardBorder
                ),
                modifier = Modifier.fillMaxWidth().testTag("broadcast_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CampaignStatusFilter.entries.forEach { f ->
                    FilterChip(
                        selected = statusFilter == f,
                        onClick = { statusFilter = f },
                        shape = CircleShape,
                        label = { Text(f.label) }
                    )
                }
            }
        }

        if (filteredCampaigns.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Campaign,
                    title = if (campaigns.isEmpty()) "No broadcast campaigns yet" else "No matching campaigns",
                    message = if (campaigns.isEmpty()) {
                        "Create your first WhatsApp promo campaign for a tagged customer group or install a 1-tap template above."
                    } else {
                        "Adjust your tag or status filter to view other campaigns."
                    },
                    actionLabel = "Create Broadcast",
                    onAction = {
                        editingCampaign = null
                        showEditorDialog = true
                    }
                )
            }
        } else {
            items(filteredCampaigns, key = { it.id }) { campaign ->
                val queue = remember(campaign, business, customers) {
                    BroadcastCampaignEngine.buildDispatchQueue(campaign, business, customers)
                }
                val totalEligible = (campaign.dispatchedCustomerIds.size + queue.size)
                    .coerceAtLeast(campaign.targetCount.toInt())
                val statusEnum = campaign.statusEnum()
                val (statusBg, statusFg) = when (statusEnum) {
                    BroadcastCampaignStatus.READY, BroadcastCampaignStatus.COMPLETED -> StatusSuccessContainer to StatusSuccess
                    BroadcastCampaignStatus.IN_PROGRESS -> StatusInfoContainer to StatusInfo
                    BroadcastCampaignStatus.SCHEDULED -> StatusWarningContainer to StatusWarning
                    BroadcastCampaignStatus.PAUSED, BroadcastCampaignStatus.DRAFT -> tokens.subtleSurface to tokens.mutedText
                }

                ReplyPilotCard(modifier = Modifier.testTag("broadcast_card_${campaign.id}")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = campaign.campaignName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StatusPill(label = statusEnum.label, containerColor = statusBg, contentColor = statusFg)
                                StatusPill(
                                    label = "Tag: ${BroadcastCampaignEngine.displayTagLabel(campaign.targetTag)}",
                                    containerColor = tokens.accentSoft,
                                    contentColor = tokens.primaryBrand
                                )
                                if (campaign.discountLabel.isNotBlank()) {
                                    StatusPill(
                                        label = listOfNotNull(
                                            campaign.discountLabel.takeIf { it.isNotBlank() },
                                            campaign.promoCode?.takeIf { it.isNotBlank() }?.let { "Code: $it" }
                                        ).joinToString(" · "),
                                        containerColor = StatusWarningContainer,
                                        contentColor = StatusWarning
                                    )
                                }
                            }
                        }

                        Row {
                            IconButton(
                                onClick = { onTogglePause(campaign) },
                                modifier = Modifier.testTag("broadcast_pause_${campaign.id}")
                            ) {
                                Icon(
                                    imageVector = if (statusEnum == BroadcastCampaignStatus.PAUSED) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                                    contentDescription = if (statusEnum == BroadcastCampaignStatus.PAUSED) "Resume campaign" else "Pause campaign",
                                    tint = tokens.primaryBrand
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingCampaign = campaign
                                    showEditorDialog = true
                                },
                                modifier = Modifier.testTag("broadcast_edit_${campaign.id}")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit campaign", tint = tokens.primaryBrand)
                            }
                            IconButton(
                                onClick = { onDeleteCampaign(campaign) },
                                modifier = Modifier.testTag("broadcast_delete_${campaign.id}")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete campaign", tint = StatusDanger)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = campaign.messageTemplate,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(14.dp), tint = tokens.mutedText)
                            Text(
                                text = buildString {
                                    append(campaign.scheduleModeEnum().label)
                                    campaign.scheduledAtMillis?.takeIf { it > 0L }?.let { ts ->
                                        append(" · Next: ${DateFormatters.formatEpochMillis(ts)}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                        Text(
                            text = "${campaign.sentCount} sent · ${queue.size} queued",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.primaryBrand
                        )
                    }

                    if (totalEligible > 0) {
                        Spacer(modifier = Modifier.height(8.dp))
                        val fraction = (campaign.dispatchedCustomerIds.size.toFloat() / totalEligible.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = ChannelWhatsApp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = tokens.cardBorder)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (queue.isNotEmpty() && statusEnum != BroadcastCampaignStatus.PAUSED) {
                            Button(
                                onClick = { runningCampaignId = campaign.id },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ChannelWhatsApp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("broadcast_launch_${campaign.id}")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Launch Queue (${queue.size})")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onResetQueue(campaign) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("broadcast_rerun_${campaign.id}")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (statusEnum == BroadcastCampaignStatus.PAUSED) "Paused · Reset"
                                    else if (queue.isEmpty() && campaign.dispatchedCustomerIds.isNotEmpty()) "Re-Run Queue"
                                    else "No Matching Numbers"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        BroadcastCampaignEditorDialog(
            business = business,
            existing = editingCampaign,
            customers = customers,
            products = products,
            tagSummaries = tagSummaries,
            aiDraftState = aiDraftState,
            isExpanded = isExpanded,
            onDismiss = {
                showEditorDialog = false
                editingCampaign = null
            },
            onGenerateWithGemini = onGenerateCopyWithGemini,
            onClearAiDraftState = onClearAiDraftState,
            onSave = { id, name, tag, discount, code, expiry, prod, template, tone, schedule, schedMillis, autoLog ->
                onSaveCampaign(id, name, tag, discount, code, expiry, prod, template, tone, schedule, schedMillis, autoLog)
                showEditorDialog = false
                editingCampaign = null
            }
        )
    }

    if (runningCampaign != null) {
        BroadcastQueueRunnerDialog(
            campaign = runningCampaign,
            business = business,
            customers = customers,
            onDismiss = { runningCampaignId = null },
            onSendNextRecipient = { recipient ->
                if (cloudApiReady && onSendViaCloudApi != null) {
                    onSendViaCloudApi(runningCampaign, recipient)
                } else {
                    onRecordRecipientSent(runningCampaign, recipient)
                }
            },
            onSkipRecipient = { recipient, optOut -> onRecordRecipientSkipped(runningCampaign, recipient, optOut) },
            onResetQueue = { onResetQueue(runningCampaign) },
            cloudApiReady = cloudApiReady,
            isDispatching = isDispatchingCloudWa
        )
    }
}

@Composable
private fun BroadcastMetricChip(label: String, value: String) {
    val tokens = LocalBrandTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.subtleSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.LocalOffer, contentDescription = null, modifier = Modifier.size(14.dp), tint = tokens.primaryBrand)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
        }
    }
}
