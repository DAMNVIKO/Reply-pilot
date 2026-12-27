package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.UploadFile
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
import androidx.compose.runtime.Composable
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
import com.example.core.PickedDocumentPayload
import com.example.core.SupportedDocumentMimeTypes
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.repository.DocumentAnalysisResult
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentAnalyzerPanel(
    business: Business,
    pickedDocument: PickedDocumentPayload?,
    selectedSavedDocument: AnalyzedDocumentEntity?,
    analysisState: UiState<DocumentAnalysisResult>?,
    qaHistory: List<Pair<String, String>>,
    qaState: UiState<String>?,
    savedDocuments: List<AnalyzedDocumentEntity>,
    onPickDocumentUri: (Uri) -> Unit,
    onAnalyzeDocument: (String?) -> Unit,
    onAskQuestion: (String) -> Unit,
    onSelectSavedDocument: (AnalyzedDocumentEntity) -> Unit,
    onDeleteSavedDocument: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var focusPrompt by remember { mutableStateOf("") }
    var questionInput by remember { mutableStateOf("") }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickDocumentUri(uri)
        }
    }

    val focusPresets = remember {
        listOf(
            "Summarize key terms & totals",
            "Extract SKU prices & quantities",
            "Check risks, penalties & due dates",
            "Turn into customer quote summary"
        )
    }

    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Analyze Business Docs & Files",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Upload PDF, Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, or TXT files for Gemini extraction & grounded Q&A.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                label = "Gemini Multimodal",
                containerColor = StatusInfoContainer,
                contentColor = StatusInfo
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = { docPickerLauncher.launch(SupportedDocumentMimeTypes.PICKER_MIME_TYPES) },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("doc_upload_button")
        ) {
            Icon(Icons.Rounded.UploadFile, contentDescription = "Select document file")
            Spacer(modifier = Modifier.width(8.dp))
            Text("Choose Document (PDF, Word, Excel, PowerPoint)")
        }

        val activeFileName = pickedDocument?.fileName ?: selectedSavedDocument?.fileName
        val activeFileMime = pickedDocument?.mimeType ?: selectedSavedDocument?.mimeType
        val activeFileBytes = pickedDocument?.fileSizeBytes ?: selectedSavedDocument?.fileSizeBytes
        if (activeFileName != null && activeFileMime != null && activeFileBytes != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = tokens.accentSoft,
                border = BorderStroke(1.dp, tokens.primaryBrand.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_selected_file_card")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = "Selected file",
                        tint = tokens.primaryBrand
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeFileName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sizeKb = (activeFileBytes / 1024L).coerceAtLeast(1L)
                        Text(
                            text = "${SupportedDocumentMimeTypes.shortLabel(activeFileMime, activeFileName)} · $sizeKb KB" +
                                if (pickedDocument == null) " · Loaded from SQLite cache" else " · Ready for Gemini",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                    StatusPill(
                        label = SupportedDocumentMimeTypes.shortLabel(activeFileMime, activeFileName),
                        containerColor = StatusSuccessContainer,
                        contentColor = StatusSuccess
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Analysis Focus (Optional)", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            focusPresets.forEach { preset ->
                FilterChip(
                    selected = focusPrompt == preset,
                    onClick = { focusPrompt = if (focusPrompt == preset) "" else preset },
                    shape = CircleShape,
                    label = { Text(preset) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = focusPrompt,
            onValueChange = { focusPrompt = it },
            label = { Text("Custom instruction (e.g., compare supplier prices against ${business.currency} catalog)") },
            singleLine = false,
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("doc_focus_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = { onAnalyzeDocument(focusPrompt.trim().ifBlank { null }) },
            enabled = pickedDocument != null && analysisState !is UiState.Loading,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("doc_analyze_button")
        ) {
            if (analysisState is UiState.Loading) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyzing Document with Gemini...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analyze File with Gemini (1 Credit)")
            }
        }
    }

    when (analysisState) {
        null -> Unit
        is UiState.Loading -> {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Extracting structured data, summaries & tables...",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
        }
        is UiState.Error -> {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    color = StatusDangerContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = analysisState.message,
                        color = StatusDanger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
        is UiState.Success -> {
            val res = analysisState.data
            ReplyPilotCard(
                accentStripColor = tokens.primaryBrand,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doc_analysis_result_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = res.documentTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Model: ${res.modelUsed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                    StatusPill(
                        label = res.documentType,
                        containerColor = tokens.accentSoft,
                        contentColor = tokens.onAccentSoft
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("Executive Summary", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                Spacer(modifier = Modifier.height(4.dp))
                Text(res.executiveSummary, style = MaterialTheme.typography.bodyMedium)

                if (res.extractedFields.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
                    Text("Extracted Key Records", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(6.dp))
                    res.extractedFields.forEach { field ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = field.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText,
                                modifier = Modifier.weight(0.9f)
                            )
                            Text(
                                text = field.value,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                }

                if (res.keyPoints.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
                    Text("Key Points", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    Spacer(modifier = Modifier.height(4.dp))
                    res.keyPoints.forEach { point ->
                        Row(
                            modifier = Modifier.padding(vertical = 2.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(point, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (res.suggestedAction.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = StatusInfoContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Recommended ReplyPilot Action",
                                style = MaterialTheme.typography.labelMedium,
                                color = StatusInfo,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(res.suggestedAction, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        val shareBody = buildString {
                            appendLine("${res.documentTitle} (${res.documentType})")
                            appendLine(res.executiveSummary)
                            res.keyPoints.forEach { appendLine("- $it") }
                        }
                        SystemActions.copyToClipboard(context, res.documentTitle, shareBody)
                    },
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Summary")
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = tokens.cardBorder)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.QuestionAnswer, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(18.dp))
                    Text("Ask Questions About This File", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                qaHistory.forEach { (q, a) ->
                    Surface(
                        color = tokens.accentSoft,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Q: $q", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = tokens.onAccentSoft)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(a, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (qaState is UiState.Error) {
                    Text(qaState.message, color = StatusDanger, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        label = { Text("Ask a question grounded in this document") },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("doc_qa_input")
                    )
                    Button(
                        onClick = {
                            val q = questionInput.trim()
                            if (q.isNotBlank()) {
                                onAskQuestion(q)
                                questionInput = ""
                            }
                        },
                        enabled = questionInput.isNotBlank() && qaState !is UiState.Loading,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("doc_qa_send_button")
                    ) {
                        if (qaState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Ask document question")
                        }
                    }
                }
            }
        }
    }

    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Saved Document Analyses (${savedDocuments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            StatusPill(
                label = "Room SQLite",
                containerColor = tokens.accentSoft,
                contentColor = tokens.onAccentSoft
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (savedDocuments.isEmpty()) {
            Text(
                text = "Analyzed PDFs, spreadsheets, Word docs, and decks are persisted in your local SQLite database for offline lookup and follow-up Q&A.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText
            )
        } else {
            savedDocuments.forEach { doc ->
                Surface(
                    onClick = { onSelectSavedDocument(doc) },
                    color = if (selectedSavedDocument?.id == doc.id) tokens.accentSoft else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.85.dp, tokens.cardBorder.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("saved_doc_item_${doc.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = doc.documentTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${doc.fileName} · ${doc.documentType} · ${DateFormatters.formatEpochMillis(doc.analyzedAtMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onDeleteSavedDocument(doc.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete saved analysis",
                                tint = StatusDanger
                            )
                        }
                    }
                }
            }
        }
    }
}
