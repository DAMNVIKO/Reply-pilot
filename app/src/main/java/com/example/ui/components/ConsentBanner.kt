package com.example.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.CompliancePreferences
import com.example.ui.theme.LocalBrandTokens

/**
 * Non-dark-pattern consent banner:
 * - Equal visual prominence for "Essential Only" and "Accept Preferences".
 * - Optional categories (Diagnostics, Product Updates) strictly start UNCHECKED (false).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsentBanner(
    preferences: CompliancePreferences,
    onAcceptEssentialOnly: () -> Unit,
    onAcceptAllSelected: (diagnosticsOptIn: Boolean, marketingOptIn: Boolean) -> Unit,
    onReadPolicies: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    var showCustomizeDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.85.dp, tokens.cardBorder.copy(alpha = 0.6f)),
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        modifier = modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("consent_banner_card")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Cookie,
                    contentDescription = "Cookie and local storage preferences",
                    tint = tokens.onAccentSoft,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Local Storage & Privacy Choices",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "ReplyPilot uses essential on-device storage for authentication, biometric/PIN lock, and your offline order cache. Zero ad trackers are bundled. Optional categories are off by default.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onAcceptEssentialOnly,
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("consent_essential_only_button")
                ) {
                    Text("Essential Only")
                }
                Button(
                    onClick = { onAcceptAllSelected(true, false) },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("consent_accept_button")
                ) {
                    Text("Essential + Diagnostics")
                }
                OutlinedButton(
                    onClick = { showCustomizeDialog = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("consent_customize_button")
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Customize")
                }
                TextButton(
                    onClick = onReadPolicies,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("consent_read_policies_button")
                ) {
                    Text("Privacy & Cookie Policy")
                }
            }
        }
    }

    if (showCustomizeDialog) {
        ConsentCustomizeDialog(
            initialDiagnostics = preferences.diagnosticsOptIn,
            initialMarketing = preferences.marketingOptIn,
            onDismiss = { showCustomizeDialog = false },
            onAcceptEssentialOnly = {
                showCustomizeDialog = false
                onAcceptEssentialOnly()
            },
            onSave = { diag, mkt ->
                showCustomizeDialog = false
                onAcceptAllSelected(diag, mkt)
            }
        )
    }
}

@Composable
fun ConsentCustomizeDialog(
    initialDiagnostics: Boolean,
    initialMarketing: Boolean,
    onDismiss: () -> Unit,
    onAcceptEssentialOnly: () -> Unit,
    onSave: (diagnosticsOptIn: Boolean, marketingOptIn: Boolean) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var diagnosticsOptIn by remember { mutableStateOf(initialDiagnostics) }
    var marketingOptIn by remember { mutableStateOf(initialMarketing) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Storage & Consent Preferences", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    color = tokens.subtleSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Essential Storage & Security", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Required for workspace cache, biometric/PIN lock, and Firebase session tokens.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Always On", style = MaterialTheme.typography.labelMedium, color = tokens.onAccentSoft, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = tokens.cardBorder)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("App Diagnostics (Optional)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Unchecked by default. Helps diagnose local sync errors without personal chat content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Switch(
                        checked = diagnosticsOptIn,
                        onCheckedChange = { diagnosticsOptIn = it },
                        modifier = Modifier.testTag("consent_dialog_diagnostics_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Product Tips & Updates (Optional)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Unchecked by default. Unsubscribe anytime in Privacy & Legal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Checkbox(
                        checked = marketingOptIn,
                        onCheckedChange = { marketingOptIn = it },
                        modifier = Modifier.testTag("consent_dialog_marketing_checkbox")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(diagnosticsOptIn, marketingOptIn) },
                modifier = Modifier.testTag("consent_dialog_save_button")
            ) {
                Text("Save My Choices")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onAcceptEssentialOnly,
                    modifier = Modifier.testTag("consent_dialog_essential_only_button")
                ) {
                    Text("Essential Only")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
