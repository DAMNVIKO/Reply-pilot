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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AutoReplyMatcher
import com.example.core.AutoReplyStarterPreset
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType
import com.example.data.model.UserAccount
import com.example.data.repository.AutoReplyTemplateGeneration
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
import com.example.ui.viewmodel.AutoReplySimulationResult
import com.example.ui.viewmodel.UiState

private enum class RuleFilter(val label: String) {
    ALL("All Rules"),
    ENABLED("Enabled"),
    PAUSED("Paused"),
    GEMINI_DYNAMIC("Gemini Dynamic"),
    FIXED_TEMPLATE("Fixed Reply")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoReplyRulesScreen(
    business: Business,
    userAccount: UserAccount?,
    rules: List<AutoReplyRule>,
    isSaving: Boolean,
    ruleAiDraftState: UiState<AutoReplyTemplateGeneration>?,
    ruleSimulationState: UiState<AutoReplySimulationResult>?,
    isExpanded: Boolean,
    onSaveRule: (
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
    ) -> Unit,
    onInstallPreset: (AutoReplyStarterPreset) -> Unit,
    onToggleRule: (AutoReplyRule, Boolean) -> Unit,
    onDeleteRule: (AutoReplyRule) -> Unit,
    onGenerateTemplateWithGemini: (
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        tone: ReplyTone,
        aiInstruction: String?
    ) -> Unit,
    onClearAiDraftState: () -> Unit,
    onTestIncomingMessage: (String, String, Boolean) -> Unit,
    onClearSimulationState: () -> Unit,
    onLogSimulationToInbox: (AutoReplySimulationResult) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPricing: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(RuleFilter.ALL) }
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<AutoReplyRule?>(null) }
    var showSimulatorDialog by remember { mutableStateOf(false) }

    val starterPresets = remember(business.name, business.state) {
        AutoReplyMatcher.starterPresets(business.name, business.state ?: "Lagos")
    }

    val filteredRules = remember(rules, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase()
        rules.filter { rule ->
            val matchFilter = when (activeFilter) {
                RuleFilter.ALL -> true
                RuleFilter.ENABLED -> rule.enabled
                RuleFilter.PAUSED -> !rule.enabled
                RuleFilter.GEMINI_DYNAMIC -> rule.replyModeEnum() == AutoReplyMode.GEMINI_DYNAMIC
                RuleFilter.FIXED_TEMPLATE -> rule.replyModeEnum() == AutoReplyMode.GEMINI_DRAFTED_STATIC
            }
            val matchSearch = q.isEmpty() ||
                rule.ruleName.lowercase().contains(q) ||
                rule.responseTemplate.lowercase().contains(q) ||
                rule.triggerKeywords.any { it.lowercase().contains(q) }
            matchFilter && matchSearch
        }
    }

    val enabledCount = remember(rules) { rules.count { it.enabled } }
    val dynamicCount = remember(rules) { rules.count { it.replyModeEnum() == AutoReplyMode.GEMINI_DYNAMIC } }
    val totalTriggers = remember(rules) { rules.sumOf { it.triggerCount } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 28.dp)
    ) {
        item {
            PageHeader(
                title = "WhatsApp Auto-Reply",
                subtitle = "Custom trigger rules and Gemini-powered customer replies",
                primaryActionLabel = "New Rule",
                primaryActionIcon = Icons.Rounded.Add,
                onPrimaryAction = {
                    editingRule = null
                    onClearAiDraftState()
                    showEditorDialog = true
                },
                secondaryActionLabel = "Test Incoming Message",
                onSecondaryAction = {
                    onClearSimulationState()
                    showSimulatorDialog = true
                }
            )
        }

        // Play-compliant WhatsApp Cloud API & In-App Responder
        item {
            WhatsAppLiveResponderCard(
                cloudApiConnected = business.whatsappConnected == true,
                onOpenSettings = onOpenSettings
            )
        }

        // Honest WhatsApp Cloud API Status Banner
        item {
            val isLinked = business.whatsappConnected == true
            Surface(
                color = if (isLinked) StatusSuccessContainer else StatusInfoContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isLinked) {
                                "WhatsApp Business IDs saved (webhook sync active on server endpoint)"
                            } else {
                                "Meta WhatsApp Cloud API setup incomplete"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isLinked) StatusSuccess else StatusInfo
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isLinked) {
                                "Rules match incoming enquiries automatically. Use Test Incoming Message anytime to preview Gemini output."
                            } else {
                                "Build and test rules with Gemini now; connect your WABA ID and Phone Number ID in Settings to activate live webhook delivery."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isLinked) StatusSuccess else StatusInfo
                        )
                    }
                    if (!isLinked) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("auto_reply_open_settings_button")
                        ) {
                            Text("Settings")
                        }
                    }
                }
            }
        }

        // Metrics Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AutoReplyStatCard(
                    label = "Active Rules",
                    value = "$enabledCount / ${rules.size}",
                    modifier = Modifier.weight(1f)
                )
                AutoReplyStatCard(
                    label = "Gemini Mode",
                    value = dynamicCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                AutoReplyStatCard(
                    label = "Matches Run",
                    value = totalTriggers.toString(),
                    modifier = Modifier.weight(1f)
                )
                if (userAccount != null) {
                    ReplyPilotCard(
                        onClick = onOpenPricing,
                        modifier = Modifier.weight(1f).testTag("auto_reply_credits_card")
                    ) {
                        Text("AI Credits", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = userAccount.remainingCredits().toString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.primaryBrand
                        )
                    }
                }
            }
        }

        // Search & Filter Controls
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search rule name, trigger keyword, or reply...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().testTag("auto_reply_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RuleFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        shape = CircleShape,
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("auto_reply_filter_${filter.name.lowercase()}")
                    )
                }
            }
        }

        // One-tap Starter Templates strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick-Start Templates", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = {
                            onClearSimulationState()
                            showSimulatorDialog = true
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("auto_reply_test_inline_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simulate Chat")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(starterPresets, key = { it.ruleName }) { preset ->
                        val alreadyExists = rules.any { it.ruleName.equals(preset.ruleName, ignoreCase = true) }
                        ReplyPilotCard(modifier = Modifier.width(248.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    label = preset.matchType.label,
                                    containerColor = tokens.accentSoft,
                                    contentColor = tokens.primaryBrand
                                )
                                StatusPill(
                                    label = if (preset.replyMode == AutoReplyMode.GEMINI_DYNAMIC) "Gemini" else "Fixed",
                                    containerColor = StatusInfoContainer,
                                    contentColor = StatusInfo
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = preset.ruleName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Triggers: ${preset.keywords.joinToString(", ")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onInstallPreset(preset) },
                                enabled = !isSaving && !alreadyExists,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("install_preset_${preset.ruleName.lowercase().replace(" ", "_")}")
                            ) {
                                Text(if (alreadyExists) "Added" else "Add Rule")
                            }
                        }
                    }
                }
            }
        }

        if (filteredRules.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.Quickreply,
                    title = if (rules.isEmpty()) "No WhatsApp auto-reply rules yet" else "No rules match your filter",
                    message = if (rules.isEmpty()) {
                        "Create custom keyword or intent triggers and let Gemini draft accurate catalog-grounded WhatsApp responses."
                    } else {
                        "Clear your search or switch filter chips to view other configured rules."
                    },
                    actionLabel = if (rules.isEmpty()) "Create First Rule" else "Reset Filter",
                    onAction = {
                        if (rules.isEmpty()) {
                            editingRule = null
                            onClearAiDraftState()
                            showEditorDialog = true
                        } else {
                            searchQuery = ""
                            activeFilter = RuleFilter.ALL
                        }
                    }
                )
            }
        } else {
            items(filteredRules, key = { it.id }) { rule ->
                AutoReplyRuleCard(
                    rule = rule,
                    onToggle = { checked -> onToggleRule(rule, checked) },
                    onEdit = {
                        editingRule = rule
                        onClearAiDraftState()
                        showEditorDialog = true
                    },
                    onDelete = { onDeleteRule(rule) }
                )
            }
        }
    }

    if (showEditorDialog) {
        AutoReplyRuleEditorDialog(
            initialRule = editingRule,
            business = business,
            isSaving = isSaving,
            aiDraftState = ruleAiDraftState,
            onDismiss = {
                showEditorDialog = false
                onClearAiDraftState()
            },
            onGenerateWithGemini = onGenerateTemplateWithGemini,
            onSave = { name, keywords, matchType, mode, tone, instruction, template, enabled, afterHours, handover, priority ->
                onSaveRule(
                    editingRule?.id,
                    name,
                    keywords,
                    matchType,
                    mode,
                    tone,
                    instruction,
                    template,
                    enabled,
                    afterHours,
                    handover,
                    priority
                )
                showEditorDialog = false
                onClearAiDraftState()
            }
        )
    }

    if (showSimulatorDialog) {
        AutoReplySimulatorDialog(
            business = business,
            rulesCount = enabledCount,
            simulationState = ruleSimulationState,
            onDismiss = {
                showSimulatorDialog = false
                onClearSimulationState()
            },
            onRunTest = onTestIncomingMessage,
            onLogToInbox = { sim ->
                onLogSimulationToInbox(sim)
                showSimulatorDialog = false
                onClearSimulationState()
            }
        )
    }
}

@Composable
private fun AutoReplyStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutoReplyRuleCard(
    rule: AutoReplyRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    val isDynamic = rule.replyModeEnum() == AutoReplyMode.GEMINI_DYNAMIC

    ReplyPilotCard(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("auto_reply_rule_card_${rule.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = "Priority ${rule.priority}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = tokens.mutedText
                    )
                    StatusPill(
                        label = rule.replyModeEnum().label,
                        containerColor = if (isDynamic) tokens.accentSoft else StatusInfoContainer,
                        contentColor = if (isDynamic) tokens.primaryBrand else StatusInfo
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = rule.ruleName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = rule.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("rule_toggle_${rule.id}")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatusPill(
                label = rule.matchTypeEnum().label,
                containerColor = ChannelWhatsApp.copy(alpha = 0.14f),
                contentColor = ChannelWhatsApp
            )
            rule.triggerKeywords.take(6).forEach { keyword ->
                StatusPill(
                    label = keyword,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }
            if (rule.triggerKeywords.size > 6) {
                StatusPill(
                    label = "+${rule.triggerKeywords.size - 6} more",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = tokens.mutedText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isDynamic) Icons.Rounded.Psychology else Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = tokens.primaryBrand,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDynamic) "Gemini Guidance & Fallback Template" else "Saved Reply Template",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.primaryBrand
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = rule.responseTemplate,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                if (!rule.aiInstruction.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "AI Instruction: ${rule.aiInstruction}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (rule.onlyAfterHours || rule.handoverAfterReply) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (rule.onlyAfterHours) {
                    Surface(
                        color = StatusWarningContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = StatusWarning, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("After-hours only", style = MaterialTheme.typography.labelSmall, color = StatusWarning)
                        }
                    }
                }
                if (rule.handoverAfterReply) {
                    Surface(
                        color = StatusInfoContainer,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Flags staff handover", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                        }
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.cardBorder)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append("${rule.toneEnum().label} tone · ${rule.triggerCount} triggered")
                    if (!rule.lastTriggeredIso.isNullOrBlank()) {
                        append(" · Last ${rule.lastTriggeredIso}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("rule_edit_${rule.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit rule")
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("rule_delete_${rule.id}")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete rule", tint = StatusDanger)
                }
            }
        }
    }
}
