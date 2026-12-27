package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.GeneratedBrandPalette
import com.example.core.LogoBrandingEngine
import com.example.data.model.BrandingMode
import com.example.data.model.Business
import com.example.data.model.ThemeMode
import com.example.ui.components.BusinessAvatar
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrandThemeAppearanceSection(
    business: Business,
    previewPalette: GeneratedBrandPalette?,
    onLaunchLogoPickerForTheme: () -> Unit,
    onExtractFromExistingLogo: () -> Unit,
    onRemoveLogo: () -> Unit,
    onUpdateSettings: (Map<String, Any?>, String) -> Unit
) {
    val tokens = LocalBrandTokens.current
    var themeMode by remember(business.id, business.themeMode) { mutableStateOf(business.themeModeEnum()) }
    var brandingMode by remember(business.id, business.brandingMode) { mutableStateOf(business.brandingModeEnum()) }
    var primaryHex by remember(business.id, business.brandPrimaryHex, previewPalette) {
        mutableStateOf(previewPalette?.primaryHex ?: business.brandPrimaryHex ?: "#176B4D")
    }
    var secondaryHex by remember(business.id, business.brandSecondaryHex, previewPalette) {
        mutableStateOf(previewPalette?.secondaryHex ?: business.brandSecondaryHex ?: "#0E231D")
    }
    var accentHex by remember(business.id, business.brandAccentHex, previewPalette) {
        mutableStateOf(previewPalette?.accentHex ?: business.brandAccentHex ?: "#E6F4EE")
    }

    val hasLogo = !business.logoUrl.isNullOrBlank()
    val previewPrimary = LogoBrandingEngine.parseHexColor(primaryHex, tokens.primaryBrand)
    val previewSecondary = LogoBrandingEngine.parseHexColor(secondaryHex, tokens.sidebarBackground)
    val previewAccent = LogoBrandingEngine.parseHexColor(accentHex, tokens.accentSoft)
    val contrastRatio = LogoBrandingEngine.contrastRatioWithWhite(primaryHex)

    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
        Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Light mode is active by default. Switch to Dark or follow your phone's display setting anytime.",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = themeMode == mode,
                    onClick = {
                        themeMode = mode
                        onUpdateSettings(mapOf("themeMode" to mode.name), "Theme mode: ${mode.label}")
                    },
                    label = { Text(mode.label) },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_theme_mode_${mode.name.lowercase()}")
                )
            }
        }
    }

    ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                BusinessAvatar(business.name, business.logoUrl, sizeDp = 48)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Logo & Brand Theme (Optional)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (hasLogo) "Custom logo saved to workspace" else "Optional: add a logo to adapt app colours",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                label = when (brandingMode) {
                    BrandingMode.AUTO_LOGO -> "Logo Theme"
                    BrandingMode.MANUAL -> "Custom"
                    BrandingMode.DEFAULT -> "Default"
                },
                containerColor = if (brandingMode == BrandingMode.DEFAULT) StatusInfoContainer else StatusSuccessContainer,
                contentColor = if (brandingMode == BrandingMode.DEFAULT) StatusInfo else StatusSuccess
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = tokens.subtleSurface,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cater app colours to business logo",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (hasLogo) {
                            "Automatically style backgrounds, mesh aura gradients, buttons, and sidebar from your logo."
                        } else {
                            "Turn on to upload your logo and adapt the entire background & aura palette automatically."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = brandingMode == BrandingMode.AUTO_LOGO,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            if (hasLogo) {
                                brandingMode = BrandingMode.AUTO_LOGO
                                onExtractFromExistingLogo()
                            } else {
                                onLaunchLogoPickerForTheme()
                            }
                        } else {
                            brandingMode = BrandingMode.DEFAULT
                            primaryHex = "#176B4D"
                            secondaryHex = "#0E231D"
                            accentHex = "#E6F4EE"
                            onUpdateSettings(
                                mapOf(
                                    "brandingMode" to BrandingMode.DEFAULT.name,
                                    "brandPrimaryHex" to "#176B4D",
                                    "brandSecondaryHex" to "#0E231D",
                                    "brandAccentHex" to "#E6F4EE"
                                ),
                                "Switched back to ReplyPilot Default green (logo kept)."
                            )
                        }
                    },
                    modifier = Modifier.testTag("settings_cater_to_logo_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onLaunchLogoPickerForTheme,
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_upload_logo_theme_button")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (hasLogo) "Change Logo & Cater Theme" else "Upload Logo & Cater Theme")
            }
            if (hasLogo) {
                OutlinedButton(
                    onClick = {
                        brandingMode = BrandingMode.AUTO_LOGO
                        onExtractFromExistingLogo()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_reextract_logo_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Re-Extract Colours")
                }
                OutlinedButton(
                    onClick = {
                        if (brandingMode == BrandingMode.AUTO_LOGO) {
                            brandingMode = BrandingMode.DEFAULT
                            primaryHex = "#176B4D"
                            secondaryHex = "#0E231D"
                            accentHex = "#E6F4EE"
                        }
                        onRemoveLogo()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("settings_remove_logo_button")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remove Logo")
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

        Text("Deep & Rich Brand Palettes (Optional)", style = MaterialTheme.typography.titleSmall)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Keep the classic ReplyPilot Emerald default or choose any rich colour & complementary aura:",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Spacer(modifier = Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LogoBrandingEngine.curatedPresets.forEach { preset ->
                val isSelected = if (preset.id == "emerald") {
                    brandingMode == BrandingMode.DEFAULT
                } else {
                    brandingMode != BrandingMode.DEFAULT && primaryHex.equals(preset.primaryHex, ignoreCase = true)
                }
                val presetPrimary = LogoBrandingEngine.parseHexColor(preset.primaryHex, tokens.primaryBrand)
                val presetSecondary = LogoBrandingEngine.parseHexColor(preset.secondaryHex, tokens.sidebarBackground)
                val presetAura = if (preset.id == "emerald") {
                    com.example.ui.theme.ReplyPilotMintAccent
                } else {
                    LogoBrandingEngine.deriveAtmospherePalette(
                        primary = presetPrimary,
                        secondary = presetSecondary,
                        isDark = tokens.isDark
                    ).auraComplement
                }
                val targetMode = if (preset.id == "emerald") BrandingMode.DEFAULT else BrandingMode.MANUAL
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) tokens.accentSoft else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) presetPrimary else tokens.cardBorder,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            brandingMode = targetMode
                            primaryHex = preset.primaryHex
                            secondaryHex = preset.secondaryHex
                            accentHex = preset.accentHex
                            onUpdateSettings(
                                mapOf(
                                    "brandingMode" to targetMode.name,
                                    "brandPrimaryHex" to preset.primaryHex,
                                    "brandSecondaryHex" to preset.secondaryHex,
                                    "brandAccentHex" to preset.accentHex
                                ),
                                "Applied ${preset.label} theme."
                            )
                        }
                        .testTag("brand_preset_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((-5).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(presetPrimary)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(presetAura)
                                    .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = previewPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Live Theme Preview & Hex Tuning", style = MaterialTheme.typography.titleSmall)
            }
            StatusPill(
                label = LogoBrandingEngine.contrastBadgeLabel(contrastRatio),
                containerColor = if (contrastRatio >= 4.5) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (contrastRatio >= 4.5) StatusSuccess else StatusWarning
            )
        }
        Spacer(modifier = Modifier.height(8.dp))

        val previewAtmosphere = LogoBrandingEngine.deriveAtmospherePalette(
            primary = previewPrimary,
            secondary = previewSecondary,
            isDark = tokens.isDark
        )
        // Live miniature workspace & mesh aura preview strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(previewAtmosphere.heroDeep, previewAtmosphere.heroMid, previewPrimary)
                    )
                )
                .drawBehind {
                    val maxDim = size.maxDimension.coerceAtLeast(1f)
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(previewAtmosphere.auraPrimary.copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.88f, size.height * 0.2f),
                            radius = maxDim * 0.55f
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(previewAtmosphere.auraComplement.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.86f),
                            radius = maxDim * 0.50f
                        )
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    BusinessAvatar(business.name, business.logoUrl, sizeDp = 32)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(business.name, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Canvas, Sidebar & Complementary Aura",
                            color = previewAtmosphere.heroHighlight,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Surface(
                    color = previewAccent,
                    shape = CircleShape
                ) {
                    Text(
                        text = "Badge",
                        color = previewPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = previewPrimary,
                        contentColor = LogoBrandingEngine.accessibleOnColor(previewPrimary)
                    ),
                    shape = CircleShape
                ) {
                    Text("Action", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = primaryHex,
                onValueChange = {
                    primaryHex = it
                    brandingMode = BrandingMode.MANUAL
                },
                label = { Text("Primary Hex") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_primary_hex_input")
            )
            OutlinedTextField(
                value = secondaryHex,
                onValueChange = {
                    secondaryHex = it
                    brandingMode = BrandingMode.MANUAL
                },
                label = { Text("Sidebar Hex") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_secondary_hex_input")
            )
            OutlinedTextField(
                value = accentHex,
                onValueChange = {
                    accentHex = it
                    brandingMode = BrandingMode.MANUAL
                },
                label = { Text("Accent Hex") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).testTag("settings_accent_hex_input")
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val safePrimary = LogoBrandingEngine.normalizeHexOrNull(primaryHex) ?: "#176B4D"
                    val safeSecondary = LogoBrandingEngine.normalizeHexOrNull(secondaryHex) ?: "#0E231D"
                    val safeAccent = LogoBrandingEngine.normalizeHexOrNull(accentHex) ?: "#E6F4EE"
                    primaryHex = safePrimary
                    secondaryHex = safeSecondary
                    accentHex = safeAccent
                    val targetMode = if (brandingMode == BrandingMode.DEFAULT) BrandingMode.MANUAL else brandingMode
                    brandingMode = targetMode
                    onUpdateSettings(
                        mapOf(
                            "brandingMode" to targetMode.name,
                            "brandPrimaryHex" to safePrimary,
                            "brandSecondaryHex" to safeSecondary,
                            "brandAccentHex" to safeAccent
                        ),
                        "Workspace brand theme applied."
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_apply_theme_button")
            ) {
                Text("Apply Theme")
            }
            OutlinedButton(
                onClick = {
                    brandingMode = BrandingMode.DEFAULT
                    primaryHex = "#176B4D"
                    secondaryHex = "#0E231D"
                    accentHex = "#E6F4EE"
                    onUpdateSettings(
                        mapOf(
                            "brandingMode" to BrandingMode.DEFAULT.name,
                            "brandPrimaryHex" to "#176B4D",
                            "brandSecondaryHex" to "#0E231D",
                            "brandAccentHex" to "#E6F4EE"
                        ),
                        "Reset to Default ReplyPilot theme."
                    )
                },
                shape = CircleShape,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("settings_reset_theme_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Reset Default")
            }
        }
    }
}
