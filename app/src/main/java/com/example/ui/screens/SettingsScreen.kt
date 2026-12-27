package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.billing.AiCreditTopUpPack
import com.example.billing.PlayBillingManager
import com.example.core.CurrencyFormat
import com.example.core.CustomerPortalLinks
import com.example.core.DeveloperZipOptions
import com.example.core.DeveloperZipResult
import com.example.core.GeneratedBrandPalette
import com.example.core.MapsRuntimeHelper
import com.example.core.PaymentGatewayClient
import com.example.core.SystemActions
import com.example.core.WhatsAppCloudClient
import com.example.data.model.BrandingMode
import com.example.data.model.Business
import com.example.data.model.PaymentGatewayProvider
import com.example.data.model.QuickReply
import com.example.data.model.ReplyTone
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.UserAccount
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.data.sql.SqlOrderMetricsTuple
import com.example.data.sql.SqlOrderSnapshotEntity
import com.example.data.sql.SqlSyncEventEntity
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecurityManager
import com.example.security.BiometricSecuritySettings
import com.example.ui.components.BusinessAvatar
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.SegmentedTabStrip
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    business: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    staffMembers: List<StaffMember>,
    quickReplies: List<QuickReply>,
    previewPalette: GeneratedBrandPalette?,
    isExpanded: Boolean,
    isCloudAuthenticated: Boolean = true,
    sqlOrderSnapshots: List<SqlOrderSnapshotEntity> = emptyList(),
    sqlOrderMetrics: SqlOrderMetricsTuple = SqlOrderMetricsTuple(),
    sqlWaypoints: List<RiderGpsWaypointEntity> = emptyList(),
    analyzedDocuments: List<AnalyzedDocumentEntity> = emptyList(),
    sqlSyncEvents: List<SqlSyncEventEntity> = emptyList(),
    onSyncWorkspaceToSql: () -> Unit = {},
    onExportPostgresSqlDump: () -> String = { "" },
    onSignInWithGoogle: () -> Unit = {},
    onAnalyzeLogo: (Uri) -> Unit,
    onUploadProfileLogo: ((Uri, Boolean) -> Unit)? = null,
    onUploadLogoAndApplyTheme: ((Uri) -> Unit)? = null,
    onExtractThemeFromExistingLogo: (() -> Unit)? = null,
    onRemoveBusinessLogo: (() -> Unit)? = null,
    onUpdateSettings: (Map<String, Any?>, String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateBusiness: () -> Unit,
    onSaveStaff: (String?, String, String?, StaffRole, StaffAvailability, String, String?) -> Unit,
    onDeleteStaff: (StaffMember) -> Unit,
    onSaveQuickReply: (String?, String, String, String) -> Unit,
    onDeleteQuickReply: (QuickReply) -> Unit,
    onOpenAutoReplyRules: () -> Unit = {},
    onOpenTeam: () -> Unit = {},
    onOpenStaffLeave: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenAccountProfile: () -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onOpenLegalPrivacy: () -> Unit = {},
    onReopenConsentBanner: () -> Unit = {},
    securitySettings: BiometricSecuritySettings? = null,
    onToggleAppLock: (Boolean) -> Unit = {},
    onToggleBackgroundLock: (Boolean) -> Unit = {},
    onToggleProtectExports: (Boolean) -> Unit = {},
    onToggleRequireLoginSecurity: (Boolean) -> Unit = {},
    onSetCustomPin: (pin: String, enableAppLock: Boolean, enableLoginSecurity: Boolean) -> Unit = { _, _, _ -> },
    onClearCustomPin: () -> Unit = {},
    onTestBiometricPrompt: () -> Unit = {},
    onLockAppNow: () -> Unit = {},
    onExportCsv: () -> String,
    actingRole: StaffRole = StaffRole.OWNER,
    onGenerateDeveloperZip: (suspend (DeveloperZipOptions) -> DeveloperZipResult)? = null,
    onNotify: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = LocalBrandTokens.current
    var tab by remember { mutableIntStateOf(0) }
    val showDeveloperTab = actingRole == StaffRole.OWNER
    val tabs = remember(showDeveloperTab) {
        buildList {
            add("Profile")
            add("Appearance")
            add("Security")
            add("Workspace Modules")
            add("WhatsApp & AI")
            add("Payments")
            add("Quick Replies & Data")
            add("SQL Database")
            if (showDeveloperTab) add("Developer")
        }
    }
    val tabTags = remember(showDeveloperTab) {
        buildList {
            add("settings_tab_profile")
            add("settings_tab_appearance")
            add("settings_tab_security")
            add("settings_tab_modules")
            add("settings_tab_whatsapp_ai")
            add("settings_tab_payments")
            add("settings_tab_data")
            add("settings_tab_sql")
            if (showDeveloperTab) add("settings_tab_developer")
        }
    }
    val activeTab = tab.coerceIn(0, tabs.lastIndex)
    val resolvedSecurity = securitySettings ?: remember(context) { BiometricSecurityManager.loadSettings(context) }
    val biometricAvailability = remember(context) { BiometricSecurityManager.checkAvailability(context) }

    var showQuickReplyDialog by remember { mutableStateOf(false) }

    val profileLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (onUploadProfileLogo != null) {
                onUploadProfileLogo(uri, false)
            } else {
                onAnalyzeLogo(uri)
                onUpdateSettings(mapOf("logoUrl" to uri.toString()), "Logo updated. Optional: cater app colours in Appearance.")
            }
        }
    }

    val appearanceLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (onUploadLogoAndApplyTheme != null) {
                onUploadLogoAndApplyTheme(uri)
            } else {
                onAnalyzeLogo(uri)
                onUpdateSettings(
                    mapOf("logoUrl" to uri.toString(), "brandingMode" to BrandingMode.AUTO_LOGO.name),
                    "Logo updated and theme adapted."
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        PageHeader(
            title = "Settings",
            subtitle = "${business.name} · Workspace configuration and appearance"
        )
        Spacer(modifier = Modifier.height(8.dp))
        SegmentedTabStrip(
            tabs = tabs,
            selectedIndex = activeTab,
            onSelect = { tab = it },
            testTags = tabTags
        )
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                0 -> {
                    // Business Profile + Multi-business + Account
                    var bizName by remember(business.id) { mutableStateOf(business.name) }
                    var ownerName by remember(business.id) { mutableStateOf(business.ownerName.orEmpty()) }
                    var phone by remember(business.id) { mutableStateOf(business.phone.orEmpty()) }
                    var whatsapp by remember(business.id) { mutableStateOf(business.whatsappNumber.orEmpty()) }
                    var address by remember(business.id) { mutableStateOf(business.address.orEmpty()) }
                    var state by remember(business.id) { mutableStateOf(business.state ?: "Lagos") }

                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BusinessAvatar(business.name, business.logoUrl, sizeDp = 48)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(business.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(business.category, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                            OutlinedButton(
                                onClick = {
                                    profileLogoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_profile_upload_logo_button")
                            ) {
                                Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (business.logoUrl.isNullOrBlank()) "Upload Logo" else "Change")
                            }
                        }
                        if (!business.logoUrl.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (business.brandingModeEnum() != BrandingMode.AUTO_LOGO) {
                                    OutlinedButton(
                                        onClick = {
                                            if (onExtractThemeFromExistingLogo != null) {
                                                onExtractThemeFromExistingLogo()
                                            } else {
                                                tab = 1
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("settings_profile_cater_theme_button")
                                    ) {
                                        Text("Cater App Theme to Logo")
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (onRemoveBusinessLogo != null) {
                                            onRemoveBusinessLogo()
                                        } else {
                                            onUpdateSettings(mapOf("logoUrl" to null), "Business logo removed.")
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Remove Logo")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = bizName,
                            onValueChange = { bizName = it },
                            label = { Text("Business name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ownerName,
                            onValueChange = { ownerName = it },
                            label = { Text("Owner name *") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone (Optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { whatsapp = it },
                                label = { Text("WhatsApp +234 (Optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("Address (Optional)") },
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = state,
                                onValueChange = { state = it },
                                label = { Text("State (Optional)") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                modifier = Modifier.weight(0.8f)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onUpdateSettings(
                                    mapOf(
                                        "name" to bizName.trim(),
                                        "ownerName" to ownerName.trim(),
                                        "phone" to phone.trim(),
                                        "whatsappNumber" to whatsapp.trim(),
                                        "address" to address.trim(),
                                        "state" to state.trim()
                                    ),
                                    "Business profile saved."
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Save Business Profile") }
                    }

                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Workspaces (${allBusinesses.size})", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = onCreateBusiness,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AddBusiness, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Business")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        allBusinesses.forEach { b ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(b.name, fontWeight = if (b.id == business.id) FontWeight.Bold else FontWeight.Normal)
                                    Text("${b.category} · ${b.state ?: "Nigeria"}", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                                }
                                if (b.id == business.id) {
                                    StatusPill("Active", StatusSuccessContainer, StatusSuccess)
                                } else {
                                    OutlinedButton(
                                        onClick = { onSwitchBusiness(b.id) },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) { Text("Switch") }
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Need a walkthrough?", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "View step-by-step guides for WhatsApp AI, PDF invoices, Rider Maps & branding.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onOpenTutorial,
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_open_tutorial_button")
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("User Guide")
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Privacy, Legal & Data Controls", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Privacy policy, terms, refund policy, SDK audit, unsubscribe & workspace deletion.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = onOpenLegalPrivacy,
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_open_legal_button")
                            ) {
                                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Privacy & Legal")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = onReopenConsentBanner,
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_reopen_consent_button")
                        ) {
                            Text("Review Cookie & Storage Choices")
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        if (isCloudAuthenticated) {
                            Text("Signed in with Google as ${userAccount?.email.orEmpty()}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Sign Out") }
                        } else {
                            Text(
                                text = "Device Mode (Unsynced) — workspace edits stay on this device for your active session.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Sign in with Google for cloud backup and sync across devices. To enable Email/Password or Phone OTP providers, configure them manually in the Firebase Console.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSignInWithGoogle,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_google_signin_button")
                                ) {
                                    Text("Sign in with Google (Cloud Sync)")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("Exit Device Mode")
                                }
                            }
                        }
                    }

                    ProductionReadinessCard(
                        business = business,
                        isCloudAuthenticated = isCloudAuthenticated,
                        onOpenPaymentsTab = { tab = 5 },
                        onOpenWhatsAppTab = { tab = 4 }
                    )
                }
                1 -> {
                    BrandThemeAppearanceSection(
                        business = business,
                        previewPalette = previewPalette,
                        onLaunchLogoPickerForTheme = {
                            appearanceLogoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onExtractFromExistingLogo = {
                            if (onExtractThemeFromExistingLogo != null) {
                                onExtractThemeFromExistingLogo()
                            } else {
                                val palette = previewPalette ?: GeneratedBrandPalette()
                                onUpdateSettings(
                                    mapOf(
                                        "brandingMode" to BrandingMode.AUTO_LOGO.name,
                                        "brandPrimaryHex" to palette.primaryHex,
                                        "brandSecondaryHex" to palette.secondaryHex,
                                        "brandAccentHex" to palette.accentHex
                                    ),
                                    "Applied logo colour theme."
                                )
                            }
                        },
                        onRemoveLogo = {
                            if (onRemoveBusinessLogo != null) {
                                onRemoveBusinessLogo()
                            } else {
                                onUpdateSettings(mapOf("logoUrl" to null), "Business logo removed.")
                            }
                        },
                        onUpdateSettings = onUpdateSettings
                    )
                }
                2 -> {
                    SecuritySettingsSection(
                        securitySettings = resolvedSecurity,
                        availability = biometricAvailability,
                        onToggleAppLock = onToggleAppLock,
                        onToggleBackgroundLock = onToggleBackgroundLock,
                        onToggleProtectExports = onToggleProtectExports,
                        onToggleRequireLoginSecurity = onToggleRequireLoginSecurity,
                        onSetCustomPin = onSetCustomPin,
                        onClearCustomPin = onClearCustomPin,
                        onTestBiometricPrompt = onTestBiometricPrompt,
                        onLockAppNow = onLockAppNow,
                        onOpenDeviceSecuritySettings = {
                            BiometricSecurityManager.openDeviceSecurityEnrollment(context)
                        }
                    )
                }
                3 -> {
                    // Consolidated links to Team, Staff & Leave, Notifications, & Account Profile
                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Dedicated Operations Modules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Team permissions, shift leave approvals, alert preferences, and account details now live in their own full modules in the sidebar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenTeam,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Manage Team (${staffMembers.size})")
                            }
                            OutlinedButton(
                                onClick = onOpenStaffLeave,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Staff & Leave")
                            }
                            OutlinedButton(
                                onClick = onOpenNotifications,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Notification Preferences")
                            }
                            OutlinedButton(
                                onClick = onOpenAccountProfile,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Account Profile")
                            }
                            OutlinedButton(
                                onClick = onOpenLegalPrivacy,
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Privacy & Legal Center")
                            }
                        }
                    }
                }
                4 -> {
                    // WhatsApp Meta Link + WhatsApp Cloud API & AI Voice
                    WhatsAppMetaLinkCard(
                        business = business,
                        onUpdateSettings = onUpdateSettings
                    )

                    var wabaId by remember(business.id) { mutableStateOf(business.whatsappBusinessAccountId.orEmpty()) }
                    var phoneId by remember(business.id) { mutableStateOf(business.whatsappPhoneNumberId.orEmpty()) }
                    var cloudToken by remember(business.id) {
                        mutableStateOf(WhatsAppCloudClient.loadAccessToken(context, business.id))
                    }
                    var showCloudToken by remember { mutableStateOf(false) }
                    var waConnected by remember(business.id) { mutableStateOf(business.whatsappConnected == true) }
                    var defaultTone by remember(business.id) { mutableStateOf(business.defaultToneEnum()) }
                    var brandVoice by remember(business.id) { mutableStateOf(business.customBrandVoice.orEmpty()) }
                    var instructions by remember(business.id) { mutableStateOf(business.businessInstructions.orEmpty()) }

                    val hasIds = wabaId.isNotBlank() && phoneId.isNotBlank()
                    val isLiveReady = waConnected && hasIds && cloudToken.isNotBlank()
                    val statusLabel = when {
                        isLiveReady -> "Live Cloud API Ready"
                        waConnected && hasIds -> "IDs Saved · Token Needed"
                        else -> "Setup Required"
                    }

                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Meta WhatsApp Cloud API", style = MaterialTheme.typography.titleMedium)
                            StatusPill(
                                label = statusLabel,
                                containerColor = if (isLiveReady) StatusSuccessContainer else StatusWarningContainer,
                                contentColor = if (isLiveReady) StatusSuccess else StatusWarning
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "When ready, Inbox replies, Broadcasts, and Order Receipts dispatch directly via Meta Graph API (v21.0), with automatic WhatsApp app fallback if offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = wabaId,
                            onValueChange = { wabaId = it },
                            label = { Text("WhatsApp Business Account ID (WABA ID)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = phoneId,
                            onValueChange = { phoneId = it },
                            label = { Text("Meta Phone Number ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cloudToken,
                            onValueChange = { cloudToken = it },
                            label = { Text("Meta Permanent Access Token (Stored privately on device)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            visualTransformation = if (showCloudToken) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showCloudToken = !showCloudToken }) {
                                    Icon(
                                        imageVector = if (showCloudToken) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (showCloudToken) "Hide token" else "Show token"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("whatsapp_cloud_token_input")
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Enable live Cloud API dispatch", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = waConnected, onCheckedChange = { waConnected = it })
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Default AI Tone & Brand Voice", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ReplyTone.entries.forEach { t ->
                                FilterChip(
                                    selected = defaultTone == t,
                                    onClick = { defaultTone = t },
                                    label = { Text(t.label) },
                                    shape = CircleShape,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = brandVoice,
                            onValueChange = { brandVoice = it },
                            label = { Text("Custom brand voice") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = instructions,
                            onValueChange = { instructions = it },
                            label = { Text("AI instructions (policies, warranty, dispatch cut-off)") },
                            minLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                WhatsAppCloudClient.saveAccessToken(context, business.id, cloudToken)
                                val ready = waConnected && wabaId.isNotBlank() && phoneId.isNotBlank()
                                val msg = if (ready && cloudToken.isNotBlank()) {
                                    "Live WhatsApp Cloud API & AI configuration saved."
                                } else {
                                    "WhatsApp & AI configuration saved."
                                }
                                onUpdateSettings(
                                    mapOf(
                                        "whatsappBusinessAccountId" to wabaId.trim().ifBlank { null },
                                        "whatsappPhoneNumberId" to phoneId.trim().ifBlank { null },
                                        "whatsappConnected" to ready,
                                        "defaultAiTone" to defaultTone.name,
                                        "customBrandVoice" to brandVoice.trim().ifBlank { null },
                                        "businessInstructions" to instructions.trim().ifBlank { null }
                                    ),
                                    msg
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("save_whatsapp_cloud_settings_button")
                        ) { Text("Save WhatsApp & AI Settings") }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenAutoReplyRules,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_open_auto_reply_rules_button")
                        ) {
                            Icon(Icons.Rounded.Quickreply, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Configure WhatsApp AI Auto-Reply Rules")
                        }
                    }
                }
                5 -> {
                    // Online Payment Gateways + Bank Transfer & Delivery Areas
                    PaymentGatewaysCard(
                        business = business,
                        onUpdateSettings = onUpdateSettings
                    )

                    var bankName by remember(business.id) { mutableStateOf(business.bankName.orEmpty()) }
                    var accName by remember(business.id) { mutableStateOf(business.accountName.orEmpty()) }
                    var accNum by remember(business.id) { mutableStateOf(business.accountNumber.orEmpty()) }
                    var delFee by remember(business.id) { mutableStateOf(CurrencyFormat.koboToEditableNaira(business.defaultDeliveryFeeKobo ?: 0L)) }
                    var delAreas by remember(business.id) { mutableStateOf(business.deliveryAreas.orEmpty().joinToString(", ")) }

                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Nigerian Bank Transfer Account", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = bankName,
                            onValueChange = { bankName = it },
                            label = { Text("Bank name (e.g. GTBank, Zenith, Moniepoint)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = accName,
                            onValueChange = { accName = it },
                            label = { Text("Account name") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = accNum,
                            onValueChange = { accNum = it },
                            label = { Text("10-digit NUBAN account number") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        Text("Delivery Areas & Default Fee", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = delFee,
                            onValueChange = { delFee = it },
                            label = { Text("Default delivery fee (₦)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = delAreas,
                            onValueChange = { delAreas = it },
                            label = { Text("Delivery areas (comma separated)") },
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                onUpdateSettings(
                                    mapOf(
                                        "bankName" to bankName.trim().ifBlank { null },
                                        "accountName" to accName.trim().ifBlank { null },
                                        "accountNumber" to accNum.trim().ifBlank { null },
                                        "defaultDeliveryFeeKobo" to CurrencyFormat.parseNairaInputToKobo(delFee),
                                        "deliveryAreas" to delAreas.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                    ),
                                    "Payment & delivery settings saved."
                                )
                            },
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) { Text("Save Payment & Delivery Settings") }
                    }
                }
                6 -> {
                    // Quick Replies & Notifications & Export Backup
                    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Quick Reply Templates (${quickReplies.size})", style = MaterialTheme.typography.titleMedium)
                            Button(
                                onClick = { showQuickReplyDialog = true },
                                shape = CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) { Text("Add Template") }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        quickReplies.forEach { qr ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${qr.title} · ${qr.category}", fontWeight = FontWeight.SemiBold)
                                    Text(qr.body, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText, maxLines = 2)
                                }
                                IconButton(onClick = { onDeleteQuickReply(qr) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete quick reply", tint = StatusDanger)
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                        OutlinedButton(
                            onClick = onOpenNotifications,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Configure Alert & Notification Preferences")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val doExport = {
                                    val csv = onExportCsv()
                                    SystemActions.shareText(context, "${business.name} Backup CSV", csv)
                                }
                                val activity = BiometricSecurityManager.findFragmentActivity(context)
                                if (resolvedSecurity.protectSensitiveExports &&
                                    biometricAvailability == BiometricAvailability.READY &&
                                    activity != null
                                ) {
                                    BiometricSecurityManager.authenticate(
                                        context = activity,
                                        title = "Confirm Business Export",
                                        subtitle = "Verify your identity before exporting full workspace data",
                                        onSuccess = { doExport() },
                                        onError = {}
                                    )
                                } else {
                                    doExport()
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_export_csv_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export Full Business Backup (CSV)")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenLegalPrivacy,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("settings_data_open_legal_button")
                        ) {
                            Icon(Icons.Rounded.PrivacyTip, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Privacy, SDK Audit, Unsubscribe & Delete Data")
                        }
                    }
                }
                7 -> {
                    SqlDatabasePanel(
                        business = business,
                        isExpanded = isExpanded,
                        orderSnapshots = sqlOrderSnapshots,
                        orderMetrics = sqlOrderMetrics,
                        waypoints = sqlWaypoints,
                        analyzedDocuments = analyzedDocuments,
                        syncEvents = sqlSyncEvents,
                        onSyncWorkspaceToSql = onSyncWorkspaceToSql,
                        onExportPostgresSqlDump = onExportPostgresSqlDump
                    )
                }
                else -> {
                    DeveloperExportSection(
                        business = business,
                        actingRole = actingRole,
                        isCloudAuthenticated = isCloudAuthenticated,
                        signedInEmail = userAccount?.email,
                        securitySettings = resolvedSecurity,
                        biometricAvailability = biometricAvailability,
                        onGenerateDeveloperZip = { opts ->
                            onGenerateDeveloperZip?.invoke(opts)
                                ?: DeveloperZipResult(
                                    success = false,
                                    fileName = "replypilot_developer_bundle.zip",
                                    displayPath = "",
                                    errorMessage = "Developer ZIP exporter is unavailable in this preview."
                                )
                        },
                        onNotify = onNotify
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showQuickReplyDialog) {
        QuickReplyFormDialog(
            onDismiss = { showQuickReplyDialog = false },
            onSave = { title, cat, body ->
                onSaveQuickReply(null, title, cat, body)
                showQuickReplyDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductionReadinessCard(
    business: Business,
    isCloudAuthenticated: Boolean,
    onOpenPaymentsTab: () -> Unit,
    onOpenWhatsAppTab: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val mapsKeyReady = remember { MapsRuntimeHelper.isApiKeyConfigured() }
    val waReady = remember(business.id, business.whatsappConnected, business.whatsappPhoneNumberId) {
        WhatsAppCloudClient.isCloudApiReady(context, business)
    }
    val gatewayReady = business.paymentGatewayEnabled == true &&
        business.paymentGatewayProviderEnum() != PaymentGatewayProvider.NONE
    val gatewaySecretSaved = remember(business.id) {
        PaymentGatewayClient.hasSecretKey(context, business.id)
    }

    ReplyPilotCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_production_readiness_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Production & Launch Checklist",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Package ${BuildConfig.APPLICATION_ID} · Web Portal & Play Console Readiness",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
            }
            StatusPill(
                label = if (mapsKeyReady && gatewayReady && isCloudAuthenticated) "Launch Ready" else "Setup Steps",
                containerColor = if (mapsKeyReady && gatewayReady && isCloudAuthenticated) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (mapsKeyReady && gatewayReady && isCloudAuthenticated) StatusSuccess else StatusWarning
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        ReadinessStatusRow(
            title = "1. Google Maps SDK & Routes API",
            status = if (mapsKeyReady) "Key Active" else "Add MAPS_API_KEY in Secrets",
            ready = mapsKeyReady,
            detail = "Enable Maps SDK for Android + Routes API in Cloud Console for ${BuildConfig.APPLICATION_ID}."
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ReadinessStatusRow(
            title = "2. Customer Payments (${business.paymentGatewayProviderEnum().label})",
            status = when {
                gatewayReady && gatewaySecretSaved -> "Checkout + Live Verify"
                gatewayReady -> "Checkout Only"
                else -> "Setup Needed"
            },
            ready = gatewayReady,
            detail = "Public checkout URL + optional on-device Secret Key verify Paystack/Flutterwave references live."
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ReadinessStatusRow(
            title = "3. Google Play Billing SKUs",
            status = "5 SKUs Wired",
            ready = true,
            detail = "Create ${PlayBillingManager.SUB_STARTER_PRODUCT_ID}, ${PlayBillingManager.SUB_PRO_PRODUCT_ID}, and ${AiCreditTopUpPack.entries.joinToString { it.productId }} in Play Console."
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ReadinessStatusRow(
            title = "4. Firebase Hosting Portal & Webhooks",
            status = if (isCloudAuthenticated) "Cloud Synced" else "Sign In Needed",
            ready = isCloudAuthenticated,
            detail = "Portal: ${CustomerPortalLinks.HOSTING_BASE_URL} · Also add Play App Signing SHA-1 to Firebase Auth & Maps restriction after first upload."
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        ReadinessStatusRow(
            title = "5. WhatsApp Cloud API (v21.0)",
            status = if (waReady) "Live API Ready" else "App Fallback",
            ready = waReady,
            detail = "Configure WABA ID, Phone ID & permanent token, then point Meta webhook to ${CustomerPortalLinks.FUNCTIONS_BASE_URL}/whatsappWebhook."
        )

        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = onOpenPaymentsTab,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("readiness_open_payments_button")
            ) {
                Text("Payment Gateways")
            }
            OutlinedButton(
                onClick = onOpenWhatsAppTab,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("readiness_open_whatsapp_button")
            ) {
                Text("WhatsApp API")
            }
            OutlinedButton(
                onClick = {
                    SystemActions.copyToClipboard(
                        context,
                        "Paystack Webhook URL",
                        "${CustomerPortalLinks.FUNCTIONS_BASE_URL}/paystackWebhook"
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("readiness_copy_paystack_webhook_button")
            ) {
                Text("Copy Paystack Webhook")
            }
        }
    }
}

@Composable
private fun ReadinessStatusRow(
    title: String,
    status: String,
    ready: Boolean,
    detail: String
) {
    val tokens = LocalBrandTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            StatusPill(
                label = status,
                containerColor = if (ready) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (ready) StatusSuccess else StatusWarning
            )
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
    }
}
