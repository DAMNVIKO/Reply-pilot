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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AutoReplyMatcher
import com.example.core.SystemActions
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType
import com.example.data.repository.AutoReplyTemplateGeneration
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.AutoReplySimulationResult
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoReplyRuleEditorDialog(
    initialRule: AutoReplyRule?,
    business: Business,
    isSaving: Boolean,
    aiDraftState: UiState<AutoReplyTemplateGeneration>?,
    onDismiss: () -> Unit,
    onGenerateWithGemini: (
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        tone: ReplyTone,
        aiInstruction: String?
    ) -> Unit,
    onSave: (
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
    ) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var ruleName by remember(initialRule?.id) { mutableStateOf(initialRule?.ruleName.orEmpty()) }
    var keywordsText by remember(initialRule?.id) {
        mutableStateOf(initialRule?.triggerKeywords?.joinToString(", ").orEmpty())
    }
    var matchType by remember(initialRule?.id) {
        mutableStateOf(initialRule?.matchTypeEnum() ?: TriggerMatchType.KEYWORDS)
    }
    var replyMode by remember(initialRule?.id) {
        mutableStateOf(initialRule?.replyModeEnum() ?: AutoReplyMode.GEMINI_DYNAMIC)
    }
    var tone by remember(initialRule?.id) {
        mutableStateOf(initialRule?.toneEnum() ?: business.defaultToneEnum())
    }
    var aiInstruction by remember(initialRule?.id) { mutableStateOf(initialRule?.aiInstruction.orEmpty()) }
    var responseTemplate by remember(initialRule?.id) { mutableStateOf(initialRule?.responseTemplate.orEmpty()) }
    var priorityText by remember(initialRule?.id) { mutableStateOf((initialRule?.priority ?: 10L).toString()) }
    var enabled by remember(initialRule?.id) { mutableStateOf(initialRule?.enabled ?: true) }
    var onlyAfterHours by remember(initialRule?.id) { mutableStateOf(initialRule?.onlyAfterHours ?: false) }
    var handoverAfterReply by remember(initialRule?.id) { mutableStateOf(initialRule?.handoverAfterReply ?: false) }

    LaunchedEffect(aiDraftState) {
        val result = (aiDraftState as? UiState.Success)?.data ?: return@LaunchedEffect
        responseTemplate = result.suggestedResponse
        val existingKeywords = AutoReplyMatcher.parseKeywordsInput(keywordsText)
        val merged = (existingKeywords + result.suggestedKeywords)
            .distinctBy { it.lowercase() }
            .take(25)
        if (merged.isNotEmpty()) {
            keywordsText = merged.joinToString(", ")
        }
    }

    val parsedKeywords = AutoReplyMatcher.parseKeywordsInput(keywordsText)
    val parsedPriority = priorityText.toLongOrNull()?.coerceIn(1L, 100L) ?: 10L
    val canSave = !isSaving &&
        ruleName.isNotBlank() &&
        parsedKeywords.isNotEmpty() &&
        responseTemplate.isNotBlank()

    AdaptiveFormModal(
        title = if (initialRule == null) "New WhatsApp Auto-Reply Rule" else "Edit Auto-Reply Rule",
        subtitle = "WhatsApp keyword matching & Gemini draft builder",
        maxDialogWidth = 620.dp,
        onDismiss = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ruleName.trim(),
                        parsedKeywords,
                        matchType,
                        replyMode,
                        tone,
                        aiInstruction.trim().ifBlank { null },
                        responseTemplate.trim(),
                        enabled,
                        onlyAfterHours,
                        handoverAfterReply,
                        parsedPriority
                    )
                },
                enabled = canSave,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("rule_save_button")
            ) {
                Text(if (initialRule == null) "Create Rule" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = CircleShape,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    ) {
                OutlinedTextField(
                    value = ruleName,
                    onValueChange = { ruleName = it },
                    label = { Text("Rule name") },
                    placeholder = { Text("e.g. Spare Parts Price & Stock Check") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rule_name_input")
                )

                Text("Trigger Match Strategy", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TriggerMatchType.entries.forEach { mt ->
                        FilterChip(
                            selected = matchType == mt,
                            onClick = { matchType = mt },
                            shape = CircleShape,
                            label = { Text(mt.label) }
                        )
                    }
                }
                Text(
                    text = matchType.helperText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )

                OutlinedTextField(
                    value = keywordsText,
                    onValueChange = { keywordsText = it },
                    label = { Text("Trigger keywords or phrases (comma separated)") },
                    placeholder = { Text("price, how much, brake pad, available") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rule_keywords_input")
                )

                OutlinedTextField(
                    value = priorityText,
                    onValueChange = { priorityText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Rule priority (1 = highest, 100 = lowest)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rule_priority_input")
                )

                Text("Response Mode", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AutoReplyMode.entries.forEach { mode ->
                        FilterChip(
                            selected = replyMode == mode,
                            onClick = { replyMode = mode },
                            shape = CircleShape,
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text(
                    text = replyMode.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )

                Text("Reply Tone", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReplyTone.entries.forEach { t ->
                        FilterChip(
                            selected = tone == t,
                            onClick = { tone = t },
                            shape = CircleShape,
                            label = { Text(t.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = aiInstruction,
                    onValueChange = { aiInstruction = it },
                    label = { Text("Gemini AI instructions (optional)") },
                    placeholder = { Text("e.g. Mention same-day Ikeja dispatch before 4 PM and verify car model.") },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rule_ai_instruction_input")
                )

                Button(
                    onClick = {
                        onGenerateWithGemini(
                            ruleName.trim(),
                            parsedKeywords,
                            matchType,
                            tone,
                            aiInstruction.trim().ifBlank { null }
                        )
                    },
                    enabled = (ruleName.isNotBlank() || parsedKeywords.isNotEmpty() || aiInstruction.isNotBlank()) &&
                        aiDraftState !is UiState.Loading,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("rule_generate_gemini_button")
                ) {
                    if (aiDraftState is UiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Drafting with Gemini...")
                    } else {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Draft Response & Keywords with Gemini")
                    }
                }

                when (aiDraftState) {
                    is UiState.Error -> {
                        Surface(
                            color = StatusDangerContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiDraftState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        Surface(
                            color = StatusSuccessContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Gemini suggestion applied (${aiDraftState.data.modelUsed}). Review or customize below.",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusSuccess,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    else -> Unit
                }

                OutlinedTextField(
                    value = responseTemplate,
                    onValueChange = { responseTemplate = it },
                    label = {
                        Text(
                            if (replyMode == AutoReplyMode.GEMINI_DYNAMIC) {
                                "Fallback & baseline response template"
                            } else {
                                "WhatsApp auto-reply response"
                            }
                        )
                    },
                    minLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("rule_response_template_input")
                )

                HorizontalDivider()
                RuleSwitchRow("Rule enabled", enabled) { enabled = it }
                RuleSwitchRow("Only trigger after business hours", onlyAfterHours) { onlyAfterHours = it }
                RuleSwitchRow("Request staff handover after reply", handoverAfterReply) { handoverAfterReply = it }
    }
}

@Composable
private fun RuleSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoReplySimulatorDialog(
    business: Business,
    rulesCount: Int,
    simulationState: UiState<AutoReplySimulationResult>?,
    onDismiss: () -> Unit,
    onRunTest: (String, String, Boolean) -> Unit,
    onLogToInbox: (AutoReplySimulationResult) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var customerName by remember { mutableStateOf("Chinedu Okafor") }
    var incomingMessage by remember {
        mutableStateOf("Good afternoon, do you have brake pads for Toyota Camry 2015 and how much?")
    }
    var simulateAfterHours by remember { mutableStateOf(false) }

    val samplePrompts = remember {
        listOf(
            "Price & Stock" to "Good afternoon, do you have brake pads for Toyota Camry 2015 and how much?",
            "Delivery Fee" to "How much is dispatch delivery to Lekki Phase 1 today?",
            "Bank Transfer" to "Please send your bank account details so I can make transfer now",
            "After Hours" to "Hello, are you still open this evening?"
        )
    }

    AdaptiveFormModal(
        title = "Test Incoming WhatsApp Message",
        maxDialogWidth = 620.dp,
        onDismiss = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    ) {
                Text(
                    text = "Evaluates $rulesCount active rules for ${business.name} by priority and previews the WhatsApp reply.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    samplePrompts.forEach { (chipLabel, sampleText) ->
                        FilterChip(
                            selected = incomingMessage == sampleText,
                            onClick = {
                                incomingMessage = sampleText
                                if (chipLabel == "After Hours") simulateAfterHours = true
                            },
                            shape = CircleShape,
                            label = { Text(chipLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Customer name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sim_customer_name_input")
                )

                OutlinedTextField(
                    value = incomingMessage,
                    onValueChange = { incomingMessage = it },
                    label = { Text("Simulated customer WhatsApp message") },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sim_message_input")
                )

                RuleSwitchRow("Simulate outside business hours", simulateAfterHours) {
                    simulateAfterHours = it
                }

                Button(
                    onClick = {
                        onRunTest(customerName.trim(), incomingMessage.trim(), simulateAfterHours)
                    },
                    enabled = incomingMessage.isNotBlank() && simulationState !is UiState.Loading,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("sim_run_test_button")
                ) {
                    if (simulationState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Matching Rule & Calling Gemini...")
                    } else {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Run Auto-Reply Preview")
                    }
                }

                when (simulationState) {
                    is UiState.Error -> {
                        Surface(
                            color = StatusDangerContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = simulationState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        val sim = simulationState.data
                        if (sim.matchedRule == null) {
                            Surface(
                                color = StatusWarningContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No enabled auto-reply rule matched this message. Add matching keywords or enable an after-hours rule.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StatusWarning,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(18.dp),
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
                                        Text(
                                            text = "Matched: ${sim.matchedRule.ruleName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusPill(
                                            label = if (sim.usedGemini) "Gemini Live" else "Saved Template",
                                            containerColor = if (sim.usedGemini) StatusSuccessContainer else StatusInfoContainer,
                                            contentColor = if (sim.usedGemini) StatusSuccess else StatusInfo
                                        )
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        sim.matchedTriggers.forEach { hit ->
                                            StatusPill(
                                                label = "Hit: $hit",
                                                containerColor = tokens.accentSoft,
                                                contentColor = tokens.primaryBrand
                                            )
                                        }
                                        sim.detectedIntent?.let { intent ->
                                            StatusPill(
                                                label = intent.label,
                                                containerColor = StatusInfoContainer,
                                                contentColor = StatusInfo
                                            )
                                        }
                                    }
                                    Text(
                                        text = sim.generatedReply,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                SystemActions.copyToClipboard(
                                                    context,
                                                    "WhatsApp Auto-Reply",
                                                    sim.generatedReply
                                                )
                                            },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy")
                                        }
                                        Button(
                                            onClick = { onLogToInbox(sim) },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("sim_log_to_inbox_button")
                                        ) {
                                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Save to Inbox")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }
    }
}
