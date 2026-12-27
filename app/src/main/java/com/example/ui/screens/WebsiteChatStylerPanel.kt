package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LogoBrandingEngine
import com.example.core.SystemActions
import com.example.core.WebsiteChatEngine
import com.example.data.model.Business
import com.example.data.model.WidgetPosition
import com.example.data.model.WidgetThemeStyle
import com.example.ui.components.ReplyPilotCard
import com.example.ui.theme.LocalBrandTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WebsiteWidgetStylerSection(
    business: Business,
    isExpanded: Boolean,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    domain: String,
    onDomainChange: (String) -> Unit,
    welcome: String,
    onWelcomeChange: (String) -> Unit,
    offlineGreeting: String,
    primaryHex: String,
    onPrimaryHexChange: (String) -> Unit,
    position: WidgetPosition,
    onPositionChange: (WidgetPosition) -> Unit,
    themeStyle: WidgetThemeStyle,
    onThemeStyleChange: (WidgetThemeStyle) -> Unit,
    widgetTitle: String,
    onWidgetTitleChange: (String) -> Unit,
    launcherLabel: String,
    onLauncherLabelChange: (String) -> Unit,
    showBranding: Boolean,
    onShowBrandingChange: (Boolean) -> Unit,
    includeWhatsappMetaLink: Boolean = business.widgetIncludeWhatsappMetaLink != false,
    onIncludeWhatsappMetaLinkChange: (Boolean) -> Unit = {},
    onSaveWidgetConfig: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    val previewBusiness = remember(
        business,
        enabled,
        domain,
        welcome,
        primaryHex,
        position,
        themeStyle,
        widgetTitle,
        launcherLabel,
        showBranding,
        includeWhatsappMetaLink
    ) {
        business.copy(
            widgetEnabled = enabled,
            widgetAllowedDomain = domain.trim().ifBlank { null },
            widgetWelcomeMessage = welcome.trim().ifBlank { null },
            widgetPrimaryHex = primaryHex.trim().ifBlank { null },
            widgetPosition = position.name,
            widgetThemeStyle = themeStyle.name,
            widgetTitle = widgetTitle.trim().ifBlank { null },
            widgetLauncherLabel = launcherLabel.trim().ifBlank { null },
            widgetShowBranding = showBranding,
            widgetIncludeWhatsappMetaLink = includeWhatsappMetaLink
        )
    }
    val embedScript = remember(previewBusiness) {
        WebsiteChatEngine.buildEmbedSnippet(previewBusiness)
    }

    val controlsCard: @Composable () -> Unit = {
        ReplyPilotCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("website_widget_config_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = tokens.primaryBrand,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Storefront Widget Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (enabled) "Widget active for ${domain.ifBlank { "configured storefront" }}" else "Widget paused (offline greeting shown)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    modifier = Modifier.testTag("website_widget_enable_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text("Widget Accent Color", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WebsiteChatEngine.presetWidgetColors.forEach { swatch ->
                    val swatchColor = LogoBrandingEngine.parseHexColor(swatch.hex, tokens.primaryBrand)
                    val isSelected = primaryHex.equals(swatch.hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 3.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else tokens.cardBorder,
                                shape = CircleShape
                            )
                            .clickable(
                                role = Role.RadioButton,
                                onClickLabel = "Select ${swatch.name} color",
                                onClick = { onPrimaryHexChange(swatch.hex) }
                            )
                            .testTag("widget_color_swatch_${swatch.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "${swatch.name} selected",
                                tint = LogoBrandingEngine.accessibleOnColor(swatchColor),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = primaryHex,
                onValueChange = onPrimaryHexChange,
                label = { Text("Custom Hex Color (e.g. #176B4D)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("widget_color_hex_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text("Launcher Position", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WidgetPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = position == pos,
                        onClick = { onPositionChange(pos) },
                        shape = CircleShape,
                        label = { Text(pos.label) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("widget_position_${pos.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Surface Theme", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WidgetThemeStyle.entries.forEach { style ->
                    FilterChip(
                        selected = themeStyle == style,
                        onClick = { onThemeStyleChange(style) },
                        shape = CircleShape,
                        label = { Text(style.label) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("widget_theme_${style.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = widgetTitle,
                    onValueChange = onWidgetTitleChange,
                    label = { Text("Header Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("widget_title_input")
                )
                OutlinedTextField(
                    value = launcherLabel,
                    onValueChange = onLauncherLabelChange,
                    label = { Text("Launcher Button") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("widget_launcher_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = domain,
                onValueChange = onDomainChange,
                label = { Text("Allowed Website Domain (e.g. mystore.com.ng)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("website_domain_input")
            )

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = welcome,
                onValueChange = onWelcomeChange,
                label = { Text("Visitor Welcome Greeting") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("website_welcome_input")
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Show 'Powered by ReplyPilot' badge",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Visible in the footer of the customer chat popup",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Switch(
                    checked = showBranding,
                    onCheckedChange = onShowBrandingChange,
                    modifier = Modifier.testTag("widget_branding_switch")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include WhatsApp Meta Link (wa.me)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = previewBusiness.buildWhatsAppMetaLink()
                            ?: "Add WhatsApp Meta Link phone in Settings → WhatsApp & AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Switch(
                    checked = includeWhatsappMetaLink,
                    onCheckedChange = onIncludeWhatsappMetaLinkChange,
                    modifier = Modifier.testTag("widget_meta_link_switch")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onSaveWidgetConfig,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("save_website_widget_button")
            ) {
                Text("Save Widget Styling & Config")
            }
        }
    }

    val previewAndSnippetColumn: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StorefrontWidgetLivePreviewCard(
                business = business,
                previewEnabled = enabled,
                allowedDomain = domain,
                primaryHex = primaryHex,
                position = position,
                themeStyle = themeStyle,
                title = widgetTitle,
                launcherLabel = launcherLabel,
                welcomeMessage = welcome,
                offlineGreeting = offlineGreeting,
                showBranding = showBranding,
                includeWhatsappMetaLink = includeWhatsappMetaLink
            )
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("website_embed_snippet_card")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = tokens.primaryBrand,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Parameterized Storefront Embed Snippet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste before </body> on your storefront HTML to carry your styling and business key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = tokens.subtleSurface,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = embedScript,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { SystemActions.copyToClipboard(context, "Website Widget Snippet", embedScript) },
                            modifier = Modifier.testTag("copy_widget_snippet_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy embed snippet")
                        }
                    }
                }
            }
        }
    }

    if (isExpanded) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1.05f)) { controlsCard() }
            Box(modifier = Modifier.weight(0.95f)) { previewAndSnippetColumn() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            previewAndSnippetColumn()
            controlsCard()
        }
    }
}
