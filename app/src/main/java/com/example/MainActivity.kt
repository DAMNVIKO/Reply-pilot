package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.OutlinedButton
import com.example.core.DateFormatters
import com.example.core.GeneratedBrandPalette
import com.example.core.SystemActions
import com.example.core.configureAppCheck
import com.example.data.model.BrandingMode
import com.example.data.model.Business
import com.example.data.model.ChannelType
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.data.model.StaffRole
import com.example.data.model.ThemeMode
import com.example.data.repository.AuthManager
import com.example.security.BiometricAvailability
import com.example.security.BiometricSecurityManager
import com.example.security.BiometricSecuritySettings
import com.example.security.ComplianceManager
import com.example.security.CompliancePreferences
import com.example.ui.components.ConsentBanner
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ReplyPilotShell
import com.example.ui.navigation.Routes
import com.example.ui.navigation.canAccessRoute
import com.example.ui.navigation.routeDestination
import com.example.ui.screens.AccountProfileScreen
import com.example.ui.screens.AiDrafterScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AutoReplyRulesScreen
import com.example.ui.screens.BiometricLockScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.BroadcastCampaignsScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.LegalAndPrivacyScreen
import com.example.ui.screens.LegalPoliciesPreviewDialog
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrderRecoveryScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PricingScreen
import com.example.ui.screens.ProfitTrackerScreen
import com.example.ui.screens.RiderLedgerScreen
import com.example.ui.screens.RiderTrackingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StaffLeaveScreen
import com.example.ui.screens.StockScreen
import com.example.ui.screens.TeamScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.WebsiteChatScreen
import com.example.ui.screens.countWorkspaceAlerts
import com.example.ui.theme.ReplyPilotTheme
import com.example.notifications.PushDeepLink
import com.example.notifications.PushNotificationManager
import com.example.notifications.PushPayloadParser
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.buildMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : FragmentActivity() {
    private val pendingDeepLinkState = mutableStateOf<PushDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        PushNotificationManager.ensureNotificationChannels(this)
        pendingDeepLinkState.value = PushPayloadParser.extractDeepLink(intent)
        PushPayloadParser.clearDeepLinkExtras(intent)
        enableEdgeToEdge()

        setContent {
            val currentUser by AuthManager.authStateFlow(Firebase.auth)
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
            var continueWithoutSignIn by remember { mutableStateOf(false) }
            var authThemeMode by remember { mutableStateOf(ThemeMode.LIGHT) }
            val authContext = LocalContext.current
            var authSecuritySettings by remember(currentUser, continueWithoutSignIn) {
                mutableStateOf(BiometricSecurityManager.loadSettings(authContext))
            }
            val authBiometricAvailability = remember(authContext) {
                BiometricSecurityManager.checkAvailability(authContext)
            }
            var compliancePreferences by remember {
                mutableStateOf(ComplianceManager.loadPreferences(authContext))
            }
            var showConsentBannerOverride by remember { mutableStateOf(false) }
            var showConsentPoliciesDialog by remember { mutableStateOf(false) }

            LaunchedEffect(currentUser) {
                if (currentUser != null) {
                    continueWithoutSignIn = false
                }
            }

            if (currentUser == null && !continueWithoutSignIn) {
                ReplyPilotTheme(themeMode = authThemeMode) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AuthScreen(
                            themeMode = authThemeMode,
                            onToggleThemeMode = {
                                authThemeMode = if (authThemeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            },
                            securitySettings = authSecuritySettings,
                            biometricAvailability = authBiometricAvailability,
                            onBiometricLogin = { onVerified, onError ->
                                BiometricSecurityManager.authenticate(
                                    context = authContext,
                                    title = "Sign in to ReplyPilot",
                                    subtitle = "Verify fingerprint, face unlock, or device PIN",
                                    onSuccess = onVerified,
                                    onError = onError
                                )
                            },
                            onVerifyPinLogin = { pin ->
                                BiometricSecurityManager.verifyPin(authContext, pin)
                            },
                            onSaveOptionalPin = { pin, enableLock, enableLogin ->
                                BiometricSecurityManager.setCustomPin(authContext, pin)
                                BiometricSecurityManager.setAppLockEnabled(authContext, enableLock)
                                authSecuritySettings = BiometricSecurityManager.setRequireSecurityOnLogin(authContext, enableLogin)
                            },
                            onToggleLoginSecurity = { enabled ->
                                authSecuritySettings = BiometricSecurityManager.setRequireSecurityOnLogin(authContext, enabled)
                            },
                            onReopenConsentBanner = { showConsentBannerOverride = true },
                            onAuthSuccess = {},
                            onContinueWithoutSignIn = { continueWithoutSignIn = true }
                        )

                        if (!compliancePreferences.consentBannerSaved || showConsentBannerOverride) {
                            ConsentBanner(
                                preferences = compliancePreferences,
                                onAcceptEssentialOnly = {
                                    compliancePreferences = ComplianceManager.acceptEssentialOnly(authContext)
                                    showConsentBannerOverride = false
                                },
                                onAcceptAllSelected = { diag, mkt ->
                                    compliancePreferences = ComplianceManager.saveConsentChoices(authContext, diag, mkt)
                                    showConsentBannerOverride = false
                                },
                                onReadPolicies = { showConsentPoliciesDialog = true },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    if (showConsentPoliciesDialog) {
                        LegalPoliciesPreviewDialog(
                            initialTab = 2,
                            onDismiss = { showConsentPoliciesDialog = false }
                        )
                    }
                }
            } else {
                val user = currentUser
                val isCloudAuthenticated = user != null
                val effectiveUid = user?.uid ?: "local_device_owner"
                val effectiveName = user?.displayName ?: "Local Business Owner"
                val effectiveEmail = user?.email ?: ""
                val pendingPushDeepLink by pendingDeepLinkState
                key(effectiveUid) {
                    ReplyPilotAppSession(
                        uid = effectiveUid,
                        displayName = effectiveName,
                        email = effectiveEmail,
                        isCloudAuthenticated = isCloudAuthenticated,
                        pendingPushDeepLink = pendingPushDeepLink,
                        compliancePreferences = compliancePreferences,
                        showConsentBanner = !compliancePreferences.consentBannerSaved || showConsentBannerOverride,
                        onUpdateConsentChoices = { diag, mkt ->
                            compliancePreferences = ComplianceManager.saveConsentChoices(authContext, diag, mkt)
                            showConsentBannerOverride = false
                        },
                        onAcceptEssentialOnly = {
                            compliancePreferences = ComplianceManager.acceptEssentialOnly(authContext)
                            showConsentBannerOverride = false
                        },
                        onUnsubscribeMarketing = {
                            compliancePreferences = ComplianceManager.unsubscribeFromMarketing(authContext)
                        },
                        onRefreshCompliancePreferences = {
                            compliancePreferences = ComplianceManager.loadPreferences(authContext)
                        },
                        onReopenConsentBanner = { showConsentBannerOverride = true },
                        onResetComplianceAfterDelete = {
                            compliancePreferences = ComplianceManager.loadPreferences(authContext)
                            showConsentBannerOverride = false
                        },
                        onConsumePushDeepLink = { pendingDeepLinkState.value = null },
                        onExitDeviceMode = { continueWithoutSignIn = false },
                        onGoogleSignedIn = { continueWithoutSignIn = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PushPayloadParser.extractDeepLink(intent)?.let { deepLink ->
            pendingDeepLinkState.value = deepLink
            PushPayloadParser.clearDeepLinkExtras(intent)
        }
    }
}

@Composable
private fun ReplyPilotAppSession(
    uid: String,
    displayName: String,
    email: String,
    isCloudAuthenticated: Boolean,
    pendingPushDeepLink: PushDeepLink?,
    compliancePreferences: CompliancePreferences,
    showConsentBanner: Boolean,
    onUpdateConsentChoices: (Boolean, Boolean) -> Unit,
    onAcceptEssentialOnly: () -> Unit,
    onUnsubscribeMarketing: () -> Unit,
    onRefreshCompliancePreferences: () -> Unit,
    onReopenConsentBanner: () -> Unit,
    onResetComplianceAfterDelete: () -> Unit,
    onConsumePushDeepLink: () -> Unit,
    onExitDeviceMode: () -> Unit,
    onGoogleSignedIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var signInErrorDialog by remember { mutableStateOf<String?>(null) }

    val viewModel: MainViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                buildMainViewModel(
                    context = context.applicationContext,
                    uid = uid,
                    displayName = displayName,
                    email = email,
                    isCloudAuthenticated = isCloudAuthenticated
                )
            }
        }
    )

    val triggerGoogleSignIn: () -> Unit = {
        AuthManager.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onGoogleSignedIn,
            onAuthError = { msg -> signInErrorDialog = msg },
            scope = scope
        )
    }
    val triggerSignOut: () -> Unit = {
        if (isCloudAuthenticated) {
            AuthManager.signOut(credentialManager, scope)
        } else {
            onExitDeviceMode()
        }
    }

    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val activeBusiness by viewModel.activeBusiness.collectAsStateWithLifecycle()
    val userAccountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val userAccount = (userAccountState as? UiState.Success)?.data
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val previewPalette by viewModel.previewPalette.collectAsStateWithLifecycle()
    val persistedLogoUri by viewModel.persistedLogoUri.collectAsStateWithLifecycle()
    val snackMessage by viewModel.snackMessage.collectAsStateWithLifecycle()
    val bannerError by viewModel.bannerError.collectAsStateWithLifecycle()

    var showCreateBusiness by remember { mutableStateOf(false) }
    var onboardingPreviewMode by remember { mutableStateOf(BrandingMode.DEFAULT) }
    var onboardingPreviewPalette by remember { mutableStateOf(GeneratedBrandPalette()) }
    var onboardingThemeMode by remember { mutableStateOf(ThemeMode.LIGHT) }

    var securitySettings by remember { mutableStateOf(BiometricSecurityManager.loadSettings(context)) }
    val biometricAvailability = remember(context) { BiometricSecurityManager.checkAvailability(context) }
    var isAppUnlocked by remember(uid) {
        val loaded = BiometricSecurityManager.loadSettings(context)
        val canLock = biometricAvailability == BiometricAvailability.READY || loaded.pinEnabled
        mutableStateOf(!(loaded.appLockEnabled && canLock))
    }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var backgroundedAtMillis by remember { mutableLongStateOf(0L) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, securitySettings.appLockEnabled, securitySettings.lockOnBackground, securitySettings.pinEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    backgroundedAtMillis = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_START -> {
                    val canLock = BiometricSecurityManager.checkAvailability(context) == BiometricAvailability.READY ||
                        securitySettings.pinEnabled
                    if (securitySettings.appLockEnabled &&
                        securitySettings.lockOnBackground &&
                        backgroundedAtMillis > 0L &&
                        (System.currentTimeMillis() - backgroundedAtMillis) > 15_000L &&
                        canLock
                    ) {
                        biometricError = null
                        isAppUnlocked = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    when (val bState = businessesState) {
        is UiState.Loading -> {
            ReplyPilotTheme {
                com.example.ui.components.BrandAuraBackground(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        com.example.ui.components.ReplyPilotBrandEmblem(size = 56.dp, cornerRadius = 18.dp)
                        CircularProgressIndicator()
                        Text(
                            text = "Loading your ReplyPilot workspace...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
        is UiState.Error -> {
            ReplyPilotTheme {
                com.example.ui.components.BrandAuraBackground(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    com.example.ui.components.ReplyPilotCard(
                        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            com.example.ui.components.ReplyPilotBrandEmblem(size = 48.dp, cornerRadius = 15.dp)
                            Text(
                                text = bState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Button(
                                onClick = triggerSignOut,
                                shape = androidx.compose.foundation.shape.CircleShape,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (isCloudAuthenticated) "Sign Out & Retry" else "Return to Sign-In")
                            }
                        }
                    }
                }
            }
        }
        is UiState.Success<List<Business>> -> {
            val allBusinesses = bState.data
            var showSessionBannerPoliciesDialog by remember { mutableStateOf(false) }
            if (allBusinesses.isEmpty() || showCreateBusiness || activeBusiness == null) {
                ReplyPilotTheme(
                    brandingMode = onboardingPreviewMode,
                    themeMode = onboardingThemeMode,
                    primaryHex = onboardingPreviewPalette.primaryHex,
                    secondaryHex = onboardingPreviewPalette.secondaryHex,
                    accentHex = onboardingPreviewPalette.accentHex
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        OnboardingScreen(
                            defaultOwnerName = if (isCloudAuthenticated) displayName else "",
                            defaultEmail = email,
                            isSaving = isSaving,
                            canDismiss = allBusinesses.isNotEmpty(),
                            previewPalette = previewPalette,
                            persistedLogoUri = persistedLogoUri,
                            themeMode = onboardingThemeMode,
                            onToggleThemeMode = {
                                onboardingThemeMode = if (onboardingThemeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                            },
                            onAnalyzeLogo = { uri -> viewModel.analyzeLogoUri(context, uri) },
                            onClearLogoPreview = { viewModel.clearPreviewPalette() },
                            onLiveThemePreviewChanged = { mode, pal ->
                                onboardingPreviewMode = mode
                                onboardingPreviewPalette = pal
                            },
                            onDismiss = {
                                viewModel.clearPreviewPalette()
                                onboardingPreviewMode = BrandingMode.DEFAULT
                                showCreateBusiness = false
                            },
                            onComplete = { owner, bizName, cat, mail, wa, addr, st, cur, tone, logo, mode, pal, includeSample ->
                                onRefreshCompliancePreferences()
                                viewModel.createBusiness(
                                    ownerName = owner,
                                    businessName = bizName,
                                    category = cat,
                                    email = mail,
                                    whatsappNumber = wa,
                                    address = addr,
                                    state = st,
                                    currency = cur,
                                    defaultTone = tone,
                                    logoUrl = logo,
                                    brandingMode = mode,
                                    palette = pal,
                                    includeStarterData = includeSample,
                                    onDone = {
                                        onboardingPreviewMode = BrandingMode.DEFAULT
                                        showCreateBusiness = false
                                    }
                                )
                            }
                        )

                        if (showConsentBanner) {
                            ConsentBanner(
                                preferences = compliancePreferences,
                                onAcceptEssentialOnly = onAcceptEssentialOnly,
                                onAcceptAllSelected = onUpdateConsentChoices,
                                onReadPolicies = { showSessionBannerPoliciesDialog = true },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    if (showSessionBannerPoliciesDialog) {
                        LegalPoliciesPreviewDialog(
                            initialTab = 2,
                            onDismiss = { showSessionBannerPoliciesDialog = false }
                        )
                    }
                }
            } else {
                val biz = activeBusiness!!
                ReplyPilotTheme(
                    brandingMode = biz.brandingModeEnum(),
                    themeMode = biz.themeModeEnum(),
                    primaryHex = biz.brandPrimaryHex,
                    secondaryHex = biz.brandSecondaryHex,
                    accentHex = biz.brandAccentHex
                ) {
                    if (!isAppUnlocked) {
                        BiometricLockScreen(
                            businessName = biz.name,
                            logoUrl = biz.logoUrl,
                            availability = biometricAvailability,
                            errorMessage = biometricError,
                            pinEnabled = securitySettings.pinEnabled,
                            expectedPinLength = securitySettings.pinLength,
                            onVerifyPin = { pin ->
                                if (BiometricSecurityManager.verifyPin(context, pin)) {
                                    biometricError = null
                                    isAppUnlocked = true
                                } else {
                                    biometricError = "Incorrect App PIN. Please try again."
                                }
                            },
                            onUnlockClick = {
                                biometricError = null
                                BiometricSecurityManager.authenticate(
                                    context = context,
                                    title = "Unlock ${biz.name}",
                                    subtitle = "Verify with fingerprint, face unlock, or device PIN",
                                    onSuccess = {
                                        biometricError = null
                                        isAppUnlocked = true
                                    },
                                    onError = { err -> biometricError = err }
                                )
                            },
                            onOpenDeviceSecuritySettings = {
                                BiometricSecurityManager.openDeviceSecurityEnrollment(context)
                            },
                            onSignOut = triggerSignOut
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ReplyPilotWorkspace(
                                viewModel = viewModel,
                                activeBusiness = biz,
                                allBusinesses = allBusinesses,
                                userAccount = userAccount,
                                isCloudAuthenticated = isCloudAuthenticated,
                                snackMessage = snackMessage,
                                bannerError = bannerError,
                                previewPalette = previewPalette,
                                pendingPushDeepLink = pendingPushDeepLink,
                                securitySettings = securitySettings,
                                compliancePreferences = compliancePreferences,
                                onToggleAppLock = { enable ->
                                    if (enable) {
                                        when {
                                            biometricAvailability == BiometricAvailability.READY -> {
                                                BiometricSecurityManager.authenticate(
                                                    context = context,
                                                    title = "Enable Biometric App Lock",
                                                    subtitle = "Verify your fingerprint, face, or device PIN to turn on app lock",
                                                    onSuccess = {
                                                        securitySettings = BiometricSecurityManager.setAppLockEnabled(context, true)
                                                        signInErrorDialog = null
                                                    },
                                                    onError = { msg -> signInErrorDialog = msg }
                                                )
                                            }
                                            securitySettings.pinEnabled -> {
                                                securitySettings = BiometricSecurityManager.setAppLockEnabled(context, true)
                                            }
                                            else -> {
                                                signInErrorDialog = "Set an optional 4–6 digit App PIN below or enroll biometrics on your device first."
                                            }
                                        }
                                    } else {
                                        securitySettings = BiometricSecurityManager.setAppLockEnabled(context, false)
                                    }
                                },
                                onToggleBackgroundLock = { enabled ->
                                    securitySettings = BiometricSecurityManager.setLockOnBackground(context, enabled)
                                },
                                onToggleProtectExports = { enabled ->
                                    securitySettings = BiometricSecurityManager.setProtectSensitiveExports(context, enabled)
                                },
                                onToggleRequireLoginSecurity = { enabled ->
                                    if (enabled && !BiometricSecurityManager.canUseAnyLockMethod(context)) {
                                        signInErrorDialog = "Set an optional App PIN or enroll biometrics on your device to enable Login Lock."
                                    } else {
                                        securitySettings = BiometricSecurityManager.setRequireSecurityOnLogin(context, enabled)
                                    }
                                },
                                onSetCustomPin = { pin, enableLock, enableLogin ->
                                    BiometricSecurityManager.setCustomPin(context, pin)
                                    BiometricSecurityManager.setAppLockEnabled(context, enableLock)
                                    securitySettings = BiometricSecurityManager.setRequireSecurityOnLogin(context, enableLogin)
                                    signInErrorDialog = "Optional ${pin.length}-digit App PIN saved."
                                },
                                onClearCustomPin = {
                                    securitySettings = BiometricSecurityManager.clearCustomPin(context)
                                    if (biometricAvailability != BiometricAvailability.READY) {
                                        BiometricSecurityManager.setAppLockEnabled(context, false)
                                        securitySettings = BiometricSecurityManager.setRequireSecurityOnLogin(context, false)
                                    }
                                    signInErrorDialog = "Optional App PIN removed."
                                },
                                onTestBiometricPrompt = {
                                    BiometricSecurityManager.authenticate(
                                        context = context,
                                        title = "Biometric Verification Test",
                                        subtitle = "Confirming your device biometric / PIN setup",
                                        onSuccess = { signInErrorDialog = "Biometric verification succeeded." },
                                        onError = { msg -> signInErrorDialog = msg }
                                    )
                                },
                                onLockAppNow = {
                                    biometricError = null
                                    isAppUnlocked = false
                                },
                                onUpdateConsentChoices = onUpdateConsentChoices,
                                onAcceptEssentialOnly = onAcceptEssentialOnly,
                                onUnsubscribeMarketing = onUnsubscribeMarketing,
                                onReopenConsentBanner = onReopenConsentBanner,
                                onDeleteAllWorkspaceData = {
                                    viewModel.deleteAllAccountAndWorkspaceData(context) {
                                        securitySettings = BiometricSecurityManager.loadSettings(context)
                                        isAppUnlocked = true
                                        onResetComplianceAfterDelete()
                                        triggerSignOut()
                                    }
                                },
                                onConsumePushDeepLink = onConsumePushDeepLink,
                                onCreateNewBusiness = { showCreateBusiness = true },
                                onSignInWithGoogle = triggerGoogleSignIn,
                                onSignOut = triggerSignOut
                            )

                            if (showConsentBanner) {
                                ConsentBanner(
                                    preferences = compliancePreferences,
                                    onAcceptEssentialOnly = onAcceptEssentialOnly,
                                    onAcceptAllSelected = onUpdateConsentChoices,
                                    onReadPolicies = { showSessionBannerPoliciesDialog = true },
                                    modifier = Modifier.align(Alignment.BottomCenter)
                                )
                            }
                        }

                        if (showSessionBannerPoliciesDialog) {
                            LegalPoliciesPreviewDialog(
                                initialTab = 2,
                                onDismiss = { showSessionBannerPoliciesDialog = false }
                            )
                        }
                    }
                }
            }
        }
    }

    if (!signInErrorDialog.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { signInErrorDialog = null },
            title = { Text("Security & Sign-In") },
            text = { Text(signInErrorDialog!!) },
            confirmButton = {
                TextButton(onClick = { signInErrorDialog = null }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
private fun ReplyPilotWorkspace(
    viewModel: MainViewModel,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: com.example.data.model.UserAccount?,
    isCloudAuthenticated: Boolean,
    snackMessage: String?,
    bannerError: String?,
    previewPalette: com.example.core.GeneratedBrandPalette?,
    pendingPushDeepLink: PushDeepLink?,
    securitySettings: BiometricSecuritySettings,
    compliancePreferences: CompliancePreferences,
    onToggleAppLock: (Boolean) -> Unit,
    onToggleBackgroundLock: (Boolean) -> Unit,
    onToggleProtectExports: (Boolean) -> Unit,
    onToggleRequireLoginSecurity: (Boolean) -> Unit,
    onSetCustomPin: (String, Boolean, Boolean) -> Unit,
    onClearCustomPin: () -> Unit,
    onTestBiometricPrompt: () -> Unit,
    onLockAppNow: () -> Unit,
    onUpdateConsentChoices: (Boolean, Boolean) -> Unit,
    onAcceptEssentialOnly: () -> Unit,
    onUnsubscribeMarketing: () -> Unit,
    onReopenConsentBanner: () -> Unit,
    onDeleteAllWorkspaceData: () -> Unit,
    onConsumePushDeepLink: () -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val leads by viewModel.leads.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val riders by viewModel.riders.collectAsStateWithLifecycle()
    val deliveries by viewModel.deliveries.collectAsStateWithLifecycle()
    val followUps by viewModel.followUps.collectAsStateWithLifecycle()
    val quickReplies by viewModel.quickReplies.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    val carts by viewModel.carts.collectAsStateWithLifecycle()
    val aiUsageLogs by viewModel.aiUsageLogs.collectAsStateWithLifecycle()
    val autoReplyRules by viewModel.autoReplyRules.collectAsStateWithLifecycle()
    val broadcastCampaigns by viewModel.broadcastCampaigns.collectAsStateWithLifecycle()
    val broadcastAiDraftState by viewModel.broadcastAiDraftState.collectAsStateWithLifecycle()
    val inboxOrderExtractState by viewModel.inboxOrderExtractState.collectAsStateWithLifecycle()
    val inboxCreatedOrderOutcome by viewModel.inboxCreatedOrderOutcome.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val leaveRequests by viewModel.leaveRequests.collectAsStateWithLifecycle()
    val websiteVisitors by viewModel.websiteVisitors.collectAsStateWithLifecycle()
    val devicePushTokens by viewModel.devicePushTokens.collectAsStateWithLifecycle()
    val fcmUiState by viewModel.fcmUiState.collectAsStateWithLifecycle()
    val actingRole by viewModel.actingRole.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val aiDrafterState by viewModel.aiDrafterState.collectAsStateWithLifecycle()
    val aiCoachReport by viewModel.aiCoachReport.collectAsStateWithLifecycle()
    val ruleAiDraftState by viewModel.ruleAiDraftState.collectAsStateWithLifecycle()
    val ruleSimulationState by viewModel.ruleSimulationState.collectAsStateWithLifecycle()
    val websiteBotTestState by viewModel.websiteBotTestState.collectAsStateWithLifecycle()
    val pendingInboxDraft by viewModel.pendingInboxDraft.collectAsStateWithLifecycle()
    val sqlWaypoints by viewModel.sqlWaypoints.collectAsStateWithLifecycle()
    val analyzedDocuments by viewModel.analyzedDocuments.collectAsStateWithLifecycle()
    val sqlOrderSnapshots by viewModel.sqlOrderSnapshots.collectAsStateWithLifecycle()
    val sqlOrderMetrics by viewModel.sqlOrderMetrics.collectAsStateWithLifecycle()
    val sqlSyncEvents by viewModel.sqlSyncEvents.collectAsStateWithLifecycle()
    val pickedDocument by viewModel.pickedDocument.collectAsStateWithLifecycle()
    val selectedSavedDocument by viewModel.selectedSavedDocument.collectAsStateWithLifecycle()
    val docAnalysisState by viewModel.docAnalysisState.collectAsStateWithLifecycle()
    val docQaHistory by viewModel.docQaHistory.collectAsStateWithLifecycle()
    val docQaState by viewModel.docQaState.collectAsStateWithLifecycle()
    val billingUiState by viewModel.billingUiState.collectAsStateWithLifecycle()
    val waFallbackEvent by viewModel.waFallbackEvent.collectAsStateWithLifecycle()
    val receiptVerifyState by viewModel.receiptVerifyState.collectAsStateWithLifecycle()
    val productPhotoAiState by viewModel.productPhotoAiState.collectAsStateWithLifecycle()
    val productPhotoUriDraft by viewModel.productPhotoUriDraft.collectAsStateWithLifecycle()
    val isDispatchingCloudWa by viewModel.isDispatchingCloudWa.collectAsStateWithLifecycle()

    val unreadAlertsCount = remember(
        activeBusiness,
        products,
        orders,
        followUps,
        conversations,
        deliveries,
        leaveRequests
    ) {
        countWorkspaceAlerts(
            business = activeBusiness,
            products = products,
            orders = orders,
            followUps = followUps,
            conversations = conversations,
            deliveries = deliveries,
            leaveRequests = leaveRequests
        )
    }

    var aiPrefillName by remember { mutableStateOf<String?>(null) }
    var aiPrefillEnquiry by remember { mutableStateOf<String?>(null) }
    var focusedTrackingOrderId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(snackMessage) {
        if (!snackMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackMessage)
            viewModel.clearSnack()
        }
    }
    LaunchedEffect(bannerError) {
        if (!bannerError.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerError)
            viewModel.clearError()
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(Routes.DASHBOARD) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.ensurePlayBillingConnected(context)
    }

    LaunchedEffect(waFallbackEvent) {
        val event = waFallbackEvent ?: return@LaunchedEffect
        SystemActions.openUrl(context, event.whatsappUrl)
        viewModel.consumeWaFallbackEvent()
    }

    LaunchedEffect(activeBusiness.id, isCloudAuthenticated) {
        viewModel.refreshCachedFcmStatus(context)
        if (isCloudAuthenticated) {
            viewModel.syncFcmToken(context, showToast = false)
        }
    }

    LaunchedEffect(activeBusiness, products, autoReplyRules) {
        com.example.notifications.WhatsAppAutoReplyManager.saveWorkspaceSnapshot(
            context = context,
            business = activeBusiness,
            products = products,
            rules = autoReplyRules
        )
    }

    LaunchedEffect(activeBusiness.id, broadcastCampaigns) {
        val dueCampaigns = viewModel.processDueScheduledCampaigns()
        if (dueCampaigns.isNotEmpty()) {
            val names = dueCampaigns.joinToString(", ") { it.campaignName }
            viewModel.notifyUser("Scheduled WhatsApp broadcast ready: $names")
        }
    }

    LaunchedEffect(pendingPushDeepLink, activeBusiness.id, allBusinesses) {
        val deepLink = pendingPushDeepLink ?: return@LaunchedEffect
        val targetBizId = deepLink.businessId
        if (!targetBizId.isNullOrBlank() &&
            targetBizId != activeBusiness.id &&
            allBusinesses.any { it.id == targetBizId }
        ) {
            viewModel.switchBusiness(targetBizId)
        } else {
            navigateTo(deepLink.route)
            onConsumePushDeepLink()
        }
    }

    val unreadChatsCount = remember(conversations) {
        conversations.count { it.unreadCount > 0L || it.statusEnum() == com.example.data.model.ConversationStatus.NEW }
    }
    val currentTokens = com.example.ui.theme.LocalBrandTokens.current
    ReplyPilotShell(
        currentRoute = currentRoute,
        activeBusiness = activeBusiness,
        allBusinesses = allBusinesses,
        userAccount = userAccount,
        snackbarHostState = snackbarHostState,
        isCloudAuthenticated = isCloudAuthenticated,
        actingRole = actingRole,
        unreadAlertsCount = unreadAlertsCount,
        unreadChatsCount = unreadChatsCount,
        onSignInWithGoogle = onSignInWithGoogle,
        onToggleThemeMode = {
            val nextMode = if (currentTokens.isDark) ThemeMode.LIGHT else ThemeMode.DARK
            viewModel.updateBusinessSettings(
                updates = mapOf("themeMode" to nextMode.name),
                toast = "Switched to ${nextMode.label} Mode"
            )
        },
        onNavigate = navigateTo,
        onSwitchBusiness = { viewModel.switchBusiness(it) },
        onCreateNewBusiness = onCreateNewBusiness,
        onSignOut = onSignOut
    ) { isExpanded ->
        NavHost(navController = navController, startDestination = Routes.DASHBOARD) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    business = activeBusiness,
                    conversations = conversations,
                    leads = leads,
                    orders = orders,
                    payments = payments,
                    products = products,
                    followUps = followUps,
                    isExpanded = isExpanded,
                    onNavigate = navigateTo,
                    onToggleFollowUp = { viewModel.toggleFollowUpDone(it) },
                    onLoadStarterData = { viewModel.seedStarterStoreData() }
                )
            }
            composable(Routes.INBOX) {
                RoleGuardedContent(Routes.INBOX, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    InboxScreen(
                        business = activeBusiness,
                        conversations = conversations,
                        messages = messages,
                        customers = customers,
                        quickReplies = quickReplies,
                        staffMembers = staffMembers,
                        pendingDraft = pendingInboxDraft,
                        isExpanded = isExpanded,
                        onConsumeDraft = { viewModel.consumeInboxDraft() },
                        onCreateConversation = { n, p, ch, msg, auto -> viewModel.createConversation(n, p, ch, msg, auto) },
                        onSendMessage = { conv, body, note -> viewModel.sendMessage(conv, body, note, context) },
                        onUpdateStatus = { conv, st -> viewModel.updateConversationStatus(conv, st) },
                        onTriggerHandover = { conv, hs, sum -> viewModel.triggerHandover(conv, hs, sum) },
                        onOpenAiDrafter = { conv ->
                            aiPrefillName = conv.customerName
                            aiPrefillEnquiry = conv.lastMessagePreview
                            navigateTo(Routes.AI_DRAFTER)
                        },
                        onOpenAutoReplyRules = { navigateTo(Routes.AUTO_REPLY_RULES) },
                        onOpenWebsiteChat = { navigateTo(Routes.WEBSITE_CHAT) },
                        products = products,
                        orderExtractState = inboxOrderExtractState,
                        createdOrderOutcome = inboxCreatedOrderOutcome,
                        isSavingOrder = isSaving,
                        onExtractOrderFromConversation = { conv -> viewModel.extractOrderFromInbox(conv) },
                        onCreateOrderFromInbox = { conv, cName, cPhone, items, discountKobo, deliveryFeeKobo, method, address, state, notes ->
                            viewModel.createOrderAndBuildPaymentLink(
                                conversation = conv,
                                customerName = cName,
                                customerPhone = cPhone,
                                lineItems = items,
                                discountKobo = discountKobo,
                                deliveryFeeKobo = deliveryFeeKobo,
                                paymentMethod = method,
                                deliveryAddress = address,
                                deliveryState = state,
                                notes = notes
                            )
                        },
                        onClearInboxOrderStates = { viewModel.clearInboxOrderStates() },
                        orders = orders,
                        receiptVerifyState = receiptVerifyState,
                        onVerifyReceiptUri = { uri, order ->
                            viewModel.verifyPaymentReceiptUri(
                                context = context,
                                uri = uri,
                                expectedOrderNumber = order?.orderNumber,
                                expectedAmountNaira = order?.outstandingKobo?.div(100L)
                            )
                        },
                        onConfirmVerifiedReceipt = { order, amtKobo, pm, ref, notifyWa, conv ->
                            viewModel.confirmVerifiedReceiptPayment(
                                order = order,
                                amountKobo = amtKobo,
                                method = pm,
                                reference = ref,
                                notifyCustomerOnWhatsApp = notifyWa,
                                conversation = conv,
                                context = context
                            )
                        },
                        onClearReceiptVerifyState = { viewModel.clearReceiptVerifyState() }
                    )
                }
            }
            composable(Routes.WEBSITE_CHAT) {
                RoleGuardedContent(Routes.WEBSITE_CHAT, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    WebsiteChatScreen(
                        business = activeBusiness,
                        visitors = websiteVisitors,
                        conversations = conversations,
                        messages = messages,
                        staffMembers = staffMembers,
                        botTestState = websiteBotTestState,
                        isExpanded = isExpanded,
                        onSaveVisitor = { id, vName, code, phone, page, ref, dev, loc, views, mins, cartItems, cartKobo, status, notes ->
                            viewModel.saveWebsiteVisitor(
                                visitorId = id,
                                visitorName = vName,
                                sessionCode = code,
                                phone = phone,
                                currentPage = page,
                                referrerSource = ref,
                                deviceType = dev,
                                locationLabel = loc,
                                pageViews = views,
                                sessionMinutes = mins,
                                cartItemsCount = cartItems,
                                cartValueKobo = cartKobo,
                                status = status,
                                notes = notes
                            )
                        },
                        onDeleteVisitor = { viewModel.deleteItem("website_visitors", it.id, "Website visitor") },
                        onStartProactiveChat = { visitor, openingMsg ->
                            viewModel.startProactiveVisitorChat(visitor, openingMsg)
                        },
                        onFlagVisitorCart = { visitor -> viewModel.flagVisitorCartForRecovery(visitor) },
                        onConvertVisitorToLead = { visitor -> viewModel.convertVisitorToLead(visitor) },
                        onCreateVisitorChat = { name, phone, msg, auto ->
                            viewModel.createConversation(name, phone, ChannelType.WEBSITE_CHAT, msg, auto)
                        },
                        onSendReply = { conv, body -> viewModel.sendMessage(conv, body, false) },
                        onTriggerHandover = { conv, hs, sum -> viewModel.triggerHandover(conv, hs, sum) },
                        onUpdateStatus = { conv, st -> viewModel.updateConversationStatus(conv, st) },
                        onUpdateWidgetSettings = { map, toast -> viewModel.updateBusinessSettings(map, toast) },
                        onProcessVisitorMessage = { visitor, name, phone, existingConv, msg ->
                            viewModel.processWebsiteVisitorMessage(visitor, name, phone, existingConv, msg)
                        },
                        onClearBotTestState = { viewModel.clearWebsiteBotTestState() },
                        onOpenInbox = { navigateTo(Routes.INBOX) },
                        onOpenOrderRecovery = { navigateTo(Routes.ORDER_RECOVERY) },
                        onOpenStaffLeave = { navigateTo(Routes.STAFF_LEAVE) }
                    )
                }
            }
            composable(Routes.AI_DRAFTER) {
                RoleGuardedContent(Routes.AI_DRAFTER, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    AiDrafterScreen(
                        business = activeBusiness,
                        userAccount = userAccount,
                        drafterState = aiDrafterState,
                        coachReportState = aiCoachReport,
                        prefillCustomerName = aiPrefillName,
                        prefillEnquiry = aiPrefillEnquiry,
                        isExpanded = isExpanded,
                        pickedDocument = pickedDocument,
                        selectedSavedDocument = selectedSavedDocument,
                        docAnalysisState = docAnalysisState,
                        docQaHistory = docQaHistory,
                        docQaState = docQaState,
                        savedDocuments = analyzedDocuments,
                        onPickDocumentUri = { uri -> viewModel.onDocumentUriSelected(context, uri) },
                        onAnalyzeDocument = { focus -> viewModel.analyzeSelectedDocument(focus) },
                        onAskDocumentQuestion = { q -> viewModel.askDocumentQuestion(q) },
                        onSelectSavedDocument = { entity -> viewModel.selectSavedAnalyzedDocument(entity) },
                        onDeleteSavedDocument = { docId -> viewModel.deleteSavedAnalyzedDocument(docId) },
                        onDraftReply = { n, msg, ctx, ch, tone -> viewModel.draftAiReply(n, msg, ctx, ch, tone) },
                        onInsertIntoInbox = { text ->
                            viewModel.sendDraftToInbox(text)
                            navigateTo(Routes.INBOX)
                        },
                        onSaveAsQuickReply = { title, cat, body -> viewModel.saveQuickReply(null, title, cat, body) },
                        onGenerateCoachReport = { viewModel.generateCoachReport() },
                        onOpenPricing = { navigateTo(Routes.PRICING) }
                    )
                }
            }
            composable(Routes.AUTO_REPLY_RULES) {
                RoleGuardedContent(Routes.AUTO_REPLY_RULES, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    AutoReplyRulesScreen(
                        business = activeBusiness,
                        userAccount = userAccount,
                        rules = autoReplyRules,
                        isSaving = isSaving,
                        ruleAiDraftState = ruleAiDraftState,
                        ruleSimulationState = ruleSimulationState,
                        isExpanded = isExpanded,
                        onSaveRule = { id, name, keywords, matchType, mode, tone, instr, template, enabled, afterHours, handover, priority ->
                            viewModel.saveAutoReplyRule(
                                ruleId = id,
                                ruleName = name,
                                triggerKeywords = keywords,
                                matchType = matchType,
                                replyMode = mode,
                                tone = tone,
                                aiInstruction = instr,
                                responseTemplate = template,
                                enabled = enabled,
                                onlyAfterHours = afterHours,
                                handoverAfterReply = handover,
                                priority = priority
                            )
                        },
                        onInstallPreset = { preset -> viewModel.installAutoReplyPreset(preset) },
                        onToggleRule = { rule, enabled -> viewModel.toggleAutoReplyRule(rule, enabled) },
                        onDeleteRule = { rule -> viewModel.deleteItem("auto_reply_rules", rule.id, "Auto-reply rule") },
                        onGenerateTemplateWithGemini = { name, keywords, matchType, tone, instr ->
                            viewModel.generateAutoReplyTemplateWithGemini(name, keywords, matchType, tone, instr)
                        },
                        onClearAiDraftState = { viewModel.clearRuleAiDraftState() },
                        onTestIncomingMessage = { custName, msg, afterHours ->
                            viewModel.testIncomingWhatsAppMessage(custName, msg, afterHours)
                        },
                        onClearSimulationState = { viewModel.clearRuleSimulationState() },
                        onLogSimulationToInbox = { sim ->
                            viewModel.logSimulatedAutoReplyToInbox(sim)
                            navigateTo(Routes.INBOX)
                        },
                        onOpenSettings = { navigateTo(Routes.SETTINGS) },
                        onOpenPricing = { navigateTo(Routes.PRICING) }
                    )
                }
            }
            composable(Routes.CUSTOMERS) {
                RoleGuardedContent(Routes.CUSTOMERS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    CustomersScreen(
                        business = activeBusiness,
                        customers = customers,
                        orders = orders,
                        payments = payments,
                        conversations = conversations,
                        followUps = followUps,
                        isExpanded = isExpanded,
                        onSaveCustomer = { id, n, p, e, wa, ig, tt, addr, st, tags, notes ->
                            viewModel.saveCustomer(id, n, p, e, wa, ig, tt, addr, st, tags, notes)
                        },
                        onDeleteCustomer = { viewModel.deleteItem("customers", it.id, "Customer") },
                        onOpenBroadcasts = { navigateTo(Routes.BROADCASTS) },
                        initialTab = 0,
                        leads = leads,
                        staffMembers = staffMembers,
                        bookingsCount = bookings.size,
                        cartsCount = carts.size,
                        onSaveLead = { id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags ->
                            viewModel.saveLead(id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags)
                        },
                        onUpdateLeadStage = { id, st -> viewModel.updateLeadStage(id, st) },
                        onConvertLead = { viewModel.convertLeadToCustomer(it) },
                        onDeleteLead = { viewModel.deleteItem("leads", it.id, "Lead") },
                        onSaveFollowUp = { id, cust, title, desc, dt, tm, pri ->
                            viewModel.saveFollowUp(id, cust, title, desc, dt, tm, pri, FollowUpStatus.PENDING)
                        },
                        onToggleFollowUpDone = { viewModel.toggleFollowUpDone(it) },
                        onDeleteFollowUp = { viewModel.deleteItem("followups", it.id, "Follow-up") },
                        onOpenBookings = { navigateTo(Routes.BOOKINGS) },
                        onOpenOrderRecovery = { navigateTo(Routes.ORDER_RECOVERY) }
                    )
                }
            }
            composable(Routes.BROADCASTS) {
                RoleGuardedContent(Routes.BROADCASTS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    BroadcastCampaignsScreen(
                        business = activeBusiness,
                        campaigns = broadcastCampaigns,
                        customers = customers,
                        products = products,
                        aiDraftState = broadcastAiDraftState,
                        isExpanded = isExpanded,
                        onSaveCampaign = { id, name, tag, discount, code, expiry, prod, template, tone, schedMode, schedMillis, autoLog ->
                            viewModel.saveBroadcastCampaign(
                                campaignId = id,
                                campaignName = name,
                                targetTag = tag,
                                discountLabel = discount,
                                promoCode = code,
                                expiryDateIso = expiry,
                                featuredProductName = prod,
                                messageTemplate = template,
                                tone = tone,
                                scheduleMode = schedMode,
                                scheduledAtMillis = schedMillis,
                                autoLogToInbox = autoLog
                            )
                        },
                        onInstallPreset = { preset -> viewModel.installBroadcastPreset(preset) },
                        onGenerateCopyWithGemini = { name, tag, discount, code, prod, expiry, tone ->
                            viewModel.generateBroadcastCopyWithGemini(name, tag, discount, code, prod, expiry, tone)
                        },
                        onClearAiDraftState = { viewModel.clearBroadcastAiDraftState() },
                        onRecordRecipientSent = { campaign, recipient ->
                            viewModel.recordBroadcastRecipientSent(campaign, recipient.customer, recipient.renderedMessage)
                        },
                        onRecordRecipientSkipped = { campaign, recipient, optOut ->
                            viewModel.recordBroadcastRecipientSkipped(campaign, recipient.customer, optOut)
                        },
                        onTogglePause = { campaign -> viewModel.toggleBroadcastCampaignPause(campaign) },
                        onResetQueue = { campaign -> viewModel.resetBroadcastQueue(campaign) },
                        onDeleteCampaign = { campaign -> viewModel.deleteItem("broadcast_campaigns", campaign.id, "Broadcast campaign") },
                        onOpenCustomers = { navigateTo(Routes.CUSTOMERS) },
                        onOpenSettings = { navigateTo(Routes.SETTINGS) },
                        isDispatchingCloudWa = isDispatchingCloudWa,
                        onSendViaCloudApi = { campaign, recipient ->
                            viewModel.dispatchBroadcastRecipient(context, campaign, recipient)
                        }
                    )
                }
            }
            composable(Routes.LEADS) {
                RoleGuardedContent(Routes.LEADS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    CustomersScreen(
                        business = activeBusiness,
                        customers = customers,
                        orders = orders,
                        payments = payments,
                        conversations = conversations,
                        followUps = followUps,
                        isExpanded = isExpanded,
                        onSaveCustomer = { id, n, p, e, wa, ig, tt, addr, st, tags, notes ->
                            viewModel.saveCustomer(id, n, p, e, wa, ig, tt, addr, st, tags, notes)
                        },
                        onDeleteCustomer = { viewModel.deleteItem("customers", it.id, "Customer") },
                        onOpenBroadcasts = { navigateTo(Routes.BROADCASTS) },
                        initialTab = 1,
                        leads = leads,
                        staffMembers = staffMembers,
                        bookingsCount = bookings.size,
                        cartsCount = carts.size,
                        onSaveLead = { id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags ->
                            viewModel.saveLead(id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags)
                        },
                        onUpdateLeadStage = { id, st -> viewModel.updateLeadStage(id, st) },
                        onConvertLead = { viewModel.convertLeadToCustomer(it) },
                        onDeleteLead = { viewModel.deleteItem("leads", it.id, "Lead") },
                        onSaveFollowUp = { id, cust, title, desc, dt, tm, pri ->
                            viewModel.saveFollowUp(id, cust, title, desc, dt, tm, pri, FollowUpStatus.PENDING)
                        },
                        onToggleFollowUpDone = { viewModel.toggleFollowUpDone(it) },
                        onDeleteFollowUp = { viewModel.deleteItem("followups", it.id, "Follow-up") },
                        onOpenBookings = { navigateTo(Routes.BOOKINGS) },
                        onOpenOrderRecovery = { navigateTo(Routes.ORDER_RECOVERY) }
                    )
                }
            }
            composable(Routes.FOLLOW_UPS) {
                RoleGuardedContent(Routes.FOLLOW_UPS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    CustomersScreen(
                        business = activeBusiness,
                        customers = customers,
                        orders = orders,
                        payments = payments,
                        conversations = conversations,
                        followUps = followUps,
                        isExpanded = isExpanded,
                        onSaveCustomer = { id, n, p, e, wa, ig, tt, addr, st, tags, notes ->
                            viewModel.saveCustomer(id, n, p, e, wa, ig, tt, addr, st, tags, notes)
                        },
                        onDeleteCustomer = { viewModel.deleteItem("customers", it.id, "Customer") },
                        onOpenBroadcasts = { navigateTo(Routes.BROADCASTS) },
                        initialTab = 2,
                        leads = leads,
                        staffMembers = staffMembers,
                        bookingsCount = bookings.size,
                        cartsCount = carts.size,
                        onSaveLead = { id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags ->
                            viewModel.saveLead(id, cid, n, p, ch, intr, bi, valK, st, dt, staff, tags)
                        },
                        onUpdateLeadStage = { id, st -> viewModel.updateLeadStage(id, st) },
                        onConvertLead = { viewModel.convertLeadToCustomer(it) },
                        onDeleteLead = { viewModel.deleteItem("leads", it.id, "Lead") },
                        onSaveFollowUp = { id, cust, title, desc, dt, tm, pri ->
                            viewModel.saveFollowUp(id, cust, title, desc, dt, tm, pri, FollowUpStatus.PENDING)
                        },
                        onToggleFollowUpDone = { viewModel.toggleFollowUpDone(it) },
                        onDeleteFollowUp = { viewModel.deleteItem("followups", it.id, "Follow-up") },
                        onOpenBookings = { navigateTo(Routes.BOOKINGS) },
                        onOpenOrderRecovery = { navigateTo(Routes.ORDER_RECOVERY) }
                    )
                }
            }
            composable(Routes.ORDER_RECOVERY) {
                RoleGuardedContent(Routes.ORDER_RECOVERY, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    OrderRecoveryScreen(
                        business = activeBusiness,
                        carts = carts,
                        customers = customers,
                        products = products,
                        isExpanded = isExpanded,
                        onSaveCart = { c, p, items, valK, consent -> viewModel.saveCartRecovery(c, p, items, valK, consent) },
                        onUpdateCartStatus = { id, st -> viewModel.updateCartStatus(id, st) },
                        onConvertCartToOrder = { cart, prod, qty, pm, notes ->
                            viewModel.convertCartToOrder(cart, prod, qty, pm, notes)
                        },
                        onDeleteCart = { viewModel.deleteItem("carts", it.id, "Abandoned cart") },
                        onOpenOrders = { navigateTo(Routes.ORDERS) },
                        onOpenInbox = { navigateTo(Routes.INBOX) }
                    )
                }
            }
            composable(Routes.BOOKINGS) {
                RoleGuardedContent(Routes.BOOKINGS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    BookingsScreen(
                        business = activeBusiness,
                        bookings = bookings,
                        customers = customers,
                        staffMembers = staffMembers,
                        isExpanded = isExpanded,
                        onCreateBooking = { c, p, s, mins, dt, slot, stf, notes ->
                            viewModel.createBooking(c, p, s, mins, dt, slot, stf, notes)
                        },
                        onUpdateBookingStatus = { id, st -> viewModel.updateBookingStatus(id, st) },
                        onDeleteBooking = { viewModel.deleteItem("bookings", it.id, "Booking") },
                        onCreateFollowUpFromBooking = { booking ->
                            viewModel.saveFollowUp(
                                followUpId = null,
                                customerName = booking.customerName,
                                title = "Booking reminder: ${booking.serviceName}",
                                description = "Confirm ${booking.slotTime} slot (${booking.durationMinutes}m)${booking.staffName?.let { " with $it" } ?: ""}",
                                dueDateIso = booking.bookingDateIso.ifBlank { DateFormatters.todayIso() },
                                dueTime = booking.slotTime.ifBlank { "10:00" },
                                priority = FollowUpPriority.HIGH,
                                status = FollowUpStatus.PENDING
                            )
                            navigateTo(Routes.FOLLOW_UPS)
                        },
                        onOpenFollowUps = { navigateTo(Routes.FOLLOW_UPS) }
                    )
                }
            }
            composable(Routes.ORDERS) {
                RoleGuardedContent(Routes.ORDERS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    OrdersScreen(
                        business = activeBusiness,
                        orders = orders,
                        customers = customers,
                        products = products,
                        isExpanded = isExpanded,
                        onCreateOrder = { cid, n, p, items, disc, fee, exp, pm, paid, addr, st, courier, notes ->
                            viewModel.createOrder(cid, n, p, items, disc, fee, exp, pm, paid, addr, st, courier, notes)
                        },
                        onTransitionOrderStatus = { id, st -> viewModel.transitionOrderStatus(id, st) },
                        onRecordPayment = { id, amt, pm, kind, ref -> viewModel.recordPayment(id, amt, pm, kind, ref) },
                        onTrackOnMap = { order ->
                            focusedTrackingOrderId = order.id
                            navigateTo(Routes.RIDER_TRACKING)
                        },
                        onDeleteOrder = { viewModel.deleteOrder(it) },
                        payments = payments,
                        receiptVerifyState = receiptVerifyState,
                        onScanReceiptForOrder = { order, uri ->
                            viewModel.verifyPaymentReceiptUri(
                                context = context,
                                uri = uri,
                                expectedOrderNumber = order.orderNumber,
                                expectedAmountNaira = order.outstandingKobo / 100L
                            )
                        },
                        onClearReceiptVerifyState = { viewModel.clearReceiptVerifyState() },
                        onSendWhatsAppReceipt = { order, receiptText ->
                            viewModel.sendOrderReceiptOnWhatsApp(context, order, receiptText)
                        },
                        isSendingWhatsApp = isDispatchingCloudWa,
                        riders = riders,
                        deliveries = deliveries
                    )
                }
            }
            composable(Routes.STOCK) {
                RoleGuardedContent(Routes.STOCK, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    StockScreen(
                        business = activeBusiness,
                        products = products,
                        movements = stockMovements,
                        isExpanded = isExpanded,
                        onSaveProduct = { id, n, sku, desc, cat, sell, cost, qty, thresh, pub ->
                            viewModel.saveProduct(id, n, sku, desc, cat, sell, cost, qty, thresh, pub)
                        },
                        onAdjustStock = { id, delta, reason -> viewModel.adjustStock(id, delta, reason) },
                        onDeleteProduct = { viewModel.deleteItem("products", it.id, "Product") },
                        productPhotoAiState = productPhotoAiState,
                        productPhotoUriDraft = productPhotoUriDraft,
                        onAnalyzeProductPhoto = { uri -> viewModel.analyzeProductPhotoUri(context, uri) },
                        onAttachProductPhoto = { uri -> viewModel.attachProductPhotoUri(context, uri) },
                        onClearProductPhotoAiState = { viewModel.clearProductPhotoAiState() },
                        onSaveProductWithPhoto = { id, n, sku, desc, cat, sell, cost, qty, thresh, pub, imgUrl ->
                            viewModel.saveProduct(id, n, sku, desc, cat, sell, cost, qty, thresh, pub, imgUrl)
                        }
                    )
                }
            }
            composable(Routes.RIDER_LEDGER) {
                RoleGuardedContent(Routes.RIDER_LEDGER, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    RiderLedgerScreen(
                        business = activeBusiness,
                        riders = riders,
                        deliveries = deliveries,
                        orders = orders,
                        isExpanded = isExpanded,
                        onSaveRider = { n, p, hub, notes -> viewModel.saveRider(n, p, hub, notes) },
                        onAssignDelivery = { o, r -> viewModel.assignDeliveryToRider(o, r) },
                        onRecordCollection = { d, amt -> viewModel.recordRiderCashCollection(d, amt) },
                        onRecordRemittance = { d, amt -> viewModel.recordRiderRemittance(d, amt) },
                        onDeleteRider = { viewModel.deleteItem("riders", it.id, "Rider") },
                        onOpenTrackingMap = { navigateTo(Routes.RIDER_TRACKING) }
                    )
                }
            }
            composable(Routes.RIDER_TRACKING) {
                RoleGuardedContent(Routes.RIDER_TRACKING, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    RiderTrackingScreen(
                        business = activeBusiness,
                        riders = riders,
                        deliveries = deliveries,
                        orders = orders,
                        isExpanded = isExpanded,
                        focusedOrderId = focusedTrackingOrderId,
                        waypoints = sqlWaypoints,
                        onAddRider = { n, p, city, hub, vehicleType, plate, notes ->
                            viewModel.saveRider(
                                name = n,
                                phone = p,
                                hubArea = hub,
                                notes = notes,
                                dispatchCity = city,
                                vehicleType = vehicleType,
                                vehiclePlate = plate
                            )
                        },
                        onUpdateRiderTelemetry = { r, city, zone, lat, lng, status, speed, plate ->
                            viewModel.updateRiderTelemetry(r, city, zone, lat, lng, status, speed, plate)
                        },
                        onDispatchOrder = { o, r, city, zone ->
                            viewModel.assignDeliveryToRider(o, r, city, zone)
                        },
                        onUpdateDeliveryTracking = { d, st, note, eta ->
                            viewModel.updateDeliveryTracking(d, st, note, eta)
                        },
                        onAdvanceRiderStep = { delivery, rider ->
                            viewModel.advanceDeliveryStep(delivery, rider)
                        },
                        onBroadcastDeviceGps = { rider, lat, lng ->
                            viewModel.broadcastDeviceGpsForRider(rider, lat, lng)
                        },
                        onOpenRiderLedger = { navigateTo(Routes.RIDER_LEDGER) }
                    )
                }
            }
            composable(Routes.ANALYTICS) {
                RoleGuardedContent(Routes.ANALYTICS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    AnalyticsScreen(
                        business = activeBusiness,
                        orders = orders,
                        payments = payments,
                        customers = customers,
                        leads = leads,
                        conversations = conversations,
                        carts = carts,
                        bookings = bookings,
                        isExpanded = isExpanded,
                        onOpenProfitTracker = { navigateTo(Routes.PROFIT_TRACKER) },
                        onOpenOrders = { navigateTo(Routes.ORDERS) }
                    )
                }
            }
            composable(Routes.PROFIT_TRACKER) {
                RoleGuardedContent(Routes.PROFIT_TRACKER, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    ProfitTrackerScreen(
                        business = activeBusiness,
                        orders = orders,
                        expenses = expenses,
                        isExpanded = isExpanded,
                        onSaveExpense = { id, title, cat, amt, dt, notes ->
                            viewModel.saveExpense(id, title, cat, amt, dt, notes)
                        },
                        onDeleteExpense = { viewModel.deleteItem("expenses", it.id, "Expense") },
                        onOpenAnalytics = { navigateTo(Routes.ANALYTICS) }
                    )
                }
            }
            composable(Routes.STAFF_LEAVE) {
                RoleGuardedContent(Routes.STAFF_LEAVE, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    StaffLeaveScreen(
                        business = activeBusiness,
                        staffMembers = staffMembers,
                        leaveRequests = leaveRequests,
                        conversations = conversations,
                        isExpanded = isExpanded,
                        onUpdateAvailability = { id, avail, note -> viewModel.updateStaffAvailability(id, avail, note) },
                        onSubmitLeaveRequest = { sId, sName, start, end, reason ->
                            viewModel.saveLeaveRequest(sId, sName, start, end, reason)
                        },
                        onUpdateLeaveStatus = { lId, sId, st -> viewModel.updateLeaveRequestStatus(lId, sId, st) },
                        onDeleteLeaveRequest = { viewModel.deleteItem("leave_requests", it.id, "Leave request") },
                        onOpenTeam = { navigateTo(Routes.TEAM) }
                    )
                }
            }
            composable(Routes.TEAM) {
                RoleGuardedContent(Routes.TEAM, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    TeamScreen(
                        business = activeBusiness,
                        staffMembers = staffMembers,
                        conversations = conversations,
                        leads = leads,
                        actingRole = actingRole,
                        isExpanded = isExpanded,
                        onSetActingRole = { viewModel.setActingRole(it) },
                        onSaveStaff = { id, n, e, r, a, h, ln -> viewModel.saveStaffMember(id, n, e, r, a, h, ln) },
                        onDeleteStaff = { viewModel.deleteItem("staff", it.id, "Staff member") },
                        onOpenStaffLeave = { navigateTo(Routes.STAFF_LEAVE) }
                    )
                }
            }
            composable(Routes.PRICING) {
                RoleGuardedContent(Routes.PRICING, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    PricingScreen(
                        userAccount = userAccount,
                        usageLogs = aiUsageLogs,
                        isExpanded = isExpanded,
                        billingState = billingUiState,
                        onSwitchPlan = { plan ->
                            viewModel.purchaseAiPlan(context as? Activity, context, plan)
                        },
                        onPurchaseTopUp = { pack ->
                            viewModel.purchaseTopUpPack(context as? Activity, context, pack)
                        },
                        onRestorePurchases = { viewModel.refreshPlayBilling(context) },
                        onManagePlaySubscriptions = { viewModel.openPlaySubscriptions(context) },
                        onOpenLegalPolicies = { navigateTo(Routes.LEGAL_PRIVACY) }
                    )
                }
            }
            composable(Routes.SETTINGS) {
                RoleGuardedContent(Routes.SETTINGS, actingRole, { viewModel.setActingRole(StaffRole.OWNER) }, { navigateTo(Routes.DASHBOARD) }) {
                    SettingsScreen(
                        business = activeBusiness,
                        allBusinesses = allBusinesses,
                        userAccount = userAccount,
                        staffMembers = staffMembers,
                        quickReplies = quickReplies,
                        previewPalette = previewPalette,
                        isExpanded = isExpanded,
                        isCloudAuthenticated = isCloudAuthenticated,
                        sqlOrderSnapshots = sqlOrderSnapshots,
                        sqlOrderMetrics = sqlOrderMetrics,
                        sqlWaypoints = sqlWaypoints,
                        analyzedDocuments = analyzedDocuments,
                        sqlSyncEvents = sqlSyncEvents,
                        onSyncWorkspaceToSql = { viewModel.syncWorkspaceToSql() },
                        onExportPostgresSqlDump = { viewModel.exportPostgresSqlDump() },
                        onSignInWithGoogle = onSignInWithGoogle,
                        onAnalyzeLogo = { uri -> viewModel.analyzeLogoUri(context, uri) },
                        onUploadProfileLogo = { uri, applyTheme -> viewModel.uploadLogoForProfile(context, uri, applyTheme) },
                        onUploadLogoAndApplyTheme = { uri -> viewModel.analyzeLogoUri(context, uri, autoApplyToActiveBusiness = true) },
                        onExtractThemeFromExistingLogo = { viewModel.extractThemeFromExistingLogo(context) },
                        onRemoveBusinessLogo = { viewModel.removeBusinessLogo(resetThemeIfAutoLogo = true) },
                        onUpdateSettings = { map, toast -> viewModel.updateBusinessSettings(map, toast) },
                        onSwitchBusiness = { viewModel.switchBusiness(it) },
                        onCreateBusiness = onCreateNewBusiness,
                        onSaveStaff = { id, n, e, r, a, h, ln -> viewModel.saveStaffMember(id, n, e, r, a, h, ln) },
                        onDeleteStaff = { viewModel.deleteItem("staff", it.id, "Staff member") },
                        onSaveQuickReply = { id, t, c, b -> viewModel.saveQuickReply(id, t, c, b) },
                        onDeleteQuickReply = { viewModel.deleteItem("quick_replies", it.id, "Quick reply") },
                        onOpenAutoReplyRules = { navigateTo(Routes.AUTO_REPLY_RULES) },
                        onOpenTeam = { navigateTo(Routes.TEAM) },
                        onOpenStaffLeave = { navigateTo(Routes.STAFF_LEAVE) },
                        onOpenNotifications = { navigateTo(Routes.NOTIFICATIONS) },
                        onOpenAccountProfile = { navigateTo(Routes.ACCOUNT_PROFILE) },
                        onOpenTutorial = { navigateTo(Routes.TUTORIAL) },
                        onOpenLegalPrivacy = { navigateTo(Routes.LEGAL_PRIVACY) },
                        onReopenConsentBanner = onReopenConsentBanner,
                        securitySettings = securitySettings,
                        onToggleAppLock = onToggleAppLock,
                        onToggleBackgroundLock = onToggleBackgroundLock,
                        onToggleProtectExports = onToggleProtectExports,
                        onToggleRequireLoginSecurity = onToggleRequireLoginSecurity,
                        onSetCustomPin = onSetCustomPin,
                        onClearCustomPin = onClearCustomPin,
                        onTestBiometricPrompt = onTestBiometricPrompt,
                        onLockAppNow = onLockAppNow,
                        onExportCsv = { viewModel.exportAllBusinessCsv() },
                        actingRole = actingRole,
                        onGenerateDeveloperZip = { opts ->
                            viewModel.exportDeveloperZipBundle(
                                context = context,
                                options = opts,
                                compliancePreferences = compliancePreferences,
                                isCloudAuthenticated = isCloudAuthenticated
                            )
                        },
                        onNotify = { msg -> viewModel.notifyUser(msg) },
                        onSignOut = onSignOut
                    )
                }
            }
            composable(Routes.ACCOUNT_PROFILE) {
                AccountProfileScreen(
                    activeBusiness = activeBusiness,
                    allBusinesses = allBusinesses,
                    userAccount = userAccount,
                    actingRole = actingRole,
                    isCloudAuthenticated = isCloudAuthenticated,
                    isExpanded = isExpanded,
                    biometricAppLockEnabled = securitySettings.appLockEnabled,
                    compliancePreferences = compliancePreferences,
                    onSignInWithGoogle = onSignInWithGoogle,
                    onSwitchBusiness = { viewModel.switchBusiness(it) },
                    onCreateNewBusiness = onCreateNewBusiness,
                    onOpenPricing = { navigateTo(Routes.PRICING) },
                    onOpenTeam = { navigateTo(Routes.TEAM) },
                    onOpenSettings = { navigateTo(Routes.SETTINGS) },
                    onOpenLegalPrivacy = { navigateTo(Routes.LEGAL_PRIVACY) },
                    onUnsubscribeMarketing = onUnsubscribeMarketing,
                    onSignOut = onSignOut
                )
            }
            composable(Routes.NOTIFICATIONS) {
                NotificationsScreen(
                    business = activeBusiness,
                    products = products,
                    orders = orders,
                    followUps = followUps,
                    conversations = conversations,
                    deliveries = deliveries,
                    leaveRequests = leaveRequests,
                    isExpanded = isExpanded,
                    fcmUiState = fcmUiState,
                    registeredDevices = devicePushTokens,
                    isCloudAuthenticated = isCloudAuthenticated,
                    compliancePreferences = compliancePreferences,
                    onSyncFcmToken = { viewModel.syncFcmToken(context, showToast = true) },
                    onUpdatePushPreferences = { wa, pay ->
                        viewModel.updatePushNotificationPreferences(context, wa, pay)
                    },
                    onSendTestPushPreview = { cat -> viewModel.sendLocalPushPreview(context, cat) },
                    onUpdateSettings = { map, toast -> viewModel.updateBusinessSettings(map, toast) },
                    onUnsubscribeMarketing = onUnsubscribeMarketing,
                    onToggleMarketingOptIn = { enabled ->
                        if (enabled) {
                            onUpdateConsentChoices(compliancePreferences.diagnosticsOptIn, true)
                        } else {
                            onUnsubscribeMarketing()
                        }
                    },
                    onOpenLegalPrivacy = { navigateTo(Routes.LEGAL_PRIVACY) },
                    onNavigate = navigateTo
                )
            }
            composable(Routes.TUTORIAL) {
                TutorialScreen(
                    business = activeBusiness,
                    isExpanded = isExpanded,
                    onNavigate = navigateTo
                )
            }
            composable(Routes.LEGAL_PRIVACY) {
                LegalAndPrivacyScreen(
                    business = activeBusiness,
                    compliancePreferences = compliancePreferences,
                    isExpanded = isExpanded,
                    isSaving = isSaving,
                    onUpdateConsentChoices = onUpdateConsentChoices,
                    onAcceptEssentialOnly = onAcceptEssentialOnly,
                    onUnsubscribeMarketing = onUnsubscribeMarketing,
                    onExportCsv = { viewModel.exportAllBusinessCsv() },
                    onConfirmDeleteAllData = onDeleteAllWorkspaceData
                )
            }
        }
    }
}

@Composable
private fun RoleGuardedContent(
    route: String,
    actingRole: StaffRole,
    onSwitchToOwner: () -> Unit,
    onBackToDashboard: () -> Unit,
    content: @Composable () -> Unit
) {
    if (actingRole.canAccessRoute(route)) {
        content()
    } else {
        val label = routeDestination(route)?.label ?: "This module"
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                EmptyStatePanel(
                    icon = Icons.Rounded.Lock,
                    title = "$label Restricted",
                    message = "${actingRole.label} role does not include permission for $label. Switch to Owner or return to Dashboard.",
                    actionLabel = "Switch to Owner Role",
                    onAction = onSwitchToOwner
                )
                OutlinedButton(onClick = onBackToDashboard) {
                    Text("Back to Dashboard")
                }
            }
        }
    }
}
