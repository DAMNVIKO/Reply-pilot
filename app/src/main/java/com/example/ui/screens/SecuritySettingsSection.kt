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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecuritySettings
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.SetupAppPinDialog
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecuritySettingsSection(
    securitySettings: BiometricSecuritySettings,
    availability: BiometricAvailability,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBackgroundLock: (Boolean) -> Unit,
    onToggleProtectExports: (Boolean) -> Unit,
    onToggleRequireLoginSecurity: (Boolean) -> Unit = {},
    onSetCustomPin: (pin: String, enableAppLock: Boolean, enableLoginSecurity: Boolean) -> Unit = { _, _, _ -> },
    onClearCustomPin: () -> Unit = {},
    onTestBiometricPrompt: () -> Unit,
    onLockAppNow: () -> Unit,
    onOpenDeviceSecuritySettings: () -> Unit
) {
    val tokens = LocalBrandTokens.current
    var showPinSetupDialog by remember { mutableStateOf(false) }

    ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("settings_security_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = tokens.primaryBrand,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Biometrics, App PIN & Login Lock (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = availability.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                label = if (securitySettings.pinEnabled && availability != BiometricAvailability.READY) {
                    "PIN Ready"
                } else {
                    availability.label
                },
                containerColor = when {
                    availability == BiometricAvailability.READY || securitySettings.pinEnabled -> StatusSuccessContainer
                    availability == BiometricAvailability.NONE_ENROLLED -> StatusWarningContainer
                    else -> StatusDangerContainer
                },
                contentColor = when {
                    availability == BiometricAvailability.READY || securitySettings.pinEnabled -> StatusSuccess
                    availability == BiometricAvailability.NONE_ENROLLED -> StatusWarning
                    else -> StatusDanger
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            color = tokens.subtleSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require Biometrics / PIN on Login (Optional)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Optional: protect sign-in and Device Mode entry with fingerprint, face unlock, or your App PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = securitySettings.requireSecurityOnLogin,
                        onCheckedChange = onToggleRequireLoginSecurity,
                        modifier = Modifier.testTag("settings_login_security_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Require Biometrics or PIN to Open App", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Protect customer chats, orders, receipts, and profit numbers with fingerprint, face unlock, or App PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = securitySettings.appLockEnabled,
                        onCheckedChange = onToggleAppLock,
                        modifier = Modifier.testTag("settings_biometric_app_lock_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lock When Returning from Background", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Automatically re-lock ReplyPilot after leaving the app for over 15 seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = securitySettings.lockOnBackground,
                        enabled = securitySettings.appLockEnabled,
                        onCheckedChange = onToggleBackgroundLock,
                        modifier = Modifier.testTag("settings_biometric_background_lock_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = tokens.cardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Verify Before CSV & SQL Exports", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Require biometric confirmation before exporting full business CSV or PostgreSQL backups.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = securitySettings.protectSensitiveExports,
                        onCheckedChange = onToggleProtectExports,
                        modifier = Modifier.testTag("settings_biometric_sensitive_actions_switch")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Optional App PIN Configuration Card
        Surface(
            color = tokens.subtleSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("App PIN (Optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (securitySettings.pinEnabled) {
                                    "${securitySettings.pinLength}-digit PIN saved securely for login and app unlock."
                                } else {
                                    "Optional 4 or 6-digit PIN if you prefer a numeric passcode or backup to biometrics."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        label = if (securitySettings.pinEnabled) "${securitySettings.pinLength}-Digit Active" else "Optional",
                        containerColor = if (securitySettings.pinEnabled) StatusSuccessContainer else StatusInfoContainer,
                        contentColor = if (securitySettings.pinEnabled) StatusSuccess else StatusInfo,
                        modifier = Modifier.testTag("settings_pin_status_pill")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPinSetupDialog = true },
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_setup_pin_button")
                    ) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (securitySettings.pinEnabled) "Change App PIN" else "Set Optional PIN")
                    }
                    if (securitySettings.pinEnabled) {
                        OutlinedButton(
                            onClick = onClearCustomPin,
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_remove_pin_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp), tint = StatusDanger)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remove PIN", color = StatusDanger)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onTestBiometricPrompt,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_test_biometric_button")
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Verify Biometrics")
            }

            if (securitySettings.appLockEnabled) {
                OutlinedButton(
                    onClick = onLockAppNow,
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_lock_now_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock App Now")
                }
            }

            if (availability != BiometricAvailability.READY) {
                OutlinedButton(
                    onClick = onOpenDeviceSecuritySettings,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Enroll on Device")
                }
            }
        }
    }

    if (showPinSetupDialog) {
        SetupAppPinDialog(
            initialRequireOnLogin = securitySettings.requireSecurityOnLogin,
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin, enableLock, enableLogin ->
                onSetCustomPin(pin, enableLock, enableLogin)
                showPinSetupDialog = false
            }
        )
    }
}
