package com.example

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.core.BroadcastCampaignEngine
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.repository.BroadcastCampaignCopyGeneration
import com.example.ui.screens.BroadcastCampaignsScreen
import com.example.ui.theme.ReplyPilotTheme
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BroadcastCampaignRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleBusiness() = Business(
        id = "biz_1",
        ownerId = "owner_1",
        memberUids = listOf("owner_1"),
        name = "MTC Auto Spares",
        category = "Automobile Spare Parts",
        currency = "₦",
        state = "Lagos"
    )

    private fun sampleCustomers(): List<Customer> = listOf(
        Customer(
            id = "c1",
            businessId = "biz_1",
            ownerId = "owner_1",
            memberUids = listOf("owner_1"),
            name = "Chidi Okafor",
            phone = "08031234567",
            whatsappContact = "+234 803 123 4567",
            tags = listOf("VIP", "Repeat Buyer"),
            totalSpentKobo = 25000000L
        ),
        Customer(
            id = "c2",
            businessId = "biz_1",
            ownerId = "owner_1",
            memberUids = listOf("owner_1"),
            name = "Amaka Nwosu",
            phone = "08095551122",
            tags = listOf("VIP", "Lekki"),
            totalSpentKobo = 14000000L
        ),
        Customer(
            id = "c3",
            businessId = "biz_1",
            ownerId = "owner_1",
            memberUids = listOf("owner_1"),
            name = "Tunde Balogun",
            phone = "08120009988",
            tags = listOf("Wholesale"),
            totalSpentKobo = 8000000L
        ),
        Customer(
            id = "c4",
            businessId = "biz_1",
            ownerId = "owner_1",
            memberUids = listOf("owner_1"),
            name = "Invalid Phone VIP",
            phone = "123",
            tags = listOf("VIP"),
            totalSpentKobo = 100000L
        )
    )

    @Test
    fun broadcastEngine_segmentsByTag_normalizesNumbers_andPersonalizesMessage() {
        val customers = sampleCustomers()
        val summaries = BroadcastCampaignEngine.collectAvailableTagSummaries(customers)
        val vipSummary = summaries.firstOrNull { it.tagKey.equals("VIP", ignoreCase = true) }
        assertNotNull(vipSummary)
        assertEquals(3, vipSummary!!.matchingCount)
        assertEquals(2, vipSummary.validWhatsAppCount)

        assertEquals("2348031234567", BroadcastCampaignEngine.normalizeWhatsAppDigits("0803 123-4567"))
        assertEquals("2348095551122", BroadcastCampaignEngine.normalizeWhatsAppDigits("+2348095551122"))
        assertNull(BroadcastCampaignEngine.normalizeWhatsAppDigits("123"))

        val campaign = BroadcastCampaign(
            id = "camp_1",
            businessId = "biz_1",
            campaignName = "VIP Weekend Promo",
            targetTag = "VIP",
            discountLabel = "20% OFF",
            promoCode = "VIP20",
            expiryDateIso = "2026-12-31",
            featuredProductName = "Camry Brake Pads",
            messageTemplate = "Hi {{first_name}}, enjoy {{discount}} on {{product}} at {{store}} with code {{code}} until {{expiry}}!"
        )
        val queue = BroadcastCampaignEngine.buildDispatchQueue(campaign, sampleBusiness(), customers)
        assertEquals(2, queue.size)
        assertEquals("Chidi Okafor", queue[0].customer.name)
        assertTrue(queue[0].renderedMessage.contains("Hi Chidi, enjoy 20% OFF on Camry Brake Pads at MTC Auto Spares with code VIP20 until 2026-12-31!"))
        assertTrue(queue[0].renderedMessage.contains("Reply STOP to opt out"))
        assertTrue(queue[0].whatsappUrl.startsWith("https://wa.me/2348031234567?text="))

        // Excluding already dispatched customer shrinks queue
        val afterFirst = BroadcastCampaignEngine.buildDispatchQueue(
            campaign.copy(dispatchedCustomerIds = listOf("c1")),
            sampleBusiness(),
            customers
        )
        assertEquals(1, afterFirst.size)
        assertEquals("Amaka Nwosu", afterFirst[0].customer.name)
    }

    @Test
    fun broadcastEngine_scheduleDueAndRecurringCalculationsWork() {
        val now = 1_700_000_000_000L
        val dueCampaign = BroadcastCampaign(
            id = "camp_due",
            status = BroadcastCampaignStatus.SCHEDULED.name,
            scheduleMode = BroadcastScheduleMode.WEEKLY_AUTO.name,
            scheduledAtMillis = now - 5_000L
        )
        val futureCampaign = dueCampaign.copy(id = "camp_future", scheduledAtMillis = now + 60_000L)
        val pausedCampaign = dueCampaign.copy(id = "camp_paused", status = BroadcastCampaignStatus.PAUSED.name)

        assertTrue(BroadcastCampaignEngine.isCampaignDue(dueCampaign, now))
        assertFalse(BroadcastCampaignEngine.isCampaignDue(futureCampaign, now))
        assertFalse(BroadcastCampaignEngine.isCampaignDue(pausedCampaign, now))

        val nextWeekly = BroadcastCampaignEngine.computeNextRecurringMillis(BroadcastScheduleMode.WEEKLY_AUTO, now)
        assertEquals(now + 7L * 24L * 60L * 60L * 1000L, nextWeekly)
        assertNull(BroadcastCampaignEngine.computeNextRecurringMillis(BroadcastScheduleMode.MANUAL_QUEUE, now))
    }

    @Test
    fun broadcastScreen_createWithGeminiAndAdvanceQueueThroughTaggedCustomers() {
        val biz = sampleBusiness()
        val customers = sampleCustomers()
        val products = listOf(Product(id = "p1", name = "Camry Brake Pads", sku = "BP-1", category = "Brakes", sellingPriceKobo = 2850000L))
        val campaignsState = mutableStateListOf<BroadcastCampaign>()
        val aiDraftState = mutableStateOf<UiState<BroadcastCampaignCopyGeneration>?>(null)

        composeRule.setContent {
            ReplyPilotTheme {
                BroadcastCampaignsScreen(
                    business = biz,
                    campaigns = campaignsState.toList(),
                    customers = customers,
                    products = products,
                    aiDraftState = aiDraftState.value,
                    isExpanded = false,
                    onSaveCampaign = { id, name, tag, discount, code, expiry, prod, template, tone, sched, schedMillis, autoLog ->
                        campaignsState.add(
                            BroadcastCampaign(
                                id = id ?: "camp_${campaignsState.size + 1}",
                                businessId = biz.id,
                                ownerId = biz.ownerId,
                                memberUids = biz.memberUids,
                                campaignName = name,
                                targetTag = tag,
                                discountLabel = discount,
                                promoCode = code,
                                expiryDateIso = expiry,
                                featuredProductName = prod,
                                messageTemplate = template,
                                tone = tone.name,
                                scheduleMode = sched.name,
                                status = BroadcastCampaignStatus.READY.name,
                                scheduledAtMillis = schedMillis,
                                targetCount = BroadcastCampaignEngine.countEligibleWhatsAppRecipients(customers, tag).toLong(),
                                autoLogToInbox = autoLog
                            )
                        )
                    },
                    onInstallPreset = {},
                    onGenerateCopyWithGemini = { _, _, discount, code, _, _, _ ->
                        aiDraftState.value = UiState.Success(
                            BroadcastCampaignCopyGeneration(
                                suggestedMessage = "Hey {{first_name}}! Grab {{discount}} today with code {{code}} before {{expiry}}. Reply STOP to opt out.",
                                suggestedDiscountLabel = discount.ifBlank { "15% OFF" },
                                suggestedPromoCode = code ?: "VIP15",
                                modelUsed = "fake-gemini"
                            )
                        )
                    },
                    onClearAiDraftState = { aiDraftState.value = null },
                    onRecordRecipientSent = { campaign, recipient ->
                        val idx = campaignsState.indexOfFirst { it.id == campaign.id }
                        if (idx >= 0) {
                            val updatedIds = (campaign.dispatchedCustomerIds + recipient.customer.id).distinct()
                            val remaining = BroadcastCampaignEngine.buildDispatchQueue(
                                campaign.copy(dispatchedCustomerIds = updatedIds),
                                biz,
                                customers
                            )
                            campaignsState[idx] = campaign.copy(
                                dispatchedCustomerIds = updatedIds,
                                sentCount = campaign.sentCount + 1L,
                                status = if (remaining.isEmpty()) BroadcastCampaignStatus.COMPLETED.name else BroadcastCampaignStatus.IN_PROGRESS.name
                            )
                        }
                    },
                    onRecordRecipientSkipped = { campaign, recipient, optOut ->
                        val idx = campaignsState.indexOfFirst { it.id == campaign.id }
                        if (idx >= 0) {
                            val updatedIds = (campaign.dispatchedCustomerIds + recipient.customer.id).distinct()
                            val updatedOptOut = if (optOut) (campaign.optedOutCustomerIds + recipient.customer.id).distinct() else campaign.optedOutCustomerIds
                            val remaining = BroadcastCampaignEngine.buildDispatchQueue(
                                campaign.copy(dispatchedCustomerIds = updatedIds, optedOutCustomerIds = updatedOptOut),
                                biz,
                                customers
                            )
                            campaignsState[idx] = campaign.copy(
                                dispatchedCustomerIds = updatedIds,
                                optedOutCustomerIds = updatedOptOut,
                                skippedCount = campaign.skippedCount + 1L,
                                status = if (remaining.isEmpty()) BroadcastCampaignStatus.COMPLETED.name else BroadcastCampaignStatus.IN_PROGRESS.name
                            )
                        }
                    },
                    onTogglePause = {},
                    onResetQueue = {},
                    onDeleteCampaign = {},
                    onOpenCustomers = {},
                    onOpenSettings = {}
                )
            }
        }

        // Header CTA is always visible at the top of LazyColumn
        composeRule.onNodeWithText("New Broadcast").performClick()
        composeRule.waitForIdle()

        // Fill campaign details & trigger Gemini draft
        composeRule.onNodeWithTag("broadcast_name_input").performTextInput("VIP Flash Sale")
        composeRule.onNodeWithTag("broadcast_tag_chip_vip").performClick()
        composeRule.onNodeWithTag("broadcast_generate_ai_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("broadcast_save_button").performClick()
        composeRule.waitForIdle()

        // Verify campaign card created with 2 queued VIP recipients -> scroll & launch queue
        composeRule.onNodeWithTag("broadcast_list").performScrollToNode(hasTestTag("broadcast_card_camp_1"))
        composeRule.onNodeWithTag("broadcast_launch_camp_1").performScrollTo().performClick()
        composeRule.waitForIdle()

        // First recipient is Chidi Okafor -> skip him to test opt-out/skip queue progression
        composeRule.onNodeWithText("Chidi Okafor").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("broadcast_skip_recipient_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Second recipient is Amaka Nwosu -> mark opted out
        composeRule.onNodeWithText("Amaka Nwosu").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("broadcast_optout_recipient_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Queue completed
        composeRule.onNodeWithText("Broadcast Batch Complete").performScrollTo().assertIsDisplayed()
        assertEquals(BroadcastCampaignStatus.COMPLETED.name, campaignsState[0].status)
        assertEquals(2L, campaignsState[0].skippedCount)
        assertEquals(listOf("c2"), campaignsState[0].optedOutCustomerIds)
    }
}
