package com.example

import com.example.core.AutoReplyMatcher
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.NigerianGeo
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.Conversation
import com.example.data.model.DeliveryRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpStatus
import com.example.data.model.HandoverState
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.StaffRole
import com.example.data.model.StockAvailability
import com.example.data.model.TriggerMatchType
import com.example.ui.navigation.NavSection
import com.example.ui.navigation.PrimaryNavDestinations
import com.example.ui.navigation.Routes
import com.example.ui.navigation.canAccessRoute
import com.example.ui.screens.computeProfitSummary
import com.example.ui.screens.countWorkspaceAlerts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun naira_formatting_and_kobo_parsing_are_accurate() {
        assertEquals("₦18,500", CurrencyFormat.formatNaira(1_850_000L))
        assertEquals(2_550_000L, CurrencyFormat.parseNairaInputToKobo("₦25,500"))
        assertEquals("25500", CurrencyFormat.koboToEditableNaira(2_550_000L))
    }

    @Test
    fun nigerian_phone_normalization_handles_local_and_international_formats() {
        assertEquals("+2348031234567", NigerianGeo.normalizeNigerianPhone("0803 123 4567"))
        assertEquals("+2348031234567", NigerianGeo.normalizeNigerianPhone("2348031234567"))
        assertEquals("+2348031234567", NigerianGeo.normalizeNigerianPhone("+2348031234567"))
    }

    @Test
    fun product_availability_categorizes_without_exposing_counts() {
        val inStock = Product(name = "Brake Pad", availableQty = 10, lowStockThreshold = 3)
        val fewLeft = Product(name = "Oil Filter", availableQty = 3, lowStockThreshold = 3)
        val out = Product(name = "Spark Plug", availableQty = 0, lowStockThreshold = 3)

        assertEquals(StockAvailability.IN_STOCK, inStock.availability())
        assertEquals(StockAvailability.FEW_LEFT, fewLeft.availability())
        assertEquals(StockAvailability.OUT_OF_STOCK, out.availability())
    }

    @Test
    fun delivery_record_flags_overdue_remittance_after_24_hours() {
        val now = 1_750_000_000_000L
        val overdue = DeliveryRecord(
            outstandingRiderBalanceKobo = 500_000L,
            collectedAtMillis = now - 25L * 60L * 60L * 1000L
        )
        val recent = DeliveryRecord(
            outstandingRiderBalanceKobo = 500_000L,
            collectedAtMillis = now - 2L * 60L * 60L * 1000L
        )
        assertTrue(overdue.isOverdueRemittance(now))
        assertFalse(recent.isOverdueRemittance(now))
    }

    @Test
    fun auto_reply_matcher_respects_priority_modes_and_after_hours() {
        val lowPriority = AutoReplyRule(
            id = "r2",
            ruleName = "General Price",
            triggerKeywords = listOf("price"),
            matchType = TriggerMatchType.KEYWORDS.name,
            priority = 20L,
            enabled = true
        )
        val highPriorityExact = AutoReplyRule(
            id = "r1",
            ruleName = "Morning Greeting",
            triggerKeywords = listOf("good morning"),
            matchType = TriggerMatchType.EXACT_PHRASE.name,
            priority = 1L,
            enabled = true
        )
        val allKeywordsRule = AutoReplyRule(
            id = "r3",
            ruleName = "Camry Lekki Combo",
            triggerKeywords = listOf("camry", "lekki"),
            matchType = TriggerMatchType.ALL_KEYWORDS.name,
            priority = 5L,
            enabled = true
        )
        val afterHoursRule = AutoReplyRule(
            id = "r4",
            ruleName = "After Hours",
            triggerKeywords = listOf("open"),
            matchType = TriggerMatchType.KEYWORDS.name,
            onlyAfterHours = true,
            priority = 2L,
            enabled = true
        )
        val disabledRule = AutoReplyRule(
            id = "r5",
            ruleName = "Disabled Rule",
            triggerKeywords = listOf("discount"),
            matchType = TriggerMatchType.KEYWORDS.name,
            priority = 1L,
            enabled = false
        )

        val rules = listOf(lowPriority, highPriorityExact, allKeywordsRule, afterHoursRule, disabledRule)

        val exactHit = AutoReplyMatcher.findBestMatch("Good morning!", rules)
        assertNotNull(exactHit)
        assertEquals("r1", exactHit!!.rule.id)

        val comboHit = AutoReplyMatcher.findBestMatch("Do you have Camry brake pad price for Lekki?", rules)
        assertNotNull(comboHit)
        assertEquals("r3", comboHit!!.rule.id)

        assertNull(AutoReplyMatcher.findBestMatch("Are you open now?", rules, simulateAfterHours = false))
        val nightHit = AutoReplyMatcher.findBestMatch("Are you open now?", rules, simulateAfterHours = true)
        assertNotNull(nightHit)
        assertEquals("r4", nightHit!!.rule.id)

        assertNull(AutoReplyMatcher.findBestMatch("Can I get a discount?", rules))
    }

    @Test
    fun staff_role_permissions_and_consolidated_sections_are_enforced() {
        assertEquals(6, NavSection.entries.size)
        assertEquals(23, PrimaryNavDestinations.size)

        // OWNER accesses every destination including merged CRM routes
        PrimaryNavDestinations.forEach { dest ->
            assertTrue("Owner should access ${dest.route}", StaffRole.OWNER.canAccessRoute(dest.route))
        }
        assertTrue(StaffRole.OWNER.canAccessRoute(Routes.LEADS))
        assertTrue(StaffRole.OWNER.canAccessRoute(Routes.FOLLOW_UPS))
        StaffRole.entries.forEach { role ->
            assertTrue("All roles should access Privacy & Legal", role.canAccessRoute(Routes.LEGAL_PRIVACY))
        }

        // SALES_REP accesses Core Ops, Customer Mgmt, Orders, Team & Leave, but not Profit Tracker, Rider Tracking or Settings
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.INBOX))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.WEBSITE_CHAT))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.BROADCASTS))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.ORDER_RECOVERY))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.BOOKINGS))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.ORDERS))
        assertTrue(StaffRole.SALES_REP.canAccessRoute(Routes.STAFF_LEAVE))
        assertFalse(StaffRole.SALES_REP.canAccessRoute(Routes.RIDER_TRACKING))
        assertFalse(StaffRole.SALES_REP.canAccessRoute(Routes.PROFIT_TRACKER))
        assertFalse(StaffRole.SALES_REP.canAccessRoute(Routes.SETTINGS))

        // ACCOUNTANT accesses Analytics, Profit Tracker, Rider Ledger & Rider Tracking, Settings, but not Inbox or Stock
        assertTrue(StaffRole.ACCOUNTANT.canAccessRoute(Routes.ANALYTICS))
        assertTrue(StaffRole.ACCOUNTANT.canAccessRoute(Routes.PROFIT_TRACKER))
        assertTrue(StaffRole.ACCOUNTANT.canAccessRoute(Routes.RIDER_LEDGER))
        assertTrue(StaffRole.ACCOUNTANT.canAccessRoute(Routes.RIDER_TRACKING))
        assertFalse(StaffRole.ACCOUNTANT.canAccessRoute(Routes.INBOX))
        assertFalse(StaffRole.ACCOUNTANT.canAccessRoute(Routes.STOCK))

        // DELIVERY_MANAGER accesses Orders, Rider Ledger, and Rider Tracking
        assertTrue(StaffRole.DELIVERY_MANAGER.canAccessRoute(Routes.RIDER_TRACKING))
        assertTrue(StaffRole.DELIVERY_MANAGER.canAccessRoute(Routes.RIDER_LEDGER))
    }

    @Test
    fun compute_profit_summary_excludes_cancelled_orders_and_deducts_all_costs() {
        val lineItem = OrderLineItem(
            productId = "p1",
            productName = "Brake Pad",
            quantity = 2L,
            unitPriceKobo = 1_000_000L, // ₦10,000 each
            costPriceKobo = 600_000L    // ₦6,000 cost -> ₦12,000 COGS for 2
        )
        val completedOrder = Order(
            id = "o1",
            orderStatus = OrderStatus.COMPLETED.name,
            totalKobo = 2_000_000L,      // ₦20,000 revenue
            amountPaidKobo = 2_000_000L,
            outstandingKobo = 0L,
            deliveryExpenseKobo = 150_000L, // ₦1,500 rider cost
            items = listOf(lineItem.toMap())
        )
        val cancelledOrder = Order(
            id = "o2",
            orderStatus = OrderStatus.CANCELLED.name,
            totalKobo = 5_000_000L,
            amountPaidKobo = 0L,
            outstandingKobo = 5_000_000L,
            deliveryExpenseKobo = 200_000L,
            items = listOf(lineItem.toMap())
        )
        val expenses = listOf(
            BusinessExpense(
                id = "e1",
                title = "Packaging bags",
                category = ExpenseCategory.PACKAGING_SUPPLIES.name,
                amountKobo = 200_000L // ₦2,000 operating cost
            )
        )

        val summary = computeProfitSummary(listOf(completedOrder, cancelledOrder), expenses)
        assertEquals(2_000_000L, summary.grossSalesKobo)
        assertEquals(1_200_000L, summary.productCogsKobo)
        assertEquals(150_000L, summary.deliveryExpenseKobo)
        assertEquals(200_000L, summary.operatingExpenseKobo)
        assertEquals(800_000L, summary.grossMarginKobo)
        // Net Profit = 2,000,000 - 1,200,000 - 150,000 - 200,000 = 450,000 kobo (₦4,500)
        assertEquals(450_000L, summary.netProfitKobo)
        assertEquals(23, summary.profitMarginPct)
    }

    @Test
    fun count_workspace_alerts_respects_preferences_and_live_operational_signals() {
        val bizAllOn = Business(id = "b1", name = "MTC")
        val lowProduct = Product(id = "p1", name = "Oil", availableQty = 1L, lowStockThreshold = 3L)
        val unpaidOrder = Order(id = "o1", orderStatus = OrderStatus.CONFIRMED.name, outstandingKobo = 100_000L)
        val dueFollowUp = FollowUp(id = "f1", customerName = "Ada", title = "Call", dueDateIso = DateFormatters.todayIso(), status = FollowUpStatus.PENDING.name)
        val handoverConv = Conversation(id = "c1", customerName = "Chinedu", handoverState = HandoverState.HANDOVER_REQUESTED.name)
        val pendingLeave = LeaveRequest(id = "l1", staffId = "s1", staffName = "Amaka", status = LeaveStatus.PENDING.name)

        val countOn = countWorkspaceAlerts(
            business = bizAllOn,
            products = listOf(lowProduct),
            orders = listOf(unpaidOrder),
            followUps = listOf(dueFollowUp),
            conversations = listOf(handoverConv),
            deliveries = emptyList(),
            leaveRequests = listOf(pendingLeave)
        )
        assertEquals(5, countOn)

        val bizMuted = bizAllOn.copy(
            notifyLowStock = false,
            notifyOverduePayments = false,
            notifyFollowups = false,
            notifyNewEnquiries = false
        )
        val countMuted = countWorkspaceAlerts(
            business = bizMuted,
            products = listOf(lowProduct),
            orders = listOf(unpaidOrder),
            followUps = listOf(dueFollowUp),
            conversations = listOf(handoverConv),
            deliveries = emptyList(),
            leaveRequests = listOf(pendingLeave)
        )
        // Only pendingLeave remains (1)
        assertEquals(1, countMuted)
    }

    @Test
    fun website_chat_handover_policy_detects_keywords_vip_carts_and_paused_bot() {
        val biz = Business(
            id = "b_web",
            name = "MTC Auto Spares",
            currency = "₦",
            widgetAutoChatbotEnabled = true,
            widgetHandoverKeywords = listOf("agent", "refund", "human"),
            widgetHighValueThresholdKobo = 5_000_000L
        )

        val keywordEval = com.example.core.WebsiteChatEngine.evaluateHandoverPolicy(
            business = biz,
            message = "Please connect me to a human agent right now"
        )
        assertTrue(keywordEval.shouldHandover)
        assertEquals(HandoverState.HANDOVER_REQUESTED, keywordEval.targetState)
        assertTrue(keywordEval.matchedTriggers.contains("agent"))

        val vipEval = com.example.core.WebsiteChatEngine.evaluateHandoverPolicy(
            business = biz,
            message = "Can I get a wholesale discount for this cart?",
            cartValueKobo = 6_500_000L
        )
        assertTrue(vipEval.shouldHandover)
        assertTrue(vipEval.matchedTriggers.contains("wholesale"))

        val normalEval = com.example.core.WebsiteChatEngine.evaluateHandoverPolicy(
            business = biz,
            message = "Do you have oil filters for Corolla?",
            cartValueKobo = 1_200_000L
        )
        assertFalse(normalEval.shouldHandover)
        assertEquals(HandoverState.AI_ASSISTED, normalEval.targetState)

        val pausedEval = com.example.core.WebsiteChatEngine.evaluateHandoverPolicy(
            business = biz.copy(widgetAutoChatbotEnabled = false),
            message = "Hello!"
        )
        assertTrue(pausedEval.shouldHandover)
        assertEquals(HandoverState.HANDOVER_REQUESTED, pausedEval.targetState)
    }

    @Test
    fun website_chat_pick_balanced_staff_respects_availability_and_workload() {
        val onLeave = com.example.data.model.StaffMember(
            id = "s1",
            name = "Amaka Leave",
            availability = com.example.data.model.StaffAvailability.ON_LEAVE.name,
            activeWorkload = 0L
        )
        val busyStaff = com.example.data.model.StaffMember(
            id = "s2",
            name = "Tunde Busy",
            availability = com.example.data.model.StaffAvailability.AVAILABLE.name,
            activeWorkload = 2L
        )
        val lightStaff = com.example.data.model.StaffMember(
            id = "s3",
            name = "Bola Light",
            availability = com.example.data.model.StaffAvailability.AVAILABLE.name,
            activeWorkload = 1L
        )
        val openConv = Conversation(
            id = "c1",
            assignedStaffId = "s2",
            handoverState = HandoverState.HUMAN_ACTIVE.name
        )

        val picked = com.example.core.WebsiteChatEngine.pickBalancedStaffAssignee(
            staffMembers = listOf(onLeave, busyStaff, lightStaff),
            conversations = listOf(openConv)
        )
        assertEquals("s3", picked?.id)
    }

    @Test
    fun website_chat_embed_snippet_includes_styling_attributes() {
        val biz = Business(
            id = "biz_xyz12345",
            name = "Lagos Gadgets",
            widgetKey = "rp_live_custom01",
            widgetPrimaryHex = "#1D4ED8",
            widgetPosition = com.example.data.model.WidgetPosition.BOTTOM_LEFT.name,
            widgetThemeStyle = com.example.data.model.WidgetThemeStyle.DARK.name,
            widgetTitle = "Lagos Gadgets Concierge",
            widgetLauncherLabel = "Ask Sales",
            widgetShowBranding = false
        )

        val snippet = com.example.core.WebsiteChatEngine.buildEmbedSnippet(biz)
        assertTrue(snippet.contains("data-key=\"rp_live_custom01\""))
        assertTrue(snippet.contains("data-color=\"#1D4ED8\""))
        assertTrue(snippet.contains("data-position=\"bottom-left\""))
        assertTrue(snippet.contains("data-theme=\"dark\""))
        assertTrue(snippet.contains("data-title=\"Lagos Gadgets Concierge\""))
        assertTrue(snippet.contains("data-launcher=\"Ask Sales\""))
        assertTrue(snippet.contains("data-branding=\"false\""))
    }

    @Test
    fun website_chat_visitor_analytics_computes_bounce_rates_and_funnel() {
        val activeBrowser = com.example.data.model.WebsiteVisitor(
            id = "v1",
            visitorName = "Chuka",
            currentPage = "/checkout",
            referrerSource = "Google Search",
            deviceType = "Android Chrome",
            pageViews = 4L,
            sessionMinutes = 6L,
            cartItemsCount = 1L,
            cartValueKobo = 2_500_000L,
            status = com.example.data.model.VisitorStatus.BROWSING.name
        )
        val convertedVisitor = com.example.data.model.WebsiteVisitor(
            id = "v2",
            visitorName = "Tunde",
            currentPage = "/orders/1001",
            referrerSource = "Instagram Bio",
            deviceType = "Mobile Safari",
            pageViews = 7L,
            sessionMinutes = 10L,
            cartItemsCount = 2L,
            cartValueKobo = 5_000_000L,
            status = com.example.data.model.VisitorStatus.CONVERTED.name,
            bounced = false
        )
        val bouncedVisitor = com.example.data.model.WebsiteVisitor(
            id = "v3",
            visitorName = "Guest #1",
            currentPage = "/catalog",
            referrerSource = "TikTok Bio",
            deviceType = "Mobile Safari",
            pageViews = 1L,
            sessionMinutes = 0L,
            cartItemsCount = 0L,
            cartValueKobo = 0L,
            status = com.example.data.model.VisitorStatus.IDLE.name,
            bounced = true
        )
        val chattingVisitor = com.example.data.model.WebsiteVisitor(
            id = "v4",
            visitorName = "Kemi",
            currentPage = "/checkout",
            referrerSource = "Instagram Bio",
            deviceType = "Desktop Chrome",
            pageViews = 3L,
            sessionMinutes = 4L,
            cartItemsCount = 0L,
            cartValueKobo = 0L,
            status = com.example.data.model.VisitorStatus.CHATTING.name
        )
        val webThreads = listOf(
            Conversation(id = "c1", handoverState = HandoverState.RESOLVED.name),
            Conversation(id = "c2", handoverState = HandoverState.AI_ASSISTED.name)
        )

        val summary = com.example.core.WebsiteChatEngine.computeVisitorAnalytics(
            visitors = listOf(activeBrowser, convertedVisitor, bouncedVisitor, chattingVisitor),
            webConversations = webThreads
        )

        assertEquals(4, summary.totalVisitors)
        assertEquals(2, summary.activeSessionsCount) // BROWSING + CHATTING
        assertEquals(1, summary.bouncedCount)
        assertEquals(25, summary.bounceRatePct) // 1 / 4 = 25%
        assertEquals(1, summary.convertedCount)
        assertEquals(25, summary.overallConversionRatePct)
        assertEquals(7_500_000L, summary.totalCartValueKobo)
        assertEquals(2, summary.cartEngagementCount)

        // Funnel: 4 total -> 3 multi-page -> 3 chat/cart intent -> 1 converted
        assertEquals(4, summary.funnelStages.size)
        assertEquals(4, summary.funnelStages[0].count)
        assertEquals(3, summary.funnelStages[1].count)
        assertEquals(3, summary.funnelStages[2].count)
        assertEquals(1, summary.funnelStages[3].count)
        assertEquals("/checkout", summary.topPages.first().label)
        assertEquals("Instagram Bio", summary.referrerBreakdown.first().label)
        assertEquals("Mobile Safari", summary.deviceBreakdown.first().label)
    }

    @Test
    fun whatsapp_meta_link_and_payment_gateway_builders_generate_valid_urls() {
        val biz = Business(
            id = "biz_12345678",
            name = "MTC Auto Spares",
            whatsappNumber = "08031234567",
            whatsappMetaLinkPhone = "0803 123 4567",
            whatsappMetaLinkPrefill = "Hello MTC!",
            whatsappMetaLinkCampaignTag = "ig-bio",
            widgetIncludeWhatsappMetaLink = true,
            paymentGatewayProvider = com.example.data.model.PaymentGatewayProvider.PAYSTACK.name,
            paymentGatewayEnabled = true,
            paymentGatewayCheckoutUrl = "https://paystack.com/pay/mtc-auto"
        )

        val metaUrl = biz.buildWhatsAppMetaLink()
        assertNotNull(metaUrl)
        assertTrue(metaUrl!!.startsWith("https://wa.me/2348031234567?text="))
        assertTrue(metaUrl.contains("Hello%20MTC%21"))
        assertTrue(metaUrl.contains("via%20ig-bio"))

        val snippet = com.example.core.WebsiteChatEngine.buildEmbedSnippet(biz)
        assertTrue(snippet.contains("data-wa-link=\"https://wa.me/2348031234567"))

        val checkoutUrl = biz.buildPaymentCheckoutUrl("ORD-1009", 4_500_000L)
        assertNotNull(checkoutUrl)
        assertTrue(checkoutUrl!!.startsWith("https://paystack.com/pay/mtc-auto?"))
        assertTrue(checkoutUrl.contains("reference=ORD-1009"))
        assertTrue(checkoutUrl.contains("amount=45000"))

        val disabledCheckout = biz.copy(paymentGatewayEnabled = false).buildPaymentCheckoutUrl("ORD-1009", 4_500_000L)
        assertNull(disabledCheckout)
    }

    @Test
    fun dispatch_geo_engine_resolves_lagos_and_abuja_coordinates_eta_and_fleet_summary() {
        val lagosRider = com.example.data.model.Rider(
            id = "r_lag_1",
            name = "Sadiq Bello",
            riderCode = "RDR-LAG1",
            dispatchCity = "Lagos",
            hubArea = "Ikeja Mainland Hub",
            currentZone = "Yaba / Sabo",
            currentLat = 6.5095,
            currentLng = 3.3711,
            speedKmh = 30L,
            trackingStatus = com.example.data.model.RiderTrackingStatus.EN_ROUTE.name,
            outstandingBalanceKobo = 1_500_000L
        )
        val abujaRider = com.example.data.model.Rider(
            id = "r_abj_1",
            name = "Musa Abdullahi",
            riderCode = "RDR-ABJ1",
            hubArea = "Wuse II Hub",
            currentZone = "Maitama District",
            currentLat = 9.0928,
            currentLng = 7.4936,
            speedKmh = 42L,
            trackingStatus = com.example.data.model.RiderTrackingStatus.EN_ROUTE.name
        )
        val availableAbujaRider = com.example.data.model.Rider(
            id = "r_abj_2",
            name = "Aisha Yakubu",
            riderCode = "RDR-ABJ2",
            dispatchCity = "Abuja FCT",
            hubArea = "Garki Area 11 Hub",
            trackingStatus = com.example.data.model.RiderTrackingStatus.AVAILABLE.name
        )

        assertEquals("Lagos", com.example.core.DispatchGeoEngine.resolveCityForRider(lagosRider))
        assertEquals("Abuja FCT", com.example.core.DispatchGeoEngine.resolveCityForRider(abujaRider))

        val (lekkiLat, lekkiLng, lekkiZone) = com.example.core.DispatchGeoEngine.resolveCoordinatesForAddress(
            address = "14 Admiralty Way, Lekki Phase 1, Lagos",
            city = "Lagos"
        )
        assertEquals("Lekki Phase 1", lekkiZone)
        assertTrue(lekkiLat in 6.3..6.7 && lekkiLng in 3.2..3.7)

        val (wuseLat, wuseLng, wuseZone) = com.example.core.DispatchGeoEngine.resolveCoordinatesForAddress(
            address = "Plot 88 Aminu Kano Crescent, Wuse II, Abuja",
            city = null
        )
        assertEquals("Wuse II Hub", wuseZone)
        assertTrue(wuseLat in 8.9..9.2 && wuseLng in 7.3..7.6)

        val distKm = com.example.core.DispatchGeoEngine.haversineDistanceKm(6.5095, 3.3711, lekkiLat, lekkiLng)
        assertTrue(distKm > 5.0 && distKm < 25.0)
        val etaMin = com.example.core.DispatchGeoEngine.estimateEtaMinutes(distKm, 30L, "Lagos")
        assertTrue(etaMin in 10..60)

        val lagosDel = DeliveryRecord(
            id = "del_1",
            orderNumber = "ORD-101",
            riderId = "r_lag_1",
            riderName = "Sadiq Bello",
            deliveryCity = "Lagos",
            deliveryZone = "Lekki Phase 1",
            deliveryLat = lekkiLat,
            deliveryLng = lekkiLng,
            ledgerStatus = com.example.data.model.RiderLedgerStatus.DISPATCHED.name
        )
        val abujaDel = DeliveryRecord(
            id = "del_2",
            orderNumber = "ORD-102",
            riderId = "r_abj_1",
            riderName = "Musa Abdullahi",
            deliveryCity = "Abuja FCT",
            deliveryZone = "Wuse II Hub",
            deliveryLat = wuseLat,
            deliveryLng = wuseLng,
            etaMinutes = 12L,
            ledgerStatus = com.example.data.model.RiderLedgerStatus.DISPATCHED.name
        )

        val allSummary = com.example.core.DispatchGeoEngine.computeFleetTelemetrySummary(
            riders = listOf(lagosRider, abujaRider, availableAbujaRider),
            deliveries = listOf(lagosDel, abujaDel),
            cityFilter = com.example.core.DispatchCityFilter.ALL
        )
        assertEquals(3, allSummary.totalRiders)
        assertEquals(2, allSummary.activeOnRoadCount)
        assertEquals(1, allSummary.availableAtHubCount)
        assertEquals(1, allSummary.lagosRidersCount)
        assertEquals(2, allSummary.abujaRidersCount)
        assertEquals(2, allSummary.inTransitDeliveriesCount)
        assertTrue(allSummary.avgEtaMinutes > 0)

        val abujaSummary = com.example.core.DispatchGeoEngine.computeFleetTelemetrySummary(
            riders = listOf(lagosRider, abujaRider, availableAbujaRider),
            deliveries = listOf(lagosDel, abujaDel),
            cityFilter = com.example.core.DispatchCityFilter.ABUJA
        )
        assertEquals(2, abujaSummary.totalRiders)
        assertEquals(1, abujaSummary.activeOnRoadCount)
        assertEquals(1, abujaSummary.inTransitDeliveriesCount)
        assertEquals(12, abujaSummary.avgEtaMinutes)

        val pinUrl = com.example.core.DispatchGeoEngine.buildGoogleMapsPinUrl(9.0765, 7.4760)
        assertTrue(pinUrl.startsWith("https://maps.google.com/?q=9.07650,7.47600"))
    }

    @Test
    fun window_width_tier_classifies_mobile_tablet_and_desktop_breakpoints() {
        assertEquals(
            com.example.ui.theme.WindowWidthTier.COMPACT,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(360f))
        )
        assertEquals(
            com.example.ui.theme.WindowWidthTier.COMPACT,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(599f))
        )
        assertEquals(
            com.example.ui.theme.WindowWidthTier.MEDIUM,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(600f))
        )
        assertEquals(
            com.example.ui.theme.WindowWidthTier.MEDIUM,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(768f))
        )
        assertEquals(
            com.example.ui.theme.WindowWidthTier.EXPANDED,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(840f))
        )
        assertEquals(
            com.example.ui.theme.WindowWidthTier.EXPANDED,
            com.example.ui.theme.WindowWidthTier.fromWidth(androidx.compose.ui.unit.Dp(1280f))
        )
    }

    @Test
    fun push_payload_parser_routes_whatsapp_orders_and_payment_alerts_safely() {
        val waOrder = com.example.notifications.PushPayloadParser.parse(
            data = mapOf(
                "type" to "whatsapp_order_created",
                "orderId" to "ord_881",
                "orderNumber" to "RP-881",
                "customerName" to "Tunde Adeyemi",
                "amountKobo" to "2850000",
                "businessId" to "biz_123"
            )
        )
        assertEquals(com.example.notifications.PushAlertCategory.WHATSAPP_ORDER, waOrder.category)
        assertEquals(com.example.notifications.PushNotificationConstants.CHANNEL_WHATSAPP_ORDERS, waOrder.channelId)
        assertEquals(Routes.ORDERS, waOrder.targetRoute)
        assertEquals("WhatsApp Order RP-881", waOrder.title)
        assertTrue(waOrder.body.contains("Tunde Adeyemi"))
        assertTrue(waOrder.body.contains("₦28,500"))
        assertEquals("ord_881", waOrder.entityId)

        val paymentAlert = com.example.notifications.PushPayloadParser.parse(
            data = mapOf(
                "type" to "paystack_payment_confirmed",
                "paymentId" to "pay_991",
                "orderNumber" to "RP-881",
                "customerName" to "Amaka Nwosu",
                "paymentMethod" to "Paystack",
                "amountKobo" to "9500000",
                "businessId" to "biz_123"
            )
        )
        assertEquals(com.example.notifications.PushAlertCategory.PAYMENT_ALERT, paymentAlert.category)
        assertEquals(com.example.notifications.PushNotificationConstants.CHANNEL_PAYMENT_ALERTS, paymentAlert.channelId)
        assertEquals(Routes.ORDERS, paymentAlert.targetRoute)
        assertEquals("Payment Alert: ₦95,000 Received", paymentAlert.title)
        assertTrue(paymentAlert.body.contains("Paystack"))
        assertTrue(paymentAlert.body.contains("Amaka Nwosu"))

        val riderRemittance = com.example.notifications.PushPayloadParser.parse(
            data = mapOf(
                "type" to "rider_remittance_alert",
                "amountKobo" to "1500000"
            )
        )
        assertEquals(com.example.notifications.PushAlertCategory.PAYMENT_ALERT, riderRemittance.category)
        assertEquals(Routes.RIDER_LEDGER, riderRemittance.targetRoute)

        val unsafeRoute = com.example.notifications.PushPayloadParser.parse(
            data = mapOf(
                "type" to "whatsapp_message",
                "conversationId" to "conv_42",
                "route" to "https://evil.example.com/steal"
            )
        )
        assertEquals(com.example.notifications.PushAlertCategory.WHATSAPP_ORDER, unsafeRoute.category)
        assertEquals(Routes.INBOX, unsafeRoute.targetRoute)
    }

    @Test
    fun fcm_token_storage_generates_stable_firestore_safe_doc_ids() {
        val doc1 = com.example.notifications.FcmTokenStorage.deterministicTokenDocId("uid_abc", "token_xyz:123")
        val doc2 = com.example.notifications.FcmTokenStorage.deterministicTokenDocId("uid_abc", "token_xyz:123")
        val doc3 = com.example.notifications.FcmTokenStorage.deterministicTokenDocId("uid_def", "token_xyz:123")

        assertEquals(doc1, doc2)
        assertTrue(doc1.startsWith("fcm_"))
        assertEquals(36, doc1.length)
        assertFalse(doc1 == doc3)
    }

    @Test
    fun dispatch_geo_engine_directions_interpolation_and_delivery_progress_work() {
        val dirUrl = com.example.core.DispatchGeoEngine.buildGoogleMapsDirectionsUrl(
            originLat = 6.5244,
            originLng = 3.3792,
            destLat = 6.4474,
            destLng = 3.4723
        )
        assertTrue(dirUrl.startsWith("https://www.google.com/maps/dir/?api=1"))
        assertTrue(dirUrl.contains("origin=6.52440,3.37920"))
        assertTrue(dirUrl.contains("destination=6.44740,3.47230"))

        val (midLat, midLng) = com.example.core.DispatchGeoEngine.interpolateRouteCoordinates(
            fromLat = 6.0,
            fromLng = 3.0,
            toLat = 7.0,
            toLng = 4.0,
            fraction = 0.5
        )
        assertEquals(6.5, midLat, 0.0001)
        assertEquals(3.5, midLng, 0.0001)

        assertEquals(
            20,
            com.example.core.DispatchGeoEngine.computeDeliveryProgressPercent(
                com.example.data.model.RiderLedgerStatus.ASSIGNED,
                5.0
            )
        )
        assertEquals(
            92,
            com.example.core.DispatchGeoEngine.computeDeliveryProgressPercent(
                com.example.data.model.RiderLedgerStatus.DISPATCHED,
                0.3
            )
        )
        assertEquals(
            100,
            com.example.core.DispatchGeoEngine.computeDeliveryProgressPercent(
                com.example.data.model.RiderLedgerStatus.DELIVERED,
                0.0
            )
        )
    }

    @Test
    fun supported_document_mime_types_and_postgres_sql_dump_generation_work() {
        assertEquals(
            com.example.core.SupportedDocumentMimeTypes.PDF,
            com.example.core.SupportedDocumentMimeTypes.resolveMimeType(null, "quote.pdf")
        )
        assertEquals(
            com.example.core.SupportedDocumentMimeTypes.DOCX,
            com.example.core.SupportedDocumentMimeTypes.resolveMimeType("application/octet-stream", "contract.docx")
        )
        assertEquals(
            com.example.core.SupportedDocumentMimeTypes.XLSX,
            com.example.core.SupportedDocumentMimeTypes.resolveMimeType(null, "stock_prices.xlsx")
        )
        assertEquals(
            com.example.core.SupportedDocumentMimeTypes.PPTX,
            com.example.core.SupportedDocumentMimeTypes.resolveMimeType(null, "sales_deck.pptx")
        )

        val biz = Business(id = "biz_sql", name = "O'Connor Auto Parts")
        val orderSnap = com.example.data.sql.SqlOrderSnapshotEntity(
            id = "ord_1",
            businessId = "biz_sql",
            orderNumber = "RP-101",
            customerName = "Tunde's Garage",
            orderStatus = "COMPLETED",
            paymentStatus = "PAID",
            totalKobo = 4_500_000L,
            amountPaidKobo = 4_500_000L,
            outstandingKobo = 0L,
            deliveryState = "Lagos"
        )
        val wp = com.example.data.sql.RiderGpsWaypointEntity(
            id = "wp_1",
            businessId = "biz_sql",
            riderId = "r_1",
            deliveryId = "ord_1",
            city = "Lagos",
            zone = "Lekki Phase 1",
            lat = 6.4474,
            lng = 3.4723,
            speedKmh = 32L,
            trackingStatus = "EN_ROUTE"
        )
        val doc = com.example.data.sql.AnalyzedDocumentEntity(
            id = "doc_1",
            businessId = "biz_sql",
            fileName = "invoice.pdf",
            mimeType = "application/pdf",
            fileSizeBytes = 2048L,
            documentTitle = "Supplier Invoice",
            documentType = "Invoice",
            executiveSummary = "Brake pad restock invoice",
            keyPointsJson = "[\"10 sets ordered\"]",
            extractedFieldsJson = "[]",
            suggestedAction = "Update Stock",
            extractedContextText = "10 sets",
            modelUsed = "gemini-4-hydrogen"
        )

        val sql = com.example.data.sql.SqlOperationalRepository.buildPostgresCompatibleSqlDump(
            business = biz,
            orders = listOf(orderSnap),
            waypoints = listOf(wp),
            documents = listOf(doc)
        )
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS sql_order_snapshots"))
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS rider_gps_waypoints"))
        assertTrue(sql.contains("CREATE TABLE IF NOT EXISTS analyzed_documents"))
        assertTrue(sql.contains("'Tunde''s Garage'"))
        assertTrue(sql.contains("ON CONFLICT (id) DO NOTHING;"))
    }

    @Test
    fun logo_branding_presets_hex_normalization_and_contrast_badges_are_valid() {
        assertEquals("#1B4B7A", com.example.core.LogoBrandingEngine.normalizeHexOrNull("1b4b7a"))
        assertEquals("#176B4D", com.example.core.LogoBrandingEngine.normalizeHexOrNull(" #176b4d "))
        assertNull(com.example.core.LogoBrandingEngine.normalizeHexOrNull("not-hex"))

        assertTrue(com.example.core.LogoBrandingEngine.curatedPresets.size >= 12)
        com.example.core.LogoBrandingEngine.curatedPresets.forEach { preset ->
            val ratio = com.example.core.LogoBrandingEngine.contrastRatioWithWhite(preset.primaryHex)
            assertTrue("Preset ${preset.label} should pass WCAG AA (>= 4.5), got $ratio", ratio >= 4.5)
        }

        val defaultBiz = Business(id = "b_def", name = "Default Store")
        assertEquals(com.example.data.model.ThemeMode.LIGHT, defaultBiz.themeModeEnum())
        assertEquals(com.example.data.model.BrandingMode.DEFAULT, defaultBiz.brandingModeEnum())
        assertEquals("#176B4D", defaultBiz.brandPrimaryHex)

        assertTrue(com.example.core.LogoBrandingEngine.contrastBadgeLabel(7.5).startsWith("AAA"))
        assertTrue(com.example.core.LogoBrandingEngine.contrastBadgeLabel(5.0).startsWith("AA"))
        assertTrue(com.example.core.LogoBrandingEngine.contrastBadgeLabel(3.0).startsWith("Low"))
    }

    @Test
    fun invoice_pdf_build_file_name_distinguishes_receipt_and_invoice() {
        val biz = Business(id = "b1", name = "MTC Auto Spares")
        val paidOrder = Order(id = "o1", orderNumber = "RP-2041", outstandingKobo = 0L)
        val unpaidOrder = Order(id = "o2", orderNumber = "RP-2042", outstandingKobo = 450_000L)

        val receiptName = com.example.core.InvoicePdfGenerator.buildFileName(biz, paidOrder)
        val invoiceName = com.example.core.InvoicePdfGenerator.buildFileName(biz, unpaidOrder)

        assertTrue(receiptName.contains("_Receipt_RP-2041.pdf"))
        assertTrue(invoiceName.contains("_Invoice_RP-2042.pdf"))
    }

    @Test
    fun tutorial_catalog_covers_all_modules_and_is_accessible_to_all_roles() {
        val guides = com.example.ui.screens.ReplyPilotTutorialCatalog.guides
        assertTrue(guides.size >= 8)
        guides.forEach { guide ->
            assertTrue("Guide ${guide.id} must have at least 3 steps", guide.steps.size >= 3)
            assertTrue(guide.proTip.isNotBlank())
            assertTrue(guide.targetRoute.isNotBlank())
            assertNotNull(com.example.ui.navigation.routeDestination(guide.targetRoute))
        }
        StaffRole.entries.forEach { role ->
            assertTrue(role.canAccessRoute(com.example.ui.navigation.Routes.TUTORIAL))
        }
    }

    @Test
    fun compliance_catalog_covers_policies_business_details_sdk_audit_and_licenses() {
        assertTrue(com.example.security.ComplianceCatalog.privacyPolicySections.isNotEmpty())
        assertTrue(com.example.security.ComplianceCatalog.termsOfServiceSections.isNotEmpty())
        assertTrue(com.example.security.ComplianceCatalog.refundPolicySections.isNotEmpty())
        assertTrue(com.example.security.ComplianceCatalog.cookieAndStorageSections.isNotEmpty())
        assertTrue(com.example.security.ComplianceCatalog.childrenAgePolicySections.isNotEmpty())
        assertTrue(com.example.security.ComplianceCatalog.minimalDataNotice.bullets.size >= 3)

        assertTrue(com.example.security.OperatorBusinessDetails.LEGAL_NAME.isNotBlank())
        assertTrue(com.example.security.OperatorBusinessDetails.PHYSICAL_ADDRESS.isNotBlank())
        assertTrue(com.example.security.OperatorBusinessDetails.SUPPORT_EMAIL.contains("@"))
        assertTrue(com.example.security.OperatorBusinessDetails.PRIVACY_EMAIL.contains("@"))
        assertTrue(com.example.security.OperatorBusinessDetails.REFUND_EMAIL.contains("@"))

        val sdks = com.example.security.ComplianceCatalog.sdkAuditEntries
        assertTrue(sdks.any { it.name.contains("Firestore") })
        assertTrue(sdks.any { it.name.contains("Firebase AI Logic") })
        assertTrue(sdks.any { it.name.contains("Google Maps") })
        assertTrue(sdks.any { it.adTracking.contains("Zero ad SDKs", ignoreCase = true) })

        val licenses = com.example.security.ComplianceCatalog.licenseAssetEntries
        assertTrue(licenses.any { it.license.contains("Apache License 2.0") })
        assertTrue(licenses.any { it.category.contains("Merchant Logos") })
    }

    @Test
    fun wcag_aa_color_contrast_passes_for_status_pills_and_light_dark_muted_text() {
        val statusPairs = listOf(
            com.example.ui.theme.StatusSuccess to com.example.ui.theme.StatusSuccessContainer,
            com.example.ui.theme.StatusWarning to com.example.ui.theme.StatusWarningContainer,
            com.example.ui.theme.StatusDanger to com.example.ui.theme.StatusDangerContainer,
            com.example.ui.theme.StatusInfo to com.example.ui.theme.StatusInfoContainer,
            com.example.ui.theme.StatusPurple to com.example.ui.theme.StatusPurpleContainer,
            com.example.ui.theme.ReplyPilotTextMuted to com.example.ui.theme.ReplyPilotCanvasLight,
            com.example.ui.theme.ReplyPilotTextMuted to com.example.ui.theme.ReplyPilotCardWhite,
            com.example.ui.theme.ReplyPilotTextMutedDark to com.example.ui.theme.ReplyPilotCanvasDark,
            com.example.ui.theme.ReplyPilotTextMutedDark to com.example.ui.theme.ReplyPilotCardDark,
            com.example.ui.theme.ReplyPilotTextMutedDark to com.example.ui.theme.ReplyPilotCardElevatedDark
        )
        statusPairs.forEach { (fg, bg) ->
            val ratio = com.example.security.AccessibilityContrastUtils.contrastRatio(fg, bg)
            assertTrue("Contrast ratio $ratio between $fg and $bg must be >= 4.5", ratio >= 4.5)
        }
    }

    @Test
    fun whatsapp_cloud_phone_normalization_and_topup_pack_catalog_are_valid() {
        assertEquals("2348031234567", com.example.core.WhatsAppCloudClient.toE164Digits("0803 123 4567"))
        assertEquals("2348091112233", com.example.core.WhatsAppCloudClient.toE164Digits("+234 809 111 2233"))

        assertEquals(
            com.example.billing.AiCreditTopUpPack.PACK_500,
            com.example.billing.AiCreditTopUpPack.fromProductId("replypilot_credits_500")
        )
        assertEquals(1500L, com.example.billing.AiCreditTopUpPack.PACK_1500.credits)
        assertEquals("₦15,000 / month", com.example.data.model.AiPlan.STARTER.priceLabel)
        assertEquals("₦45,000 / month", com.example.data.model.AiPlan.PRO.priceLabel)
    }

    @Test
    fun local_workspace_store_enforces_credit_exhaustion_topups_and_product_photo() {
        val store = com.example.data.local.LocalWorkspaceStore("test_uid_1")
        val biz = Business(id = "biz_test", ownerId = "test_uid_1", name = "Test Spares")
        // Default demo account starts with 20 limit and 6 used (or check remaining)
        val initialAccount = store.userAccount.value!!
        val remaining = initialAccount.remainingCredits()
        repeat(remaining.toInt()) { idx ->
            val res = store.consumeAiCredit(biz, "TEST_AI", "gemini-4-hydrogen", "Run $idx")
            assertTrue(res.isSuccess)
        }
        assertEquals(0L, store.userAccount.value!!.remainingCredits())

        // Next AI call must fail cleanly when credits are 0
        val exhaustedRes = store.consumeAiCredit(biz, "TEST_AI", "gemini-4-hydrogen", "Blocked run")
        assertTrue(exhaustedRes.isFailure)

        // Top-up adds credits and logs CREDIT_TOP_UP
        store.topUpAiCredits(biz, 100L, "Play Store 100 Pack")
        assertEquals(100L, store.userAccount.value!!.remainingCredits())
        assertTrue(store.aiUsage.value.any { it.feature == "CREDIT_TOP_UP" && it.creditsUsed == 0L })

        val retryRes = store.consumeAiCredit(biz, "RECEIPT_VERIFY_AI", "gemini-4-hydrogen", "Verified receipt")
        assertTrue(retryRes.isSuccess)

        // Product photo URL persists on saveProduct
        val prodId = store.saveProduct(
            business = biz,
            productId = null,
            name = "Brembo Ceramic Pad",
            sku = "BRM-01",
            description = "Front axle pad",
            category = "Brakes",
            sellingPriceKobo = 2_500_000L,
            costPriceKobo = 1_800_000L,
            availableQty = 8L,
            lowStockThreshold = 2L,
            publicListingEnabled = true,
            imageUrl = "file:///data/user/0/com.example/files/product_photos/pad.jpg"
        )
        val savedProd = store.products.value.first { it.id == prodId }
        assertEquals("file:///data/user/0/com.example/files/product_photos/pad.jpg", savedProd.imageUrl)
    }

    @Test
    fun google_routes_polyline_decoder_duration_parser_and_portal_doc_id_work() {
        // Canonical Google polyline sample: "_p~iF~ps|U_ulLnnqC_mqNvxq`@"
        val points = com.example.core.GoogleRoutesClient.decodeEncodedPolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(3, points.size)
        assertEquals(38.5, points[0].lat, 0.001)
        assertEquals(-120.2, points[0].lng, 0.001)
        assertEquals(40.7, points[1].lat, 0.001)
        assertEquals(-120.95, points[1].lng, 0.001)
        assertEquals(43.252, points[2].lat, 0.001)
        assertEquals(-126.453, points[2].lng, 0.001)

        assertTrue(com.example.core.GoogleRoutesClient.decodeEncodedPolyline("").isEmpty())
        assertEquals(1542L, com.example.core.GoogleRoutesClient.parseDurationSeconds("1542s"))
        assertEquals(90L, com.example.core.GoogleRoutesClient.parseDurationSeconds("89.6s"))
        assertEquals(0L, com.example.core.GoogleRoutesClient.parseDurationSeconds(null))

        val fallback = com.example.core.GoogleRoutesClient.buildFallbackRoute(
            originLat = 6.5244,
            originLng = 3.3792,
            destLat = 6.4474,
            destLng = 3.4723,
            speedKmh = 30L,
            city = "Lagos",
            reason = "Offline test"
        )
        assertFalse(fallback.isLiveRoadRoute)
        assertEquals(2, fallback.points.size)
        assertTrue(fallback.distanceKm > 5.0)
        assertTrue(fallback.etaMinutes >= 2)

        assertEquals(
            "biz_123_RP-901foobar",
            com.example.core.CustomerPortalLinks.trackingDocId(" biz_123 ", "RP-901?foo=bar!")
        )
    }

    @Test
    fun qr_code_encoder_generates_valid_finders_timing_and_deterministic_matrices() {
        val trackingUrl = "https://gen-lang-client-0964631349.web.app/track?biz=biz_mtc_auto&token=tok_a1b2c3d4e5"
        val matrix = com.example.core.QrCodeEncoder.encode(trackingUrl)
        val matrix2 = com.example.core.QrCodeEncoder.encode(trackingUrl)

        assertEquals(matrix, matrix2)
        assertEquals(17 + 4 * matrix.version, matrix.size)
        assertTrue(matrix.version in 4..7)

        // Verify top-left, top-right, and bottom-left 7x7 finder outer ring and 3x3 center
        fun assertFinderAt(sx: Int, sy: Int) {
            assertTrue(matrix.isDark(sy, sx))
            assertTrue(matrix.isDark(sy + 6, sx + 6))
            assertFalse(matrix.isDark(sy + 1, sx + 1))
            assertTrue(matrix.isDark(sy + 3, sx + 3))
        }
        assertFinderAt(0, 0)
        assertFinderAt(matrix.size - 7, 0)
        assertFinderAt(0, matrix.size - 7)

        // Verify dark module (x = 8, y = size - 8)
        assertTrue(matrix.isDark(matrix.size - 8, 8))

        // Verify alternating timing pattern at row 6 and col 6
        for (i in 8 until matrix.size - 8) {
            assertEquals(i % 2 == 0, matrix.isDark(6, i))
            assertEquals(i % 2 == 0, matrix.isDark(i, 6))
        }

        // Verify Version 7+ long payload encodes cleanly without error
        val longPayload = "https://gen-lang-client-0964631349.web.app/track?biz=business_identifier_long&token=abcdef1234567890" +
            "&ref=paystack_live_verification_000111222333444555666777"
        val largeMatrix = com.example.core.QrCodeEncoder.encode(longPayload)
        assertTrue(largeMatrix.version >= 7)
        assertEquals(17 + 4 * largeMatrix.version, largeMatrix.size)
    }

    @Test
    fun tel_sanitization_and_active_dispatch_state_checks() {
        assertEquals("+2348051129944", com.example.core.SystemActions.sanitizeTelNumber("+234 805-112 (9944)"))
        assertEquals("08051129944", com.example.core.SystemActions.sanitizeTelNumber("0805 112 9944"))
        assertEquals("tel:+2348051129944", com.example.core.SystemActions.buildTelUrl("+234 805 112 9944"))

        // Reject malformed, short, or injection inputs
        assertNull(com.example.core.SystemActions.sanitizeTelNumber("123"))
        assertNull(com.example.core.SystemActions.sanitizeTelNumber("javascript:alert(1)"))
        assertNull(com.example.core.SystemActions.buildTelUrl("tel:invalid"))
        assertNull(com.example.core.SystemActions.buildTelUrl(""))

        val dispatched = Order(
            id = "ord_disp",
            orderStatus = OrderStatus.DISPATCHED.name,
            deliveryStatus = "EN_ROUTE",
            courierName = "Musa Abdullahi",
            courierPhone = "+2348051129944"
        )
        assertTrue(dispatched.isActiveDispatch())

        val missingRider = dispatched.copy(courierName = "   ")
        assertFalse(missingRider.isActiveDispatch())

        val delivered = dispatched.copy(orderStatus = OrderStatus.COMPLETED.name, deliveryStatus = "DELIVERED")
        assertFalse(delivered.isActiveDispatch())

        val pendingNoDispatch = Order(
            id = "ord_pend",
            orderStatus = OrderStatus.CONFIRMED.name,
            deliveryStatus = "PENDING",
            courierName = "Musa Abdullahi"
        )
        assertFalse(pendingNoDispatch.isActiveDispatch())
    }
}

