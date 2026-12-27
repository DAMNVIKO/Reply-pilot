package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.security.ComplianceManager
import com.example.core.GeneratedBrandPalette
import com.example.core.LogoBrandingEngine
import com.example.core.NigerianGeo
import com.example.core.PresetBrandTheme
import com.example.data.model.BrandingMode
import com.example.data.model.ReplyTone
import com.example.data.model.ThemeMode
import com.example.ui.components.BrandAuraBackground
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.ReplyPilotBrandEmblem
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

private data class BusinessStarterTemplate(
    val label: String,
    val sampleBusinessName: String,
    val category: String,
    val address: String,
    val state: String,
    val tone: ReplyTone
)

private val StarterBusinessTemplates = listOf(
    BusinessStarterTemplate(
        label = "Auto Spare Parts",
        sampleBusinessName = "MTC Auto Spares",
        category = "Automobile Spare Parts",
        address = "Block C, Ladipo Auto Market, Mushin",
        state = "Lagos",
        tone = ReplyTone.FRIENDLY
    ),
    BusinessStarterTemplate(
        label = "Fashion Boutique",
        sampleBusinessName = "Zuri Lagos Studio",
        category = "Fashion & Apparel",
        address = "Admiralty Way, Lekki Phase 1",
        state = "Lagos",
        tone = ReplyTone.FRIENDLY
    ),
    BusinessStarterTemplate(
        label = "Electronics Hub",
        sampleBusinessName = "Computer Village Tech",
        category = "Electronics & Gadgets",
        address = "Otigba Street, Ikeja",
        state = "Lagos",
        tone = ReplyTone.PROFESSIONAL
    ),
    BusinessStarterTemplate(
        label = "Skincare & Beauty",
        sampleBusinessName = "GlowHaus Abuja",
        category = "Beauty & Skincare",
        address = "Wuse 2 Plaza, Aminu Kano Cres",
        state = "Abuja FCT",
        tone = ReplyTone.FRIENDLY
    )
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    defaultOwnerName: String,
    defaultEmail: String,
    isSaving: Boolean,
    canDismiss: Boolean,
    previewPalette: GeneratedBrandPalette?,
    persistedLogoUri: String? = null,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    onToggleThemeMode: () -> Unit = {},
    onAnalyzeLogo: (Uri) -> Unit,
    onClearLogoPreview: () -> Unit = {},
    onLiveThemePreviewChanged: (BrandingMode, GeneratedBrandPalette) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onComplete: (
        ownerName: String,
        businessName: String,
        category: String,
        email: String,
        whatsappNumber: String,
        address: String,
        state: String,
        currency: String,
        tone: ReplyTone,
        logoUrl: String?,
        brandingMode: BrandingMode,
        palette: GeneratedBrandPalette,
        includeStarterData: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val tokens = LocalBrandTokens.current

    var ownerName by remember { mutableStateOf(defaultOwnerName.ifBlank { "" }) }
    var businessName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Automobile Spare Parts") }
    var email by remember { mutableStateOf(defaultEmail) }
    var whatsappNumber by remember { mutableStateOf("+234") }
    var address by remember { mutableStateOf("") }
    var selectedState by remember { mutableStateOf("Lagos") }
    var currency by remember { mutableStateOf("₦") }
    var selectedTone by remember { mutableStateOf(ReplyTone.FRIENDLY) }
    var selectedLogoUri by remember { mutableStateOf<Uri?>(null) }
    var approveLogoTheme by remember { mutableStateOf(true) }
    var selectedPreset by remember { mutableStateOf<PresetBrandTheme?>(null) }
    var includeStarterData by remember { mutableStateOf(false) }
    // Compliance checkboxes: strictly UNCHECKED by default (no dark patterns)
    var age18Confirmed by remember { mutableStateOf(false) }
    var policyTermsAccepted by remember { mutableStateOf(false) }
    var marketingUpdatesOptIn by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf(false) }
    var stateExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    val categories = listOf(
        "Automobile Spare Parts",
        "Fashion & Apparel",
        "Electronics & Gadgets",
        "Beauty & Skincare",
        "Home & Building Materials",
        "Food & Provisions",
        "Service & Repairs",
        "General Retail"
    )

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedLogoUri = uri
            selectedPreset = null
            approveLogoTheme = true
            onAnalyzeLogo(uri)
        }
    }

    val activePreviewPalette = when {
        selectedLogoUri != null && previewPalette != null -> previewPalette
        selectedPreset != null -> GeneratedBrandPalette(
            primaryHex = selectedPreset!!.primaryHex,
            secondaryHex = selectedPreset!!.secondaryHex,
            accentHex = selectedPreset!!.accentHex,
            contrastRatio = LogoBrandingEngine.contrastRatioWithWhite(selectedPreset!!.primaryHex)
        )
        else -> previewPalette ?: GeneratedBrandPalette()
    }

    val effectiveBrandingMode = when {
        selectedLogoUri != null && approveLogoTheme -> BrandingMode.AUTO_LOGO
        selectedPreset != null && selectedPreset?.id != "emerald" -> BrandingMode.MANUAL
        else -> BrandingMode.DEFAULT
    }

    LaunchedEffect(effectiveBrandingMode, activePreviewPalette) {
        onLiveThemePreviewChanged(effectiveBrandingMode, activePreviewPalette)
    }

    BrandAuraBackground(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HeroGradientBanner(coverDrawableRes = R.drawable.img_replypilot_cover) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ReplyPilotBrandEmblem(
                                size = 24.dp,
                                cornerRadius = 7.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "WORKSPACE SETUP",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.heroHighlight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (canDismiss) "Create New Business" else "Launch your ReplyPilot store",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pick a quick-fill template below or enter your own store details.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            shape = CircleShape,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onToggleThemeMode)
                                .testTag("onboarding_theme_mode_toggle")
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
                        if (canDismiss) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // 1-Tap Quick-Fill Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1-Tap Store Templates", style = MaterialTheme.typography.titleSmall)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StarterBusinessTemplates, key = { it.label }) { tpl ->
                        FilterChip(
                            selected = businessName == tpl.sampleBusinessName,
                            onClick = {
                                if (ownerName.isBlank()) ownerName = "Chidi Okafor"
                                businessName = tpl.sampleBusinessName
                                category = tpl.category
                                address = tpl.address
                                selectedState = tpl.state
                                selectedTone = tpl.tone
                                if (whatsappNumber == "+234") whatsappNumber = "+2348035550199"
                                formError = null
                            },
                            label = { Text(tpl.label) },
                            modifier = Modifier.testTag("onboarding_preset_${tpl.label.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Text("Business Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Only Owner Name and Business Name are required. All other fields are optional.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Owner's full name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_owner_name")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business name * (e.g. MTC Auto Spares)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_business_name")
                )
                Spacer(modifier = Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Business category") },
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = whatsappNumber,
                        onValueChange = { whatsappNumber = it },
                        label = { Text("WhatsApp (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) }),
                        modifier = Modifier.weight(1f).testTag("onboarding_whatsapp")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = stateExpanded,
                        onExpandedChange = { stateExpanded = !stateExpanded },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        OutlinedTextField(
                            value = selectedState,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("State (Optional)") },
                            shape = RoundedCornerShape(16.dp),
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = stateExpanded,
                            onDismissRequest = { stateExpanded = false }
                        ) {
                            NigerianGeo.states.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        selectedState = st
                                        stateExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = currency,
                        onValueChange = { currency = it },
                        label = { Text("Currency") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier.weight(0.6f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Street address / market hub (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Text("AI Reply Tone & Logo Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Set your default Gemini voice and optionally extract workspace brand colors from your logo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReplyTone.entries.forEach { tone ->
                        FilterChip(
                            selected = selectedTone == tone,
                            onClick = { selectedTone = tone },
                            label = { Text(tone.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Business Logo & Theme (Optional)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Optional: upload your logo and ReplyPilot will adapt its colour theme automatically. You can always customize or skip in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("onboarding_upload_logo_button")
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedLogoUri == null) "Upload Logo" else "Change")
                    }
                }

                if (selectedLogoUri != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val pColor = LogoBrandingEngine.parseHexColor(activePreviewPalette.primaryHex, tokens.primaryBrand)
                    val sColor = LogoBrandingEngine.parseHexColor(activePreviewPalette.secondaryHex, tokens.sidebarBackground)
                    val aColor = LogoBrandingEngine.parseHexColor(activePreviewPalette.accentHex, tokens.accentSoft)

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_logo_preview_card")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AsyncImage(
                                    model = persistedLogoUri ?: selectedLogoUri,
                                    contentDescription = "Selected business logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Extracted Theme Preview", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${activePreviewPalette.primaryHex} · ${activePreviewPalette.secondaryHex}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.mutedText
                                    )
                                }
                                StatusPill(
                                    label = LogoBrandingEngine.contrastBadgeLabel(activePreviewPalette.contrastRatio),
                                    containerColor = StatusSuccessContainer,
                                    contentColor = StatusSuccess
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = {
                                        selectedLogoUri = null
                                        approveLogoTheme = true
                                        onClearLogoPreview()
                                    },
                                    modifier = Modifier.testTag("onboarding_remove_logo_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove logo")
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(26.dp).clip(CircleShape).background(pColor).border(1.dp, tokens.cardBorder, CircleShape))
                                    Box(Modifier.size(26.dp).clip(CircleShape).background(sColor).border(1.dp, tokens.cardBorder, CircleShape))
                                    Box(Modifier.size(26.dp).clip(CircleShape).background(aColor).border(1.dp, tokens.cardBorder, CircleShape))
                                }
                                FilterChip(
                                    selected = approveLogoTheme,
                                    onClick = { approveLogoTheme = true },
                                    label = { Text("Cater App to Logo") },
                                    modifier = Modifier.testTag("onboarding_use_logo_theme_chip")
                                )
                                FilterChip(
                                    selected = !approveLogoTheme,
                                    onClick = { approveLogoTheme = false },
                                    label = { Text("Keep Default") },
                                    modifier = Modifier.testTag("onboarding_default_theme_chip")
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Keep ReplyPilot Emerald (default) or pick a deeper, richer palette & aura:",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.mutedText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LogoBrandingEngine.curatedPresets.forEach { preset ->
                            val isSelected = selectedPreset?.id == preset.id ||
                                (selectedPreset == null && preset.id == "emerald")
                            val swatch = LogoBrandingEngine.parseHexColor(preset.primaryHex, tokens.primaryBrand)
                            val secondarySwatch = LogoBrandingEngine.parseHexColor(preset.secondaryHex, tokens.sidebarBackground)
                            val auraSwatch = if (preset.id == "emerald") {
                                com.example.ui.theme.ReplyPilotMintAccent
                            } else {
                                LogoBrandingEngine.deriveAtmospherePalette(
                                    primary = swatch,
                                    secondary = secondarySwatch,
                                    isDark = tokens.isDark
                                ).auraComplement
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedPreset = preset },
                                leadingIcon = {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy((-4).dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            Modifier
                                                .size(15.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                        )
                                        Box(
                                            Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(auraSwatch)
                                                .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                        )
                                    }
                                },
                                label = { Text(preset.label) },
                                modifier = Modifier.testTag("onboarding_theme_preset_${preset.id}")
                            )
                        }
                    }
                }
            }

            ReplyPilotCard(
                containerColor = tokens.accentSoft.copy(alpha = 0.45f),
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Load sample store data", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Optional: include sample stock, WhatsApp threads, orders, riders & auto-reply rules to explore right away.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = includeStarterData,
                        onCheckedChange = { includeStarterData = it },
                        modifier = Modifier.testTag("onboarding_include_sample_switch")
                    )
                }
            }

            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("onboarding_consents_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = tokens.onAccentSoft, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Age & Privacy Consents", style = MaterialTheme.typography.titleMedium)
                    }
                    TextButton(
                        onClick = { showPolicyDialog = true },
                        modifier = Modifier.testTag("onboarding_read_policies_button")
                    ) {
                        Text("Read Policies")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { age18Confirmed = !age18Confirmed }
                ) {
                    Checkbox(
                        checked = age18Confirmed,
                        onCheckedChange = { age18Confirmed = it },
                        modifier = Modifier.testTag("onboarding_age_consent_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "I confirm I am at least 18 years old (or have parent/guardian supervision) *",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { policyTermsAccepted = !policyTermsAccepted }
                ) {
                    Checkbox(
                        checked = policyTermsAccepted,
                        onCheckedChange = { policyTermsAccepted = it },
                        modifier = Modifier.testTag("onboarding_policy_consent_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "I agree to the Privacy Policy, Terms of Service & Refund Policy *",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { marketingUpdatesOptIn = !marketingUpdatesOptIn }
                ) {
                    Checkbox(
                        checked = marketingUpdatesOptIn,
                        onCheckedChange = { marketingUpdatesOptIn = it },
                        modifier = Modifier.testTag("onboarding_marketing_consent_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Optional: send product tips & release notes (unchecked by default — unsubscribe anytime)",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (!formError.isNullOrBlank()) {
                Text(
                    text = formError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.testTag("onboarding_form_error")
                )
            }

            Button(
                onClick = {
                    if (businessName.isBlank()) {
                        formError = "Please enter your business name or pick a 1-tap template above."
                        return@Button
                    }
                    if (ownerName.isBlank()) {
                        formError = "Please enter the owner's full name."
                        return@Button
                    }
                    if (!age18Confirmed) {
                        formError = "Please confirm that you meet the minimum age requirement (18+ or supervised)."
                        return@Button
                    }
                    if (!policyTermsAccepted) {
                        formError = "Please review and accept the Privacy Policy and Terms of Service."
                        return@Button
                    }
                    formError = null
                    ComplianceManager.saveOnboardingConsents(
                        context = context,
                        age18PlusConfirmed = age18Confirmed,
                        policiesAccepted = policyTermsAccepted,
                        marketingOptIn = marketingUpdatesOptIn
                    )
                    val finalLogoUrl = persistedLogoUri ?: selectedLogoUri?.toString()
                    onComplete(
                        ownerName,
                        businessName,
                        category,
                        email,
                        whatsappNumber,
                        address,
                        selectedState,
                        currency,
                        selectedTone,
                        finalLogoUrl,
                        effectiveBrandingMode,
                        if (effectiveBrandingMode == BrandingMode.DEFAULT) GeneratedBrandPalette() else activePreviewPalette,
                        includeStarterData
                    )
                },
                enabled = !isSaving,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("onboarding_submit_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launching workspace...")
                } else {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Launch ReplyPilot Workspace", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showPolicyDialog) {
        LegalPoliciesPreviewDialog(
            onDismiss = { showPolicyDialog = false }
        )
    }
}
