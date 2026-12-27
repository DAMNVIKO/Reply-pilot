package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.TutorialProgressManager
import com.example.data.model.Business
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.HeroGradientBanner
import com.example.ui.components.PageHeader
import com.example.ui.components.ReplyPilotCard
import com.example.ui.components.StatusPill
import com.example.ui.navigation.Routes
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer

enum class TutorialCategory(val label: String) {
    ALL("All Guides"),
    GETTING_STARTED("Getting Started"),
    CHATS_AI("Chats & AI"),
    ORDERS_PAYMENTS("Orders & PDFs"),
    DELIVERY_MAPS("Riders & Maps"),
    SECURITY_BRAND("Brand & Security")
}

data class TutorialStep(
    val title: String,
    val detail: String
)

data class TutorialGuide(
    val id: String,
    val title: String,
    val summary: String,
    val category: TutorialCategory,
    val durationLabel: String,
    val icon: ImageVector,
    val targetRoute: String,
    val targetLabel: String,
    val steps: List<TutorialStep>,
    val proTip: String
)

object ReplyPilotTutorialCatalog {
    val guides: List<TutorialGuide> = listOf(
        TutorialGuide(
            id = "workspace_setup",
            title = "1. Set Up Your Store & Bank Details",
            summary = "Launch your business workspace, add payout bank details, and optionally load sample store records to explore safely.",
            category = TutorialCategory.GETTING_STARTED,
            durationLabel = "2 min",
            icon = Icons.Rounded.RocketLaunch,
            targetRoute = Routes.SETTINGS,
            targetLabel = "Open Settings",
            steps = listOf(
                TutorialStep(
                    title = "Complete your store profile",
                    detail = "Add your business name, WhatsApp number (+234), market hub address, and state in Settings -> Profile."
                ),
                TutorialStep(
                    title = "Add your bank transfer account",
                    detail = "Enter your Bank Name, Account Name, and 10-digit Account Number in Settings -> Payments so they appear automatically on PDF invoices."
                ),
                TutorialStep(
                    title = "Explore or add your first products",
                    detail = "Use 'Load Sample Store Data' on the Dashboard to test workflows immediately, or jump straight to Stock to add real SKUs."
                )
            ),
            proTip = "Adding your WhatsApp number generates a 1-tap wa.me link right on your Dashboard for customers."
        ),
        TutorialGuide(
            id = "inbox_website_chat",
            title = "2. Manage WhatsApp, IG, TikTok & Website Chats",
            summary = "Reply to every customer channel from one unified inbox and catch live website visitors before they leave.",
            category = TutorialCategory.CHATS_AI,
            durationLabel = "3 min",
            icon = Icons.Rounded.ChatBubbleOutline,
            targetRoute = Routes.INBOX,
            targetLabel = "Open Inbox",
            steps = listOf(
                TutorialStep(
                    title = "Filter & open customer threads",
                    detail = "Go to Inbox to view WhatsApp, Instagram, TikTok, and Website Chat conversations with unread badges and status tags."
                ),
                TutorialStep(
                    title = "Send quick replies or internal notes",
                    detail = "Tap the Quick Reply chip bar inside any thread to insert saved pricing, delivery rates, or account details in one tap."
                ),
                TutorialStep(
                    title = "Engage live Website Chat shoppers",
                    detail = "Open Website Chat to see active visitors, inspect cart items, start a proactive chat, or flag abandoned carts for recovery."
                )
            ),
            proTip = "Use the 'Handover' button inside a thread whenever a customer needs an owner or manager to step in."
        ),
        TutorialGuide(
            id = "gemini_ai_automation",
            title = "3. Automate Replies with Gemini AI & Rules",
            summary = "Draft smart replies in your brand voice, scan price lists or receipts, and automate after-hours WhatsApp responses.",
            category = TutorialCategory.CHATS_AI,
            durationLabel = "3 min",
            icon = Icons.Rounded.Psychology,
            targetRoute = Routes.AI_DRAFTER,
            targetLabel = "Open AI Drafter",
            steps = listOf(
                TutorialStep(
                    title = "Craft replies in AI Drafter",
                    detail = "Paste a customer message, choose Friendly, Professional, or Pidgin-friendly tone, and let Gemini write a ready-to-send reply."
                ),
                TutorialStep(
                    title = "Upload documents for AI Q&A",
                    detail = "Attach a supplier price sheet, invoice, or catalog image/PDF in AI Drafter to extract items and ask questions instantly."
                ),
                TutorialStep(
                    title = "Set up Auto-Reply Rules & test them",
                    detail = "Open Auto-Reply to match keywords like 'price' or 'delivery', then run the Message Simulator to preview replies before turning rules on."
                )
            ),
            proTip = "You can save any great Gemini response directly into your Quick Replies library with one tap."
        ),
        TutorialGuide(
            id = "orders_stock_payments",
            title = "4. Track Stock, Create Orders & Record Naira Cash",
            summary = "Keep inventory counts accurate, convert chats into Naira orders, and monitor partial or full transfer payments.",
            category = TutorialCategory.ORDERS_PAYMENTS,
            durationLabel = "3 min",
            icon = Icons.Rounded.ReceiptLong,
            targetRoute = Routes.ORDERS,
            targetLabel = "Open Orders",
            steps = listOf(
                TutorialStep(
                    title = "Stock your catalog with cost prices",
                    detail = "Add selling price, cost price, and low-stock threshold in Stock so ReplyPilot computes net profit and alerts you before sell-outs."
                ),
                TutorialStep(
                    title = "Create an order & pick payment status",
                    detail = "Tap 'New Order' in Orders, select the customer and line items, and record any deposit paid via Transfer, POS, Cash, or Paystack."
                ),
                TutorialStep(
                    title = "Collect outstanding balances",
                    detail = "Tap 'Record Payment' on any unpaid or partially paid order—Dashboard Cash Collected and Net Profit update automatically."
                )
            ),
            proTip = "Check Profit Tracker to log daily shop rent, fuel, or packaging expenses alongside order COGS."
        ),
        TutorialGuide(
            id = "pdf_receipts_invoices",
            title = "5. Download, Print & Share Branded PDF Invoices",
            summary = "Generate A4 receipts and invoices styled in your logo and brand colors, then save, print, or WhatsApp-share them.",
            category = TutorialCategory.ORDERS_PAYMENTS,
            durationLabel = "2 min",
            icon = Icons.Rounded.PictureAsPdf,
            targetRoute = Routes.ORDERS,
            targetLabel = "Open Orders",
            steps = listOf(
                TutorialStep(
                    title = "Open an order's Invoice / Receipt preview",
                    detail = "In Orders, tap 'Invoice / Receipt' on any order card to preview the formatted A4 document with your logo and bank details."
                ),
                TutorialStep(
                    title = "Download PDF to device Downloads",
                    detail = "Tap 'Download PDF' to save an offline copy (`Receipt_...` when settled, or `Invoice_...` when a balance remains)."
                ),
                TutorialStep(
                    title = "Print or share directly to WhatsApp",
                    detail = "Tap 'Print' to send to any wireless or Bluetooth thermal/A4 printer, or 'Share PDF' to send straight to your customer's WhatsApp."
                )
            ),
            proTip = "Paid orders automatically display a green PAID stamp, while unpaid orders highlight your bank transfer instructions."
        ),
        TutorialGuide(
            id = "google_maps_rider_tracking",
            title = "6. Track Dispatch Riders Live (Lagos & Abuja)",
            summary = "Monitor dispatch riders in real time on Google Maps, advance delivery stages, and reconcile Rider Cash-on-Delivery.",
            category = TutorialCategory.DELIVERY_MAPS,
            durationLabel = "3 min",
            icon = Icons.Rounded.Map,
            targetRoute = Routes.RIDER_TRACKING,
            targetLabel = "Open Rider Map",
            steps = listOf(
                TutorialStep(
                    title = "Register your dispatch riders",
                    detail = "Add riders with their city (Lagos or Abuja), dispatch zone (e.g., Ikeja, Lekki, Wuse 2), vehicle plate, and phone number."
                ),
                TutorialStep(
                    title = "Dispatch an order & watch live GPS",
                    detail = "Assign any confirmed order to a rider in Rider Tracking to see live map markers, speed, ETA, and waypoint trails across Lagos & Abuja."
                ),
                TutorialStep(
                    title = "Reconcile Rider COD in Rider Ledger",
                    detail = "When a rider collects cash on delivery, log the collection and remittance in Rider Ledger so no rider balance goes missing."
                )
            ),
            proTip = "On any order card in Orders, tap 'Track on Map' to jump directly to that delivery's live rider pin."
        ),
        TutorialGuide(
            id = "fcm_push_alerts",
            title = "7. Enable Real-Time Order & Payment Push Alerts",
            summary = "Get instant Android push notifications whenever a WhatsApp order arrives or a customer payment is confirmed.",
            category = TutorialCategory.DELIVERY_MAPS,
            durationLabel = "2 min",
            icon = Icons.Rounded.NotificationsActive,
            targetRoute = Routes.NOTIFICATIONS,
            targetLabel = "Open Notifications",
            steps = listOf(
                TutorialStep(
                    title = "Allow notifications & verify device sync",
                    detail = "Open Notifications and ensure Android notification permission is granted and your Firebase device push token shows as Registered."
                ),
                TutorialStep(
                    title = "Choose which alerts to receive",
                    detail = "Toggle alerts for New WhatsApp Orders, Payment Confirmations, Low Stock Warnings, and Rider Dispatch updates."
                ),
                TutorialStep(
                    title = "Send a test push notification",
                    detail = "Tap 'Test WhatsApp Order Alert' or 'Test Payment Alert' to verify sound, banner, and 1-tap deep-linking to the order."
                )
            ),
            proTip = "Sign in with Google if you want push alerts synced across multiple phones used by your store team."
        ),
        TutorialGuide(
            id = "branding_aura_biometrics",
            title = "8. Customize Brand Logo, Mesh Aura, Light/Dark & Biometrics",
            summary = "Tailor ReplyPilot's colors to your business logo, switch Light/Dark mode anytime, and lock sensitive data with Fingerprint/Face ID.",
            category = TutorialCategory.SECURITY_BRAND,
            durationLabel = "2 min",
            icon = Icons.Rounded.Fingerprint,
            targetRoute = Routes.SETTINGS,
            targetLabel = "Open Appearance & Security",
            steps = listOf(
                TutorialStep(
                    title = "Toggle Light or Dark mode anywhere",
                    detail = "ReplyPilot starts in crisp Light mode with normal Emerald green. Tap the Sun/Moon icon in the top bar, sidebar, or onboarding screen anytime."
                ),
                TutorialStep(
                    title = "Cater app & mesh aura colors to your logo",
                    detail = "In Settings -> Appearance, upload your logo (optional) or choose from 12 deep jewel palettes—the background and complementary mesh aura adapt instantly."
                ),
                TutorialStep(
                    title = "Turn on Biometric App Lock & Staff Roles",
                    detail = "In Settings -> Security, enable Fingerprint/Face App Lock and Export Protection, then assign Manager, Sales Rep, or Rider roles in Team."
                )
            ),
            proTip = "You can always tap 'Reset Default' in Appearance to snap right back to classic ReplyPilot Emerald green."
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TutorialScreen(
    business: Business,
    isExpanded: Boolean,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalBrandTokens.current

    var completedIds by remember { mutableStateOf(TutorialProgressManager.loadCompletedGuideIds(context)) }
    var selectedCategory by remember { mutableStateOf(TutorialCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedGuideId by remember {
        mutableStateOf(
            ReplyPilotTutorialCatalog.guides.firstOrNull { it.id !in completedIds }?.id
                ?: ReplyPilotTutorialCatalog.guides.first().id
        )
    }
    var showTourWizard by remember { mutableStateOf(false) }
    var tourStepIndex by remember { mutableIntStateOf(0) }

    val allGuides = ReplyPilotTutorialCatalog.guides
    val filteredGuides = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        allGuides.filter { guide ->
            val catMatch = selectedCategory == TutorialCategory.ALL || guide.category == selectedCategory
            val queryMatch = q.isBlank() ||
                guide.title.lowercase().contains(q) ||
                guide.summary.lowercase().contains(q) ||
                guide.steps.any { it.title.lowercase().contains(q) || it.detail.lowercase().contains(q) }
            catMatch && queryMatch
        }
    }

    val completedCount = completedIds.count { id -> allGuides.any { it.id == id } }
    val progressFraction = if (allGuides.isEmpty()) 0f else {
        (completedCount.toFloat() / allGuides.size.toFloat()).coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = if (isExpanded) 28.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                title = "Tutorial & Step Guides",
                subtitle = "${business.name} · Interactive walkthroughs for every ReplyPilot tool",
                primaryActionLabel = "Start Guided Tour",
                primaryActionIcon = Icons.Rounded.PlayArrow,
                onPrimaryAction = {
                    val firstIncomplete = allGuides.indexOfFirst { it.id !in completedIds }.coerceAtLeast(0)
                    tourStepIndex = firstIncomplete
                    showTourWizard = true
                },
                modifier = Modifier.testTag("tutorial_page_header")
            )
        }

        item {
            HeroGradientBanner {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = tokens.heroHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MERCHANT MASTERY",
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.heroHighlight
                        )
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$completedCount / ${allGuides.size} completed",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("tutorial_progress_pill")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (completedCount == allGuides.size) {
                        "All ReplyPilot workflows mastered!"
                    } else {
                        "Learn ReplyPilot in under 15 minutes"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Follow each numbered step guide below or launch the interactive tour to jump straight into live screens.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape),
                    color = tokens.heroHighlight,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val firstIncomplete = allGuides.indexOfFirst { it.id !in completedIds }.coerceAtLeast(0)
                            tourStepIndex = firstIncomplete
                            showTourWizard = true
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = tokens.charcoalSurface
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tutorial_start_tour_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Interactive Tour", fontWeight = FontWeight.SemiBold)
                    }
                    if (completedCount > 0) {
                        OutlinedButton(
                            onClick = { completedIds = TutorialProgressManager.resetProgress(context) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("tutorial_reset_progress_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset Progress")
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search guides (e.g., invoice, rider, logo, WhatsApp, biometric)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tutorial_search_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TutorialCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("tutorial_category_${cat.name.lowercase()}")
                        )
                    }
                }
            }
        }

        if (filteredGuides.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Rounded.MenuBook,
                    title = "No matching guides found",
                    message = "Try clearing your search or selecting 'All Guides' to see every walkthrough.",
                    actionLabel = "Show All Guides",
                    onAction = {
                        searchQuery = ""
                        selectedCategory = TutorialCategory.ALL
                    }
                )
            }
        } else {
            items(filteredGuides, key = { it.id }) { guide ->
                val isDone = guide.id in completedIds
                val isGuideExpanded = expandedGuideId == guide.id
                TutorialGuideCard(
                    guide = guide,
                    isCompleted = isDone,
                    isGuideExpanded = isGuideExpanded,
                    onToggleExpand = {
                        expandedGuideId = if (isGuideExpanded) "" else guide.id
                    },
                    onToggleCompleted = {
                        completedIds = TutorialProgressManager.setGuideCompleted(context, guide.id, !isDone)
                    },
                    onOpenFeature = {
                        onNavigate(guide.targetRoute)
                    }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showTourWizard) {
        val currentGuide = allGuides[tourStepIndex.coerceIn(0, allGuides.lastIndex)]
        val isCurrentDone = currentGuide.id in completedIds
        GuidedTourDialog(
            guide = currentGuide,
            stepIndex = tourStepIndex,
            totalSteps = allGuides.size,
            isCompleted = isCurrentDone,
            onPrevious = {
                if (tourStepIndex > 0) tourStepIndex--
            },
            onNext = {
                if (tourStepIndex < allGuides.lastIndex) {
                    completedIds = TutorialProgressManager.setGuideCompleted(context, currentGuide.id, true)
                    tourStepIndex++
                } else {
                    completedIds = TutorialProgressManager.setGuideCompleted(context, currentGuide.id, true)
                    showTourWizard = false
                }
            },
            onTryFeature = {
                showTourWizard = false
                onNavigate(currentGuide.targetRoute)
            },
            onDismiss = { showTourWizard = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TutorialGuideCard(
    guide: TutorialGuide,
    isCompleted: Boolean,
    isGuideExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleCompleted: () -> Unit,
    onOpenFeature: () -> Unit
) {
    val tokens = LocalBrandTokens.current

    ReplyPilotCard(
        accentStripColor = if (isCompleted) StatusSuccess else tokens.primaryBrand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tutorial_card_${guide.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onToggleExpand),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCompleted) StatusSuccessContainer else tokens.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = guide.icon,
                        contentDescription = null,
                        tint = if (isCompleted) StatusSuccess else tokens.primaryBrand,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusPill(
                    label = if (isCompleted) "Done" else guide.durationLabel,
                    containerColor = if (isCompleted) StatusSuccessContainer else tokens.accentSoft,
                    contentColor = if (isCompleted) StatusSuccess else tokens.primaryBrand
                )
                Icon(
                    imageVector = if (isGuideExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isGuideExpanded) "Collapse steps" else "Expand steps",
                    tint = tokens.mutedText
                )
            }
        }

        AnimatedVisibility(visible = isGuideExpanded) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    guide.steps.forEachIndexed { index, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primaryBrand),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tokens.onPrimaryBrand,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = step.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.mutedText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = StatusInfoContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = StatusInfo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tip: ${guide.proTip}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusInfo
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenFeature,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tutorial_open_${guide.id}")
                    ) {
                        Text(guide.targetLabel)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    OutlinedButton(
                        onClick = onToggleCompleted,
                        shape = CircleShape,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tutorial_complete_${guide.id}")
                    ) {
                        Icon(
                            imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isCompleted) StatusSuccess else tokens.primaryBrand,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isCompleted) "Completed" else "Mark Complete")
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidedTourDialog(
    guide: TutorialGuide,
    stepIndex: Int,
    totalSteps: Int,
    isCompleted: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onTryFeature: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalBrandTokens.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(guide.icon, contentDescription = null, tint = tokens.primaryBrand, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Step ${stepIndex + 1} of $totalSteps",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.primaryBrand,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = guide.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("tour_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close tour")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { (stepIndex + 1).toFloat() / totalSteps.coerceAtLeast(1).toFloat() },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = tokens.primaryBrand,
                    trackColor = tokens.accentSoft
                )
                Text(
                    text = guide.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                guide.steps.forEachIndexed { idx, step ->
                    Surface(
                        color = tokens.subtleSurface,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primaryBrand),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.onPrimaryBrand,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(step.title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text(step.detail, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                    }
                }
                if (isCompleted) {
                    StatusPill(
                        label = "Marked Complete",
                        containerColor = StatusSuccessContainer,
                        contentColor = StatusSuccess
                    )
                }
                OutlinedButton(
                    onClick = onTryFeature,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("tour_try_feature_button")
                ) {
                    Text(guide.targetLabel)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onNext,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tour_next_button")
            ) {
                Text(if (stepIndex == totalSteps - 1) "Finish Tour" else "Next Step")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onPrevious,
                enabled = stepIndex > 0,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("tour_prev_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Previous")
            }
        }
    )
}
