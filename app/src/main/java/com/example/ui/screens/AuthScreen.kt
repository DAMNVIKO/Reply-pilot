package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.model.ThemeMode
import com.example.data.repository.AuthManager
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecuritySettings
import com.example.security.OperatorBusinessDetails
import com.example.ui.components.BrandAuraBackground
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.PinOrBiometricPromptDialog
import com.example.ui.components.ReplyPilotBrandEmblem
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

private enum class PendingAuthAction {
    GOOGLE_SIGN_IN,
    DEVICE_MODE
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    onToggleThemeMode: () -> Unit = {},
    securitySettings: BiometricSecuritySettings = BiometricSecuritySettings(),
    biometricAvailability: BiometricAvailability = BiometricAvailability.UNAVAILABLE,
    onBiometricLogin: ((onVerified: () -> Unit, onError: (String) -> Unit) -> Unit)? = null,
    onVerifyPinLogin: ((String) -> Boolean)? = null,
    onSaveOptionalPin: ((pin: String, enableAppLock: Boolean, enableLoginSecurity: Boolean) -> Unit)? = null,
    onToggleLoginSecurity: ((Boolean) -> Unit)? = null,
    onReopenConsentBanner: (() -> Unit)? = null,
    onAuthSuccess: () -> Unit,
    onContinueWithoutSignIn: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val tokens = LocalBrandTokens.current
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAuto by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showSecurityConfigDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showPoliciesDialog by remember { mutableStateOf(false) }
    var pendingAuthAction by remember { mutableStateOf<PendingAuthAction?>(null) }
    var pendingSecurityError by remember { mutableStateOf<String?>(null) }

    val loginLockActive = securitySettings.requireSecurityOnLogin &&
        (biometricAvailability == BiometricAvailability.READY || securitySettings.pinEnabled)

    LaunchedEffect(Unit) {
        AuthManager.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAuto = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAuto = false
            },
            scope = scope
        )
    }

    fun executeGoogleSignIn() {
        errorMessage = null
        isLoading = true
        AuthManager.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
            }
        )
    }

    fun handleActionWithOptionalLock(action: PendingAuthAction) {
        errorMessage = null
        if (!loginLockActive) {
            when (action) {
                PendingAuthAction.GOOGLE_SIGN_IN -> executeGoogleSignIn()
                PendingAuthAction.DEVICE_MODE -> onContinueWithoutSignIn()
            }
            return
        }
        pendingSecurityError = null
        if (biometricAvailability == BiometricAvailability.READY && onBiometricLogin != null && !securitySettings.pinEnabled) {
            onBiometricLogin(
                {
                    when (action) {
                        PendingAuthAction.GOOGLE_SIGN_IN -> executeGoogleSignIn()
                        PendingAuthAction.DEVICE_MODE -> onContinueWithoutSignIn()
                    }
                },
                { err -> errorMessage = err }
            )
        } else {
            pendingAuthAction = action
        }
    }

    BrandAuraBackground(
        modifier = Modifier.fillMaxSize()
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWideAuth = maxWidth >= 820.dp
            val heroAndFeatures: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    HeroGradientBanner(coverDrawableRes = R.drawable.img_replypilot_cover) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReplyPilotBrandEmblem(
                                        size = 26.dp,
                                        cornerRadius = 9.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ReplyPilot",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                shape = CircleShape,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleThemeMode)
                                    .testTag("auth_theme_toggle_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (tokens.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                        tint = tokens.heroHighlight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (tokens.isDark) "Light" else "Dark",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Turn WhatsApp, IG & TikTok chats into verified Naira orders.",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Built for Nigerian merchants, spare-parts dealers, and social commerce teams.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.82f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroBadgeChip("Gemini Auto-Reply")
                            HeroBadgeChip("Stock & Invoices")
                            HeroBadgeChip("Rider POD Ledger")
                        }
                    }
                    if (isWideAuth) {
                        AuthHighlightsCard()
                    }
                }
            }

            if (isWideAuth) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    heroAndFeatures(Modifier.weight(1.08f))
                    Column(modifier = Modifier.weight(0.92f)) {
                        AuthSignInCard(
                            isLoading = isLoading,
                            isCheckingAuto = isCheckingAuto,
                            errorMessage = errorMessage,
                            securitySettings = securitySettings,
                            biometricAvailability = biometricAvailability,
                            loginLockActive = loginLockActive,
                            canConfigureSecurity = onSaveOptionalPin != null || onToggleLoginSecurity != null,
                            onGoogleSignIn = { handleActionWithOptionalLock(PendingAuthAction.GOOGLE_SIGN_IN) },
                            onContinueDeviceMode = { handleActionWithOptionalLock(PendingAuthAction.DEVICE_MODE) },
                            onQuickBiometricLogin = {
                                if (onBiometricLogin != null) {
                                    onBiometricLogin(
                                        { onContinueWithoutSignIn() },
                                        { err -> errorMessage = err }
                                    )
                                }
                            },
                            onQuickPinLogin = {
                                pendingSecurityError = null
                                pendingAuthAction = PendingAuthAction.DEVICE_MODE
                            },
                            onOpenOptionalSecurityConfig = { showSecurityConfigDialog = true },
                            onOpenLegalPolicies = { showPoliciesDialog = true },
                            onReopenConsentBanner = onReopenConsentBanner
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    heroAndFeatures(Modifier.fillMaxWidth())
                    AuthSignInCard(
                        isLoading = isLoading,
                        isCheckingAuto = isCheckingAuto,
                        errorMessage = errorMessage,
                        securitySettings = securitySettings,
                        biometricAvailability = biometricAvailability,
                        loginLockActive = loginLockActive,
                        canConfigureSecurity = onSaveOptionalPin != null || onToggleLoginSecurity != null,
                        onGoogleSignIn = { handleActionWithOptionalLock(PendingAuthAction.GOOGLE_SIGN_IN) },
                        onContinueDeviceMode = { handleActionWithOptionalLock(PendingAuthAction.DEVICE_MODE) },
                        onQuickBiometricLogin = {
                            if (onBiometricLogin != null) {
                                onBiometricLogin(
                                    { onContinueWithoutSignIn() },
                                    { err -> errorMessage = err }
                                )
                            }
                        },
                        onQuickPinLogin = {
                            pendingSecurityError = null
                            pendingAuthAction = PendingAuthAction.DEVICE_MODE
                        },
                        onOpenOptionalSecurityConfig = { showSecurityConfigDialog = true },
                        onOpenLegalPolicies = { showPoliciesDialog = true },
                        onReopenConsentBanner = onReopenConsentBanner
                    )
                    AuthHighlightsCard()
                }
            }
        }
    }

    val activePending = pendingAuthAction
    if (activePending != null) {
        PinOrBiometricPromptDialog(
            title = "Verify Login Security",
            subtitle = "Enter your ${securitySettings.pinLength}-digit App PIN or verify biometrics to continue.",
            pinEnabled = securitySettings.pinEnabled,
            expectedPinLength = securitySettings.pinLength,
            biometricAvailability = biometricAvailability,
            errorMessage = pendingSecurityError,
            onVerifyPin = { pin ->
                val ok = onVerifyPinLogin?.invoke(pin) == true
                if (ok) {
                    pendingAuthAction = null
                    pendingSecurityError = null
                    when (activePending) {
                        PendingAuthAction.GOOGLE_SIGN_IN -> executeGoogleSignIn()
                        PendingAuthAction.DEVICE_MODE -> onContinueWithoutSignIn()
                    }
                } else {
                    pendingSecurityError = "Incorrect PIN. Please try again."
                }
            },
            onUseBiometrics = {
                onBiometricLogin?.invoke(
                    {
                        pendingAuthAction = null
                        pendingSecurityError = null
                        when (activePending) {
                            PendingAuthAction.GOOGLE_SIGN_IN -> executeGoogleSignIn()
                            PendingAuthAction.DEVICE_MODE -> onContinueWithoutSignIn()
                        }
                    },
                    { err -> pendingSecurityError = err }
                )
            },
            onDismiss = {
                pendingAuthAction = null
                pendingSecurityError = null
            }
        )
    }

    if (showSecurityConfigDialog) {
        AlertDialog(
            onDismissRequest = { showSecurityConfigDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = tokens.onAccentSoft)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Login Security (Optional)", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Optionally protect login and Device Mode access with fingerprint, face unlock, or a 4–6 digit App PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                    Surface(
                        color = tokens.subtleSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require Lock on Login", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (biometricAvailability == BiometricAvailability.READY || securitySettings.pinEnabled) {
                                        "Prompts for biometrics or App PIN before opening your store."
                                    } else {
                                        "Set an optional PIN below or enroll biometrics on your phone."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = securitySettings.requireSecurityOnLogin,
                                onCheckedChange = { enabled ->
                                    onToggleLoginSecurity?.invoke(enabled)
                                },
                                modifier = Modifier.testTag("auth_require_login_lock_switch")
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showSecurityConfigDialog = false
                            showPinSetupDialog = true
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("auth_open_pin_setup_button")
                    ) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (securitySettings.pinEnabled) "Change Optional App PIN" else "Set Optional 4–6 Digit PIN")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSecurityConfigDialog = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showPinSetupDialog && onSaveOptionalPin != null) {
        SetupAppPinDialog(
            initialRequireOnLogin = true,
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin, enableLock, enableLogin ->
                onSaveOptionalPin(pin, enableLock, enableLogin)
                showPinSetupDialog = false
            }
        )
    }

    if (showPoliciesDialog) {
        LegalPoliciesPreviewDialog(onDismiss = { showPoliciesDialog = false })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthSignInCard(
    isLoading: Boolean,
    isCheckingAuto: Boolean,
    errorMessage: String?,
    securitySettings: BiometricSecuritySettings,
    biometricAvailability: BiometricAvailability,
    loginLockActive: Boolean,
    canConfigureSecurity: Boolean,
    onGoogleSignIn: () -> Unit,
    onContinueDeviceMode: () -> Unit,
    onQuickBiometricLogin: () -> Unit,
    onQuickPinLogin: () -> Unit,
    onOpenOptionalSecurityConfig: () -> Unit,
    onOpenLegalPolicies: () -> Unit = {},
    onReopenConsentBanner: (() -> Unit)? = null
) {
    val tokens = LocalBrandTokens.current

    ReplyPilotCard(
        elevation = 1.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Choose how you want to start",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (loginLockActive) {
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    label = "Lock Active",
                    containerColor = StatusSuccessContainer,
                    contentColor = StatusSuccess
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Sync across devices with Google, or jump straight into Device Mode without signing in.",
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.mutedText
        )

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = StatusDangerContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusDanger,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onGoogleSignIn,
            enabled = !isLoading && !isCheckingAuto,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primaryBrand,
                contentColor = tokens.onPrimaryBrand
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("google_sign_in_button")
        ) {
            if (isLoading || isCheckingAuto) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = tokens.onPrimaryBrand,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(if (isCheckingAuto) "Checking session..." else "Signing in...")
            } else {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign in with Google (Cloud Sync)", fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onContinueDeviceMode,
            enabled = !isLoading,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("continue_without_signin_button")
        ) {
            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Continue Without Sign-In (Device Mode)", fontWeight = FontWeight.SemiBold)
        }

        if (biometricAvailability == BiometricAvailability.READY || securitySettings.pinEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (biometricAvailability == BiometricAvailability.READY) {
                    OutlinedButton(
                        onClick = onQuickBiometricLogin,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("auth_biometric_login_button")
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Biometric Login")
                    }
                }
                if (securitySettings.pinEnabled) {
                    OutlinedButton(
                        onClick = onQuickPinLogin,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("auth_pin_login_button")
                    ) {
                        Icon(Icons.Rounded.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Unlock with PIN")
                    }
                }
            }
        }

        if (canConfigureSecurity) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp), color = tokens.cardBorder.copy(alpha = 0.6f))
            Surface(
                color = tokens.subtleSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenOptionalSecurityConfig)
                    .testTag("auth_optional_login_security_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = tokens.onAccentSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Login Biometrics & PIN (Optional)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (loginLockActive) {
                                    "Active · Verify with biometrics or PIN on login"
                                } else {
                                    "Tap to set an optional PIN or biometric login lock"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    StatusPill(
                        label = if (loginLockActive) "On" else "Optional",
                        containerColor = if (loginLockActive) StatusSuccessContainer else StatusInfoContainer,
                        contentColor = if (loginLockActive) StatusSuccess else StatusInfo
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Device Mode runs locally for your session and supports Gemini AI drafting & WhatsApp auto-reply simulation. Additional providers (Email/Password, Phone OTP) require manual setup in Firebase Console.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = tokens.cardBorder.copy(alpha = 0.6f))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onOpenLegalPolicies,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("auth_open_legal_policies_button")
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Privacy, Terms, Refunds & SDKs")
            }
            if (onReopenConsentBanner != null) {
                TextButton(
                    onClick = onReopenConsentBanner,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("auth_manage_consent_button")
                ) {
                    Text("Cookie & Storage Choices")
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${OperatorBusinessDetails.LEGAL_NAME} · ${OperatorBusinessDetails.PHYSICAL_ADDRESS} · ${OperatorBusinessDetails.SUPPORT_EMAIL}",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.mutedText
        )
    }
}

@Composable
private fun AuthHighlightsCard() {
    val tokens = LocalBrandTokens.current
    ReplyPilotCard(
        elevation = 1.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentPadding = PaddingValues(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AuthFeatureRow(
                icon = Icons.Rounded.Quickreply,
                iconTint = StatusSuccess,
                iconBg = StatusSuccessContainer,
                title = "WhatsApp AI Auto-Reply Rules",
                subtitle = "Custom keyword triggers and instant Gemini responses."
            )
            AuthFeatureRow(
                icon = Icons.Rounded.Psychology,
                iconTint = tokens.onAccentSoft,
                iconBg = tokens.accentSoft,
                title = "Catalog-Grounded Sales Drafter",
                subtitle = "Reply in English or Nigerian Pidgin with Naira pricing."
            )
            AuthFeatureRow(
                icon = Icons.Rounded.Inventory2,
                iconTint = StatusInfo,
                iconBg = StatusInfoContainer,
                title = "Orders, Stock & Rider Reconciliation",
                subtitle = "Track partial transfers, inventory deductions, and POD cash."
            )
        }
    }
}

@Composable
private fun HeroBadgeChip(label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f)),
        shape = CircleShape
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun AuthFeatureRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String
) {
    val tokens = LocalBrandTokens.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
    }
}
