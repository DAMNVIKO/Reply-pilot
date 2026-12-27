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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.billing.AiCreditTopUpPack
import com.example.billing.PlayBillingUiState
import com.example.core.DateFormatters
import com.example.data.model.AiPlan
import com.example.data.model.AiUsageLog
import com.example.data.model.UserAccount
import com.example.ui.components.PageHeader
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PricingScreen(
    userAccount: UserAccount?,
    usageLogs: List<AiUsageLog>,
    isExpanded: Boolean,
    onSwitchPlan: (AiPlan) -> Unit,
    onOpenLegalPolicies: () -> Unit = {},
    billingState: PlayBillingUiState = PlayBillingUiState(),
    onPurchaseTopUp: (AiCreditTopUpPack) -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onManagePlaySubscriptions: () -> Unit = {}
) {
    val tokens = LocalBrandTokens.current
    val currentPlan = userAccount?.planEnum() ?: AiPlan.FREE
    val used = userAccount?.aiCreditsUsed ?: 0L
    val limit = userAccount?.aiCreditsLimit ?: currentPlan.monthlyCredits
    val remaining = (limit - used).coerceAtLeast(0L)
    val progress = if (limit <= 0L) 0f else (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    val isExhausted = remaining <= 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp)
            .testTag("pricing_lazy_column"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Pricing & AI Credits",
                subtitle = "Google Play subscriptions & pay-as-you-go AI credit packs (${DateFormatters.currentMonthKey()})"
            )
        }

        item {
            val statusBg = if (billingState.isConnected) StatusSuccessContainer else StatusInfoContainer
            val statusFg = if (billingState.isConnected) StatusSuccess else StatusInfo
            Surface(
                color = statusBg,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pricing_billing_status_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (billingState.isConnected) "Google Play Billing Active" else "Google Play Billing",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusFg
                        )
                        StatusPill(
                            label = if (billingState.isStoreAvailable) "Play Store Ready" else "Store Offline",
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = statusFg
                        )
                    }
                    Text(
                        text = billingState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusFg
                    )
                    if (!billingState.serverVerificationNote.isNullOrBlank()) {
                        Text(
                            text = billingState.serverVerificationNote,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = statusFg
                        )
                    }
                    Text(
                        text = "AI subscriptions and credit packs are billed securely by Google Play. Customer store orders continue collecting directly via Paystack, Flutterwave, or Bank Transfer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = statusFg
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRestorePurchases,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pricing_restore_purchases_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore Purchases")
                        }
                        OutlinedButton(
                            onClick = onManagePlaySubscriptions,
                            shape = CircleShape,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pricing_manage_play_button")
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Manage in Play Store")
                        }
                    }
                }
            }
        }

        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("pricing_credit_meter_card")) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Current Plan: ${currentPlan.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$used of $limit AI credits used ($remaining remaining)",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.mutedText
                        )
                    }
                    StatusPill(
                        label = if (isExhausted) "0 Left · Top Up" else "$remaining Left",
                        containerColor = if (isExhausted) StatusDangerContainer else tokens.accentSoft,
                        contentColor = if (isExhausted) StatusDanger else tokens.onAccentSoft
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = if (isExhausted) StatusDanger else tokens.onAccentSoft,
                    trackColor = tokens.accentSoft
                )
                if (isExhausted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "AI features are paused at 0 credits. Upgrade your monthly plan or grab an instant top-up pack below to continue using Gemini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusDanger
                    )
                }
            }
        }

        item {
            Text(
                text = "Monthly AI Subscription Plans",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            val plans = AiPlan.entries
            if (isExpanded) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    plans.forEach { plan ->
                        PlanCard(
                            plan = plan,
                            localizedPrice = billingState.planPrices[plan] ?: plan.priceLabel,
                            isCurrent = plan == currentPlan,
                            hasActivePaidSub = billingState.activePlaySubscriptionPlan != null,
                            onSelect = { onSwitchPlan(plan) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    plans.forEach { plan ->
                        PlanCard(
                            plan = plan,
                            localizedPrice = billingState.planPrices[plan] ?: plan.priceLabel,
                            isCurrent = plan == currentPlan,
                            hasActivePaidSub = billingState.activePlaySubscriptionPlan != null,
                            onSelect = { onSwitchPlan(plan) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pay-As-You-Go AI Credit Packs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "One-time Google Play top-ups · Credits add instantly to your balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = tokens.primaryBrand)
            }
        }

        item {
            val packs = AiCreditTopUpPack.entries
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    packs.forEach { pack ->
                        TopUpPackCard(
                            pack = pack,
                            localizedPrice = billingState.topUpPrices[pack] ?: pack.fallbackPriceLabel,
                            onBuy = { onPurchaseTopUp(pack) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    packs.forEach { pack ->
                        TopUpPackCard(
                            pack = pack,
                            localizedPrice = billingState.topUpPrices[pack] ?: pack.fallbackPriceLabel,
                            onBuy = { onPurchaseTopUp(pack) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth().testTag("pricing_no_hidden_fees_card")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.GppGood, contentDescription = null, tint = StatusSuccess)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text("Zero Hidden Fees & 7-Day Refund Guarantee Policy", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "• Exact Naira Totals: ReplyPilot charges ₦0 commission on manual bank transfers, cash-on-delivery orders, or invoices.\n• Optional Payment Gateways: If you enable Paystack, Flutterwave, or Monnify checkout links, third-party gateway processing fees are shown cleanly before customer confirmation.\n• Play Billing Control: Cancel, switch, or restore AI subscriptions anytime in Google Play Store.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = onOpenLegalPolicies,
                    shape = CircleShape,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("pricing_open_refund_policy_button")
                ) {
                    Text("Read Full Refund Policy & Terms")
                }
            }
        }

        item {
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Text("Recent AI Credit Activity", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (usageLogs.isEmpty()) {
                    Text("No AI credits consumed yet this cycle.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
        }

        items(usageLogs.take(15), key = { it.id }) { log ->
            ReplyPilotCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${log.feature} · ${log.modelUsed}", style = MaterialTheme.typography.labelLarge)
                        if (!log.promptSummary.isNullOrBlank()) {
                            Text(log.promptSummary, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText, maxLines = 2)
                        }
                    }
                    Text(DateFormatters.formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun PlanCard(
    plan: AiPlan,
    localizedPrice: String,
    isCurrent: Boolean,
    hasActivePaidSub: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val features = when (plan) {
        AiPlan.FREE -> listOf("20 AI credits / month", "Unified Inbox & CRM", "Orders, Stock & Rider Ledger")
        AiPlan.STARTER -> listOf("300 AI credits / month", "Receipt & Product Photo AI", "Multi-staff assignment & handover")
        AiPlan.PRO -> listOf("1,500 AI credits / month", "Multi-business workspaces", "Priority catalog-grounded drafting")
    }

    val isPro = plan == AiPlan.PRO
    val cardColor = if (isPro) tokens.charcoalSurface else MaterialTheme.colorScheme.surface
    val titleColor = if (isPro) Color.White else MaterialTheme.colorScheme.onSurface
    val priceColor = if (isPro) Color(0xFF6EE7B7) else tokens.onAccentSoft
    val bodyColor = if (isPro) Color.White.copy(alpha = 0.86f) else MaterialTheme.colorScheme.onSurface
    val dividerColor = if (isPro) Color.White.copy(alpha = 0.14f) else tokens.cardBorder
    val iconColor = if (isPro) Color(0xFF6EE7B7) else tokens.onAccentSoft

    ReplyPilotCard(
        containerColor = cardColor,
        accentStripColor = if (isCurrent) StatusSuccess else if (isPro) tokens.primaryBrand else null,
        modifier = modifier.testTag("plan_card_${plan.name}")
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(plan.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = titleColor)
            if (isCurrent) {
                StatusPill("Active", StatusSuccessContainer, StatusSuccess)
            } else if (isPro) {
                StatusPill("Recommended", tokens.primaryBrand.copy(alpha = 0.25f), Color(0xFF6EE7B7))
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(localizedPrice, style = MaterialTheme.typography.titleSmall, color = priceColor, fontWeight = FontWeight.SemiBold)
        HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = dividerColor)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            features.forEach { feat ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = iconColor, modifier = Modifier.padding(end = 6.dp).size(18.dp))
                    Text(feat, style = MaterialTheme.typography.bodySmall, color = bodyColor)
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (isCurrent) {
            OutlinedButton(
                onClick = {},
                enabled = false,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) { Text("Current Plan", color = if (isPro) Color.White.copy(alpha = 0.72f) else tokens.mutedText) }
        } else {
            val ctaLabel = when {
                plan == AiPlan.FREE && hasActivePaidSub -> "Manage Cancel in Play Store"
                plan == AiPlan.FREE -> "Switch to Free"
                else -> "Subscribe to ${plan.displayName}"
            }
            Button(
                onClick = onSelect,
                shape = CircleShape,
                colors = if (isPro) {
                    ButtonDefaults.buttonColors(containerColor = tokens.primaryBrand, contentColor = tokens.onPrimaryBrand)
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("switch_plan_${plan.name}")
            ) {
                Text(ctaLabel)
            }
        }
    }
}

@Composable
private fun TopUpPackCard(
    pack: AiCreditTopUpPack,
    localizedPrice: String,
    onBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    val (badgeBg, badgeFg) = when (pack) {
        AiCreditTopUpPack.PACK_100 -> tokens.accentSoft to tokens.onAccentSoft
        AiCreditTopUpPack.PACK_500 -> StatusInfoContainer to StatusInfo
        AiCreditTopUpPack.PACK_1500 -> StatusWarningContainer to StatusWarning
    }
    ReplyPilotCard(modifier = modifier.testTag("topup_pack_${pack.name}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(18.dp))
                Text(pack.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            StatusPill(label = pack.badgeLabel, containerColor = badgeBg, contentColor = badgeFg)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "$localizedPrice · One-time pack (+${pack.credits} Gemini credits)",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.mutedText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onBuy,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("buy_topup_${pack.name}")
        ) {
            Text("Buy +${pack.credits} Credits ($localizedPrice)")
        }
    }
}
