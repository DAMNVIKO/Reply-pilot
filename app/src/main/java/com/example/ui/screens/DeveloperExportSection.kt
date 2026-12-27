package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.DateFormatters
import com.example.core.DeveloperBundleExporter
import com.example.core.DeveloperZipOptions
import com.example.core.DeveloperZipResult
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.StaffRole
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecurityManager
import com.example.security.BiometricSecuritySettings
import com.example.security.DeveloperAccessManager
import com.example.security.DeveloperAccessStatus
import com.example.ui.components.ReplyPilotCard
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperExportSection(
    business: Business,
    actingRole: StaffRole,
    isCloudAuthenticated: Boolean,
    signedInEmail: String?,
    securitySettings: BiometricSecuritySettings,
    biometricAvailability: BiometricAvailability,
    onGenerateDeveloperZip: suspend (DeveloperZipOptions) -> DeveloperZipResult,
    onNotify: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current
    val scope = rememberCoroutineScope()

    var developerUnlocked by remember(context) {
        mutableStateOf(DeveloperAccessManager.isDeveloperModeUnlocked(context))
    }
    var lastExportTimestamp by remember(context) {
        mutableStateOf(DeveloperAccessManager.getLastExportTimestamp(context))
    }
    var bundledSourceCount by remember(context) { mutableIntStateOf(0) }
    LaunchedEffect(context) {
        bundledSourceCount = withContext(Dispatchers.IO) {
            DeveloperBundleExporter.countBundledSourceFiles(context)
        }
    }

    var includeFullAppSourceCode by remember { mutableStateOf(true) }
    var includeSqlDump by remember { mutableStateOf(true) }
    var includeJsonWorkspace by remember { mutableStateOf(true) }
    var includeCsvBackup by remember { mutableStateOf(true) }
    var includeThemeAndArchitecture by remember { mutableStateOf(true) }
    var redactCustomerPii by remember { mutableStateOf(false) }

    var isGenerating by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf<DeveloperZipResult?>(null) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pendingVerifiedAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val evaluation = remember(actingRole, isCloudAuthenticated, signedInEmail, developerUnlocked) {
        DeveloperAccessManager.evaluateAccess(
            actingRole = actingRole,
            isCloudAuthenticated = isCloudAuthenticated,
            signedInEmail = signedInEmail,
            developerModeUnlocked = developerUnlocked
        )
    }

    fun runWithDeveloperVerification(
        promptTitle: String,
        promptSubtitle: String,
        action: () -> Unit
    ) {
        val activity = BiometricSecurityManager.findFragmentActivity(context)
        when {
            securitySettings.protectSensitiveExports &&
                biometricAvailability == BiometricAvailability.READY &&
                activity != null -> {
                BiometricSecurityManager.authenticate(
                    context = activity,
                    title = promptTitle,
                    subtitle = promptSubtitle,
                    onSuccess = { action() },
                    onError = { err -> onNotify(err) }
                )
            }
            securitySettings.protectSensitiveExports && securitySettings.pinEnabled -> {
                pendingVerifiedAction = action
                showPinDialog = true
            }
            else -> action()
        }
    }

    fun launchZipBuild(
        shareImmediatelyAfter: Boolean,
        customOptions: DeveloperZipOptions? = null
    ) {
        val options = customOptions ?: DeveloperZipOptions(
            includeFullAppSourceCode = includeFullAppSourceCode,
            includeSqlDump = includeSqlDump,
            includeJsonWorkspace = includeJsonWorkspace,
            includeCsvBackup = includeCsvBackup,
            includeThemeAndArchitecture = includeThemeAndArchitecture,
            redactCustomerPii = redactCustomerPii
        )
        isGenerating = true
        scope.launch {
            val result = onGenerateDeveloperZip(options)
            isGenerating = false
            lastResult = result
            if (result.success) {
                val now = System.currentTimeMillis()
                DeveloperAccessManager.recordExportTimestamp(context, now)
                lastExportTimestamp = now
                if (shareImmediatelyAfter && result.cacheFile != null) {
                    val shared = SystemActions.shareZipFile(
                        context = context,
                        file = result.cacheFile,
                        subject = "${business.name} Developer Bundle (.zip)"
                    )
                    if (!shared) {
                        onNotify("Saved ${result.fileName} to ${result.displayPath}")
                    }
                } else {
                    onNotify("Developer ZIP saved: ${result.fileName}")
                }
            } else {
                onNotify(result.errorMessage ?: "Unable to build developer ZIP archive.")
            }
        }
    }

    // Header & Access Gate Card
    ReplyPilotCard(
        accentStripColor = when (evaluation.status) {
            DeveloperAccessStatus.AUTHORIZED -> StatusSuccess
            DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK -> StatusWarning
            else -> StatusDanger
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("developer_export_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (evaluation.isAuthorized) Icons.Rounded.FolderZip else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (evaluation.isAuthorized) tokens.onAccentSoft else StatusWarning,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = evaluation.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Build ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.APPLICATION_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                label = when (evaluation.status) {
                    DeveloperAccessStatus.AUTHORIZED -> "Dev Unlocked"
                    DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK -> "Locked"
                    else -> "Restricted"
                },
                containerColor = when (evaluation.status) {
                    DeveloperAccessStatus.AUTHORIZED -> StatusSuccessContainer
                    DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK -> StatusWarningContainer
                    else -> StatusDangerContainer
                },
                contentColor = when (evaluation.status) {
                    DeveloperAccessStatus.AUTHORIZED -> StatusSuccess
                    DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK -> StatusWarning
                    else -> StatusDanger
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = evaluation.message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        if (lastExportTimestamp > 0L) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Last developer export: ${DateFormatters.formatEpochMillis(lastExportTimestamp)}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (evaluation.status) {
            DeveloperAccessStatus.ROLE_RESTRICTED,
            DeveloperAccessStatus.ACCOUNT_NOT_AUTHORIZED -> {
                Surface(
                    color = StatusDangerContainer,
                    border = BorderStroke(1.dp, StatusDanger.copy(alpha = 0.3f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("developer_restricted_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusDanger)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "ZIP downloads are disabled for non-developer sessions so internal schemas, configuration manifests, and database backups stay private.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusDanger
                        )
                    }
                }
            }

            DeveloperAccessStatus.LOCKED_NEEDS_UNLOCK -> {
                Button(
                    onClick = {
                        runWithDeveloperVerification(
                            promptTitle = "Unlock Developer ZIP Area",
                            promptSubtitle = "Verify developer identity to unlock technical ZIP exports"
                        ) {
                            DeveloperAccessManager.setDeveloperModeUnlocked(context, true)
                            developerUnlocked = true
                            onNotify("Developer ZIP export area unlocked.")
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("developer_unlock_button")
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Unlock Developer ZIP Area")
                }
            }

            DeveloperAccessStatus.AUTHORIZED -> {
                OutlinedButton(
                    onClick = {
                        DeveloperAccessManager.setDeveloperModeUnlocked(context, false)
                        developerUnlocked = false
                        onNotify("Developer ZIP area locked.")
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("developer_lock_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock Developer Area")
                }
            }
        }
    }

    if (evaluation.isAuthorized) {
        // ZIP Bundle Configuration & Download Card
        ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Terminal, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Developer Bundle (.zip) Contents",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Packages a real .zip archive containing the editable Android Studio project source code along with SQL schemas, workspace JSON, CSV backups, and design manifests into Downloads/ReplyPilot/Developer.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText
            )
            Spacer(modifier = Modifier.height(10.dp))

            DeveloperOptionCheckboxRow(
                checked = includeFullAppSourceCode,
                onCheckedChange = { includeFullAppSourceCode = it },
                title = if (bundledSourceCount > 0) {
                    "Full Android App Source Code ($bundledSourceCount project files)"
                } else {
                    "Full Android App Source Code (Kotlin, Compose, Gradle & Resources)"
                },
                subtitle = "Editable app/src/, gradle/, build.gradle.kts, settings.gradle.kts & AndroidManifest.xml (excludes .env & keystores)",
                testTag = "dev_opt_source"
            )
            DeveloperOptionCheckboxRow(
                checked = includeSqlDump,
                onCheckedChange = { includeSqlDump = it },
                title = "PostgreSQL Schema & Data (database_schema_and_data.sql)",
                subtitle = "CREATE TABLE DDL + Room SQLite order snapshots, GPS trails & analyzed docs",
                testTag = "dev_opt_sql"
            )
            DeveloperOptionCheckboxRow(
                checked = includeJsonWorkspace,
                onCheckedChange = { includeJsonWorkspace = it },
                title = "Structured Workspace JSON (workspace_full_export.json)",
                subtitle = "Business settings, customers, products, orders, leads, deliveries & rules",
                testTag = "dev_opt_json"
            )
            DeveloperOptionCheckboxRow(
                checked = includeCsvBackup,
                onCheckedChange = { includeCsvBackup = it },
                title = "Tabular CSV Backup (workspace_backup.csv)",
                subtitle = "Customers, orders, and inventory tables in CSV format",
                testTag = "dev_opt_csv"
            )
            DeveloperOptionCheckboxRow(
                checked = includeThemeAndArchitecture,
                onCheckedChange = { includeThemeAndArchitecture = it },
                title = "Theme Tokens & SDK Audit (theme & app_architecture JSON)",
                subtitle = "Brand atmosphere palette hexes, routes, SDK audit & license manifest",
                testTag = "dev_opt_arch"
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = tokens.cardBorder)
            DeveloperOptionCheckboxRow(
                checked = redactCustomerPii,
                onCheckedChange = { redactCustomerPii = it },
                title = "Redact customer phone & email PII",
                subtitle = "Optional privacy filter before sharing diagnostic ZIPs with other engineers",
                testTag = "dev_opt_redact"
            )

            Spacer(modifier = Modifier.height(14.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !isGenerating,
                    onClick = {
                        runWithDeveloperVerification(
                            promptTitle = "Confirm Developer ZIP Download",
                            promptSubtitle = "Verify identity before writing developer archive to Downloads"
                        ) {
                            launchZipBuild(shareImmediatelyAfter = false)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("developer_download_zip_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.onPrimaryBrand
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Building ZIP...")
                    } else {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download Developer ZIP")
                    }
                }

                OutlinedButton(
                    enabled = !isGenerating,
                    onClick = {
                        runWithDeveloperVerification(
                            promptTitle = "Confirm Clean Source ZIP Download",
                            promptSubtitle = "Verify identity before downloading clean Android Studio source ZIP"
                        ) {
                            launchZipBuild(
                                shareImmediatelyAfter = false,
                                customOptions = DeveloperZipOptions(
                                    includeFullAppSourceCode = true,
                                    includeSqlDump = false,
                                    includeJsonWorkspace = false,
                                    includeCsvBackup = false,
                                    includeThemeAndArchitecture = false,
                                    redactCustomerPii = true
                                )
                            )
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("developer_download_source_only_button")
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Source Code Only (.zip)")
                }

                OutlinedButton(
                    enabled = !isGenerating,
                    onClick = {
                        runWithDeveloperVerification(
                            promptTitle = "Confirm Developer ZIP Share",
                            promptSubtitle = "Verify identity before sharing developer archive"
                        ) {
                            launchZipBuild(shareImmediatelyAfter = true)
                        }
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("developer_share_zip_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share ZIP")
                }
            }

            lastResult?.let { res ->
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = if (res.success) StatusSuccessContainer else StatusDangerContainer,
                    border = BorderStroke(1.dp, (if (res.success) StatusSuccess else StatusDanger).copy(alpha = 0.35f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("developer_zip_result_banner")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (res.success) "ZIP Ready: ${res.fileName}" else "Export Failed",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (res.success) StatusSuccess else StatusDanger
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (res.success) {
                            val sourceNote = if (res.sourceFileCount > 0) {
                                "${res.sourceFileCount} source files · ${res.entryNames.size} total files"
                            } else {
                                "${res.entryNames.size} files"
                            }
                            Text(
                                text = "Saved to: ${res.displayPath} (${res.byteCount} bytes · $sourceNote)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val previewEntries = res.entryNames.take(6).joinToString(", ")
                            val remainder = (res.entryNames.size - 6).coerceAtLeast(0)
                            Text(
                                text = if (remainder > 0) {
                                    "Sample entries: $previewEntries, +$remainder more"
                                } else {
                                    "Contents: $previewEntries"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (res.contentUri != null) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!SystemActions.openZipUri(context, res.contentUri)) {
                                                onNotify("No ZIP viewer app found. Saved in ${res.displayPath}")
                                            }
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open ZIP")
                                    }
                                }
                                if (res.cacheFile != null) {
                                    OutlinedButton(
                                        onClick = {
                                            SystemActions.shareZipFile(
                                                context,
                                                res.cacheFile,
                                                "${business.name} Developer Bundle (.zip)"
                                            )
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share File")
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = res.errorMessage ?: "Unknown export error",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusDanger
                            )
                        }
                    }
                }
            }
        }

        // Source Code Project ZIP Instructions Card
        ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = StatusInfo, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Open & Edit Directly in Android Studio",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = StatusInfoContainer,
                border = BorderStroke(1.dp, StatusInfo.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Unzip the downloaded archive on your computer and open the folder directly in Android Studio. It includes all Kotlin/Compose files, Gradle build scripts, resources, and Firebase config (excluding .env secrets and signing keystores). Copy .env.example to .env for local API keys.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    if (showPinDialog) {
        DeveloperPinVerifyDialog(
            onDismiss = {
                showPinDialog = false
                pendingVerifiedAction = null
            },
            onVerified = {
                val action = pendingVerifiedAction
                showPinDialog = false
                pendingVerifiedAction = null
                action?.invoke()
            }
        )
    }
}

@Composable
private fun DeveloperOptionCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    title: String,
    subtitle: String,
    testTag: String
) {
    val tokens = LocalBrandTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
        }
    }
}

@Composable
private fun DeveloperPinVerifyDialog(
    onDismiss: () -> Unit,
    onVerified: () -> Unit
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    fun attemptVerify() {
        if (BiometricSecurityManager.verifyPin(context, pinInput)) {
            onVerified()
        } else {
            pinError = "Incorrect App PIN. Please try again."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Verify Developer App PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Enter your App PIN to authorize developer access and ZIP export.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        if (next.length <= 6 && next.all { it.isDigit() }) {
                            pinInput = next
                            pinError = null
                        }
                    },
                    label = { Text("App PIN") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { attemptVerify() }),
                    isError = pinError != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("developer_pin_input")
                )
                pinError?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = StatusDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { attemptVerify() },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("developer_pin_confirm_button")
            ) {
                Text("Verify")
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
    )
}
