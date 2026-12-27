package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Unsubscribe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.Business
import com.example.security.ComplianceCatalog
import com.example.security.CompliancePolicySection
import com.example.security.CompliancePreferences
import com.example.security.OperatorBusinessDetails
import com.example.ui.components.AdaptiveFormModal
import com.example.ui.components.ConsentCustomizeDialog
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.SegmentedTabStrip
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
fun LegalAndPrivacyScreen(
    business: Business?,
    compliancePreferences: CompliancePreferences,
    isExpanded: Boolean,
    isSaving: Boolean = false,
    onUpdateConsentChoices: (diagnosticsOptIn: Boolean, marketingOptIn: Boolean) -> Unit,
    onAcceptEssentialOnly: () -> Unit,
    onUnsubscribeMarketing: () -> Unit,
    onExportCsv: (() -> String)? = null,
    onConfirmDeleteAllData: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showConsentEditor by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "Overview & Controls",
        "Privacy & Cookies",
        "Terms & Refunds",
        "SDK Audit & Licenses"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        PageHeader(
            title = "Privacy, Legal & Trust Center",
            subtitle = "${ComplianceCatalog.LAST_UPDATED} · Policies, consents, SDK transparency & data deletion"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedTabStrip(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            testTags = listOf(
                "legal_tab_overview",
                "legal_tab_privacy",
                "legal_tab_terms",
                "legal_tab_sdks"
            )
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Minimal Data Collection Notice (#7)
                    PolicySectionCard(
                        section = ComplianceCatalog.minimalDataNotice,
                        icon = Icons.Rounded.Shield
                    )

                    // Cookie / Local Storage Consent Preferences (#4, #5, #9)
                    ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("legal_consent_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Cookie, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Storage & Consent Preferences", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            StatusPill(
                                label = if (compliancePreferences.diagnosticsOptIn) "Essential + Diagnostics" else "Essential Only",
                                containerColor = StatusInfoContainer,
                                contentColor = StatusInfo
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Essential storage runs locally for auth, security lock, and offline SQLite caching. Optional diagnostics and product tips are off by default unless you opt in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showConsentEditor = true },
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("legal_edit_consent_button")
                            ) {
                                Text("Manage Cookie & Storage Consent")
                            }
                            OutlinedButton(
                                onClick = onAcceptEssentialOnly,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("legal_essential_only_button")
                            ) {
                                Text("Switch to Essential Only")
                            }
                        }
                    }

                    // One-Tap Unsubscribe / Marketing Opt-Out (#18)
                    ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("legal_unsubscribe_card")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (compliancePreferences.marketingOptIn) Icons.Rounded.MarkEmailRead else Icons.Rounded.Unsubscribe,
                                    contentDescription = null,
                                    tint = tokens.onAccentSoft,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Product Tips & Marketing Opt-Out", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = if (compliancePreferences.marketingOptIn) {
                                            "Subscribed to optional product tips & updates."
                                        } else {
                                            "Unsubscribed — you receive zero promotional emails or marketing pushes."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                }
                            }
                            Switch(
                                checked = compliancePreferences.marketingOptIn,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        onUpdateConsentChoices(compliancePreferences.diagnosticsOptIn, true)
                                    } else {
                                        onUnsubscribeMarketing()
                                    }
                                },
                                modifier = Modifier.testTag("legal_marketing_opt_in_switch")
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onUnsubscribeMarketing,
                            enabled = compliancePreferences.marketingOptIn,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("legal_unsubscribe_button")
                        ) {
                            Icon(Icons.Rounded.Unsubscribe, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (compliancePreferences.marketingOptIn) "Unsubscribe from Marketing Now" else "Unsubscribed")
                        }
                    }

                    // Business Details (#16)
                    BusinessDetailsCard(business = business)

                    // Export & Permanent Data Deletion (#20)
                    ReplyPilotCard(
                        borderColor = StatusDanger.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().testTag("legal_data_deletion_card")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Your Data Export & Deletion Rights", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "You can export a CSV copy of your store records anytime or permanently delete all local SQLite caches, uploaded logos, App PIN/security prefs, and active Device Mode data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (onExportCsv != null) {
                                OutlinedButton(
                                    onClick = {
                                        val csv = onExportCsv()
                                        SystemActions.shareText(context, "${business?.name ?: "ReplyPilot"} Backup CSV", csv)
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export Backup CSV")
                                }
                            }
                            Button(
                                onClick = { showDeleteConfirmDialog = true },
                                enabled = !isSaving,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StatusDanger,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("legal_delete_my_data_button")
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete My Workspace Data")
                            }
                        }
                    }
                }

                1 -> {
                    ComplianceCatalog.privacyPolicySections.forEach { sec ->
                        PolicySectionCard(section = sec, icon = Icons.Rounded.Security)
                    }
                    ComplianceCatalog.cookieAndStorageSections.forEach { sec ->
                        PolicySectionCard(section = sec, icon = Icons.Rounded.Cookie)
                    }
                    ComplianceCatalog.childrenAgePolicySections.forEach { sec ->
                        PolicySectionCard(section = sec, icon = Icons.Rounded.Shield)
                    }
                }

                2 -> {
                    ComplianceCatalog.termsOfServiceSections.forEach { sec ->
                        PolicySectionCard(section = sec, icon = Icons.Rounded.Policy)
                    }
                    ComplianceCatalog.refundPolicySections.forEach { sec ->
                        PolicySectionCard(section = sec, icon = Icons.Rounded.CheckCircle)
                    }
                    BusinessDetailsCard(business = business)
                }

                else -> {
                    SdkAuditCard()
                    LicenseAttributionCard()
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showConsentEditor) {
        ConsentCustomizeDialog(
            initialDiagnostics = compliancePreferences.diagnosticsOptIn,
            initialMarketing = compliancePreferences.marketingOptIn,
            onDismiss = { showConsentEditor = false },
            onAcceptEssentialOnly = {
                showConsentEditor = false
                onAcceptEssentialOnly()
            },
            onSave = { diag, mkt ->
                showConsentEditor = false
                onUpdateConsentChoices(diag, mkt)
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete All Workspace Data?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "This permanently deletes local Room SQLite tables, uploaded logo files, saved security PIN/biometric preferences, tutorial progress, consent records, and exits your current session. Export your CSV backup first if you want a copy.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onConfirmDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger, contentColor = Color.White),
                    modifier = Modifier.testTag("legal_confirm_delete_data_button")
                ) {
                    Text("Confirm Delete All Data")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier.testTag("legal_cancel_delete_data_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun BusinessDetailsCard(business: Business?, modifier: Modifier = Modifier) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(modifier = modifier.fillMaxWidth().testTag("legal_business_details_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Business, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Operator & Merchant Business Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Platform Operator: ${OperatorBusinessDetails.LEGAL_NAME}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text("Classification: ${OperatorBusinessDetails.REGISTRATION_STATUS}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Text("Address: ${OperatorBusinessDetails.PHYSICAL_ADDRESS}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Text("Support: ${OperatorBusinessDetails.SUPPORT_EMAIL} · ${OperatorBusinessDetails.SUPPORT_PHONE}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Text("Privacy & Refunds: ${OperatorBusinessDetails.PRIVACY_EMAIL} · ${OperatorBusinessDetails.REFUND_EMAIL}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Text("Hours: ${OperatorBusinessDetails.OPERATING_HOURS}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)

        if (business != null) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)
            Text("Active Merchant Storefront", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Store Name: ${business.name}", style = MaterialTheme.typography.bodySmall)
            Text("Owner: ${business.ownerName?.ifBlank { "Not set" } ?: "Not set"}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            Text("Email / WhatsApp: ${business.email?.ifBlank { "Not set" } ?: "Not set"} · ${business.whatsappNumber?.ifBlank { "Not set" } ?: "Not set"}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            Text("Location: ${business.address?.ifBlank { "Not set" } ?: "Not set"}, ${business.state ?: "Nigeria"}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
    }
}

@Composable
fun PolicySectionCard(
    section: CompliancePolicySection,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(modifier = modifier.fillMaxWidth().testTag("policy_section_${section.id}")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(section.summary, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            section.bullets.forEach { bullet ->
                Text("• $bullet", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun SdkAuditCard(modifier: Modifier = Modifier) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(modifier = modifier.fillMaxWidth().testTag("legal_sdk_audit_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Third-Party SDK Transparency Audit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            StatusPill("0 Ad SDKs", StatusSuccessContainer, StatusSuccess)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Verified against active dependencies in app/build.gradle.kts:",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Spacer(modifier = Modifier.height(10.dp))
        ComplianceCatalog.sdkAuditEntries.forEachIndexed { idx, sdk ->
            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.cardBorder)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(sdk.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(sdk.provider, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                }
                Text("Purpose: ${sdk.purpose}", style = MaterialTheme.typography.bodySmall)
                Text("Data: ${sdk.dataProcessed}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                Text("Ad Tracking: ${sdk.adTracking}", style = MaterialTheme.typography.labelSmall, color = StatusSuccess, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun LicenseAttributionCard(modifier: Modifier = Modifier) {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(modifier = modifier.fillMaxWidth().testTag("legal_licenses_card")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Stock Images, Icons & Software Licenses", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        ComplianceCatalog.licenseAssetEntries.forEachIndexed { idx, item ->
            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.cardBorder)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${item.category} — ${item.license}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Source: ${item.source}", style = MaterialTheme.typography.bodySmall)
                Text(item.notes, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
            }
        }
    }
}

@Composable
fun LegalPoliciesPreviewDialog(
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(initialTab) }
    AdaptiveFormModal(
        title = "Privacy, Terms, Refunds & SDKs",
        subtitle = ComplianceCatalog.LAST_UPDATED,
        maxDialogWidth = 640.dp,
        onDismiss = onDismiss,
        confirmButton = {
            Button(onClick = onDismiss) { Text("Close") }
        }
    ) {
        SegmentedTabStrip(
            tabs = listOf("Privacy & Age", "Terms & Refunds", "Cookies & SDKs", "Business & Licenses"),
            selectedIndex = tab,
            onSelect = { tab = it }
        )
        when (tab) {
            0 -> {
                ComplianceCatalog.privacyPolicySections.forEach { PolicySectionCard(it, Icons.Rounded.Security) }
                ComplianceCatalog.childrenAgePolicySections.forEach { PolicySectionCard(it, Icons.Rounded.Shield) }
            }
            1 -> {
                ComplianceCatalog.termsOfServiceSections.forEach { PolicySectionCard(it, Icons.Rounded.Policy) }
                ComplianceCatalog.refundPolicySections.forEach { PolicySectionCard(it, Icons.Rounded.CheckCircle) }
            }
            2 -> {
                ComplianceCatalog.cookieAndStorageSections.forEach { PolicySectionCard(it, Icons.Rounded.Cookie) }
                SdkAuditCard()
            }
            else -> {
                BusinessDetailsCard(business = null)
                LicenseAttributionCard()
            }
        }
    }
}
