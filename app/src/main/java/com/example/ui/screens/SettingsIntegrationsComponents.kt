package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.PaymentGatewayClient
import com.example.core.SystemActions
import com.example.data.model.Business
import com.example.data.model.PaymentGatewayProvider
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ChannelWhatsApp
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhatsAppMetaLinkCard(
    business: Business,
    onUpdateSettings: (Map<String, Any?>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var phoneInput by remember(business.id, business.whatsappMetaLinkPhone, business.whatsappNumber) {
        mutableStateOf(business.whatsappMetaLinkPhone ?: business.whatsappNumber.orEmpty())
    }
    var prefillInput by remember(business.id, business.whatsappMetaLinkPrefill) {
        mutableStateOf(
            business.whatsappMetaLinkPrefill
                ?: "Hello ${business.name}! I saw your storefront and want to place an order."
        )
    }
    var campaignTagInput by remember(business.id, business.whatsappMetaLinkCampaignTag) {
        mutableStateOf(business.whatsappMetaLinkCampaignTag.orEmpty())
    }
    var includeInWidget by remember(business.id, business.widgetIncludeWhatsappMetaLink) {
        mutableStateOf(business.widgetIncludeWhatsappMetaLink != false)
    }

    val previewBiz = remember(business, phoneInput, prefillInput, campaignTagInput) {
        business.copy(
            whatsappMetaLinkPhone = phoneInput.trim().ifBlank { null },
            whatsappMetaLinkPrefill = prefillInput.trim().ifBlank { null },
            whatsappMetaLinkCampaignTag = campaignTagInput.trim().ifBlank { null }
        )
    }
    val liveMetaUrl = remember(previewBiz) { previewBiz.buildWhatsAppMetaLink() }

    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("whatsapp_meta_link_card"),
        accentStripColor = ChannelWhatsApp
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
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = ChannelWhatsApp,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "WhatsApp Meta Link (wa.me)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "One-tap pre-filled chat link for ads, bio, invoices & web widget",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            StatusPill(
                label = if (liveMetaUrl != null) "Link Ready" else "Phone Needed",
                containerColor = if (liveMetaUrl != null) StatusSuccessContainer else StatusWarningContainer,
                contentColor = if (liveMetaUrl != null) StatusSuccess else StatusWarning
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text("WhatsApp Meta Link Phone (e.g. +234803...)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("whatsapp_meta_phone_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = prefillInput,
            onValueChange = { prefillInput = it },
            label = { Text("Pre-filled Greeting Message") },
            minLines = 2,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("whatsapp_meta_prefill_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = campaignTagInput,
            onValueChange = { campaignTagInput = it },
            label = { Text("Campaign / Source Tag (optional, e.g. ig-bio)") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("whatsapp_meta_campaign_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Expose in Website Chat Widget",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Shows a direct WhatsApp jump chip inside your embeddable chat widget",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            Switch(
                checked = includeInWidget,
                onCheckedChange = { includeInWidget = it },
                modifier = Modifier.testTag("whatsapp_meta_widget_switch")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            color = tokens.subtleSurface,
            border = BorderStroke(1.dp, tokens.cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = liveMetaUrl ?: "Enter a valid WhatsApp phone number above to generate your wa.me link.",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (liveMetaUrl != null) MaterialTheme.colorScheme.onSurface else tokens.mutedText,
                    modifier = Modifier.testTag("whatsapp_meta_link_preview")
                )
                if (liveMetaUrl != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { SystemActions.copyToClipboard(context, "WhatsApp Meta Link", liveMetaUrl) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("copy_whatsapp_meta_link_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        OutlinedButton(
                            onClick = { SystemActions.openUrl(context, liveMetaUrl) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("open_whatsapp_meta_link_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test in WhatsApp")
                        }
                        OutlinedButton(
                            onClick = {
                                SystemActions.shareText(
                                    context,
                                    "${business.name} WhatsApp Link",
                                    "Chat with ${business.name} on WhatsApp: $liveMetaUrl"
                                )
                            },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("share_whatsapp_meta_link_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = {
                onUpdateSettings(
                    mapOf(
                        "whatsappMetaLinkPhone" to phoneInput.trim().ifBlank { null },
                        "whatsappMetaLinkPrefill" to prefillInput.trim().ifBlank { null },
                        "whatsappMetaLinkCampaignTag" to campaignTagInput.trim().ifBlank { null },
                        "widgetIncludeWhatsappMetaLink" to includeInWidget
                    ),
                    "WhatsApp Meta Link configuration saved."
                )
            },
            shape = CircleShape,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("save_whatsapp_meta_link_button")
        ) {
            Text("Save WhatsApp Meta Link")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentGatewaysCard(
    business: Business,
    onUpdateSettings: (Map<String, Any?>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var provider by remember(business.id, business.paymentGatewayProvider) {
        mutableStateOf(business.paymentGatewayProviderEnum())
    }
    var enabled by remember(business.id, business.paymentGatewayEnabled) {
        mutableStateOf(business.paymentGatewayEnabled == true)
    }
    var liveMode by remember(business.id, business.paymentGatewayLiveMode) {
        mutableStateOf(business.paymentGatewayLiveMode == true)
    }
    var publicKey by remember(business.id, business.paymentGatewayPublicKey) {
        mutableStateOf(business.paymentGatewayPublicKey.orEmpty())
    }
    var merchantId by remember(business.id, business.paymentGatewayMerchantId) {
        mutableStateOf(business.paymentGatewayMerchantId.orEmpty())
    }
    var checkoutUrl by remember(business.id, business.paymentGatewayCheckoutUrl) {
        mutableStateOf(business.paymentGatewayCheckoutUrl.orEmpty())
    }
    var secretKey by remember(business.id) {
        mutableStateOf(PaymentGatewayClient.loadSecretKey(context, business.id))
    }
    var showSecretKey by remember { mutableStateOf(false) }

    val previewBiz = remember(business, provider, enabled, liveMode, publicKey, merchantId, checkoutUrl) {
        business.copy(
            paymentGatewayProvider = provider.name,
            paymentGatewayEnabled = enabled && provider != PaymentGatewayProvider.NONE,
            paymentGatewayLiveMode = liveMode,
            paymentGatewayPublicKey = publicKey.trim().ifBlank { null },
            paymentGatewayMerchantId = merchantId.trim().ifBlank { null },
            paymentGatewayCheckoutUrl = checkoutUrl.trim().ifBlank { null }
        )
    }
    val sampleOrderCheckoutUrl = remember(previewBiz) {
        previewBiz.buildPaymentCheckoutUrl("ORD-1001", 2_500_000L)
    }
    val gatewayActive = enabled && provider != PaymentGatewayProvider.NONE

    ReplyPilotCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("payment_gateways_card"),
        accentStripColor = if (gatewayActive) StatusSuccess else tokens.primaryBrand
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
                    imageVector = Icons.Rounded.CreditCard,
                    contentDescription = null,
                    tint = tokens.primaryBrand,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Online Payment Gateways",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Paystack, Flutterwave & Monnify checkout links for invoices & portals",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            StatusPill(
                label = when {
                    !gatewayActive -> "Disabled"
                    liveMode -> "${provider.label} Live"
                    else -> "${provider.label} Test"
                },
                containerColor = if (gatewayActive) StatusSuccessContainer else StatusInfoContainer,
                contentColor = if (gatewayActive) StatusSuccess else StatusInfo
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Select Payment Provider", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PaymentGatewayProvider.entries.forEach { p ->
                FilterChip(
                    selected = provider == p,
                    onClick = {
                        provider = p
                        if (p == PaymentGatewayProvider.NONE) {
                            enabled = false
                        } else if (!enabled) {
                            enabled = true
                        }
                    },
                    label = { Text(p.label) },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("gateway_provider_${p.name.lowercase()}")
                )
            }
        }

        if (provider != PaymentGatewayProvider.NONE) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Online Checkout Links", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        text = "Attaches 1-tap Pay Online link inside invoices & receipts",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { enabled = it },
                    modifier = Modifier.testTag("payment_gateway_enable_switch")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !liveMode,
                    onClick = { liveMode = false },
                    label = { Text("Test / Sandbox Mode") },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("gateway_mode_test")
                )
                FilterChip(
                    selected = liveMode,
                    onClick = { liveMode = true },
                    label = { Text("Live Production Mode") },
                    shape = CircleShape,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("gateway_mode_live")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = publicKey,
                onValueChange = { publicKey = it },
                label = {
                    val hint = when (provider) {
                        PaymentGatewayProvider.PAYSTACK -> "Paystack Public Key (pk_test_... / pk_live_...)"
                        PaymentGatewayProvider.FLUTTERWAVE -> "Flutterwave Public Key (FLWPUBK-...)"
                        PaymentGatewayProvider.MONNIFY -> "Monnify API Key (MK_TEST_... / MK_PROD_...)"
                        PaymentGatewayProvider.NONE -> "Public Key"
                    }
                    Text(hint)
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("payment_gateway_public_key_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = merchantId,
                onValueChange = { merchantId = it },
                label = { Text("Merchant / Contract Code or Subaccount ID (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("payment_gateway_merchant_id_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = checkoutUrl,
                onValueChange = { checkoutUrl = it },
                label = { Text("Hosted Payment Page / Checkout Base URL *") },
                placeholder = { Text(provider.checkoutPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("payment_gateway_checkout_url_input")
            )

            if (checkoutUrl.isBlank() && provider.checkoutPlaceholder.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        val slug = business.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "store" }
                        checkoutUrl = provider.checkoutPlaceholder.substringBeforeLast("/") + "/$slug"
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Use ${provider.label} URL Template")
                }
            }

            if (sampleOrderCheckoutUrl != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = tokens.subtleSurface,
                    border = BorderStroke(1.dp, tokens.cardBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sample Invoice Payment Link (₦25,000):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = sampleOrderCheckoutUrl,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { SystemActions.copyToClipboard(context, "Checkout Link", sampleOrderCheckoutUrl) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Copy Sample")
                            }
                            OutlinedButton(
                                onClick = { SystemActions.openUrl(context, sampleOrderCheckoutUrl) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Preview Checkout")
                            }
                        }
                    }
                }
            }

            if (provider == PaymentGatewayProvider.PAYSTACK || provider == PaymentGatewayProvider.FLUTTERWAVE) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = secretKey,
                    onValueChange = { secretKey = it },
                    label = {
                        Text(
                            if (provider == PaymentGatewayProvider.PAYSTACK) {
                                "Paystack Secret Key (sk_test_... / sk_live_... · device only)"
                            } else {
                                "Flutterwave Secret Key (FLWSECK-... · device only)"
                            }
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    visualTransformation = if (showSecretKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showSecretKey = !showSecretKey }) {
                            Icon(
                                imageVector = if (showSecretKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showSecretKey) "Hide secret key" else "Show secret key"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("payment_gateway_secret_key_input")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Security note: Public keys & hosted URLs sync to your workspace. Your optional Secret Key stays strictly in private on-device preferences to verify payment references live.",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
        Button(
            onClick = {
                PaymentGatewayClient.saveSecretKey(context, business.id, secretKey)
                onUpdateSettings(
                    mapOf(
                        "paymentGatewayProvider" to provider.name,
                        "paymentGatewayEnabled" to (enabled && provider != PaymentGatewayProvider.NONE),
                        "paymentGatewayLiveMode" to liveMode,
                        "paymentGatewayPublicKey" to publicKey.trim().ifBlank { null },
                        "paymentGatewayMerchantId" to merchantId.trim().ifBlank { null },
                        "paymentGatewayCheckoutUrl" to checkoutUrl.trim().ifBlank { null }
                    ),
                    "Payment gateway settings saved (${provider.label})."
                )
            },
            shape = CircleShape,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("save_payment_gateway_button")
        ) {
            Text("Save Payment Gateway")
        }
    }
}
