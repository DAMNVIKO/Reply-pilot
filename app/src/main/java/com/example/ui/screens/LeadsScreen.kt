package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.ChannelType
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.StaffMember
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ChannelTag
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.ResponsiveFieldPair
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LeadsScreen(
    business: Business,
    leads: List<Lead>,
    staffMembers: List<StaffMember>,
    isExpanded: Boolean,
    onSaveLead: (String?, String?, String, String, ChannelType, String, BuyingIntent, Long, LeadStage, String?, String?, List<String>) -> Unit,
    onUpdateLeadStage: (String, LeadStage) -> Unit,
    onConvertLead: (Lead) -> Unit,
    onDeleteLead: (Lead) -> Unit
) {
    val context = LocalContext.current
    val cur = business.currency
    var showFormDialog by remember { mutableStateOf(false) }
    var editingLead by remember { mutableStateOf<Lead?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Leads",
                subtitle = "${leads.size} prospects · Pipeline ${CurrencyFormat.formatNaira(leads.filter { it.stageEnum() != LeadStage.LOST }.sumOf { it.estimatedValueKobo }, cur)}",
                primaryActionLabel = "Add Lead",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingLead = null
                    showFormDialog = true
                },
                secondaryActionLabel = if (leads.isNotEmpty()) "Export CSV" else null,
                onSecondaryAction = {
                    val csv = buildString {
                        appendLine("Name,Phone,Channel,Intent,Stage,EstimatedNaira,Interest")
                        leads.forEach { l ->
                            appendLine("\"${l.customerName}\",\"${l.phone}\",\"${l.sourceChannel}\",\"${l.buyingIntent}\",\"${l.stage}\",${l.estimatedValueKobo / 100},\"${l.interestDescription.orEmpty()}\"")
                        }
                    }
                    SystemActions.shareText(context, "${business.name} Leads CSV", csv)
                }
            )
        }

        item {
            LeadsCrmContent(
                currencySymbol = cur,
                leads = leads,
                onOpenNewLead = {
                    editingLead = null
                    showFormDialog = true
                },
                onEditLead = { lead ->
                    editingLead = lead
                    showFormDialog = true
                },
                onUpdateLeadStage = onUpdateLeadStage,
                onConvertLead = onConvertLead,
                onDeleteLead = onDeleteLead
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showFormDialog) {
        LeadFormDialog(
            initial = editingLead,
            staffMembers = staffMembers,
            onDismiss = { showFormDialog = false },
            onSave = { name, phone, ch, interest, intent, valueKobo, stage, nextDate, staff, tags ->
                onSaveLead(editingLead?.id, editingLead?.customerId, name, phone, ch, interest, intent, valueKobo, stage, nextDate, staff, tags)
                showFormDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LeadsCrmContent(
    currencySymbol: String,
    leads: List<Lead>,
    onOpenNewLead: () -> Unit,
    onEditLead: (Lead) -> Unit,
    onUpdateLeadStage: (String, LeadStage) -> Unit,
    onConvertLead: (Lead) -> Unit,
    onDeleteLead: (Lead) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf<LeadStage?>(null) }

    val filtered = remember(leads, searchQuery, stageFilter) {
        val q = searchQuery.trim().lowercase()
        leads.filter { lead ->
            val matchStage = stageFilter == null || lead.stageEnum() == stageFilter
            val matchText = q.isEmpty() ||
                lead.customerName.lowercase().contains(q) ||
                lead.phone.contains(q) ||
                lead.interestDescription.orEmpty().lowercase().contains(q)
            matchStage && matchText
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search lead name, phone, or interest...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().testTag("leads_search_input")
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = stageFilter == null,
                onClick = { stageFilter = null },
                shape = CircleShape,
                label = { Text("All Stages") }
            )
            LeadStage.entries.forEach { st ->
                FilterChip(
                    selected = stageFilter == st,
                    onClick = { stageFilter = if (stageFilter == st) null else st },
                    shape = CircleShape,
                    label = { Text(st.label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.AutoGraph,
                title = "No leads in pipeline",
                message = "Capture prospects from WhatsApp, Instagram, TikTok, or your Website Chat widget to track conversions.",
                actionLabel = "Add Lead",
                onAction = onOpenNewLead
            )
        } else {
            filtered.forEach { lead ->
                var showStageMenu by remember(lead.id) { mutableStateOf(false) }
                ReplyPilotCard(
                    accentStripColor = when (lead.stageEnum()) {
                        LeadStage.WON -> StatusSuccess
                        LeadStage.LOST -> StatusDanger
                        else -> tokens.primaryBrand
                    },
                    modifier = Modifier.fillMaxWidth().testTag("lead_card_${lead.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lead.customerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(lead.phone, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                        ChannelTag(channel = lead.channelEnum())
                    }
                    if (!lead.interestDescription.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(lead.interestDescription, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            label = lead.intentEnum().label,
                            containerColor = StatusInfoContainer,
                            contentColor = StatusInfo
                        )
                        StatusPill(
                            label = CurrencyFormat.formatNaira(lead.estimatedValueKobo, currencySymbol),
                            containerColor = tokens.accentSoft,
                            contentColor = tokens.primaryBrand
                        )
                        if (!lead.nextFollowUpDate.isNullOrBlank()) {
                            StatusPill(
                                label = "Follow up: ${lead.nextFollowUpDate}",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = tokens.mutedText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            OutlinedButton(
                                onClick = { showStageMenu = true },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Stage: ${lead.stageEnum().label}")
                            }
                            DropdownMenu(expanded = showStageMenu, onDismissRequest = { showStageMenu = false }) {
                                LeadStage.entries.forEach { stage ->
                                    DropdownMenuItem(
                                        text = { Text(stage.label) },
                                        onClick = {
                                            showStageMenu = false
                                            onUpdateLeadStage(lead.id, stage)
                                        }
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (lead.customerId == null && lead.stageEnum() != LeadStage.LOST) {
                                TextButton(
                                    onClick = { onConvertLead(lead) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Convert")
                                }
                            } else if (lead.customerId != null) {
                                StatusPill("Converted", StatusSuccessContainer, StatusSuccess)
                            }
                            IconButton(onClick = { onEditLead(lead) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit lead")
                            }
                            IconButton(onClick = { onDeleteLead(lead) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete lead", tint = StatusDanger)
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
internal fun LeadFormDialog(
    initial: Lead?,
    staffMembers: List<StaffMember>,
    onDismiss: () -> Unit,
    onSave: (String, String, ChannelType, String, BuyingIntent, Long, LeadStage, String?, String?, List<String>) -> Unit
) {
    var name by remember { mutableStateOf(initial?.customerName.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone ?: "+234") }
    var channel by remember { mutableStateOf(initial?.channelEnum() ?: ChannelType.WHATSAPP) }
    var interest by remember { mutableStateOf(initial?.interestDescription.orEmpty()) }
    var intent by remember { mutableStateOf(initial?.intentEnum() ?: BuyingIntent.INTERESTED) }
    var valueNaira by remember { mutableStateOf(CurrencyFormat.koboToEditableNaira(initial?.estimatedValueKobo ?: 0L)) }
    var stage by remember { mutableStateOf(initial?.stageEnum() ?: LeadStage.NEW) }
    var nextFollowUp by remember { mutableStateOf(initial?.nextFollowUpDate ?: DateFormatters.todayIso()) }
    var assignedStaff by remember { mutableStateOf(initial?.assignedStaffName ?: staffMembers.firstOrNull()?.name.orEmpty()) }
    var tagsRaw by remember { mutableStateOf(initial?.tags.orEmpty().joinToString(", ")) }

    AdaptiveFormModal(
        title = if (initial == null) "Add Lead" else "Edit Lead",
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }
                    onSave(
                        name.trim(),
                        phone.trim(),
                        channel,
                        interest.trim(),
                        intent,
                        CurrencyFormat.parseNairaInputToKobo(valueNaira),
                        stage,
                        nextFollowUp.trim().ifBlank { null },
                        assignedStaff.trim().ifBlank { null },
                        tags
                    )
                },
                enabled = name.isNotBlank() && phone.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Save Lead") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) { Text("Cancel") }
        }
    ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Prospect name *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+234) *") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = interest, onValueChange = { interest = it }, label = { Text("Product / service interest") }, minLines = 2, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(value = valueNaira, onValueChange = { valueNaira = it }, label = { Text("Estimated value (₦)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            },
            secondField = { mod ->
                OutlinedTextField(value = nextFollowUp, onValueChange = { nextFollowUp = it }, label = { Text("Next follow-up (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            }
        )
        ResponsiveFieldPair(
            firstField = { mod ->
                OutlinedTextField(value = assignedStaff, onValueChange = { assignedStaff = it }, label = { Text("Assigned staff") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            },
            secondField = { mod ->
                OutlinedTextField(value = tagsRaw, onValueChange = { tagsRaw = it }, label = { Text("Tags (comma separated)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = mod)
            }
        )

        Text("Source Channel", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ChannelType.entries.forEach { ch ->
                FilterChip(selected = channel == ch, onClick = { channel = ch }, shape = CircleShape, label = { Text(ch.label) })
            }
        }
        Text("Buying Intent", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BuyingIntent.entries.forEach { bi ->
                FilterChip(selected = intent == bi, onClick = { intent = bi }, shape = CircleShape, label = { Text(bi.label) })
            }
        }
        Text("Stage", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LeadStage.entries.forEach { st ->
                FilterChip(selected = stage == st, onClick = { stage = st }, shape = CircleShape, label = { Text(st.label) })
            }
        }
    }
}
