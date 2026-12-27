package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.ExpenseCategory
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.UserAccount
import com.example.ui.components.ReplyPilotShell
import com.example.ui.navigation.Routes
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.OrderRecoveryScreen
import com.example.ui.screens.ProfitTrackerScreen
import com.example.ui.screens.StaffLeaveScreen
import com.example.ui.theme.ReplyPilotTheme
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1000dp-h900dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBusiness = Business(
        id = "biz_1",
        ownerId = "owner_1",
        name = "MTC Auto Spares",
        category = "Automobile Spare Parts",
        currency = "₦"
    )

    @Test
    fun read_string_from_context() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ReplyPilot", appName)
    }

    @Test
    fun consolidated_sidebar_displays_all_six_sections_and_device_mode_controls() {
        composeRule.setContent {
            ReplyPilotTheme {
                Box(modifier = Modifier.size(1000.dp, 900.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.DASHBOARD,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi Okafor", aiCreditsUsed = 2L, aiCreditsLimit = 20L),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = false,
                        actingRole = StaffRole.SALES_REP,
                        unreadAlertsCount = 3,
                        onNavigate = {},
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) {
                        Box(modifier = Modifier.size(200.dp))
                    }
                }
            }
        }

        // All 6 consolidated section headers
        composeRule.onNodeWithTag("section_core_operations").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("section_customer_management").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("section_business_operations").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("section_business_intelligence").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("section_team_management").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("section_account_configuration").performScrollTo().assertIsDisplayed()

        // Preserved Exit Device Mode inside ACCOUNT & CONFIGURATION + Sign in with Google at bottom
        composeRule.onNodeWithTag("sign_out_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Exit Device Mode").assertIsDisplayed()
        composeRule.onNodeWithTag("sidebar_google_signin_button").assertIsDisplayed()

        // Restored nav destinations present
        composeRule.onNodeWithTag("nav_website_chat").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_order_recovery").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_bookings").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_analytics").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_profit_tracker").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_staff_leave").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_team").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_rider_tracking").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_account_profile").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("nav_notifications").performScrollTo().assertIsDisplayed()

        // SALES_REP role sees at least one role lock cue
        composeRule.onAllNodes(androidx.compose.ui.test.hasContentDescription("Role restricted"))[0].assertExists()
    }

    @Test
    fun order_recovery_screen_converts_cart_to_order() {
        var convertedCartId: String? = null
        val cart = CartRecovery(
            id = "cart_1",
            customerName = "Ibrahim Musa",
            customerPhone = "+2348020001122",
            itemsSummary = "2x Brake Pad",
            estimatedValueKobo = 2_400_000L,
            recoveryStatus = CartRecoveryStatus.ABANDONED.name,
            consentGiven = true
        )
        val product = Product(
            id = "prod_1",
            name = "Brake Pad",
            availableQty = 10L,
            sellingPriceKobo = 1_200_000L,
            costPriceKobo = 800_000L
        )

        composeRule.setContent {
            ReplyPilotTheme {
                OrderRecoveryScreen(
                    business = sampleBusiness,
                    carts = listOf(cart),
                    customers = emptyList(),
                    products = listOf(product),
                    isExpanded = true,
                    onSaveCart = { _, _, _, _, _ -> },
                    onUpdateCartStatus = { _, _ -> },
                    onConvertCartToOrder = { c, _, _, _, _ -> convertedCartId = c.id },
                    onDeleteCart = {},
                    onOpenOrders = {},
                    onOpenInbox = {}
                )
            }
        }

        composeRule.onNodeWithTag("cart_recovery_card_cart_1").assertIsDisplayed()
        composeRule.onNodeWithTag("convert_cart_order_cart_1").performClick()
        composeRule.onNodeWithTag("confirm_convert_cart_order_button").performClick()
        assertEquals("cart_1", convertedCartId)
    }

    @Test
    fun bookings_screen_triggers_followup_creation_from_booking() {
        var followUpBookingId: String? = null
        val booking = Booking(
            id = "bk_1",
            customerName = "Ngozi Okafor",
            serviceName = "Diagnostic Check",
            bookingDateIso = "2026-12-10",
            slotTime = "11:00",
            staffName = "Amaka Sales",
            status = BookingStatus.CONFIRMED.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                BookingsScreen(
                    business = sampleBusiness,
                    bookings = listOf(booking),
                    customers = emptyList(),
                    staffMembers = listOf(
                        StaffMember(id = "st_1", name = "Amaka Sales", availability = StaffAvailability.AVAILABLE.name)
                    ),
                    isExpanded = true,
                    onCreateBooking = { _, _, _, _, _, _, _, _ -> },
                    onUpdateBookingStatus = { _, _ -> },
                    onDeleteBooking = {},
                    onCreateFollowUpFromBooking = { followUpBookingId = it.id },
                    onOpenFollowUps = {}
                )
            }
        }

        composeRule.onNodeWithTag("booking_card_bk_1").assertIsDisplayed()
        composeRule.onNodeWithTag("booking_create_followup_bk_1").performClick()
        assertEquals("bk_1", followUpBookingId)
    }

    @Test
    fun profit_tracker_displays_net_profit_and_logs_expense() {
        var savedTitle: String? = null
        var savedAmountKobo: Long? = null
        val order = Order(
            id = "ord_1",
            orderNumber = "RP-101",
            customerName = "Tunde",
            orderStatus = OrderStatus.COMPLETED.name,
            totalKobo = 2_000_000L,
            amountPaidKobo = 2_000_000L,
            deliveryExpenseKobo = 150_000L,
            items = listOf(
                OrderLineItem(productName = "Pad", quantity = 2L, unitPriceKobo = 1_000_000L, costPriceKobo = 600_000L).toMap()
            )
        )
        val expense = BusinessExpense(
            id = "exp_1",
            title = "Packaging",
            category = ExpenseCategory.PACKAGING_SUPPLIES.name,
            amountKobo = 200_000L,
            expenseDateIso = "2026-12-09"
        )

        composeRule.setContent {
            ReplyPilotTheme {
                ProfitTrackerScreen(
                    business = sampleBusiness,
                    orders = listOf(order),
                    expenses = listOf(expense),
                    isExpanded = true,
                    onSaveExpense = { _, title, _, amountKobo, _, _ ->
                        savedTitle = title
                        savedAmountKobo = amountKobo
                    },
                    onDeleteExpense = {},
                    onOpenAnalytics = {}
                )
            }
        }

        composeRule.onNodeWithTag("net_profit_value").assertTextContains("4,500", substring = true)
        composeRule.onNodeWithText("Log Expense").performClick()
        composeRule.onNodeWithTag("expense_title_input").performTextInput("Generator Fuel")
        composeRule.onNodeWithTag("expense_amount_input").performTextInput("2000")
        composeRule.onNodeWithTag("save_expense_button").performClick()

        assertEquals("Generator Fuel", savedTitle)
        assertEquals(200_000L, savedAmountKobo)
    }

    @Test
    fun staff_leave_screen_approves_pending_leave_request() {
        var approvedArgs: Triple<String, String, LeaveStatus>? = null
        val staff = StaffMember(
            id = "st_1",
            name = "Amaka Sales",
            role = StaffRole.SALES_REP.name,
            availability = StaffAvailability.AVAILABLE.name
        )
        val leave = LeaveRequest(
            id = "lv_1",
            staffId = "st_1",
            staffName = "Amaka Sales",
            startDateIso = "2026-12-12",
            endDateIso = "2026-12-13",
            reason = "Medical appointment",
            status = LeaveStatus.PENDING.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                StaffLeaveScreen(
                    business = sampleBusiness,
                    staffMembers = listOf(staff),
                    leaveRequests = listOf(leave),
                    conversations = emptyList(),
                    isExpanded = true,
                    onUpdateAvailability = { _, _, _ -> },
                    onSubmitLeaveRequest = { _, _, _, _, _ -> },
                    onUpdateLeaveStatus = { leaveId, staffId, status ->
                        approvedArgs = Triple(leaveId, staffId, status)
                    },
                    onDeleteLeaveRequest = {},
                    onOpenTeam = {}
                )
            }
        }

        composeRule.onNodeWithTag("approve_leave_lv_1").performScrollTo().performClick()
        assertEquals(Triple("lv_1", "st_1", LeaveStatus.APPROVED), approvedArgs)
    }

    @Test
    fun website_chat_visitors_and_widget_styler_trigger_callbacks_and_live_preview() {
        var proactiveVisitorId: String? = null
        var recoveredVisitorId: String? = null
        var savedWidgetUpdates: Map<String, Any?>? = null

        val visitor = com.example.data.model.WebsiteVisitor(
            id = "v_1",
            visitorName = "Kemi Balogun",
            sessionCode = "VIS-4092",
            phone = "+2348091234567",
            currentPage = "/products/camry-brake-pads",
            locationLabel = "Lekki, Lagos",
            deviceType = "Mobile Web",
            referrerSource = "Instagram",
            pageViews = 6L,
            sessionMinutes = 8L,
            cartItemsCount = 2L,
            cartValueKobo = 4_800_000L,
            status = com.example.data.model.VisitorStatus.BROWSING.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.WebsiteChatScreen(
                    business = sampleBusiness,
                    visitors = listOf(visitor),
                    conversations = emptyList(),
                    messages = emptyList(),
                    staffMembers = listOf(
                        StaffMember(id = "st_1", name = "Amaka Sales", availability = StaffAvailability.AVAILABLE.name)
                    ),
                    botTestState = null,
                    isExpanded = true,
                    onSaveVisitor = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteVisitor = {},
                    onStartProactiveChat = { v, _ -> proactiveVisitorId = v.id },
                    onFlagVisitorCart = { v -> recoveredVisitorId = v.id },
                    onConvertVisitorToLead = {},
                    onCreateVisitorChat = { _, _, _, _ -> },
                    onSendReply = { _, _ -> },
                    onTriggerHandover = { _, _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onUpdateWidgetSettings = { map, _ -> savedWidgetUpdates = map },
                    onProcessVisitorMessage = { _, _, _, _, _ -> },
                    onClearBotTestState = {},
                    onOpenInbox = {},
                    onOpenOrderRecovery = {},
                    onOpenStaffLeave = {}
                )
            }
        }

        // 1. Live Visitors tab
        composeRule.onNodeWithTag("website_visitor_card_v_1").assertIsDisplayed()
        composeRule.onNodeWithTag("visitor_recover_cart_v_1").performScrollTo().performClick()
        assertEquals("v_1", recoveredVisitorId)

        composeRule.onNodeWithTag("visitor_proactive_chat_v_1").performScrollTo().performClick()
        assertEquals("v_1", proactiveVisitorId)

        // 2. Handover policy in Chats & Auto-Handover tab
        composeRule.onNodeWithTag("save_handover_policy_button").performScrollTo().performClick()
        assertEquals(true, savedWidgetUpdates?.get("widgetAutoChatbotEnabled"))

        // 3. Visitor Analytics tab
        composeRule.onNodeWithTag("website_tab_analytics").performScrollTo().performClick()
        composeRule.onNodeWithTag("analytics_kpi_active_sessions").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_kpi_bounce_rate").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_conversion_funnel_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_session_health_card").performScrollTo().assertIsDisplayed()

        // 4. Widget Styling & Embed tab
        composeRule.onNodeWithTag("website_tab_styler").performScrollTo().performClick()
        composeRule.onNodeWithTag("widget_preview_expanded_card").assertIsDisplayed()
        composeRule.onNodeWithTag("widget_color_swatch_cobalt").performScrollTo().performClick()
        composeRule.onNodeWithTag("widget_position_bottom_left").performScrollTo().performClick()
        composeRule.onNodeWithTag("widget_theme_dark").performScrollTo().performClick()
        composeRule.onNodeWithTag("save_website_widget_button").performScrollTo().performClick()

        assertEquals("#1D4ED8", savedWidgetUpdates?.get("widgetPrimaryHex"))
        assertEquals("BOTTOM_LEFT", savedWidgetUpdates?.get("widgetPosition"))
        assertEquals("DARK", savedWidgetUpdates?.get("widgetThemeStyle"))
    }

    @Test
    fun settings_whatsapp_meta_link_and_payment_gateway_save_configuration() {
        var latestUpdates: Map<String, Any?>? = null

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.SettingsScreen(
                    business = sampleBusiness,
                    allBusinesses = listOf(sampleBusiness),
                    userAccount = UserAccount(fullName = "Chidi"),
                    staffMembers = emptyList(),
                    quickReplies = emptyList(),
                    previewPalette = null,
                    isExpanded = true,
                    isCloudAuthenticated = false,
                    onAnalyzeLogo = {},
                    onUpdateSettings = { map, _ -> latestUpdates = map },
                    onSwitchBusiness = {},
                    onCreateBusiness = {},
                    onSaveStaff = { _, _, _, _, _, _, _ -> },
                    onDeleteStaff = {},
                    onSaveQuickReply = { _, _, _, _ -> },
                    onDeleteQuickReply = {},
                    onExportCsv = { "" },
                    onSignOut = {}
                )
            }
        }

        // Configure WhatsApp Meta Link in WhatsApp & AI tab
        composeRule.onNodeWithTag("settings_tab_whatsapp_ai").performScrollTo().performClick()
        composeRule.onNodeWithTag("whatsapp_meta_phone_input").performTextInput("+2348039998877")
        composeRule.onNodeWithTag("whatsapp_meta_campaign_input").performTextInput("storefront")
        composeRule.onNodeWithTag("save_whatsapp_meta_link_button").performScrollTo().performClick()
        assertEquals("+2348039998877", latestUpdates?.get("whatsappMetaLinkPhone"))
        assertEquals("storefront", latestUpdates?.get("whatsappMetaLinkCampaignTag"))

        // Configure Paystack Gateway in Payments tab
        composeRule.onNodeWithTag("settings_tab_payments").performScrollTo().performClick()
        composeRule.onNodeWithTag("gateway_provider_paystack").performScrollTo().performClick()
        composeRule.onNodeWithTag("payment_gateway_public_key_input").performTextInput("pk_test_replypilot123")
        composeRule.onNodeWithTag("payment_gateway_checkout_url_input").performTextInput("https://paystack.com/pay/mtc-parts")
        composeRule.onNodeWithTag("save_payment_gateway_button").performScrollTo().performClick()
        assertEquals("PAYSTACK", latestUpdates?.get("paymentGatewayProvider"))
        assertEquals(true, latestUpdates?.get("paymentGatewayEnabled"))
        assertEquals("https://paystack.com/pay/mtc-parts", latestUpdates?.get("paymentGatewayCheckoutUrl"))
    }

    @Test
    fun rider_tracking_screen_filters_lagos_and_abuja_and_triggers_delivery_update() {
        var deliveredRecordId: String? = null
        var ledgerOpened = false

        val lagosRider = com.example.data.model.Rider(
            id = "rdr_lag_1",
            name = "Sadiq Bello",
            riderCode = "RDR-LAG1",
            dispatchCity = "Lagos",
            hubArea = "Ikeja Mainland Hub",
            currentZone = "Lekki Phase 1",
            currentLat = 6.4474,
            currentLng = 3.4723,
            speedKmh = 32L,
            trackingStatus = com.example.data.model.RiderTrackingStatus.EN_ROUTE.name,
            outstandingBalanceKobo = 1_850_000L
        )
        val abujaRider = com.example.data.model.Rider(
            id = "rdr_abj_1",
            name = "Musa Abdullahi",
            riderCode = "RDR-ABJ1",
            dispatchCity = "Abuja FCT",
            hubArea = "Wuse II Hub",
            currentZone = "Maitama District",
            currentLat = 9.0928,
            currentLng = 7.4936,
            speedKmh = 44L,
            trackingStatus = com.example.data.model.RiderTrackingStatus.EN_ROUTE.name
        )
        val abujaDelivery = com.example.data.model.DeliveryRecord(
            id = "del_abj_1",
            orderNumber = "ORD-202",
            customerName = "Ibrahim Musa",
            riderId = "rdr_abj_1",
            riderName = "Musa Abdullahi",
            deliveryCity = "Abuja FCT",
            deliveryZone = "Wuse II Hub",
            deliveryAddress = "Plot 88 Aminu Kano Crescent, Wuse II, Abuja",
            deliveryLat = 9.0765,
            deliveryLng = 7.4760,
            etaMinutes = 9L,
            ledgerStatus = com.example.data.model.RiderLedgerStatus.DISPATCHED.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.RiderTrackingScreen(
                    business = sampleBusiness,
                    riders = listOf(lagosRider, abujaRider),
                    deliveries = listOf(abujaDelivery),
                    orders = emptyList(),
                    isExpanded = true,
                    onAddRider = { _, _, _, _, _, _, _ -> },
                    onUpdateRiderTelemetry = { _, _, _, _, _, _, _, _ -> },
                    onDispatchOrder = { _, _, _, _ -> },
                    onUpdateDeliveryTracking = { del, _, _, _ -> deliveredRecordId = del.id },
                    onOpenRiderLedger = { ledgerOpened = true }
                )
            }
        }

        // KPIs and fallback Google Maps card are visible
        composeRule.onNodeWithTag("tracking_kpi_active_road").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_kpi_in_transit").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("rider_tracking_map_fallback"))
        composeRule.onNodeWithTag("rider_tracking_map_fallback").assertIsDisplayed()

        // Filter to Abuja FCT: Abuja rider card shows, Lagos rider card filtered out
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("tracking_city_abuja"))
        composeRule.onNodeWithTag("tracking_city_abuja").performClick()

        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("tracking_rider_card_rdr_abj_1"))
        composeRule.onNodeWithTag("tracking_rider_card_rdr_abj_1").assertIsDisplayed()
        composeRule.onNodeWithTag("tracking_rider_card_rdr_lag_1").assertDoesNotExist()

        // Active delivery route tracker & GPS controls are visible
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("active_delivery_tracker_card"))
        composeRule.onNodeWithTag("active_delivery_tracker_card").assertIsDisplayed()
        composeRule.onNodeWithTag("advance_delivery_step_button").assertIsDisplayed()
        composeRule.onNodeWithTag("open_google_maps_directions_button").assertIsDisplayed()
        composeRule.onNodeWithTag("ping_device_gps_button").assertIsDisplayed()

        // Mark Abuja delivery delivered
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("delivery_mark_delivered_del_abj_1"))
        composeRule.onNodeWithTag("delivery_mark_delivered_del_abj_1").performClick()
        assertEquals("del_abj_1", deliveredRecordId)

        // Switch back to Lagos and verify Lagos rider appears
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("tracking_city_lagos"))
        composeRule.onNodeWithTag("tracking_city_lagos").performClick()
        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("tracking_rider_card_rdr_lag_1"))
        composeRule.onNodeWithTag("tracking_rider_card_rdr_lag_1").assertIsDisplayed()
        assertEquals(false, ledgerOpened)
    }

    @Test
    @Config(qualifiers = "w720dp-h1000dp")
    fun tablet_shell_displays_navigation_rail_and_full_drawer_access() {
        var navigatedRoute: String? = null
        composeRule.setContent {
            ReplyPilotTheme {
                Box(modifier = Modifier.size(720.dp, 1000.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.DASHBOARD,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi Okafor", aiCreditsUsed = 2L, aiCreditsLimit = 20L),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = true,
                        actingRole = StaffRole.OWNER,
                        unreadAlertsCount = 1,
                        onNavigate = { navigatedRoute = it },
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) {
                        Box(modifier = Modifier.size(200.dp))
                    }
                }
            }
        }

        composeRule.onNodeWithTag("tablet_navigation_rail").assertIsDisplayed()
        composeRule.onNodeWithTag("tablet_rail_menu_button").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_nav_inbox").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_nav_orders").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_nav_broadcasts").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_more_button").assertIsDisplayed()

        composeRule.onNodeWithTag("rail_nav_inbox").performClick()
        assertEquals(Routes.INBOX, navigatedRoute)

        composeRule.onNodeWithTag("tablet_rail_menu_button").performClick()
        composeRule.onNodeWithTag("section_core_operations").assertIsDisplayed()
        composeRule.onNodeWithTag("sidebar_module_search_input").performTextInput("Broadcast")
        composeRule.onNodeWithTag("nav_broadcasts").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun mobile_shell_and_inbox_full_screen_conversation_flow() {
        var sentBody: String? = null
        val conv = com.example.data.model.Conversation(
            id = "conv_mob_1",
            customerName = "Chinedu Okafor",
            customerPhone = "+2348031112233",
            channel = com.example.data.model.ChannelType.WHATSAPP.name,
            lastMessagePreview = "How much for Camry brake pad?",
            status = com.example.data.model.ConversationStatus.NEW.name,
            handoverState = com.example.data.model.HandoverState.AI_ASSISTED.name,
            unreadCount = 1L
        )
        val msg = com.example.data.model.ChatMessage(
            id = "msg_mob_1",
            conversationId = "conv_mob_1",
            senderType = com.example.data.model.MessageSenderType.CUSTOMER.name,
            senderName = "Chinedu Okafor",
            body = "How much for Camry brake pad?"
        )

        composeRule.setContent {
            ReplyPilotTheme {
                Box(modifier = Modifier.size(360.dp, 800.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.INBOX,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi Okafor", aiCreditsUsed = 2L, aiCreditsLimit = 20L),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = true,
                        actingRole = StaffRole.OWNER,
                        unreadAlertsCount = 0,
                        onNavigate = {},
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) { isExpanded ->
                        com.example.ui.screens.InboxScreen(
                            business = sampleBusiness,
                            conversations = listOf(conv),
                            messages = listOf(msg),
                            customers = emptyList(),
                            quickReplies = emptyList(),
                            staffMembers = emptyList(),
                            pendingDraft = null,
                            isExpanded = isExpanded,
                            onConsumeDraft = { null },
                            onCreateConversation = { _, _, _, _, _ -> },
                            onSendMessage = { _, body, _ -> sentBody = body },
                            onUpdateStatus = { _, _ -> },
                            onTriggerHandover = { _, _, _ -> },
                            onOpenAiDrafter = {},
                            onOpenAutoReplyRules = {},
                            onOpenWebsiteChat = {}
                        )
                    }
                }
            }
        }

        // Bottom nav visible on mobile Inbox thread list
        composeRule.onNodeWithTag("mobile_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_dashboard").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_inbox").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_orders").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_broadcasts").assertIsDisplayed()
        composeRule.onNodeWithTag("bottom_nav_more").assertIsDisplayed()

        // Tap conversation -> enters native full-screen thread view and hides bottom nav bar
        composeRule.onNodeWithText("Chinedu Okafor").performClick()
        composeRule.onNodeWithTag("inbox_mobile_fullscreen_detail").assertIsDisplayed()
        composeRule.onNodeWithTag("inbox_back_button").assertIsDisplayed()
        composeRule.onNodeWithTag("mobile_bottom_nav_bar").assertDoesNotExist()

        // Compose & send reply inside mobile thread view
        composeRule.onNodeWithTag("inbox_composer_input").performTextInput("Available at ₦18,500")
        composeRule.onNodeWithTag("inbox_send_button").performClick()
        assertEquals("Available at ₦18,500", sentBody)

        // Back returns to list with bottom nav restored
        composeRule.onNodeWithTag("inbox_back_button").performClick()
        composeRule.onNodeWithTag("mobile_bottom_nav_bar").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun mobile_analytics_and_adaptive_bottom_sheet_modal_render_cleanly() {
        var modalConfirmed = false
        val showModal = androidx.compose.runtime.mutableStateOf(false)

        composeRule.setContent {
            ReplyPilotTheme {
                Box(modifier = Modifier.size(360.dp, 800.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.ANALYTICS,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi Okafor"),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = false,
                        actingRole = StaffRole.OWNER,
                        unreadAlertsCount = 0,
                        onNavigate = {},
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) { isExpanded ->
                        com.example.ui.screens.AnalyticsScreen(
                            business = sampleBusiness,
                            orders = listOf(
                                Order(
                                    id = "ord_mob_1",
                                    orderNumber = "RP-501",
                                    customerName = "Ngozi",
                                    orderStatus = OrderStatus.COMPLETED.name,
                                    totalKobo = 3_500_000L,
                                    amountPaidKobo = 3_500_000L
                                )
                            ),
                            payments = emptyList(),
                            customers = emptyList(),
                            leads = emptyList(),
                            conversations = emptyList(),
                            carts = emptyList(),
                            bookings = emptyList(),
                            isExpanded = isExpanded,
                            onOpenProfitTracker = { showModal.value = true },
                            onOpenOrders = {}
                        )
                        if (showModal.value) {
                            com.example.ui.components.AdaptiveFormModal(
                                title = "Mobile Sheet Test",
                                onDismiss = { showModal.value = false },
                                confirmButton = {
                                    androidx.compose.material3.Button(
                                        onClick = { modalConfirmed = true },
                                        modifier = Modifier.testTag("adaptive_modal_confirm_btn")
                                    ) { androidx.compose.material3.Text("Save") }
                                }
                            ) {
                                androidx.compose.material3.Text("Mobile adaptive modal content")
                            }
                        }
                    }
                }
            }
        }

        composeRule.onNodeWithTag("analytics_kpi_gross_sales").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_kpi_avg_order").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_kpi_lead_conv").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_kpi_cart_recovery").performScrollTo().assertIsDisplayed()

        // Tap Avg Order Value KPI -> opens compact ModalBottomSheet branch of AdaptiveFormModal
        composeRule.onNodeWithTag("analytics_kpi_avg_order").performScrollTo().performClick()
        composeRule.onNodeWithTag("adaptive_modal_confirm_btn").assertIsDisplayed().performClick()
        assertEquals(true, modalConfirmed)
    }

    @Test
    fun fcm_notification_channels_and_deep_link_extras_work_properly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.notifications.PushNotificationManager.ensureNotificationChannels(context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val waChannel = nm.getNotificationChannel(com.example.notifications.PushNotificationConstants.CHANNEL_WHATSAPP_ORDERS)
        val payChannel = nm.getNotificationChannel(com.example.notifications.PushNotificationConstants.CHANNEL_PAYMENT_ALERTS)
        val genChannel = nm.getNotificationChannel(com.example.notifications.PushNotificationConstants.CHANNEL_GENERAL_ALERTS)

        org.junit.Assert.assertNotNull(waChannel)
        org.junit.Assert.assertNotNull(payChannel)
        org.junit.Assert.assertNotNull(genChannel)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, waChannel.importance)
        assertEquals(android.app.NotificationManager.IMPORTANCE_HIGH, payChannel.importance)
        assertEquals(android.app.NotificationManager.IMPORTANCE_DEFAULT, genChannel.importance)

        val validIntent = android.content.Intent(context, MainActivity::class.java).apply {
            putExtra(com.example.notifications.PushNotificationConstants.EXTRA_NAV_ROUTE, Routes.ORDERS)
            putExtra(com.example.notifications.PushNotificationConstants.EXTRA_BUSINESS_ID, "biz_1")
            putExtra(com.example.notifications.PushNotificationConstants.EXTRA_ENTITY_ID, "ord_44")
            putExtra(
                com.example.notifications.PushNotificationConstants.EXTRA_PUSH_CATEGORY,
                com.example.notifications.PushAlertCategory.PAYMENT_ALERT.name
            )
            putExtra(com.example.notifications.PushNotificationConstants.EXTRA_DEEP_LINK_NONCE, 99L)
        }

        val parsed = com.example.notifications.PushPayloadParser.extractDeepLink(validIntent)
        org.junit.Assert.assertNotNull(parsed)
        assertEquals(Routes.ORDERS, parsed!!.route)
        assertEquals("biz_1", parsed.businessId)
        assertEquals("ord_44", parsed.entityId)
        assertEquals(com.example.notifications.PushAlertCategory.PAYMENT_ALERT, parsed.category)

        com.example.notifications.PushPayloadParser.clearDeepLinkExtras(validIntent)
        org.junit.Assert.assertNull(com.example.notifications.PushPayloadParser.extractDeepLink(validIntent))
    }

    @Test
    fun notifications_screen_displays_fcm_card_toggles_and_preview_actions() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        var syncClicks = 0
        var lastWhatsappToggle: Boolean? = null
        var lastPaymentToggle: Boolean? = null
        var previewCategory: com.example.notifications.PushAlertCategory? = null

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.NotificationsScreen(
                    business = sampleBusiness,
                    products = emptyList(),
                    orders = emptyList(),
                    followUps = emptyList(),
                    conversations = emptyList(),
                    deliveries = emptyList(),
                    leaveRequests = emptyList(),
                    isExpanded = true,
                    fcmUiState = com.example.ui.viewmodel.FcmRegistrationUiState(
                        token = "fcm_test_token_1234567890abcdef",
                        isSyncedToCloud = true
                    ),
                    registeredDevices = listOf(
                        com.example.data.model.DevicePushToken(
                            id = "fcm_dev1",
                            token = "fcm_test_token_1234567890abcdef",
                            deviceLabel = "Pixel"
                        )
                    ),
                    isCloudAuthenticated = true,
                    onSyncFcmToken = { syncClicks++ },
                    onUpdatePushPreferences = { wa, pay ->
                        if (wa != null) lastWhatsappToggle = wa
                        if (pay != null) lastPaymentToggle = pay
                    },
                    onSendTestPushPreview = { previewCategory = it },
                    onUpdateSettings = { _, _ -> },
                    onNavigate = {}
                )
            }
        }

        composeRule.onNodeWithTag("fcm_push_notifications_card").assertIsDisplayed()
        composeRule.onNodeWithText("Cloud Push Active").assertIsDisplayed()
        composeRule.onNodeWithText("Registered Team Devices: 1").assertIsDisplayed()

        composeRule.onNodeWithTag("fcm_toggle_whatsapp_orders").performScrollTo().performClick()
        assertEquals(false, lastWhatsappToggle)

        composeRule.onNodeWithTag("fcm_toggle_payment_alerts").performScrollTo().performClick()
        assertEquals(false, lastPaymentToggle)

        composeRule.onNodeWithTag("fcm_sync_token_button").performScrollTo().performClick()
        assertEquals(1, syncClicks)

        composeRule.onNodeWithTag("fcm_preview_whatsapp_order_button").performScrollTo().performClick()
        assertEquals(com.example.notifications.PushAlertCategory.WHATSAPP_ORDER, previewCategory)

        composeRule.onNodeWithTag("fcm_preview_payment_alert_button").performScrollTo().performClick()
        assertEquals(com.example.notifications.PushAlertCategory.PAYMENT_ALERT, previewCategory)
    }

    @Test
    fun notifications_screen_prompts_for_post_notifications_permission_when_denied() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        org.robolectric.Shadows.shadowOf(app).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS)

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.NotificationsScreen(
                    business = sampleBusiness,
                    products = emptyList(),
                    orders = emptyList(),
                    followUps = emptyList(),
                    conversations = emptyList(),
                    deliveries = emptyList(),
                    leaveRequests = emptyList(),
                    isExpanded = true,
                    onUpdateSettings = { _, _ -> },
                    onNavigate = {}
                )
            }
        }

        composeRule.onNodeWithTag("fcm_push_notifications_card").assertIsDisplayed()
        composeRule.onNodeWithText("Permission Needed").assertIsDisplayed()
        composeRule.onNodeWithTag("fcm_enable_permission_button").assertIsDisplayed()
    }

    @Test
    fun openxml_extractors_parse_docx_xlsx_and_pptx_archives() {
        fun zipBytes(entries: Map<String, String>): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            java.util.zip.ZipOutputStream(out).use { zos ->
                entries.forEach { (name, xml) ->
                    zos.putNextEntry(java.util.zip.ZipEntry(name))
                    zos.write(xml.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }
            }
            return out.toByteArray()
        }

        val docxBytes = zipBytes(
            mapOf(
                "word/document.xml" to """
                    <w:document><w:body>
                      <w:p><w:r><w:t>ReplyPilot Supplier Quote</w:t></w:r></w:p>
                      <w:p><w:r><w:t>Total: ₦450,000</w:t></w:r></w:p>
                    </w:body></w:document>
                """.trimIndent()
            )
        )
        val docxText = com.example.core.DocumentFileProcessor.extractDocxText(docxBytes)
        org.junit.Assert.assertNotNull(docxText)
        org.junit.Assert.assertTrue(docxText!!.contains("ReplyPilot Supplier Quote"))
        org.junit.Assert.assertTrue(docxText.contains("Total: ₦450,000"))

        val xlsxBytes = zipBytes(
            mapOf(
                "xl/sharedStrings.xml" to "<sst><si><t>Product</t></si><si><t>Brake Pad</t></si></sst>",
                "xl/worksheets/sheet1.xml" to "<worksheet><sheetData><row><c t=\"s\"><v>0</v></c><c t=\"s\"><v>1</v></c><c><v>28500</v></c></row></sheetData></worksheet>"
            )
        )
        val xlsxText = com.example.core.DocumentFileProcessor.extractXlsxText(xlsxBytes)
        org.junit.Assert.assertNotNull(xlsxText)
        org.junit.Assert.assertTrue(xlsxText!!.contains("Product | Brake Pad | 28500"))

        val pptxBytes = zipBytes(
            mapOf(
                "ppt/slides/slide1.xml" to "<p:sld><p:cSld><p:spTree><p:sp><p:txBody><a:p><a:r><a:t>Q4 Lagos Expansion</a:t></a:r></a:p></p:txBody></p:sp></p:spTree></p:cSld></p:sld>"
            )
        )
        val pptxText = com.example.core.DocumentFileProcessor.extractPptxText(pptxBytes)
        org.junit.Assert.assertNotNull(pptxText)
        org.junit.Assert.assertTrue(pptxText!!.contains("Slide 1"))
        org.junit.Assert.assertTrue(pptxText.contains("Q4 Lagos Expansion"))
    }

    @Test
    fun room_sql_database_persists_orders_waypoints_and_documents() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(
            context,
            com.example.data.sql.ReplyPilotSqlDatabase::class.java
        ).allowMainThreadQueries().build()
        try {
            val sqlRepo = com.example.data.sql.SqlOperationalRepository(db)
            val bizId = "biz_room_test"

            sqlRepo.syncOrdersToSql(
                businessId = bizId,
                orders = listOf(
                    Order(
                        id = "ord_r1",
                        orderNumber = "RP-701",
                        customerName = "Sadiq",
                        orderStatus = OrderStatus.COMPLETED.name,
                        paymentStatus = "PAID",
                        totalKobo = 3_000_000L,
                        amountPaidKobo = 3_000_000L,
                        outstandingKobo = 0L
                    ),
                    Order(
                        id = "ord_r2",
                        orderNumber = "RP-702",
                        customerName = "Amaka",
                        orderStatus = OrderStatus.PENDING.name,
                        paymentStatus = "UNPAID",
                        totalKobo = 1_500_000L,
                        amountPaidKobo = 0L,
                        outstandingKobo = 1_500_000L
                    )
                )
            )
            sqlRepo.recordRiderWaypoint(
                businessId = bizId,
                riderId = "rdr_1",
                deliveryId = "del_1",
                city = "Lagos",
                zone = "Ikeja Mainland Hub",
                lat = 6.6018,
                lng = 3.3515,
                speedKmh = 30L,
                trackingStatus = "EN_ROUTE"
            )
            sqlRepo.saveAnalyzedDocument(
                com.example.data.sql.AnalyzedDocumentEntity(
                    id = "doc_room_1",
                    businessId = bizId,
                    fileName = "price_list.xlsx",
                    mimeType = com.example.core.SupportedDocumentMimeTypes.XLSX,
                    fileSizeBytes = 4096L,
                    documentTitle = "2026 Price List",
                    documentType = "Price Sheet",
                    executiveSummary = "Updated OEM pricing",
                    keyPointsJson = "[]",
                    extractedFieldsJson = "[]",
                    suggestedAction = "Sync stock prices",
                    extractedContextText = "Camry 2015 Pad 28500",
                    modelUsed = "gemini-4-hydrogen"
                )
            )

            val metrics = db.sqlOrderSnapshotDao().observeMetrics(bizId)
            val wpList = db.riderGpsWaypointDao().observeWaypointsForBusiness(bizId)
            val docsList = db.analyzedDocumentDao().observeDocumentsForBusiness(bizId)

            val firstMetrics = metrics.first()
            assertEquals(2, firstMetrics.totalOrders)
            assertEquals(1, firstMetrics.completedOrders)
            assertEquals(4_500_000L, firstMetrics.totalSalesKobo)
            assertEquals(3_000_000L, firstMetrics.totalPaidKobo)
            assertEquals(1_500_000L, firstMetrics.totalOutstandingKobo)

            val firstWps = wpList.first()
            assertEquals(1, firstWps.size)
            assertEquals("Ikeja Mainland Hub", firstWps.first().zone)

            val firstDocs = docsList.first()
            assertEquals(1, firstDocs.size)
            assertEquals("2026 Price List", firstDocs.first().documentTitle)
        } finally {
            db.close()
        }
    }

    @Test
    fun ai_drafter_docs_tab_and_settings_sql_tab_render_and_trigger_actions() {
        var syncTriggered = false
        var exportedSql = ""

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.AiDrafterScreen(
                    business = sampleBusiness,
                    userAccount = UserAccount(fullName = "Chidi", aiCreditsLimit = 20L, aiCreditsUsed = 2L),
                    drafterState = com.example.ui.viewmodel.AiDrafterUiState.Idle,
                    coachReportState = null,
                    prefillCustomerName = null,
                    prefillEnquiry = null,
                    isExpanded = true,
                    docAnalysisState = com.example.ui.viewmodel.UiState.Success(
                        com.example.data.repository.DocumentAnalysisResult(
                            documentTitle = "Camry Parts Restock Quote",
                            documentType = "Supplier Quote",
                            executiveSummary = "Supplier quote covering 12 brake pad sets with 7-day net payment.",
                            keyPoints = listOf("12x Front Brake Pads at ₦18,000 each"),
                            extractedFields = listOf(com.example.data.repository.DocumentExtractedField("Total Value", "₦216,000")),
                            suggestedAction = "Update Stock cost price",
                            extractedContextText = "12x Front Brake Pads",
                            modelUsed = "gemini-4-hydrogen"
                        )
                    ),
                    onDraftReply = { _, _, _, _, _ -> },
                    onInsertIntoInbox = {},
                    onSaveAsQuickReply = { _, _, _ -> },
                    onGenerateCoachReport = {},
                    onOpenPricing = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_tab_doc_analyzer").performClick()
        composeRule.onNodeWithTag("doc_upload_button").assertIsDisplayed()
        composeRule.onNodeWithTag("doc_analysis_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Camry Parts Restock Quote").assertIsDisplayed()
        composeRule.onNodeWithTag("doc_qa_input").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settings_sql_database_tab_displays_metrics_and_triggers_sync() {
        var sqlSyncCount = 0
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.SettingsScreen(
                    business = sampleBusiness,
                    allBusinesses = listOf(sampleBusiness),
                    userAccount = UserAccount(fullName = "Chidi"),
                    staffMembers = emptyList(),
                    quickReplies = emptyList(),
                    previewPalette = null,
                    isExpanded = true,
                    sqlOrderMetrics = com.example.data.sql.SqlOrderMetricsTuple(
                        totalOrders = 5,
                        completedOrders = 3,
                        totalSalesKobo = 12_000_000L,
                        totalPaidKobo = 9_500_000L,
                        totalOutstandingKobo = 2_500_000L
                    ),
                    onSyncWorkspaceToSql = { sqlSyncCount++ },
                    onExportPostgresSqlDump = { "CREATE TABLE IF NOT EXISTS sql_order_snapshots();" },
                    onAnalyzeLogo = {},
                    onUpdateSettings = { _, _ -> },
                    onSwitchBusiness = {},
                    onCreateBusiness = {},
                    onSaveStaff = { _, _, _, _, _, _, _ -> },
                    onDeleteStaff = {},
                    onSaveQuickReply = { _, _, _, _ -> },
                    onDeleteQuickReply = {},
                    onExportCsv = { "" },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_tab_sql").performScrollTo().performClick()
        composeRule.onNodeWithTag("sql_database_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("sql_sync_now_button").performScrollTo().performClick()
        assertEquals(1, sqlSyncCount)
        composeRule.onNodeWithTag("sql_export_postgres_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun logo_branding_engine_persists_logo_and_extracts_accessible_palette() = kotlinx.coroutines.runBlocking<Unit> {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val bmp = android.graphics.Bitmap.createBitmap(64, 64, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(24, 92, 168)) // Lagos Navy logo
        val srcFile = java.io.File(context.cacheDir, "test_logo_navy.png")
        java.io.FileOutputStream(srcFile).use { fos ->
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()

        val outcome = com.example.core.LogoBrandingEngine.persistAndExtractLogo(
            context = context,
            uri = android.net.Uri.fromFile(srcFile),
            businessIdHint = "biz_navy_test"
        )
        assertTrue(outcome.extractedFromImage)
        assertNotNull(outcome.persistedLogoUri)
        assertTrue(outcome.persistedLogoUri!!.startsWith("file://"))
        assertTrue(outcome.palette.contrastRatio >= 4.5)
    }

    @Test
    fun onboarding_supports_optional_preset_theme_and_skipping_logo() {
        var capturedMode: com.example.data.model.BrandingMode? = null
        var capturedPalette: com.example.core.GeneratedBrandPalette? = null
        var capturedLogo: String? = "sentinel"

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.OnboardingScreen(
                    defaultOwnerName = "Amaka Eze",
                    defaultEmail = "amaka@store.ng",
                    isSaving = false,
                    canDismiss = false,
                    previewPalette = null,
                    onAnalyzeLogo = {},
                    onDismiss = {},
                    onComplete = { _, _, _, _, _, _, _, _, _, logo, mode, palette, _ ->
                        capturedLogo = logo
                        capturedMode = mode
                        capturedPalette = palette
                    }
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_upload_logo_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_business_name").performScrollTo().performTextInput("Amaka Textiles")
        composeRule.onNodeWithTag("onboarding_theme_preset_lagos_navy").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_age_consent_checkbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_policy_consent_checkbox").performScrollTo().performClick()
        composeRule.onNodeWithTag("onboarding_submit_button").performScrollTo().performClick()

        assertNull(capturedLogo)
        assertEquals(com.example.data.model.BrandingMode.MANUAL, capturedMode)
        assertEquals("#103A70", capturedPalette?.primaryHex)
    }

    @Test
    fun settings_appearance_cater_to_logo_toggle_presets_and_logo_removal_work() {
        var latestUpdates: Map<String, Any?>? = null
        var removeCount = 0
        var reextractCount = 0
        val logoBusiness = sampleBusiness.copy(
            logoUrl = "file:///tmp/sample_logo.png",
            brandingMode = com.example.data.model.BrandingMode.DEFAULT.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.SettingsScreen(
                    business = logoBusiness,
                    allBusinesses = listOf(logoBusiness),
                    userAccount = UserAccount(fullName = "Chidi"),
                    staffMembers = emptyList(),
                    quickReplies = emptyList(),
                    previewPalette = null,
                    isExpanded = true,
                    onAnalyzeLogo = {},
                    onExtractThemeFromExistingLogo = { reextractCount++ },
                    onRemoveBusinessLogo = { removeCount++ },
                    onUpdateSettings = { map, _ -> latestUpdates = map },
                    onSwitchBusiness = {},
                    onCreateBusiness = {},
                    onSaveStaff = { _, _, _, _, _, _, _ -> },
                    onDeleteStaff = {},
                    onSaveQuickReply = { _, _, _, _ -> },
                    onDeleteQuickReply = {},
                    onExportCsv = { "" },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_tab_appearance").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_cater_to_logo_switch").performScrollTo().performClick()
        assertEquals(1, reextractCount)

        composeRule.onNodeWithTag("brand_preset_terracotta").performScrollTo().performClick()
        assertEquals(com.example.data.model.BrandingMode.MANUAL.name, latestUpdates?.get("brandingMode"))
        assertEquals("#852714", latestUpdates?.get("brandPrimaryHex"))

        composeRule.onNodeWithTag("settings_theme_mode_dark").performScrollTo().performClick()
        assertEquals(com.example.data.model.ThemeMode.DARK.name, latestUpdates?.get("themeMode"))

        composeRule.onNodeWithTag("settings_remove_logo_button").performScrollTo().performClick()
        assertEquals(1, removeCount)
    }

    @Test
    fun invoice_pdf_generator_creates_valid_branded_pdf_and_downloads_to_storage() = kotlinx.coroutines.runBlocking<Unit> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val brandedBiz = sampleBusiness.copy(
            brandingMode = com.example.data.model.BrandingMode.MANUAL.name,
            brandPrimaryHex = "#1B4B7A",
            brandSecondaryHex = "#0E1F33",
            brandAccentHex = "#E6F0FA",
            bankName = "GTBank",
            accountName = "MTC Auto Spares",
            accountNumber = "0123456789"
        )
        val lineItem = OrderLineItem(
            productId = "p1",
            productName = "Toyota Camry Brake Pad Set",
            quantity = 2L,
            unitPriceKobo = 1_850_000L,
            costPriceKobo = 1_100_000L
        )
        val paidOrder = Order(
            id = "o_pdf_1",
            orderNumber = "RP-501",
            customerName = "Chinedu Obi",
            customerPhone = "+2348030001122",
            totalKobo = 3_700_000L,
            amountPaidKobo = 3_700_000L,
            outstandingKobo = 0L,
            items = listOf(lineItem.toMap())
        )

        val pdfBytes = com.example.core.InvoicePdfGenerator.generatePdfBytes(context, brandedBiz, paidOrder)
        assertTrue(pdfBytes.size > 500)
        val header = String(pdfBytes.take(8).toByteArray())
        assertTrue("Expected PDF header, got $header", header.startsWith("%PDF-1."))

        val cachedFile = com.example.core.InvoicePdfGenerator.savePdfToCacheForShare(context, brandedBiz, paidOrder)
        assertTrue(cachedFile.exists() && cachedFile.length() > 500L)

        val downloadRes = com.example.core.InvoicePdfGenerator.downloadPdfToDeviceDownloads(context, brandedBiz, paidOrder)
        assertTrue(downloadRes.success)
        assertTrue(downloadRes.fileName.endsWith(".pdf"))
    }

    @Test
    fun invoice_preview_dialog_renders_download_print_and_share_pdf_actions() {
        val order = Order(
            id = "o_ui_1",
            orderNumber = "RP-802",
            customerName = "Tunde Balogun",
            totalKobo = 2_000_000L,
            amountPaidKobo = 500_000L,
            outstandingKobo = 1_500_000L
        )
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.InvoicePreviewDialog(
                    business = sampleBusiness,
                    order = order,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("invoice_download_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_print_pdf_button").assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_share_pdf_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_download_pdf_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("invoice_pdf_saved_banner")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("invoice_pdf_saved_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun biometric_security_manager_persists_settings_and_lock_screen_renders_cleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.security.BiometricSecurityManager.setAppLockEnabled(context, true)
        com.example.security.BiometricSecurityManager.setLockOnBackground(context, false)
        com.example.security.BiometricSecurityManager.setProtectSensitiveExports(context, true)
        com.example.security.BiometricSecurityManager.recordSuccessfulUnlock(context, 1_750_000_000_000L)

        val loaded = com.example.security.BiometricSecurityManager.loadSettings(context)
        assertTrue(loaded.appLockEnabled)
        assertEquals(false, loaded.lockOnBackground)
        assertTrue(loaded.protectSensitiveExports)
        assertEquals(1_750_000_000_000L, loaded.lastUnlockedMillis)

        var unlockClicked = 0
        var signOutClicked = 0
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.BiometricLockScreen(
                    businessName = sampleBusiness.name,
                    logoUrl = null,
                    availability = com.example.security.BiometricAvailability.NONE_ENROLLED,
                    errorMessage = "Test prompt cancelled",
                    onUnlockClick = { unlockClicked++ },
                    onSignOut = { signOutClicked++ }
                )
            }
        }

        composeRule.onNodeWithTag("biometric_lock_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Test prompt cancelled").assertIsDisplayed()
        composeRule.onNodeWithTag("biometric_unlock_button").performClick()
        assertEquals(1, unlockClicked)
        composeRule.onNodeWithTag("biometric_lock_signout_button").performClick()
        assertEquals(1, signOutClicked)
    }

    @Test
    fun settings_security_tab_toggles_app_lock_and_export_protection() {
        var toggledAppLock: Boolean? = null
        var toggledExportLock: Boolean? = null
        var testedPrompt = 0
        var lockedNow = 0

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.SettingsScreen(
                    business = sampleBusiness,
                    allBusinesses = listOf(sampleBusiness),
                    userAccount = UserAccount(fullName = "Chidi"),
                    staffMembers = emptyList(),
                    quickReplies = emptyList(),
                    previewPalette = null,
                    isExpanded = true,
                    securitySettings = com.example.security.BiometricSecuritySettings(
                        appLockEnabled = true,
                        lockOnBackground = true,
                        protectSensitiveExports = false
                    ),
                    onToggleAppLock = { toggledAppLock = it },
                    onToggleProtectExports = { toggledExportLock = it },
                    onTestBiometricPrompt = { testedPrompt++ },
                    onLockAppNow = { lockedNow++ },
                    onAnalyzeLogo = {},
                    onUpdateSettings = { _, _ -> },
                    onSwitchBusiness = {},
                    onCreateBusiness = {},
                    onSaveStaff = { _, _, _, _, _, _, _ -> },
                    onDeleteStaff = {},
                    onSaveQuickReply = { _, _, _, _ -> },
                    onDeleteQuickReply = {},
                    onExportCsv = { "" },
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("settings_tab_security").performScrollTo().performClick()
        composeRule.onNodeWithTag("settings_security_card").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_biometric_app_lock_switch").performScrollTo().performClick()
        assertEquals(false, toggledAppLock)

        composeRule.onNodeWithTag("settings_biometric_sensitive_actions_switch").performScrollTo().performClick()
        assertEquals(true, toggledExportLock)

        composeRule.onNodeWithTag("settings_test_biometric_button").performScrollTo().performClick()
        assertEquals(1, testedPrompt)

        composeRule.onNodeWithTag("settings_lock_now_button").performScrollTo().performClick()
        assertEquals(1, lockedNow)
    }

    @Test
    fun custom_brand_theme_updates_canvas_background_and_mesh_aura_tokens() {
        var capturedTokens: com.example.ui.theme.ReplyPilotBrandTokens? = null
        composeRule.setContent {
            ReplyPilotTheme(
                brandingMode = com.example.data.model.BrandingMode.MANUAL,
                themeMode = com.example.data.model.ThemeMode.LIGHT,
                primaryHex = "#9E3B26",
                secondaryHex = "#26120E",
                accentHex = "#FCEBE7"
            ) {
                capturedTokens = com.example.ui.theme.LocalBrandTokens.current
                com.example.ui.components.BrandAuraBackground(
                    modifier = androidx.compose.ui.Modifier.testTag("custom_aura_bg")
                ) {
                    com.example.ui.components.HeroGradientBanner {
                        androidx.compose.material3.Text("Terracotta Studio", color = androidx.compose.ui.graphics.Color.White)
                    }
                }
            }
        }

        composeRule.onNodeWithTag("custom_aura_bg").assertIsDisplayed()
        composeRule.onNodeWithText("Terracotta Studio").assertIsDisplayed()
        val t = capturedTokens!!
        assertTrue(com.example.ui.theme.ReplyPilotCanvasLight != t.canvasBackground)
        assertTrue(com.example.ui.theme.ReplyPilotMintAccent != t.auraPrimary)
        assertTrue(t.auraPrimary != t.auraComplement)
        assertTrue(t.canvasBackground.red > t.canvasBackground.green)
    }

    @Test
    fun atmosphere_palette_shifts_canvas_and_complementary_aura_from_brand_color() {
        val emerald = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF176B4D),
            secondary = androidx.compose.ui.graphics.Color(0xFF10251F),
            isDark = false
        )
        val navyLight = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF1B4B7A),
            secondary = androidx.compose.ui.graphics.Color(0xFF0E1F33),
            isDark = false
        )
        val navyDark = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF1B4B7A),
            secondary = androidx.compose.ui.graphics.Color(0xFF0E1F33),
            isDark = true
        )
        val terracottaLight = com.example.core.LogoBrandingEngine.deriveAtmospherePalette(
            primary = androidx.compose.ui.graphics.Color(0xFF9E3B26),
            secondary = androidx.compose.ui.graphics.Color(0xFF26120E),
            isDark = false
        )

        assertTrue(emerald.canvasBackground != navyLight.canvasBackground)
        assertTrue(navyLight.canvasBackground != terracottaLight.canvasBackground)
        assertTrue(emerald.darkCardSurface != navyDark.darkCardSurface)
        assertTrue(navyLight.auraPrimary != navyLight.auraComplement)
        assertTrue(terracottaLight.auraPrimary != terracottaLight.auraComplement)
        assertTrue(navyLight.canvasBackground.blue > navyLight.canvasBackground.red)
        assertTrue(terracottaLight.canvasBackground.red > terracottaLight.canvasBackground.blue)
    }

    @Test
    fun default_replypilot_theme_uses_light_mode_and_normal_emerald_green() {
        var tokens: com.example.ui.theme.ReplyPilotBrandTokens? = null
        composeRule.setContent {
            ReplyPilotTheme {
                tokens = com.example.ui.theme.LocalBrandTokens.current
                androidx.compose.material3.Text("Normal Emerald")
            }
        }
        val t = tokens!!
        assertEquals(false, t.isDark)
        assertEquals(false, t.isCustomBrand)
        assertEquals(com.example.ui.theme.ReplyPilotCanvasLight, t.canvasBackground)
        assertEquals(com.example.ui.theme.ReplyPilotPrimaryGreen, t.primaryBrand)
        assertEquals(com.example.ui.theme.ReplyPilotMintAccent, t.heroHighlight)
    }

    @Test
    fun shell_and_onboarding_quick_theme_toggles_switch_light_and_dark_mode() {
        var shellToggleCount = 0
        var onboardingToggleCount = 0
        composeRule.setContent {
            ReplyPilotTheme(themeMode = com.example.data.model.ThemeMode.LIGHT) {
                Box(modifier = Modifier.size(1000.dp, 900.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.DASHBOARD,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi"),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = true,
                        actingRole = StaffRole.OWNER,
                        onToggleThemeMode = { shellToggleCount++ },
                        onNavigate = {},
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) {
                        com.example.ui.screens.OnboardingScreen(
                            defaultOwnerName = "Chidi",
                            defaultEmail = "chidi@example.com",
                            isSaving = false,
                            canDismiss = false,
                            previewPalette = null,
                            themeMode = com.example.data.model.ThemeMode.LIGHT,
                            onToggleThemeMode = { onboardingToggleCount++ },
                            onAnalyzeLogo = {},
                            onDismiss = {},
                            onComplete = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("sidebar_theme_toggle_button").performClick()
        assertEquals(1, shellToggleCount)

        composeRule.onNodeWithTag("onboarding_theme_mode_toggle").performClick()
        assertEquals(1, onboardingToggleCount)
    }

    @Test
    fun tutorial_screen_filters_tracks_completion_and_runs_interactive_tour() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.core.TutorialProgressManager.resetProgress(context)

        var navigatedTo: String? = null
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.TutorialScreen(
                    business = sampleBusiness,
                    isExpanded = true,
                    onNavigate = { navigatedTo = it }
                )
            }
        }

        composeRule.onNodeWithTag("tutorial_progress_pill").assertTextContains("0 / 8 completed")
        composeRule.onNodeWithTag("tutorial_complete_workspace_setup").performScrollTo().performClick()
        composeRule.onNodeWithTag("tutorial_progress_pill").assertTextContains("1 / 8 completed")
        assertTrue(
            com.example.core.TutorialProgressManager.loadCompletedGuideIds(context)
                .contains("workspace_setup")
        )

        composeRule.onNodeWithTag("tutorial_category_delivery_maps").performScrollTo().performClick()
        composeRule.onNodeWithTag("tutorial_card_google_maps_rider_tracking").assertIsDisplayed()

        composeRule.onNodeWithTag("tutorial_category_all").performScrollTo().performClick()
        composeRule.onNodeWithTag("tutorial_start_tour_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("tour_next_button").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("tour_try_feature_button").performClick()
        assertEquals(Routes.AI_DRAFTER, navigatedTo)
    }

    @Test
    fun sidebar_and_dashboard_expose_user_guide_navigation() {
        var navigatedRoute: String? = null
        composeRule.setContent {
            ReplyPilotTheme {
                Box(modifier = Modifier.size(1000.dp, 900.dp)) {
                    ReplyPilotShell(
                        currentRoute = Routes.DASHBOARD,
                        activeBusiness = sampleBusiness,
                        allBusinesses = listOf(sampleBusiness),
                        userAccount = UserAccount(fullName = "Chidi"),
                        snackbarHostState = SnackbarHostState(),
                        isCloudAuthenticated = true,
                        actingRole = StaffRole.OWNER,
                        onNavigate = { navigatedRoute = it },
                        onSwitchBusiness = {},
                        onCreateNewBusiness = {},
                        onSignOut = {}
                    ) { isExpanded ->
                        com.example.ui.screens.DashboardScreen(
                            business = sampleBusiness,
                            conversations = emptyList(),
                            leads = emptyList(),
                            orders = emptyList(),
                            payments = emptyList(),
                            products = emptyList(),
                            followUps = emptyList(),
                            isExpanded = isExpanded,
                            onNavigate = { navigatedRoute = it },
                            onToggleFollowUp = {}
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("nav_tutorial").performScrollTo().performClick()
        assertEquals(Routes.TUTORIAL, navigatedRoute)

        composeRule.onNodeWithTag("dashboard_open_tutorial_button").performScrollTo().performClick()
        assertEquals(Routes.TUTORIAL, navigatedRoute)
    }

    @Test
    fun optional_app_pin_hashes_salts_verifies_and_clears_cleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.security.BiometricSecurityManager.clearCustomPin(context)
        com.example.security.BiometricSecurityManager.setRequireSecurityOnLogin(context, false)

        val initial = com.example.security.BiometricSecurityManager.loadSettings(context)
        assertEquals(false, initial.pinEnabled)
        assertEquals(false, initial.requireSecurityOnLogin)

        val afterSet = com.example.security.BiometricSecurityManager.setCustomPin(context, "2580")
        assertTrue(afterSet.pinEnabled)
        assertEquals(4, afterSet.pinLength)
        assertTrue(com.example.security.BiometricSecurityManager.verifyPin(context, "2580"))
        assertEquals(false, com.example.security.BiometricSecurityManager.verifyPin(context, "0000"))

        val prefs = context.getSharedPreferences("replypilot_biometric_security", Context.MODE_PRIVATE)
        val rawAll = prefs.all.values.joinToString("|")
        assertTrue("Raw PIN must not be stored in plaintext", !rawAll.contains("2580"))

        val afterClear = com.example.security.BiometricSecurityManager.clearCustomPin(context)
        assertEquals(false, afterClear.pinEnabled)
        assertEquals(false, com.example.security.BiometricSecurityManager.verifyPin(context, "2580"))
    }

    @Test
    fun biometric_lock_screen_accepts_optional_pin_keypad_unlock() {
        var verifiedPin: String? = null
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.BiometricLockScreen(
                    businessName = sampleBusiness.name,
                    logoUrl = null,
                    availability = com.example.security.BiometricAvailability.NONE_ENROLLED,
                    errorMessage = null,
                    pinEnabled = true,
                    expectedPinLength = 4,
                    onVerifyPin = { verifiedPin = it },
                    onUnlockClick = {},
                    onSignOut = {}
                )
            }
        }

        composeRule.onNodeWithTag("pin_dots_indicator").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_key_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_key_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_key_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_key_4").performScrollTo().performClick()

        assertEquals("1234", verifiedPin)
    }

    @Test
    fun auth_screen_supports_optional_login_security_with_pin_and_biometrics() {
        var deviceModeEntered = 0
        var biometricLoginTriggered = 0
        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.AuthScreen(
                    securitySettings = com.example.security.BiometricSecuritySettings(
                        appLockEnabled = true,
                        requireSecurityOnLogin = true,
                        pinEnabled = true,
                        pinLength = 4
                    ),
                    biometricAvailability = com.example.security.BiometricAvailability.READY,
                    onBiometricLogin = { onVerified, _ ->
                        biometricLoginTriggered++
                        onVerified()
                    },
                    onVerifyPinLogin = { it == "4321" },
                    onSaveOptionalPin = { _, _, _ -> },
                    onToggleLoginSecurity = {},
                    onAuthSuccess = {},
                    onContinueWithoutSignIn = { deviceModeEntered++ }
                )
            }
        }

        composeRule.onNodeWithTag("auth_biometric_login_button").performScrollTo().performClick()
        assertEquals(1, biometricLoginTriggered)
        assertEquals(1, deviceModeEntered)

        composeRule.onNodeWithTag("auth_pin_login_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_prompt_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_key_4").performClick()
        composeRule.onNodeWithTag("pin_key_3").performClick()
        composeRule.onNodeWithTag("pin_key_2").performClick()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        assertEquals(2, deviceModeEntered)
    }

    @Test
    fun security_settings_section_exposes_optional_login_lock_and_pin_setup_dialog() {
        var toggledLoginSecurity: Boolean? = null
        var savedPin: String? = null
        composeRule.setContent {
            ReplyPilotTheme {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    com.example.ui.screens.SecuritySettingsSection(
                        securitySettings = com.example.security.BiometricSecuritySettings(
                            appLockEnabled = false,
                            requireSecurityOnLogin = false,
                            pinEnabled = false
                        ),
                        availability = com.example.security.BiometricAvailability.NONE_ENROLLED,
                        onToggleAppLock = {},
                        onToggleBackgroundLock = {},
                        onToggleProtectExports = {},
                        onToggleRequireLoginSecurity = { toggledLoginSecurity = it },
                        onSetCustomPin = { pin, _, _ -> savedPin = pin },
                        onClearCustomPin = {},
                        onTestBiometricPrompt = {},
                        onLockAppNow = {},
                        onOpenDeviceSecuritySettings = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("settings_login_security_switch").performScrollTo().performClick()
        assertEquals(true, toggledLoginSecurity)

        composeRule.onNodeWithTag("settings_setup_pin_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("pin_setup_dialog").assertIsDisplayed()

        // Enter 4-digit PIN twice (7-8-9-0 -> confirm 7-8-9-0)
        listOf("7", "8", "9", "0", "7", "8", "9", "0").forEach { d ->
            composeRule.onNodeWithTag("pin_key_$d").performScrollTo().performClick()
        }
        assertEquals("7890", savedPin)
    }

    @Test
    @Config(qualifiers = "w1000dp-h900dp")
    fun inbox_ai_order_and_payment_link_flow() {
        val conv = com.example.data.model.Conversation(
            id = "conv_order_1",
            customerName = "Sadiq Bello",
            customerPhone = "+2348091234567",
            channel = com.example.data.model.ChannelType.WHATSAPP.name,
            lastMessagePreview = "Send 2 Camry brake pads to 15 Admiralty Way Lekki",
            status = com.example.data.model.ConversationStatus.NEW.name,
            handoverState = com.example.data.model.HandoverState.AI_ASSISTED.name
        )
        val msg = com.example.data.model.ChatMessage(
            id = "msg_order_1",
            conversationId = "conv_order_1",
            senderType = com.example.data.model.MessageSenderType.CUSTOMER.name,
            senderName = "Sadiq Bello",
            body = "Please send 2 Camry brake pads to 15 Admiralty Way, Lekki. Can I pay online?"
        )
        val prod = Product(
            id = "prod_camry_pad",
            name = "Toyota Camry Brake Pad",
            sku = "TOY-PAD-1",
            sellingPriceKobo = 2_500_000L,
            costPriceKobo = 1_800_000L,
            availableQty = 12L
        )
        val paystackBusiness = sampleBusiness.copy(
            paymentGatewayEnabled = true,
            paymentGatewayProvider = com.example.data.model.PaymentGatewayProvider.PAYSTACK.name,
            paymentGatewayCheckoutUrl = "https://paystack.shop/pay/chidi-autos"
        )

        val extractState = androidx.compose.runtime.mutableStateOf<com.example.ui.viewmodel.UiState<com.example.data.repository.InboxOrderExtraction>?>(null)
        val outcome = androidx.compose.runtime.mutableStateOf<com.example.ui.viewmodel.InboxCreatedOrderOutcome?>(null)
        var capturedSentText: String? = null
        var extractRequestedCount = 0

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.InboxScreen(
                    business = paystackBusiness,
                    conversations = listOf(conv),
                    messages = listOf(msg),
                    customers = emptyList(),
                    quickReplies = emptyList(),
                    staffMembers = emptyList(),
                    pendingDraft = null,
                    isExpanded = true,
                    onConsumeDraft = { null },
                    onCreateConversation = { _, _, _, _, _ -> },
                    onSendMessage = { _, body, _ -> capturedSentText = body },
                    onUpdateStatus = { _, _ -> },
                    onTriggerHandover = { _, _, _ -> },
                    onOpenAiDrafter = {},
                    products = listOf(prod),
                    orderExtractState = extractState.value,
                    createdOrderOutcome = outcome.value,
                    onExtractOrderFromConversation = {
                        extractRequestedCount++
                        extractState.value = com.example.ui.viewmodel.UiState.Success(
                            com.example.data.repository.InboxOrderExtraction(
                                customerName = "Sadiq Bello",
                                customerPhone = "+2348091234567",
                                lineItems = listOf(
                                    com.example.data.repository.ExtractedOrderLineItem(
                                        productId = prod.id,
                                        productName = prod.name,
                                        quantity = 2L,
                                        unitPriceKobo = prod.sellingPriceKobo,
                                        costPriceKobo = prod.costPriceKobo
                                    )
                                ),
                                suggestedDiscountKobo = 0L,
                                deliveryFeeKobo = 350_000L,
                                deliveryAddress = "15 Admiralty Way, Lekki",
                                deliveryState = "Lagos",
                                paymentMethod = com.example.data.model.PaymentMethod.ONLINE_GATEWAY,
                                notes = "Customer requested Lekki delivery",
                                confidenceSummary = "Extracted 2x Toyota Camry Brake Pad for Lekki delivery.",
                                modelUsed = "gemini-4-hydrogen"
                            )
                        )
                    },
                    onCreateOrderFromInbox = { _, cName, cPhone, items, _, deliveryKobo, _, _, _, _ ->
                        val total = items.sumOf { it.unitPriceKobo * it.quantity } + deliveryKobo
                        val link = paystackBusiness.buildPaymentCheckoutUrl("RP-8821", total)!!
                        outcome.value = com.example.ui.viewmodel.InboxCreatedOrderOutcome(
                            orderNumber = "RP-8821",
                            customerName = cName,
                            customerPhone = cPhone,
                            totalKobo = total,
                            outstandingKobo = total,
                            paymentLink = link,
                            customerPaymentMessage = "Hi Sadiq, order RP-8821 is ready! Pay securely: $link",
                            whatsappLaunchUrl = "https://wa.me/2348091234567?text=Hi"
                        )
                    },
                    onClearInboxOrderStates = {
                        extractState.value = null
                        outcome.value = null
                    }
                )
            }
        }

        composeRule.onNodeWithTag("conv_card_conv_order_1").performClick()
        composeRule.onNodeWithTag("inbox_ai_create_order_button").performClick()
        assertEquals(1, extractRequestedCount)

        composeRule.onNodeWithTag("inbox_ai_extract_success").assertIsDisplayed()
        composeRule.onNodeWithTag("inbox_confirm_ai_order_button").performClick()

        composeRule.onNodeWithTag("inbox_order_created_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("inbox_insert_payment_link_button").performClick()

        composeRule.onNodeWithTag("inbox_send_button").performClick()
        assertTrue(capturedSentText?.contains("RP-8821") == true)
        assertTrue(capturedSentText?.contains("https://paystack.shop/pay/chidi-autos") == true)
    }

    @Test
    fun unified_customers_crm_hub_switches_between_profiles_leads_and_followups() {
        val customer = com.example.data.model.Customer(
            id = "cust_1",
            name = "Ngozi Adeyemi",
            phone = "+2348031112233",
            state = "Lagos",
            totalOrders = 3L,
            totalSpentKobo = 4_500_000L,
            tags = listOf("VIP", "Repeat")
        )
        val lead = com.example.data.model.Lead(
            id = "lead_1",
            customerName = "Emeka Nwosu",
            phone = "+2348094445566",
            sourceChannel = com.example.data.model.ChannelType.WHATSAPP.name,
            buyingIntent = com.example.data.model.BuyingIntent.READY_TO_BUY.name,
            estimatedValueKobo = 2_200_000L,
            stage = com.example.data.model.LeadStage.NEGOTIATING.name
        )
        val followUp = com.example.data.model.FollowUp(
            id = "fu_1",
            customerName = "Ngozi Adeyemi",
            title = "Confirm dispatch address",
            dueDateIso = "2026-12-20",
            dueTime = "14:00",
            priority = com.example.data.model.FollowUpPriority.HIGH.name,
            status = com.example.data.model.FollowUpStatus.PENDING.name
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.CustomersScreen(
                    business = sampleBusiness,
                    customers = listOf(customer),
                    orders = emptyList(),
                    payments = emptyList(),
                    conversations = emptyList(),
                    followUps = listOf(followUp),
                    isExpanded = true,
                    onSaveCustomer = { _, _, _, _, _, _, _, _, _, _, _ -> },
                    onDeleteCustomer = {},
                    leads = listOf(lead)
                )
            }
        }

        composeRule.onNodeWithTag("crm_tab_profiles").assertIsDisplayed()
        composeRule.onNodeWithTag("customer_card_cust_1").assertIsDisplayed()

        composeRule.onNodeWithTag("crm_tab_leads").performClick()
        composeRule.onNodeWithTag("leads_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("lead_card_lead_1").assertIsDisplayed()

        composeRule.onNodeWithTag("crm_tab_followups").performClick()
        composeRule.onNodeWithTag("followups_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("followup_card_fu_1").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w1000dp-h900dp")
    fun whatsapp_chat_styling_renders_read_ticks_and_internal_notes() {
        val conv = com.example.data.model.Conversation(
            id = "conv_wa_style",
            customerName = "Amina Yusuf",
            customerPhone = "+2348050001122",
            channel = com.example.data.model.ChannelType.WHATSAPP.name,
            lastMessagePreview = "Thank you, order confirmed!",
            status = com.example.data.model.ConversationStatus.NEW.name,
            handoverState = com.example.data.model.HandoverState.AI_ASSISTED.name
        )
        val incoming = com.example.data.model.ChatMessage(
            id = "m_in",
            conversationId = conv.id,
            senderType = com.example.data.model.MessageSenderType.CUSTOMER.name,
            senderName = "Amina Yusuf",
            body = "Hi, do you deliver to Abuja?"
        )
        val outgoingRead = com.example.data.model.ChatMessage(
            id = "m_out",
            conversationId = conv.id,
            senderType = com.example.data.model.MessageSenderType.AI_DRAFT.name,
            senderName = "ReplyPilot AI",
            body = "Yes! Same-day dispatch to Abuja is available.",
            deliveryStatus = com.example.data.model.DeliveryMsgStatus.READ.name
        )
        val note = com.example.data.model.ChatMessage(
            id = "m_note",
            conversationId = conv.id,
            senderType = com.example.data.model.MessageSenderType.STAFF.name,
            senderName = "Chidi",
            body = "Priority customer - include receipt",
            internalNote = true
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.InboxScreen(
                    business = sampleBusiness,
                    conversations = listOf(conv),
                    messages = listOf(incoming, outgoingRead, note),
                    customers = emptyList(),
                    quickReplies = emptyList(),
                    staffMembers = emptyList(),
                    pendingDraft = null,
                    isExpanded = true,
                    onConsumeDraft = { null },
                    onCreateConversation = { _, _, _, _, _ -> },
                    onSendMessage = { _, _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onTriggerHandover = { _, _, _ -> },
                    onOpenAiDrafter = {}
                )
            }
        }

        composeRule.onNodeWithTag("conv_card_conv_wa_style").performClick()
        composeRule.onNodeWithTag("inbox_messages_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Yes! Same-day dispatch to Abuja is available."))
        composeRule.onNodeWithText("Yes! Same-day dispatch to Abuja is available.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Read").assertIsDisplayed()
        composeRule.onNodeWithTag("inbox_messages_list")
            .performScrollToNode(androidx.compose.ui.test.hasText("Internal Staff Note"))
        composeRule.onNodeWithText("Internal Staff Note").assertIsDisplayed()
    }

    @Test
    fun whatsapp_cloud_client_builds_wame_fallback_and_cloud_payload() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.core.WhatsAppCloudClient.clearAll(context)

        val wameUrl = com.example.core.WhatsAppCloudClient.buildWaMeUrl("0803 123 4567", "Order RP-101 confirmed")
        assertTrue(wameUrl.startsWith("https://wa.me/2348031234567?text="))
        assertTrue(wameUrl.contains("Order%20RP-101"))

        val payloadJson = org.json.JSONObject(
            com.example.core.WhatsAppCloudClient.buildCloudTextPayloadJson("2348031234567", "Hello customer")
        )
        assertEquals("whatsapp", payloadJson.getString("messaging_product"))
        assertEquals("2348031234567", payloadJson.getString("to"))
        assertEquals("Hello customer", payloadJson.getJSONObject("text").getString("body"))

        val bizNoToken = sampleBusiness.copy(whatsappConnected = true, whatsappPhoneNumberId = "1234567890")
        org.junit.Assert.assertFalse(com.example.core.WhatsAppCloudClient.isCloudApiReady(context, bizNoToken))
        val fallbackResult = com.example.core.WhatsAppCloudClient.sendTextMessage(
            context = context,
            business = bizNoToken,
            recipientPhone = "08031234567",
            messageBody = "Invoice ready"
        )
        org.junit.Assert.assertFalse(fallbackResult.dispatchedViaCloudApi)
        assertTrue(fallbackResult.whatsappUrl.startsWith("https://wa.me/2348031234567"))

        com.example.core.WhatsAppCloudClient.saveAccessToken(context, bizNoToken.id, "EAAG_test_token")
        assertTrue(com.example.core.WhatsAppCloudClient.isCloudApiReady(context, bizNoToken))
        assertEquals("EAAG_test_token", com.example.core.WhatsAppCloudClient.loadAccessToken(context, bizNoToken.id))
        com.example.core.WhatsAppCloudClient.clearAll(context)
    }

    @Test
    @Config(qualifiers = "w1000dp-h900dp")
    fun pricing_screen_shows_play_billing_status_subscriptions_and_topup_packs() {
        var switchedPlan: com.example.data.model.AiPlan? = null
        var purchasedPack: com.example.billing.AiCreditTopUpPack? = null
        var restoreCount = 0
        var manageCount = 0

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.PricingScreen(
                    userAccount = UserAccount(
                        fullName = "Chidi Okafor",
                        aiPlan = com.example.data.model.AiPlan.FREE.name,
                        aiCreditsUsed = 20L,
                        aiCreditsLimit = 20L
                    ),
                    usageLogs = emptyList(),
                    isExpanded = true,
                    billingState = com.example.billing.PlayBillingUiState(
                        isConnected = true,
                        isStoreAvailable = true,
                        statusMessage = "Play Store catalog ready"
                    ),
                    onSwitchPlan = { switchedPlan = it },
                    onPurchaseTopUp = { purchasedPack = it },
                    onRestorePurchases = { restoreCount++ },
                    onManagePlaySubscriptions = { manageCount++ }
                )
            }
        }

        composeRule.onNodeWithTag("pricing_billing_status_card").assertIsDisplayed()
        composeRule.onNodeWithTag("pricing_restore_purchases_button").performClick()
        assertEquals(1, restoreCount)
        composeRule.onNodeWithTag("pricing_manage_play_button").performClick()
        assertEquals(1, manageCount)

        composeRule.onNodeWithTag("pricing_lazy_column")
            .performScrollToNode(hasTestTag("switch_plan_STARTER"))
        composeRule.onNodeWithTag("plan_card_STARTER").assertIsDisplayed()
        composeRule.onNodeWithText("₦15,000 / month").assertIsDisplayed()
        composeRule.onNodeWithTag("switch_plan_STARTER").performClick()
        assertEquals(com.example.data.model.AiPlan.STARTER, switchedPlan)

        composeRule.onNodeWithTag("pricing_lazy_column")
            .performScrollToNode(hasTestTag("buy_topup_PACK_500"))
        composeRule.onNodeWithTag("topup_pack_PACK_500").assertIsDisplayed()
        composeRule.onNodeWithTag("buy_topup_PACK_500").performClick()
        assertEquals(com.example.billing.AiCreditTopUpPack.PACK_500, purchasedPack)
    }

    @Test
    @Config(qualifiers = "w1000dp-h900dp")
    fun inbox_receipt_verification_dialog_prefills_and_confirms_payment() {
        val conv = com.example.data.model.Conversation(
            id = "conv_rec_1",
            customerName = "Amaka Nwosu",
            customerPhone = "+2348055554444",
            channel = com.example.data.model.ChannelType.WHATSAPP.name,
            lastMessagePreview = "I just sent transfer for RP-905",
            status = com.example.data.model.ConversationStatus.NEW.name,
            handoverState = com.example.data.model.HandoverState.AI_ASSISTED.name
        )
        val order = Order(
            id = "ord_rec_1",
            orderNumber = "RP-905",
            customerName = "Amaka Nwosu",
            customerPhone = "+2348055554444",
            totalKobo = 4_500_000L,
            amountPaidKobo = 0L,
            outstandingKobo = 4_500_000L
        )
        var confirmedAmount = 0L
        var confirmedRef: String? = null
        var confirmedNotifyWa = false

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.InboxScreen(
                    business = sampleBusiness,
                    conversations = listOf(conv),
                    messages = emptyList(),
                    customers = emptyList(),
                    quickReplies = emptyList(),
                    staffMembers = emptyList(),
                    pendingDraft = null,
                    isExpanded = true,
                    onConsumeDraft = { null },
                    onCreateConversation = { _, _, _, _, _ -> },
                    onSendMessage = { _, _, _ -> },
                    onUpdateStatus = { _, _ -> },
                    onTriggerHandover = { _, _, _ -> },
                    onOpenAiDrafter = {},
                    orders = listOf(order),
                    receiptVerifyState = com.example.ui.viewmodel.UiState.Success(
                        com.example.data.repository.ReceiptVerificationResult(
                            isValidReceipt = true,
                            amountNaira = 45_000L,
                            amountKobo = 4_500_000L,
                            senderName = "AMAKA NWOSU",
                            bankOrProvider = "GTBank Transfer",
                            paymentMethod = com.example.data.model.PaymentMethod.BANK_TRANSFER,
                            referenceNumber = "GTB-994411",
                            transactionDate = "2026-12-20",
                            confidenceSummary = "Matches GTBank receipt for ₦45,000.",
                            modelUsed = "gemini-4-hydrogen"
                        )
                    ),
                    onConfirmVerifiedReceipt = { _, amtKobo, _, ref, notifyWa, _ ->
                        confirmedAmount = amtKobo
                        confirmedRef = ref
                        confirmedNotifyWa = notifyWa
                    }
                )
            }
        }

        composeRule.onNodeWithTag("conv_card_conv_rec_1").performClick()
        composeRule.onNodeWithTag("inbox_verify_receipt_button").performClick()
        composeRule.onNodeWithTag("inbox_receipt_verify_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_verify_result_card").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_verify_confirm_button").performClick()

        assertEquals(4_500_000L, confirmedAmount)
        assertEquals("GTBank Transfer · GTB-994411", confirmedRef)
        assertTrue(confirmedNotifyWa)
    }

    @Test
    fun orders_screen_and_invoice_dialog_display_ledger_and_whatsapp_receipt_cta() {
        val unpaidOrder = Order(
            id = "o_unpaid",
            orderNumber = "RP-310",
            customerName = "Bola Adesina",
            customerPhone = "+2348020001122",
            totalKobo = 3_000_000L,
            amountPaidKobo = 1_000_000L,
            outstandingKobo = 2_000_000L,
            orderStatus = OrderStatus.CONFIRMED.name,
            paymentStatus = com.example.data.model.PaymentStatus.PARTIALLY_PAID.name
        )
        val paidOrder = Order(
            id = "o_paid",
            orderNumber = "RP-311",
            customerName = "Sadiq Bello",
            customerPhone = "+2348090001122",
            totalKobo = 1_500_000L,
            amountPaidKobo = 1_500_000L,
            outstandingKobo = 0L,
            orderStatus = OrderStatus.COMPLETED.name,
            paymentStatus = com.example.data.model.PaymentStatus.PAID.name
        )
        val paymentRec = com.example.data.model.PaymentRecord(
            id = "pay_1",
            orderId = "o_unpaid",
            orderNumber = "RP-310",
            customerName = "Bola Adesina",
            amountKobo = 1_000_000L,
            method = com.example.data.model.PaymentMethod.BANK_TRANSFER.name,
            kind = com.example.data.model.PaymentKind.PAYMENT.name,
            reference = "OPAY-7712"
        )
        var sentWaOrderId: String? = null
        var sentWaText: String? = null

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.OrdersScreen(
                    business = sampleBusiness,
                    orders = listOf(unpaidOrder, paidOrder),
                    customers = emptyList(),
                    products = emptyList(),
                    isExpanded = true,
                    onCreateOrder = { _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onTransitionOrderStatus = { _, _ -> },
                    onRecordPayment = { _, _, _, _, _ -> },
                    onDeleteOrder = {},
                    payments = listOf(paymentRec),
                    onSendWhatsAppReceipt = { ord, txt ->
                        sentWaOrderId = ord.id
                        sentWaText = txt
                    }
                )
            }
        }

        composeRule.onNodeWithTag("orders_kpi_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("orders_filter_balance_due").performClick()
        composeRule.onNodeWithTag("order_card_o_unpaid").assertIsDisplayed()
        composeRule.onNodeWithTag("order_card_o_paid").assertDoesNotExist()
        composeRule.onNodeWithTag("order_scan_receipt_o_unpaid").assertIsDisplayed()

        composeRule.onNodeWithTag("order_invoice_o_unpaid").performClick()
        composeRule.onNodeWithTag("invoice_payment_row_pay_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("invoice_send_whatsapp_button").performScrollTo().performClick()

        assertEquals("o_unpaid", sentWaOrderId)
        assertTrue(sentWaText?.contains("RP-310") == true)
    }

    @Test
    fun stock_screen_filters_low_stock_and_prefills_ai_product_photo_fields() {
        val lowProd = Product(
            id = "p_low",
            name = "Spark Plug Iridium",
            sku = "SPK-01",
            category = "Ignition",
            sellingPriceKobo = 650_000L,
            availableQty = 1L,
            lowStockThreshold = 3L
        )
        val okProd = Product(
            id = "p_ok",
            name = "Wiper Blade 22in",
            sku = "WPR-22",
            category = "Body",
            sellingPriceKobo = 450_000L,
            availableQty = 15L,
            lowStockThreshold = 3L
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.StockScreen(
                    business = sampleBusiness,
                    products = listOf(lowProd, okProd),
                    movements = emptyList(),
                    isExpanded = true,
                    onSaveProduct = { _, _, _, _, _, _, _, _, _, _ -> },
                    onAdjustStock = { _, _, _ -> },
                    onDeleteProduct = {},
                    productPhotoAiState = com.example.ui.viewmodel.UiState.Success(
                        com.example.data.repository.ProductPhotoAnalysisResult(
                            suggestedName = "Bosch Alternator Belt",
                            suggestedCategory = "Engine & Drivetrain",
                            suggestedSku = "BSH-ALT-09",
                            suggestedDescription = "6PK ribbed serpentine belt",
                            suggestedPriceNaira = 14_500L,
                            suggestedPriceKobo = 1_450_000L,
                            modelUsed = "gemini-4-hydrogen"
                        )
                    )
                )
            }
        }

        composeRule.onNodeWithTag("stock_kpi_strip").assertIsDisplayed()
        composeRule.onNodeWithTag("stock_filter_low_stock").performClick()
        composeRule.onNodeWithTag("product_card_p_low").assertIsDisplayed()
        composeRule.onNodeWithTag("product_card_p_ok").assertDoesNotExist()

        composeRule.onNodeWithText("Add Product").performClick()
        composeRule.onNodeWithTag("stock_scan_product_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("stock_photo_ai_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("stock_product_name_input").assertTextContains("Bosch Alternator Belt")
    }

    @Test
    fun payment_gateway_client_and_routes_json_and_play_verifier_payload_work() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.core.PaymentGatewayClient.clearAll(context)

        // Private on-device secret key persistence
        org.junit.Assert.assertFalse(com.example.core.PaymentGatewayClient.hasSecretKey(context, "biz_pay"))
        com.example.core.PaymentGatewayClient.saveSecretKey(context, "biz_pay", "sk_test_123456")
        assertTrue(com.example.core.PaymentGatewayClient.hasSecretKey(context, "biz_pay"))
        assertEquals("sk_test_123456", com.example.core.PaymentGatewayClient.loadSecretKey(context, "biz_pay"))
        com.example.core.PaymentGatewayClient.clearAll(context)

        // Paystack verify JSON parsing (success & abandoned)
        val paystackOk = com.example.core.PaymentGatewayClient.parsePaystackVerifyJson(
            """{"status":true,"message":"Verification successful","data":{"status":"success","amount":4500000,"currency":"NGN","channel":"bank_transfer","reference":"RP-101-XYZ","paid_at":"2026-12-20T10:00:00Z"}}"""
        )
        assertTrue(paystackOk.verifiedPaid)
        assertEquals(4_500_000L, paystackOk.amountKobo)
        assertEquals("RP-101-XYZ", paystackOk.reference)
        assertTrue(paystackOk.statusMessage.contains("Paystack verified"))

        val paystackAbandoned = com.example.core.PaymentGatewayClient.parsePaystackVerifyJson(
            """{"status":true,"message":"Ok","data":{"status":"abandoned","amount":4500000,"gateway_response":"Abandoned"}}"""
        )
        org.junit.Assert.assertFalse(paystackAbandoned.verifiedPaid)

        // Flutterwave verify JSON parsing
        val flwOk = com.example.core.PaymentGatewayClient.parseFlutterwaveVerifyJson(
            """{"status":"success","message":"Tx fetched","data":{"status":"successful","amount":28500,"currency":"NGN","payment_type":"card","tx_ref":"FLW-881"}}"""
        )
        assertTrue(flwOk.verifiedPaid)
        assertEquals(2_850_000L, flwOk.amountKobo)

        // Paystack init JSON parsing
        val initOk = com.example.core.PaymentGatewayClient.parsePaystackInitJson(
            """{"status":true,"message":"Authorization URL created","data":{"authorization_url":"https://checkout.paystack.com/abc123","reference":"RP_991"}}"""
        )
        assertTrue(initOk.success)
        assertEquals("https://checkout.paystack.com/abc123", initOk.authorizationUrl)

        // Tracking portal URL
        val portalUrl = com.example.core.CustomerPortalLinks.buildTrackingPortalUrl("biz_1", "tok_99")
        assertTrue(portalUrl.startsWith("https://gen-lang-client-0964631349.web.app/track?"))
        assertTrue(portalUrl.contains("biz=biz_1"))
        assertTrue(portalUrl.contains("token=tok_99"))

        // Google Routes JSON request & response
        val reqJson = org.json.JSONObject(
            com.example.core.GoogleRoutesClient.buildComputeRoutesRequestJson(6.5244, 3.3792, 6.4474, 3.4723)
        )
        assertEquals("DRIVE", reqJson.getString("travelMode"))
        assertEquals("TRAFFIC_AWARE", reqJson.getString("routingPreference"))

        val parsedRoute = com.example.core.GoogleRoutesClient.parseComputeRoutesResponse(
            """{"routes":[{"distanceMeters":12450,"duration":"1500s","polyline":{"encodedPolyline":"_p~iF~ps|U_ulLnnqC_mqNvxq`@"}}]}"""
        )
        assertNotNull(parsedRoute)
        assertTrue(parsedRoute!!.isLiveRoadRoute)
        assertEquals(12_450L, parsedRoute.distanceMeters)
        assertEquals(25, parsedRoute.etaMinutes)
        assertEquals(3, parsedRoute.points.size)

        // Play Billing server verification payload
        val playJson = org.json.JSONObject(
            com.example.billing.PlayBillingServerVerifier.buildVerificationPayloadJson(
                packageName = "com.aistudio.replypilot.kxmrpz",
                productId = "replypilot_starter_monthly",
                purchaseToken = "tok_play_123",
                orderId = "GPA.1234",
                isSubscription = true
            )
        )
        assertEquals("replypilot_starter_monthly", playJson.getString("productId"))
        assertEquals(true, playJson.getBoolean("isSubscription"))
    }

    @Test
    fun settings_profile_displays_production_readiness_checklist_and_record_payment_verifies_gateway_ref() {
        val showPaymentDialog = androidx.compose.runtime.mutableStateOf(false)
        val paystackBiz = sampleBusiness.copy(
            paymentGatewayEnabled = true,
            paymentGatewayProvider = com.example.data.model.PaymentGatewayProvider.PAYSTACK.name
        )
        val order = Order(
            id = "ord_pay_test",
            orderNumber = "RP-551",
            customerName = "Chuka Eze",
            totalKobo = 2_500_000L,
            amountPaidKobo = 0L,
            outstandingKobo = 2_500_000L
        )

        composeRule.setContent {
            ReplyPilotTheme {
                androidx.compose.foundation.layout.Box {
                    com.example.ui.screens.SettingsScreen(
                        business = paystackBiz,
                        allBusinesses = listOf(paystackBiz),
                        userAccount = UserAccount(fullName = "Chidi Okafor"),
                        staffMembers = emptyList(),
                        quickReplies = emptyList(),
                        previewPalette = null,
                        isExpanded = true,
                        isCloudAuthenticated = true,
                        onAnalyzeLogo = {},
                        onUpdateSettings = { _, _ -> },
                        onSwitchBusiness = {},
                        onCreateBusiness = {},
                        onSaveStaff = { _, _, _, _, _, _, _ -> },
                        onDeleteStaff = {},
                        onSaveQuickReply = { _, _, _, _ -> },
                        onDeleteQuickReply = {},
                        onExportCsv = { "" },
                        onSignOut = {}
                    )
                    if (showPaymentDialog.value) {
                        com.example.ui.screens.RecordPaymentDialog(
                            order = order,
                            currencySymbol = "₦",
                            business = paystackBiz,
                            onDismiss = { showPaymentDialog.value = false },
                            onSubmit = { _, _, _, _ -> }
                        )
                    }
                }
            }
        }

        // Production & Launch Checklist card in Settings Profile tab
        composeRule.onNodeWithTag("settings_production_readiness_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("readiness_open_payments_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("readiness_open_whatsapp_button").performScrollTo().assertIsDisplayed()

        // Navigate to Payments tab via checklist CTA and verify Secret Key field renders
        composeRule.onNodeWithTag("readiness_open_payments_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("payment_gateway_secret_key_input").performScrollTo().assertIsDisplayed()

        // Open RecordPaymentDialog and verify live reference verification feedback when secret key missing
        showPaymentDialog.value = true
        composeRule.onNodeWithTag("order_payment_reference_input").performScrollTo().performTextInput("RP-551-REF")
        composeRule.onNodeWithTag("order_verify_gateway_ref_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("order_gateway_verify_card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun customer_order_portal_dialog_renders_qr_code_and_downloads_pdf_receipt() {
        val paidOrder = Order(
            id = "ord_portal_qr",
            businessId = sampleBusiness.id,
            orderNumber = "RP-910",
            customerName = "Amaka Nwosu",
            totalKobo = 1_500_000L,
            amountPaidKobo = 1_500_000L,
            outstandingKobo = 0L,
            trackingToken = "tok_portal_910",
            items = listOf(
                OrderLineItem(
                    productId = "p_oil",
                    productName = "Synthetic Engine Oil 4L",
                    quantity = 1L,
                    unitPriceKobo = 1_500_000L
                ).toMap()
            )
        )

        val fallbackPdf = String(
            com.example.core.InvoicePdfGenerator.generatePureKotlinFallbackPdfBytes(sampleBusiness, paidOrder),
            Charsets.US_ASCII
        )
        assertTrue(fallbackPdf.startsWith("%PDF-1.4"))
        assertTrue(fallbackPdf.contains("re f"))
        assertTrue(fallbackPdf.contains("tok_portal_910"))

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.CustomerOrderPortalDialog(
                    business = sampleBusiness,
                    order = paidOrder,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("customer_portal_qr_code").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_portal_share_qr_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_portal_copy_link_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_portal_open_web_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_portal_download_receipt_button").assertIsDisplayed()

        composeRule.onNodeWithTag("customer_portal_download_receipt_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodes(hasTestTag("customer_portal_pdf_saved_banner")).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("customer_portal_pdf_saved_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun live_delivery_step_timeline_pulses_active_step_and_settles_when_completed() {
        val orderStatusState = androidx.compose.runtime.mutableStateOf(OrderStatus.DISPATCHED)
        val steps = listOf(
            com.example.ui.components.DeliveryTimelineStep("PENDING", "Pending"),
            com.example.ui.components.DeliveryTimelineStep("CONFIRMED", "Confirmed"),
            com.example.ui.components.DeliveryTimelineStep("PROCESSING", "Processing"),
            com.example.ui.components.DeliveryTimelineStep("DISPATCHED", "Dispatched"),
            com.example.ui.components.DeliveryTimelineStep("COMPLETED", "Completed")
        )

        composeRule.setContent {
            ReplyPilotTheme {
                val st = orderStatusState.value
                val idx = when (st) {
                    OrderStatus.PENDING -> 0
                    OrderStatus.CONFIRMED -> 1
                    OrderStatus.PROCESSING -> 2
                    OrderStatus.DISPATCHED -> 3
                    OrderStatus.COMPLETED -> 4
                    OrderStatus.CANCELLED -> 0
                }
                com.example.ui.components.LiveDeliveryStepTimeline(
                    steps = steps,
                    activeStepIndex = idx,
                    isCompleted = st == OrderStatus.COMPLETED,
                    isCancelled = st == OrderStatus.CANCELLED,
                    timelineTag = "test_delivery_timeline"
                )
            }
        }

        composeRule.onNodeWithTag("test_delivery_timeline").assertIsDisplayed()
        composeRule.onNodeWithTag("test_delivery_timeline_step_active_3").assertIsDisplayed()
        composeRule.onNodeWithTag("test_delivery_timeline_active_pulse", useUnmergedTree = true).assertExists()

        composeRule.runOnIdle {
            orderStatusState.value = OrderStatus.COMPLETED
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_delivery_timeline_step_done_4").assertIsDisplayed()
        composeRule.onNodeWithTag("test_delivery_timeline_active_pulse", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun call_dispatch_rider_button_shows_when_active_and_fires_tel_dial_intent() {
        val activeOrderState = androidx.compose.runtime.mutableStateOf(
            Order(
                id = "ord_call_1",
                businessId = sampleBusiness.id,
                orderNumber = "RP-925",
                customerName = "Tunde Bakare",
                orderStatus = OrderStatus.DISPATCHED.name,
                deliveryStatus = "EN_ROUTE",
                courierName = "Musa Abdullahi",
                courierPhone = "+234 805 112 9944",
                trackingToken = "tok_call_925"
            )
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.CustomerOrderPortalDialog(
                    business = sampleBusiness,
                    order = activeOrderState.value,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("customer_portal_call_rider_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("customer_portal_call_rider_button").performClick()

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val startedIntent = org.robolectric.Shadows.shadowOf(app).nextStartedActivity
        org.junit.Assert.assertNotNull(startedIntent)
        assertEquals(android.content.Intent.ACTION_DIAL, startedIntent.action)
        assertEquals("tel:+2348051129944", startedIntent.dataString)

        // When order completes, Call Dispatch Rider hides automatically
        composeRule.runOnIdle {
            activeOrderState.value = activeOrderState.value.copy(
                orderStatus = OrderStatus.COMPLETED.name,
                deliveryStatus = "DELIVERED"
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("customer_portal_call_rider_button").assertDoesNotExist()
    }

    @Test
    fun rider_tracking_spotlight_shows_call_dispatch_rider_only_when_active() {
        val riderState = androidx.compose.runtime.mutableStateOf(
            com.example.data.model.Rider(
                id = "rider_call_1",
                name = "Sadiq Bello",
                phone = "+234 809 334 5566",
                dispatchCity = "Lagos",
                trackingStatus = com.example.data.model.RiderTrackingStatus.EN_ROUTE.name,
                currentLat = 6.5244,
                currentLng = 3.3792
            )
        )
        val deliveryState = androidx.compose.runtime.mutableStateOf(
            listOf(
                com.example.data.model.DeliveryRecord(
                    id = "del_call_1",
                    orderId = "ord_r1",
                    orderNumber = "RP-930",
                    riderId = "rider_call_1",
                    riderName = "Sadiq Bello",
                    riderPhone = "+234 809 334 5566",
                    ledgerStatus = com.example.data.model.RiderLedgerStatus.DISPATCHED.name,
                    deliveryZone = "Lekki Phase 1"
                )
            )
        )

        composeRule.setContent {
            ReplyPilotTheme {
                com.example.ui.screens.RiderTrackingScreen(
                    business = sampleBusiness,
                    riders = listOf(riderState.value),
                    deliveries = deliveryState.value,
                    orders = emptyList(),
                    isExpanded = true,
                    onAddRider = { _, _, _, _, _, _, _ -> },
                    onUpdateRiderTelemetry = { _, _, _, _, _, _, _, _ -> },
                    onDispatchOrder = { _, _, _, _ -> },
                    onUpdateDeliveryTracking = { _, _, _, _ -> },
                    onOpenRiderLedger = {}
                )
            }
        }

        composeRule.onNodeWithTag("rider_tracking_list")
            .performScrollToNode(hasTestTag("spotlight_call_rider_button"))
        composeRule.onNodeWithTag("spotlight_call_rider_button").assertIsDisplayed().performClick()

        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val startedIntent = org.robolectric.Shadows.shadowOf(app).nextStartedActivity
        org.junit.Assert.assertNotNull(startedIntent)
        assertEquals(android.content.Intent.ACTION_DIAL, startedIntent.action)
        assertEquals("tel:+2348093345566", startedIntent.dataString)

        // Switch rider to OFF_DUTY with no active deliveries -> Call Dispatch Rider disappears
        composeRule.runOnIdle {
            deliveryState.value = emptyList()
            riderState.value = riderState.value.copy(
                trackingStatus = com.example.data.model.RiderTrackingStatus.OFF_DUTY.name
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("spotlight_call_rider_button").assertDoesNotExist()
    }
}

