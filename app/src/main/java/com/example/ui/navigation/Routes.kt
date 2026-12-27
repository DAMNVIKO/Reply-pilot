package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quickreply
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.AppModule
import com.example.data.model.StaffRole

object Routes {
    const val DASHBOARD = "dashboard"
    const val INBOX = "inbox"
    const val WEBSITE_CHAT = "website_chat"
    const val AI_DRAFTER = "ai_drafter"
    const val AUTO_REPLY_RULES = "auto_reply_rules"

    const val CUSTOMERS = "customers"
    const val BROADCASTS = "broadcasts"
    const val LEADS = "leads"
    const val FOLLOW_UPS = "follow_ups"
    const val ORDER_RECOVERY = "order_recovery"
    const val BOOKINGS = "bookings"

    const val ORDERS = "orders"
    const val STOCK = "stock"
    const val RIDER_LEDGER = "rider_ledger"
    const val RIDER_TRACKING = "rider_tracking"

    const val ANALYTICS = "analytics"
    const val PROFIT_TRACKER = "profit_tracker"

    const val STAFF_LEAVE = "staff_leave"
    const val TEAM = "team"

    const val PRICING = "pricing"
    const val SETTINGS = "settings"
    const val ACCOUNT_PROFILE = "account_profile"
    const val NOTIFICATIONS = "notifications"
    const val TUTORIAL = "tutorial"
    const val LEGAL_PRIVACY = "legal_privacy"
}

enum class NavSection(val title: String) {
    CORE_OPERATIONS("CORE OPERATIONS"),
    CUSTOMER_MANAGEMENT("CUSTOMER MANAGEMENT"),
    BUSINESS_OPERATIONS("BUSINESS OPERATIONS"),
    BUSINESS_INTELLIGENCE("BUSINESS INTELLIGENCE"),
    TEAM_MANAGEMENT("TEAM MANAGEMENT"),
    ACCOUNT_CONFIGURATION("ACCOUNT & CONFIGURATION")
}

data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val section: NavSection,
    val requiredModule: AppModule? = null
)

val PrimaryNavDestinations: List<NavDestination> = listOf(
    // CORE OPERATIONS
    NavDestination(Routes.DASHBOARD, "Dashboard", Icons.Rounded.Dashboard, "nav_dashboard", NavSection.CORE_OPERATIONS, null),
    NavDestination(Routes.INBOX, "Inbox", Icons.Rounded.ChatBubbleOutline, "nav_inbox", NavSection.CORE_OPERATIONS, AppModule.CORE_OPS),
    NavDestination(Routes.WEBSITE_CHAT, "Website Chat", Icons.Rounded.Language, "nav_website_chat", NavSection.CORE_OPERATIONS, AppModule.CORE_OPS),
    NavDestination(Routes.AI_DRAFTER, "AI Drafter", Icons.Rounded.Psychology, "nav_ai_drafter", NavSection.CORE_OPERATIONS, AppModule.CORE_OPS),
    NavDestination(Routes.AUTO_REPLY_RULES, "Auto-Reply", Icons.Rounded.Quickreply, "nav_auto_reply_rules", NavSection.CORE_OPERATIONS, AppModule.CORE_OPS),

    // CUSTOMER MANAGEMENT (Unified Customers & CRM hub consolidates Profiles, Leads, and Follow-ups)
    NavDestination(Routes.CUSTOMERS, "Customers & CRM", Icons.Rounded.Group, "nav_customers", NavSection.CUSTOMER_MANAGEMENT, AppModule.CUSTOMER_MGMT),
    NavDestination(Routes.BROADCASTS, "WA Broadcasts", Icons.Rounded.Campaign, "nav_broadcasts", NavSection.CUSTOMER_MANAGEMENT, AppModule.CUSTOMER_MGMT),
    NavDestination(Routes.ORDER_RECOVERY, "Order Recovery", Icons.Rounded.ShoppingCartCheckout, "nav_order_recovery", NavSection.CUSTOMER_MANAGEMENT, AppModule.CUSTOMER_MGMT),
    NavDestination(Routes.BOOKINGS, "Bookings", Icons.Rounded.CalendarMonth, "nav_bookings", NavSection.CUSTOMER_MANAGEMENT, AppModule.CUSTOMER_MGMT),

    // BUSINESS OPERATIONS
    NavDestination(Routes.ORDERS, "Orders", Icons.Rounded.ReceiptLong, "nav_orders", NavSection.BUSINESS_OPERATIONS, AppModule.ORDERS),
    NavDestination(Routes.STOCK, "Stock", Icons.Rounded.Inventory2, "nav_stock", NavSection.BUSINESS_OPERATIONS, AppModule.STOCK),
    NavDestination(Routes.RIDER_LEDGER, "Rider Ledger", Icons.Rounded.LocalShipping, "nav_rider_ledger", NavSection.BUSINESS_OPERATIONS, AppModule.LOGISTICS),
    NavDestination(Routes.RIDER_TRACKING, "Rider Tracking", Icons.Rounded.Map, "nav_rider_tracking", NavSection.BUSINESS_OPERATIONS, AppModule.LOGISTICS),

    // BUSINESS INTELLIGENCE
    NavDestination(Routes.ANALYTICS, "Analytics", Icons.Rounded.BarChart, "nav_analytics", NavSection.BUSINESS_INTELLIGENCE, AppModule.INTELLIGENCE),
    NavDestination(Routes.PROFIT_TRACKER, "Profit Tracker", Icons.Rounded.MonetizationOn, "nav_profit_tracker", NavSection.BUSINESS_INTELLIGENCE, AppModule.INTELLIGENCE),

    // TEAM MANAGEMENT
    NavDestination(Routes.STAFF_LEAVE, "Staff & Leave", Icons.Rounded.EventAvailable, "nav_staff_leave", NavSection.TEAM_MANAGEMENT, AppModule.TEAM_MGMT),
    NavDestination(Routes.TEAM, "Team", Icons.Rounded.Groups, "nav_team", NavSection.TEAM_MANAGEMENT, AppModule.TEAM_MGMT),

    // ACCOUNT & CONFIGURATION
    NavDestination(Routes.PRICING, "Pricing", Icons.Rounded.AccountBalanceWallet, "nav_pricing", NavSection.ACCOUNT_CONFIGURATION, AppModule.SETTINGS_BILLING),
    NavDestination(Routes.SETTINGS, "Settings", Icons.Rounded.Settings, "nav_settings", NavSection.ACCOUNT_CONFIGURATION, AppModule.SETTINGS_BILLING),
    NavDestination(Routes.ACCOUNT_PROFILE, "Account Profile", Icons.Rounded.Person, "nav_account_profile", NavSection.ACCOUNT_CONFIGURATION, null),
    NavDestination(Routes.NOTIFICATIONS, "Notifications", Icons.Rounded.NotificationsActive, "nav_notifications", NavSection.ACCOUNT_CONFIGURATION, null),
    NavDestination(Routes.TUTORIAL, "User Guide", Icons.Rounded.MenuBook, "nav_tutorial", NavSection.ACCOUNT_CONFIGURATION, null),
    NavDestination(Routes.LEGAL_PRIVACY, "Privacy & Legal", Icons.Rounded.PrivacyTip, "nav_legal_privacy", NavSection.ACCOUNT_CONFIGURATION, null)
)

fun routeDestination(route: String): NavDestination? =
    PrimaryNavDestinations.firstOrNull { it.route == route }

fun StaffRole.canAccessRoute(route: String): Boolean {
    val req = routeDestination(route)?.requiredModule ?: when (route) {
        Routes.LEADS, Routes.FOLLOW_UPS -> AppModule.CUSTOMER_MGMT
        else -> return true
    }
    return req in allowedModules()
}
