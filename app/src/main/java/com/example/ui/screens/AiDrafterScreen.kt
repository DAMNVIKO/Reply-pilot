package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.SystemActions
import android.net.Uri
import com.example.core.PickedDocumentPayload
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.ChannelType
import com.example.data.model.ReplyTone
import com.example.data.model.UserAccount
import com.example.data.repository.DocumentAnalysisResult
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.SegmentedTabStrip
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.ReplyPilotMintAccent
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.AiDrafterUiState
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiDrafterScreen(
    business: Business,
    userAccount: UserAccount?,
    drafterState: AiDrafterUiState,
    coachReportState: UiState<String>?,
    prefillCustomerName: String?,
    prefillEnquiry: String?,
    isExpanded: Boolean,
    pickedDocument: PickedDocumentPayload? = null,
    selectedSavedDocument: AnalyzedDocumentEntity? = null,
    docAnalysisState: UiState<DocumentAnalysisResult>? = null,
    docQaHistory: List<Pair<String, String>> = emptyList(),
    docQaState: UiState<String>? = null,
    savedDocuments: List<AnalyzedDocumentEntity> = emptyList(),
    onPickDocumentUri: (Uri) -> Unit = {},
    onAnalyzeDocument: (String?) -> Unit = {},
    onAskDocumentQuestion: (String) -> Unit = {},
    onSelectSavedDocument: (AnalyzedDocumentEntity) -> Unit = {},
    onDeleteSavedDocument: (String) -> Unit = {},
    onDraftReply: (String?, String, String?, ChannelType, ReplyTone) -> Unit,
    onInsertIntoInbox: (String) -> Unit,
    onSaveAsQuickReply: (String, String, String) -> Unit,
    onGenerateCoachReport: () -> Unit,
    onOpenPricing: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var customerName by remember(prefillCustomerName) { mutableStateOf(prefillCustomerName.orEmpty()) }
    var enquiryText by remember(prefillEnquiry) { mutableStateOf(prefillEnquiry.orEmpty()) }
    var additionalContext by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf(ChannelType.WHATSAPP) }
    var tone by remember { mutableStateOf(business.defaultToneEnum()) }
    var editableReply by remember { mutableStateOf("") }

    val syncedResult = (drafterState as? AiDrafterUiState.Success)?.result
    val currentReplyText = editableReply.ifBlank { syncedResult?.suggestedReply.orEmpty() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        HeroGradientBanner {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gemini Sales & Reply Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Catalog-grounded replies with Nigerian Naira pricing, bank details, and intent scoring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
            if (userAccount != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "${userAccount.remainingCredits()} AI credits remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color = ReplyPilotMintAccent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenPricing,
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("View Plans", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        SegmentedTabStrip(
            tabs = listOf("Reply Drafter", "AI Sales Coach", "Docs & Files"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            testTags = listOf("ai_tab_reply_drafter", "ai_tab_sales_coach", "ai_tab_doc_analyzer")
        )

        if (selectedTab == 0) {
            val scenarios = remember {
                listOf(
                    "Price & Stock Quote" to Triple(
                        "Tunde Adeyemi",
                        "Good afternoon sir, do you have original front brake pads and oil filter for Toyota Camry 2015? How much to deliver to Ikeja today?",
                        "Same-day dispatch available before 4 PM"
                    ),
                    "Bank Transfer Follow-up" to Triple(
                        "Amaka Nwosu",
                        "Please resend your account details, I want to transfer the balance for my order right now.",
                        "Confirm payment and dispatch schedule immediately"
                    ),
                    "Interstate Waybill" to Triple(
                        "Ibrahim Musa",
                        "Can you send this order to Abuja Wuse 2 via motor park waybill tomorrow morning?",
                        "Interstate waybill option + dispatch park verification"
                    ),
                    "Price Objection" to Triple(
                        "Chidi Eze",
                        "Your price is slightly higher than the quote I got at Ladipo. Can you reduce it for 2 sets?",
                        "Highlight OEM quality warranty & bundle discount if buying 2+"
                    )
                )
            }
            val inputPanel: @Composable (Modifier) -> Unit = { mod ->
                ReplyPilotCard(modifier = mod) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Customer Enquiry", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = {
                                customerName = "Tunde Adeyemi"
                                enquiryText = "Good afternoon sir, do you have original front brake pads and oil filter for Toyota Camry 2015? How much to deliver to Ikeja today?"
                                additionalContext = "Same-day dispatch available before 4 PM"
                                channel = ChannelType.WHATSAPP
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("ai_use_example_button")
                        ) {
                            Text("Use Example")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Quick Scenario Prompts", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        scenarios.forEach { (title, payload) ->
                            FilterChip(
                                selected = enquiryText == payload.second,
                                onClick = {
                                    customerName = payload.first
                                    enquiryText = payload.second
                                    additionalContext = payload.third
                                    channel = ChannelType.WHATSAPP
                                },
                                shape = CircleShape,
                                label = { Text(title) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = customerName,
                        onValueChange = { customerName = it },
                        label = { Text("Customer name (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = enquiryText,
                        onValueChange = { enquiryText = it },
                        label = { Text("Paste customer message or enquiry") },
                        minLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().testTag("ai_enquiry_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = additionalContext,
                        onValueChange = { additionalContext = it },
                        label = { Text("Additional context (optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Channel", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ChannelType.entries.forEach { ch ->
                            FilterChip(
                                selected = channel == ch,
                                onClick = { channel = ch },
                                shape = CircleShape,
                                label = { Text(ch.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Reply Tone", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReplyTone.entries.forEach { t ->
                            FilterChip(
                                selected = tone == t,
                                onClick = { tone = t },
                                shape = CircleShape,
                                label = { Text(t.label) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            editableReply = ""
                            onDraftReply(customerName.trim(), enquiryText.trim(), additionalContext.trim(), channel, tone)
                        },
                        enabled = enquiryText.isNotBlank() && drafterState !is AiDrafterUiState.Loading,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("ai_draft_button")
                    ) {
                        if (drafterState is AiDrafterUiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Drafting with Gemini...")
                        } else {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Draft Reply (1 Credit)")
                        }
                    }
                }
            }

            val outputPanel: @Composable (Modifier) -> Unit = { mod ->
                ReplyPilotCard(modifier = mod) {
                    Text("Suggested Reply & Buying Intent", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    when (drafterState) {
                        is AiDrafterUiState.Idle -> {
                            Text(
                                text = "Your AI-generated reply grounded in ${business.name}'s verified inventory catalog and bank details will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.mutedText
                            )
                        }
                        is AiDrafterUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator()
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Checking inventory & classifying intent...", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                        is AiDrafterUiState.Error -> {
                            Surface(color = StatusDangerContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(drafterState.message, style = MaterialTheme.typography.bodySmall, color = StatusDanger, modifier = Modifier.padding(14.dp))
                            }
                        }
                        is AiDrafterUiState.Success -> {
                            val res = drafterState.result
                            val (pillBg, pillFg) = when (res.buyingIntent) {
                                BuyingIntent.READY_TO_BUY -> StatusSuccessContainer to StatusSuccess
                                BuyingIntent.INTERESTED -> StatusInfoContainer to StatusInfo
                                BuyingIntent.COMPARING_PRICES -> StatusWarningContainer to StatusWarning
                                BuyingIntent.ASKING_QUESTIONS -> tokens.accentSoft to tokens.onAccentSoft
                                BuyingIntent.NOT_INTERESTED -> StatusDangerContainer to StatusDanger
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill(label = res.buyingIntent.label, containerColor = pillBg, contentColor = pillFg)
                                Text(res.modelUsed, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(res.intentExplanation, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = currentReplyText,
                                onValueChange = { editableReply = it },
                                label = { Text("Editable reply") },
                                minLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().testTag("ai_output_field")
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { SystemActions.copyToClipboard(context, "ReplyPilot Draft", currentReplyText) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Copy")
                                }
                                OutlinedButton(
                                    onClick = {
                                        editableReply = ""
                                        onDraftReply(customerName.trim(), enquiryText.trim(), additionalContext.trim(), channel, tone)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Regenerate")
                                }
                                Button(
                                    onClick = { onInsertIntoInbox(currentReplyText) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Insert into Inbox")
                                }
                                OutlinedButton(
                                    onClick = { onSaveAsQuickReply("AI Draft (${res.buyingIntent.label})", channel.label, currentReplyText) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Save as Quick Reply")
                                }
                            }
                        }
                    }
                }
            }

            if (isExpanded) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    inputPanel(Modifier.weight(1f))
                    outputPanel(Modifier.weight(1f))
                }
            } else {
                inputPanel(Modifier.fillMaxWidth())
                outputPanel(Modifier.fillMaxWidth())
            }
        } else if (selectedTab == 1) {
            // AI Sales Coach & Report Generator Tab
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI Sales & Operations Coach", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Generate an instant coaching brief grounded in your live orders, collected revenue, stock levels, leads, and rider ledger.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onGenerateCoachReport,
                    enabled = coachReportState !is UiState.Loading,
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ai_coach_generate_button")
                ) {
                    Text("Generate Coaching Report (1 Credit)")
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = tokens.cardBorder)
                when (coachReportState) {
                    null -> Text("Tap the button above to review cash collection, restock priorities, and follow-up actions.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    is UiState.Loading -> CircularProgressIndicator()
                    is UiState.Error -> Text(coachReportState.message, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                    is UiState.Success -> {
                        Text(coachReportState.data, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { SystemActions.copyToClipboard(context, "ReplyPilot Coach Report", coachReportState.data) },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Copy Report") }
                    }
                }
            }
        } else {
            DocumentAnalyzerPanel(
                business = business,
                pickedDocument = pickedDocument,
                selectedSavedDocument = selectedSavedDocument,
                analysisState = docAnalysisState,
                qaHistory = docQaHistory,
                qaState = docQaState,
                savedDocuments = savedDocuments,
                onPickDocumentUri = onPickDocumentUri,
                onAnalyzeDocument = onAnalyzeDocument,
                onAskQuestion = onAskDocumentQuestion,
                onSelectSavedDocument = onSelectSavedDocument,
                onDeleteSavedDocument = onDeleteSavedDocument
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
