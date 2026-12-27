package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.PickedDocumentPayload
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.ChannelType
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType
import com.example.data.model.UserAccount
import com.example.data.repository.AiDraftResult
import com.example.data.repository.AiProviderAdapter
import com.example.data.repository.AutoReplySimulationAiResult
import com.example.data.repository.AutoReplyTemplateGeneration
import com.example.data.repository.DocumentAnalysisResult
import com.example.data.repository.DocumentQaResult
import com.example.data.repository.ExtractedOrderLineItem
import com.example.data.repository.InboxOrderExtraction
import com.example.data.repository.WebsiteChatAiResult
import com.example.notifications.WhatsAppAutoReplyManager
import com.example.notifications.WhatsAppLiveConfig
import com.example.notifications.WhatsAppLiveReplyLogEntry
import com.example.notifications.WhatsAppWorkspaceSnapshot
import com.example.ui.screens.AutoReplyRulesScreen
import com.example.ui.theme.ReplyPilotTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h900dp")
class WhatsAppAutoReplyRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private val sampleBusiness = Business(
        id = "biz_wa_1",
        ownerId = "owner_1",
        name = "Viko Auto Hub",
        category = "Automobile Spare Parts",
        state = "Lagos",
        currency = "₦",
        address = "14 Ladipo Auto Market, Mushin, Lagos",
        bankName = "GTBank",
        accountName = "Viko Auto Hub Ltd",
        accountNumber = "0123456789",
        defaultDeliveryFeeKobo = 350_000L,
        deliveryAreas = listOf("Ikeja", "Lekki", "Yaba")
    )

    private val sampleProducts = listOf(
        Product(
            id = "p1",
            businessId = "biz_wa_1",
            name = "Toyota Camry Brake Pad",
            sku = "PAD-CAM-01",
            category = "Brakes",
            sellingPriceKobo = 2_850_000L,
            availableQty = 14L,
            lowStockThreshold = 3L
        ),
        Product(
            id = "p2",
            businessId = "biz_wa_1",
            name = "Synthetic Engine Oil 5W30",
            sku = "OIL-5W30",
            category = "Lubricants",
            sellingPriceKobo = 1_450_000L,
            availableQty = 2L,
            lowStockThreshold = 3L
        )
    )

    private val sampleRules = listOf(
        AutoReplyRule(
            id = "r_static",
            businessId = "biz_wa_1",
            ruleName = "Greeting Quick Reply",
            triggerKeywords = listOf("hello", "good morning"),
            matchType = TriggerMatchType.KEYWORDS.name,
            replyMode = AutoReplyMode.GEMINI_DRAFTED_STATIC.name,
            tone = ReplyTone.FRIENDLY.name,
            responseTemplate = "Welcome to Viko Auto Hub! Tell us the part or model you need.",
            enabled = true,
            priority = 1L
        ),
        AutoReplyRule(
            id = "r_dynamic",
            businessId = "biz_wa_1",
            ruleName = "Price & Availability",
            triggerKeywords = listOf("price", "how much", "available"),
            matchType = TriggerMatchType.KEYWORDS.name,
            replyMode = AutoReplyMode.GEMINI_DYNAMIC.name,
            tone = ReplyTone.PROFESSIONAL.name,
            responseTemplate = "Our team can confirm current stock and price right away.",
            enabled = true,
            priority = 2L
        )
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        WhatsAppAutoReplyManager.clearAll(context)
    }

    @Test
    fun config_snapshot_cooldown_and_logs_persist_correctly() {
        WhatsAppAutoReplyManager.saveConfig(
            context,
            WhatsAppLiveConfig(
                enabled = true,
                smartFallbackEnabled = false,
                ignoreGroupChats = false,
                cooldownSeconds = 300,
                customFallbackMessage = "Thanks for texting Viko Auto Hub!"
            )
        )
        val loadedConfig = WhatsAppAutoReplyManager.loadConfig(context)
        assertTrue(loadedConfig.enabled)
        assertFalse(loadedConfig.smartFallbackEnabled)
        assertFalse(loadedConfig.ignoreGroupChats)
        assertEquals(300, loadedConfig.cooldownSeconds)
        assertEquals("Thanks for texting Viko Auto Hub!", loadedConfig.customFallbackMessage)

        WhatsAppAutoReplyManager.saveWorkspaceSnapshot(context, sampleBusiness, sampleProducts, sampleRules, 1_000L)
        val snap = WhatsAppAutoReplyManager.loadWorkspaceSnapshot(context)
        assertNotNull(snap)
        assertEquals("Viko Auto Hub", snap?.business?.name)
        assertEquals(2, snap?.products?.size)
        assertEquals(2, snap?.rules?.size)

        assertFalse(WhatsAppAutoReplyManager.isSenderInCooldown(context, "com.whatsapp:ada", 60, 10_000L))
        WhatsAppAutoReplyManager.markSenderReplied(context, "com.whatsapp:ada", 10_000L)
        assertTrue(WhatsAppAutoReplyManager.isSenderInCooldown(context, "com.whatsapp:ada", 60, 30_000L))
        assertFalse(WhatsAppAutoReplyManager.isSenderInCooldown(context, "com.whatsapp:ada", 60, 80_000L))

        WhatsAppAutoReplyManager.appendLog(
            context,
            WhatsAppLiveReplyLogEntry(
                id = "log_1",
                sender = "Ada",
                incomingMessage = "How much is brake pad?",
                replySent = "Toyota Camry Brake Pad is ₦28,500",
                matchedRuleName = "Offline Catalog",
                replySource = "Offline Catalog",
                packageName = "com.whatsapp",
                dispatchedViaNotification = true,
                timestampMillis = 20_000L
            )
        )
        assertEquals(1, WhatsAppAutoReplyManager.loadLogs(context).size)
        WhatsAppAutoReplyManager.clearLogs(context)
        assertEquals(0, WhatsAppAutoReplyManager.loadLogs(context).size)
    }

    @Test
    fun offline_and_online_reply_resolution_handles_catalog_rules_and_gemini() = runBlocking {
        val snapshot = WhatsAppWorkspaceSnapshot(sampleBusiness, sampleProducts, sampleRules, 1_000L)
        val config = WhatsAppLiveConfig(enabled = true, smartFallbackEnabled = true)

        // 1. Offline catalog lookup quotes exact Naira price & stock
        val catalogReply = WhatsAppAutoReplyManager.resolveReplyForIncomingMessage(
            context = context,
            snapshot = snapshot,
            config = config,
            senderName = "Tunde",
            incomingMessage = "How much is Toyota Camry Brake Pad?",
            isAfterHours = false,
            onlineOverride = false
        )
        assertNotNull(catalogReply)
        assertTrue(catalogReply!!.replyText.contains("Toyota Camry Brake Pad"))
        assertTrue(catalogReply.replyText.contains("28,500"))
        assertEquals("Offline Catalog", catalogReply.replySource)
        assertFalse(catalogReply.usedGemini)

        // 2. Offline delivery & bank queries use store snapshot details
        val bankReply = WhatsAppAutoReplyManager.resolveReplyForIncomingMessage(
            context = context,
            snapshot = snapshot,
            config = config,
            senderName = "Tunde",
            incomingMessage = "Send your bank account number for transfer",
            isAfterHours = false,
            onlineOverride = false
        )
        assertNotNull(bankReply)
        assertTrue(bankReply!!.replyText.contains("GTBank"))
        assertTrue(bankReply.replyText.contains("0123456789"))

        // 3. Static template rule replies immediately without Gemini
        val staticReply = WhatsAppAutoReplyManager.resolveReplyForIncomingMessage(
            context = context,
            snapshot = snapshot,
            config = config,
            senderName = "Ngozi",
            incomingMessage = "Good morning",
            isAfterHours = false,
            onlineOverride = true,
            aiProvider = FakeAiProviderAdapter(reply = "Should not be called")
        )
        assertNotNull(staticReply)
        assertEquals("Rule Template", staticReply!!.replySource)
        assertTrue(staticReply.replyText.contains("Welcome to Viko Auto Hub"))

        // 4. Online dynamic reply uses Gemini AI provider
        val onlineAiReply = WhatsAppAutoReplyManager.resolveReplyForIncomingMessage(
            context = context,
            snapshot = snapshot,
            config = config,
            senderName = "Ngozi",
            incomingMessage = "What is the price of Synthetic Engine Oil?",
            isAfterHours = false,
            onlineOverride = true,
            aiProvider = FakeAiProviderAdapter(reply = "Hi Ngozi! Synthetic Engine Oil 5W30 is ₦14,500 and only 2 units remain.")
        )
        assertNotNull(onlineAiReply)
        assertTrue(onlineAiReply!!.usedGemini)
        assertEquals("Gemini AI", onlineAiReply.replySource)
        assertTrue(onlineAiReply.replyText.contains("14,500"))

        // 5. Smart fallback disabled ignores unmatched general message
        val noFallback = WhatsAppAutoReplyManager.resolveReplyForIncomingMessage(
            context = context,
            snapshot = snapshot,
            config = config.copy(smartFallbackEnabled = false),
            senderName = "Ngozi",
            incomingMessage = "Random unrelated chatter",
            isAfterHours = false,
            onlineOverride = false
        )
        assertNull(noFallback)
    }

    @Test
    fun auto_reply_rules_screen_saves_live_responder_config_and_clears_logs() {
        var openedSettingsCount = 0
        WhatsAppAutoReplyManager.appendLog(
            context,
            WhatsAppLiveReplyLogEntry(
                id = "ui_log_1",
                sender = "Kemi",
                incomingMessage = "Are you open?",
                replySent = "Yes, 8am - 6pm WAT",
                matchedRuleName = "Offline Store Info",
                replySource = "Offline Store Info",
                packageName = "com.whatsapp",
                dispatchedViaNotification = false,
                timestampMillis = System.currentTimeMillis()
            )
        )

        composeRule.setContent {
            ReplyPilotTheme {
                AutoReplyRulesScreen(
                    business = sampleBusiness,
                    userAccount = UserAccount(fullName = "Viko", aiCreditsLimit = 50L, aiCreditsUsed = 2L),
                    rules = sampleRules,
                    isSaving = false,
                    ruleAiDraftState = null,
                    ruleSimulationState = null,
                    isExpanded = true,
                    onSaveRule = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onInstallPreset = {},
                    onToggleRule = { _, _ -> },
                    onDeleteRule = {},
                    onGenerateTemplateWithGemini = { _, _, _, _, _ -> },
                    onClearAiDraftState = {},
                    onTestIncomingMessage = { _, _, _ -> },
                    onClearSimulationState = {},
                    onLogSimulationToInbox = {},
                    onOpenSettings = { openedSettingsCount++ },
                    onOpenPricing = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_whatsapp_auto_reply_card").assertIsDisplayed()
        composeRule.onNodeWithTag("live_wa_cloud_settings_button").performScrollTo().performClick()
        assertEquals(1, openedSettingsCount)

        composeRule.onNodeWithTag("live_wa_enable_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("live_wa_cooldown_300").performScrollTo().performClick()
        composeRule.onNodeWithTag("live_wa_fallback_message_input").performScrollTo()
            .performTextInput("Hello! We received your WhatsApp message.")
        composeRule.onNodeWithTag("live_wa_save_config_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("live_wa_feedback_banner").performScrollTo().assertIsDisplayed()
        val saved = WhatsAppAutoReplyManager.loadConfig(context)
        assertTrue(saved.enabled)
        assertEquals(300, saved.cooldownSeconds)
        assertEquals("Hello! We received your WhatsApp message.", saved.customFallbackMessage)

        composeRule.onNodeWithText("Kemi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("live_wa_clear_logs_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_wa_empty_logs_text").performScrollTo().assertIsDisplayed()
    }

    private class FakeAiProviderAdapter(private val reply: String) : AiProviderAdapter {
        override suspend fun generateSalesReply(
            business: Business,
            products: List<Product>,
            customerName: String?,
            conversationText: String,
            additionalContext: String?,
            channel: ChannelType,
            tone: ReplyTone
        ) = AiDraftResult(reply, BuyingIntent.READY_TO_BUY, "Test", "fake-gemini")

        override suspend fun generateBusinessReport(business: Business, metricsSummary: String) = "Report"

        override suspend fun generateFollowUpDraft(business: Business, customerName: String, reason: String, tone: ReplyTone) =
            "Follow up"

        override suspend fun generateAutoReplyTemplate(
            business: Business,
            products: List<Product>,
            ruleName: String,
            triggerKeywords: List<String>,
            matchType: TriggerMatchType,
            tone: ReplyTone,
            aiInstruction: String?
        ) = AutoReplyTemplateGeneration("Template", triggerKeywords, "fake-gemini")

        override suspend fun generateDynamicAutoReply(
            business: Business,
            products: List<Product>,
            rule: AutoReplyRule,
            incomingMessage: String,
            customerName: String?
        ) = AutoReplySimulationAiResult(reply, BuyingIntent.READY_TO_BUY, "fake-gemini")

        override suspend fun generateWebsiteChatReply(
            business: Business,
            products: List<Product>,
            visitorName: String,
            currentPage: String,
            cartSummary: String?,
            conversationHistory: String,
            incomingMessage: String
        ) = WebsiteChatAiResult(reply, false, "", BuyingIntent.ASKING_QUESTIONS, "fake-gemini")

        override suspend fun analyzeDocument(
            business: Business,
            payload: PickedDocumentPayload,
            customFocus: String?
        ) = DocumentAnalysisResult("Doc", "PDF", "Summary", emptyList(), emptyList(), "Action", "", "fake-gemini")

        override suspend fun askDocumentQuestion(
            business: Business,
            payload: PickedDocumentPayload?,
            cachedContextText: String?,
            fileName: String,
            question: String,
            priorQa: List<Pair<String, String>>
        ) = DocumentQaResult("Answer", "fake-gemini")

        override suspend fun generateBroadcastCampaignCopy(
            business: Business,
            products: List<Product>,
            campaignName: String,
            targetTag: String,
            discountLabel: String,
            promoCode: String?,
            featuredProductName: String?,
            expiryDateIso: String?,
            tone: ReplyTone
        ) = com.example.data.repository.BroadcastCampaignCopyGeneration(
            suggestedMessage = "Hi {{first_name}}, enjoy {{discount}} at ${business.name} with code {{code}} until {{expiry}}. Reply STOP to opt out.",
            suggestedDiscountLabel = discountLabel.ifBlank { "15% OFF" },
            suggestedPromoCode = promoCode?.takeIf { it.isNotBlank() } ?: "VIP15",
            modelUsed = "fake-gemini"
        )

        override suspend fun extractOrderFromConversation(
            business: Business,
            products: List<Product>,
            customerName: String,
            customerPhone: String?,
            conversationTranscript: String
        ): InboxOrderExtraction {
            val first = products.firstOrNull()
            return InboxOrderExtraction(
                customerName = customerName,
                customerPhone = customerPhone.orEmpty(),
                lineItems = if (first != null) {
                    listOf(
                        ExtractedOrderLineItem(
                            productId = first.id,
                            productName = first.name,
                            quantity = 1L,
                            unitPriceKobo = first.sellingPriceKobo,
                            costPriceKobo = first.costPriceKobo
                        )
                    )
                } else emptyList(),
                suggestedDiscountKobo = 0L,
                deliveryFeeKobo = business.defaultDeliveryFeeKobo ?: 0L,
                deliveryAddress = "",
                deliveryState = business.state ?: "Lagos",
                paymentMethod = com.example.data.model.PaymentMethod.ONLINE_GATEWAY,
                notes = "",
                confidenceSummary = "Matched ${first?.name ?: "order"} from chat.",
                modelUsed = "fake-gemini"
            )
        }
    }
}
