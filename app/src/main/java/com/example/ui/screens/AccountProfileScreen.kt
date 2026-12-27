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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Unsubscribe
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Business
import com.example.data.model.StaffRole
import com.example.data.model.UserAccount
import com.example.security.BiometricSecurityManager
import com.example.security.CompliancePreferences
import com.example.ui.components.BusinessAvatar
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountProfileScreen(
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    actingRole: StaffRole,
    isCloudAuthenticated: Boolean,
    isExpanded: Boolean,
    biometricAppLockEnabled: Boolean? = null,
    compliancePreferences: CompliancePreferences = CompliancePreferences(),
    onSignInWithGoogle: () -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onOpenPricing: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLegalPrivacy: () -> Unit = {},
    onUnsubscribeMarketing: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val isAppLockOn = biometricAppLockEnabled
        ?: BiometricSecurityManager.loadSettings(context).appLockEnabled
    val remainingCredits = userAccount?.remainingCredits() ?: 20L
    val limitCredits = (userAccount?.aiCreditsLimit ?: 20L).coerceAtLeast(1L)
    val usedFraction = ((limitCredits - remainingCredits).toFloat() / limitCredits.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Account Profile",
                subtitle = "Authentication state, AI credit allowance, workspaces, and role permissions",
                primaryActionLabel = if (isCloudAuthenticated) "Business Settings" else "Sign in with Google",
                primaryActionIcon = if (isCloudAuthenticated) Icons.Rounded.Person else Icons.AutoMirrored.Rounded.Login,
                onPrimaryAction = if (isCloudAuthenticated) onOpenSettings else onSignInWithGoogle
            )
        }

        // Identity & Cloud Sync Status
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("account_identity_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isCloudAuthenticated) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (isCloudAuthenticated) StatusSuccess else StatusWarning,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = userAccount?.fullName?.ifBlank { activeBusiness.ownerName ?: "ReplyPilot User" }
                                    ?: (activeBusiness.ownerName ?: "Local Business Owner"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isCloudAuthenticated) {
                                    userAccount?.email?.ifBlank { "Google Cloud Account" } ?: "Google Cloud Account"
                                } else {
                                    "Device Mode (Unsynced) · Stored on this device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    StatusPill(
                        label = if (isCloudAuthenticated) "Cloud Synced" else "Device Mode",
                        containerColor = if (isCloudAuthenticated) StatusSuccessContainer else StatusWarningContainer,
                        contentColor = if (isCloudAuthenticated) StatusSuccess else StatusWarning
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isCloudAuthenticated) {
                        Button(
                            onClick = onSignInWithGoogle,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_google_signin_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sign in with Google")
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusDanger),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCloudAuthenticated) "Sign Out" else "Exit Device Mode")
                    }
                }
            }
        }

        // AI Plan & Credits Allowance
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("account_ai_credits_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AI Plan & Monthly Credits",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${userAccount?.planEnum()?.displayName ?: "Free"} Plan · ${userAccount?.planEnum()?.priceLabel ?: "₦0 / month"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    StatusPill(
                        label = "$remainingCredits / $limitCredits left",
                        containerColor = tokens.accentSoft,
                        contentColor = tokens.onAccentSoft
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { usedFraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenPricing,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("View Pricing & Usage History")
                }
            }
        }

        // Biometric Security Summary
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("account_biometric_card")) {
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
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isAppLockOn) {
                                    "Protected with fingerprint, face unlock, or device PIN."
                                } else {
                                    "Optional: enable app lock in Settings -> Security."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(if (isAppLockOn) "Manage" else "Enable")
                    }
                }
            }
        }

        // Active Role Perspective
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = tokens.primaryBrand)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Active Role: ${actingRole.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(actingRole.permissionsSummary(), style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenTeam,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Switch Role")
                    }
                }
            }
        }

        // Business Workspaces
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your Businesses (${allBusinesses.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(
                        onClick = onCreateNewBusiness,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Business")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                allBusinesses.forEachIndexed { idx, biz ->
                    if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            BusinessAvatar(biz.name, biz.logoUrl, sizeDp = 36)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(biz.name, fontWeight = if (biz.id == activeBusiness.id) FontWeight.Bold else FontWeight.Medium)
                                Text("${biz.category} · ${biz.state ?: "Nigeria"}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                        }
                        if (biz.id == activeBusiness.id) {
                            StatusPill("Active", StatusSuccessContainer, StatusSuccess)
                        } else {
                            OutlinedButton(
                                onClick = { onSwitchBusiness(biz.id) },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Switch")
                            }
                        }
                    }
                }
            }
        }

        // Privacy, Legal, Unsubscribe & Data Deletion
        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("account_legal_privacy_card")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Privacy, Legal & Data Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (compliancePreferences.marketingOptIn) {
                        "Marketing & product tips: Subscribed (tap below to unsubscribe anytime)."
                    } else {
                        "Marketing & product tips: Unsubscribed. Manage policies, SDK audit, or delete all data anytime."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenLegalPrivacy,
                        shape = CircleShape,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_open_legal_button")
                    ) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Privacy, Legal & Data Deletion")
                    }
                    if (compliancePreferences.marketingOptIn) {
                        OutlinedButton(
                            onClick = onUnsubscribeMarketing,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("profile_unsubscribe_button")
                        ) {
                            Icon(Icons.Rounded.Unsubscribe, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Unsubscribe")
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
