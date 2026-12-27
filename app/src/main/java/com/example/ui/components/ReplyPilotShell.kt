package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Business
import com.example.data.model.StaffRole
import com.example.data.model.UserAccount
import com.example.ui.navigation.NavDestination
import com.example.ui.navigation.NavSection
import com.example.ui.navigation.PrimaryNavDestinations
import com.example.ui.navigation.Routes
import com.example.ui.navigation.canAccessRoute
import com.example.ui.theme.AdaptiveLayoutSpec
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalBrandTokens
import com.example.ui.theme.WindowWidthTier
import kotlinx.coroutines.launch

/**
 * Allows child screens (such as full-screen Mobile Inbox thread view) to hide outer shell bars cleanly.
 */
val LocalShellChromeController = compositionLocalOf<(Boolean) -> Unit> { {} }

@Composable
fun ReplyPilotShell(
    currentRoute: String,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    snackbarHostState: SnackbarHostState,
    isCloudAuthenticated: Boolean = true,
    actingRole: StaffRole = StaffRole.OWNER,
    unreadAlertsCount: Int = 0,
    unreadChatsCount: Int = 0,
    onSignInWithGoogle: () -> Unit = {},
    onToggleThemeMode: () -> Unit = {},
    onNavigate: (String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable (isExpandedLayout: Boolean) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val tier = WindowWidthTier.fromWidth(maxWidth)
        val layoutSpec = remember(tier, maxWidth) {
            AdaptiveLayoutSpec(tier = tier, availableWidth = maxWidth)
        }
        var hideMobileChrome by remember { mutableStateOf(false) }

        CompositionLocalProvider(
            LocalAdaptiveLayout provides layoutSpec,
            LocalShellChromeController provides { hidden -> hideMobileChrome = hidden }
        ) {
            when (tier) {
                WindowWidthTier.EXPANDED -> {
                    DesktopShell(
                        currentRoute = currentRoute,
                        activeBusiness = activeBusiness,
                        allBusinesses = allBusinesses,
                        userAccount = userAccount,
                        snackbarHostState = snackbarHostState,
                        isCloudAuthenticated = isCloudAuthenticated,
                        actingRole = actingRole,
                        unreadAlertsCount = unreadAlertsCount,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onToggleThemeMode = onToggleThemeMode,
                        onNavigate = onNavigate,
                        onSwitchBusiness = onSwitchBusiness,
                        onCreateNewBusiness = onCreateNewBusiness,
                        onSignOut = onSignOut,
                        content = { content(true) }
                    )
                }
                WindowWidthTier.MEDIUM -> {
                    TabletShell(
                        currentRoute = currentRoute,
                        activeBusiness = activeBusiness,
                        allBusinesses = allBusinesses,
                        userAccount = userAccount,
                        snackbarHostState = snackbarHostState,
                        isCloudAuthenticated = isCloudAuthenticated,
                        actingRole = actingRole,
                        unreadAlertsCount = unreadAlertsCount,
                        unreadChatsCount = unreadChatsCount,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onToggleThemeMode = onToggleThemeMode,
                        onNavigate = onNavigate,
                        onSwitchBusiness = onSwitchBusiness,
                        onCreateNewBusiness = onCreateNewBusiness,
                        onSignOut = onSignOut,
                        content = { content(true) }
                    )
                }
                WindowWidthTier.COMPACT -> {
                    MobileShell(
                        currentRoute = currentRoute,
                        activeBusiness = activeBusiness,
                        allBusinesses = allBusinesses,
                        userAccount = userAccount,
                        snackbarHostState = snackbarHostState,
                        isCloudAuthenticated = isCloudAuthenticated,
                        actingRole = actingRole,
                        unreadAlertsCount = unreadAlertsCount,
                        unreadChatsCount = unreadChatsCount,
                        hideChromeForFullScreen = hideMobileChrome && currentRoute == Routes.INBOX,
                        onSignInWithGoogle = onSignInWithGoogle,
                        onToggleThemeMode = onToggleThemeMode,
                        onNavigate = onNavigate,
                        onSwitchBusiness = onSwitchBusiness,
                        onCreateNewBusiness = onCreateNewBusiness,
                        onSignOut = onSignOut,
                        content = { content(false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopShell(
    currentRoute: String,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    snackbarHostState: SnackbarHostState,
    isCloudAuthenticated: Boolean,
    actingRole: StaffRole,
    unreadAlertsCount: Int,
    onSignInWithGoogle: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onNavigate: (String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit
) {
    var collapsed by remember { mutableStateOf(false) }
    val sidebarWidth = if (collapsed) 76.dp else 264.dp

    Row(modifier = Modifier.fillMaxSize()) {
        SidebarContent(
            currentRoute = currentRoute,
            activeBusiness = activeBusiness,
            allBusinesses = allBusinesses,
            userAccount = userAccount,
            collapsed = collapsed,
            isCloudAuthenticated = isCloudAuthenticated,
            actingRole = actingRole,
            unreadAlertsCount = unreadAlertsCount,
            onSignInWithGoogle = onSignInWithGoogle,
            onToggleThemeMode = onToggleThemeMode,
            onToggleCollapse = { collapsed = !collapsed },
            onNavigate = onNavigate,
            onSwitchBusiness = onSwitchBusiness,
            onCreateNewBusiness = onCreateNewBusiness,
            onSignOut = onSignOut,
            modifier = Modifier
                .width(sidebarWidth)
                .fillMaxHeight()
        )
        BrandAuraBackground(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .statusBarsPadding(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 1440.dp)
                            .fillMaxSize()
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun TabletShell(
    currentRoute: String,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    snackbarHostState: SnackbarHostState,
    isCloudAuthenticated: Boolean,
    actingRole: StaffRole,
    unreadAlertsCount: Int,
    unreadChatsCount: Int,
    onSignInWithGoogle: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onNavigate: (String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val tokens = LocalBrandTokens.current

    val railRoutes = listOf(
        Routes.DASHBOARD,
        Routes.INBOX,
        Routes.ORDERS,
        Routes.BROADCASTS,
        Routes.AUTO_REPLY_RULES,
        Routes.SETTINGS
    )
    val railDestinations = railRoutes.mapNotNull { r ->
        PrimaryNavDestinations.firstOrNull { it.route == r }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = tokens.sidebarBackground,
                modifier = Modifier.width(292.dp)
            ) {
                SidebarContent(
                    currentRoute = currentRoute,
                    activeBusiness = activeBusiness,
                    allBusinesses = allBusinesses,
                    userAccount = userAccount,
                    collapsed = false,
                    isCloudAuthenticated = isCloudAuthenticated,
                    actingRole = actingRole,
                    unreadAlertsCount = unreadAlertsCount,
                    onSignInWithGoogle = {
                        scope.launch { drawerState.close() }
                        onSignInWithGoogle()
                    },
                    onToggleThemeMode = onToggleThemeMode,
                    onToggleCollapse = null,
                    onNavigate = { route ->
                        scope.launch { drawerState.close() }
                        onNavigate(route)
                    },
                    onSwitchBusiness = { id ->
                        scope.launch { drawerState.close() }
                        onSwitchBusiness(id)
                    },
                    onCreateNewBusiness = {
                        scope.launch { drawerState.close() }
                        onCreateNewBusiness()
                    },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                containerColor = Color.Transparent,
                modifier = Modifier
                    .width(82.dp)
                    .fillMaxHeight()
                    .brandMeshSidebarBackground(tokens)
                    .testTag("tablet_navigation_rail"),
                header = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            modifier = Modifier.testTag("tablet_rail_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Open full navigation menu",
                                tint = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { scope.launch { drawerState.open() } }
                        ) {
                            BusinessAvatar(
                                businessName = activeBusiness.name,
                                logoUrl = activeBusiness.logoUrl,
                                sizeDp = 34
                            )
                        }
                        HorizontalDivider(
                            color = Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    railDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val railLabel = when (dest.route) {
                            Routes.DASHBOARD -> "Home"
                            Routes.INBOX -> "Chats"
                            Routes.BROADCASTS -> "Broadcasts"
                            else -> dest.label.substringBefore(" ")
                        }
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onNavigate(dest.route) },
                            icon = {
                                val badge = when (dest.route) {
                                    Routes.NOTIFICATIONS -> unreadAlertsCount
                                    Routes.INBOX -> unreadChatsCount
                                    else -> 0
                                }
                                if (badge > 0) {
                                    BadgedBox(badge = { Badge { Text(badge.coerceAtMost(99).toString()) } }) {
                                        Icon(dest.icon, contentDescription = dest.label)
                                    }
                                } else {
                                    Icon(dest.icon, contentDescription = dest.label)
                                }
                            },
                            label = {
                                Text(
                                    text = railLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = tokens.primaryBrand,
                                unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                unselectedTextColor = Color.White.copy(alpha = 0.72f)
                            ),
                            modifier = Modifier.testTag("rail_${dest.testTag}")
                        )
                    }
                    NavigationRailItem(
                        selected = false,
                        onClick = { scope.launch { drawerState.open() } },
                        icon = { Icon(Icons.Rounded.Apps, contentDescription = "All modules") },
                        label = { Text("More", style = MaterialTheme.typography.labelSmall) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = Color.White.copy(alpha = 0.72f),
                            unselectedTextColor = Color.White.copy(alpha = 0.72f)
                        ),
                        modifier = Modifier.testTag("rail_more_button")
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleThemeMode,
                        modifier = Modifier.testTag("tablet_rail_theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = if (tokens.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(
                        onClick = { onNavigate(Routes.NOTIFICATIONS) },
                        modifier = Modifier.testTag("tablet_rail_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadAlertsCount > 0) {
                                    Badge { Text(unreadAlertsCount.coerceAtMost(99).toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    if (!isCloudAuthenticated) {
                        IconButton(
                            onClick = onSignInWithGoogle,
                            modifier = Modifier.testTag("tablet_rail_google_signin_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = "Sign in with Google",
                                tint = tokens.heroHighlight
                            )
                        }
                    }
                }
            }

            BrandAuraBackground(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .statusBarsPadding()
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileShell(
    currentRoute: String,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    snackbarHostState: SnackbarHostState,
    isCloudAuthenticated: Boolean,
    actingRole: StaffRole,
    unreadAlertsCount: Int,
    unreadChatsCount: Int,
    hideChromeForFullScreen: Boolean,
    onSignInWithGoogle: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onNavigate: (String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignOut: () -> Unit,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val tokens = LocalBrandTokens.current

    val bottomRoutes = listOf(
        Routes.DASHBOARD,
        Routes.INBOX,
        Routes.ORDERS,
        Routes.BROADCASTS
    )
    val bottomDestinations = bottomRoutes.mapNotNull { r ->
        PrimaryNavDestinations.firstOrNull { it.route == r }
    }
    val isMoreRouteActive = currentRoute !in bottomRoutes

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !hideChromeForFullScreen,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = tokens.sidebarBackground,
                modifier = Modifier.width(292.dp)
            ) {
                SidebarContent(
                    currentRoute = currentRoute,
                    activeBusiness = activeBusiness,
                    allBusinesses = allBusinesses,
                    userAccount = userAccount,
                    collapsed = false,
                    isCloudAuthenticated = isCloudAuthenticated,
                    actingRole = actingRole,
                    unreadAlertsCount = unreadAlertsCount,
                    onSignInWithGoogle = {
                        scope.launch { drawerState.close() }
                        onSignInWithGoogle()
                    },
                    onToggleThemeMode = onToggleThemeMode,
                    onToggleCollapse = null,
                    onNavigate = { route ->
                        scope.launch { drawerState.close() }
                        onNavigate(route)
                    },
                    onSwitchBusiness = { id ->
                        scope.launch { drawerState.close() }
                        onSwitchBusiness(id)
                    },
                    onCreateNewBusiness = {
                        scope.launch { drawerState.close() }
                        onCreateNewBusiness()
                    },
                    onSignOut = {
                        scope.launch { drawerState.close() }
                        onSignOut()
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    ) {
        BrandAuraBackground(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!hideChromeForFullScreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = { scope.launch { drawerState.open() } },
                                        modifier = Modifier.testTag("mobile_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "Open navigation menu",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    BusinessAvatar(
                                        businessName = activeBusiness.name,
                                        logoUrl = activeBusiness.logoUrl,
                                        sizeDp = 34
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeBusiness.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = PrimaryNavDestinations.firstOrNull { it.route == currentRoute }?.label ?: "ReplyPilot",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = onToggleThemeMode,
                                        modifier = Modifier.testTag("topbar_theme_toggle_button")
                                    ) {
                                        Icon(
                                            imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                            contentDescription = if (tokens.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = { onNavigate(Routes.NOTIFICATIONS) },
                                        modifier = Modifier.testTag("topbar_notifications_button")
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (unreadAlertsCount > 0) {
                                                    Badge { Text(unreadAlertsCount.coerceAtMost(99).toString()) }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Notifications,
                                                contentDescription = "Notifications",
                                                tint = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    if (!isCloudAuthenticated) {
                                        IconButton(
                                            onClick = onSignInWithGoogle,
                                            modifier = Modifier.testTag("topbar_google_signin_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                                contentDescription = "Sign in with Google",
                                                tint = tokens.primaryBrand
                                            )
                                        }
                                    }
                                    if (userAccount != null) {
                                        StatusPill(
                                            label = "${userAccount.remainingCredits()} AI",
                                            containerColor = tokens.charcoalSurface,
                                            contentColor = tokens.heroHighlight
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.45f))
                        }
                    }
                }
            },
            bottomBar = {
                if (!hideChromeForFullScreen) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 2.dp
                    ) {
                        Column {
                            HorizontalDivider(color = tokens.cardBorder.copy(alpha = 0.4f))
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .testTag("mobile_bottom_nav_bar")
                            ) {
                                bottomDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    val shortLabel = when (dest.route) {
                                        Routes.DASHBOARD -> "Home"
                                        Routes.INBOX -> "Chats"
                                        Routes.BROADCASTS -> "Broadcasts"
                                        else -> dest.label
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { onNavigate(dest.route) },
                                        icon = {
                                            if (dest.route == Routes.INBOX && unreadChatsCount > 0) {
                                                BadgedBox(badge = { Badge { Text(unreadChatsCount.coerceAtMost(99).toString()) } }) {
                                                    Icon(imageVector = dest.icon, contentDescription = dest.label)
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = dest.icon,
                                                    contentDescription = dest.label
                                                )
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = tokens.onAccentSoft,
                                            selectedTextColor = tokens.onAccentSoft,
                                            indicatorColor = tokens.accentSoft,
                                            unselectedIconColor = tokens.mutedText,
                                            unselectedTextColor = tokens.mutedText
                                        ),
                                        modifier = Modifier.testTag("bottom_${dest.testTag}")
                                    )
                                }
                                NavigationBarItem(
                                    selected = isMoreRouteActive,
                                    onClick = { scope.launch { drawerState.open() } },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = "All features and settings"
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = "More",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isMoreRouteActive) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = tokens.onAccentSoft,
                                        selectedTextColor = tokens.onAccentSoft,
                                        indicatorColor = tokens.accentSoft,
                                        unselectedIconColor = tokens.mutedText,
                                        unselectedTextColor = tokens.mutedText
                                    ),
                                    modifier = Modifier.testTag("bottom_nav_more")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                content()
            }
        }
        }
    }
}

@Composable
private fun SidebarContent(
    currentRoute: String,
    activeBusiness: Business,
    allBusinesses: List<Business>,
    userAccount: UserAccount?,
    collapsed: Boolean,
    isCloudAuthenticated: Boolean,
    actingRole: StaffRole,
    unreadAlertsCount: Int,
    onSignInWithGoogle: () -> Unit,
    onToggleThemeMode: () -> Unit,
    onToggleCollapse: (() -> Unit)?,
    onNavigate: (String) -> Unit,
    onSwitchBusiness: (String) -> Unit,
    onCreateNewBusiness: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalBrandTokens.current
    var showBizMenu by remember { mutableStateOf(false) }
    var moduleQuery by remember { mutableStateOf("") }

    val groupedDestinations = remember(moduleQuery) {
        val q = moduleQuery.trim().lowercase()
        NavSection.entries.mapNotNull { section ->
            val items = PrimaryNavDestinations.filter { dest ->
                dest.section == section &&
                    (q.isEmpty() || dest.label.lowercase().contains(q) || section.title.lowercase().contains(q))
            }
            if (items.isEmpty() && q.isNotEmpty()) null else (section to items)
        }
    }

    Column(
        modifier = modifier
            .brandMeshSidebarBackground(tokens)
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = if (collapsed) 10.dp else 14.dp, vertical = 14.dp)
    ) {
        // ReplyPilot Brand Header + Collapse toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!collapsed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    ReplyPilotBrandEmblem(
                        size = 34.dp,
                        cornerRadius = 10.dp
                    )
                    Column {
                        Text(
                            text = "ReplyPilot",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Sales & Operations · ${actingRole.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (onToggleCollapse != null) {
                IconButton(
                    onClick = onToggleCollapse,
                    modifier = Modifier.testTag("sidebar_collapse_button")
                ) {
                    Icon(
                        imageVector = if (collapsed) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                        contentDescription = if (collapsed) "Expand sidebar" else "Collapse sidebar",
                        tint = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Active Business Switcher
        Box {
            Surface(
                onClick = { showBizMenu = true },
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_switcher_button")
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f, fill = !collapsed)) {
                        BusinessAvatar(
                            businessName = activeBusiness.name,
                            logoUrl = activeBusiness.logoUrl,
                            sizeDp = 32
                        )
                        if (!collapsed) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeBusiness.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeBusiness.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (!collapsed) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "Switch business",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showBizMenu,
                onDismissRequest = { showBizMenu = false }
            ) {
                allBusinesses.forEach { biz ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(biz.name, fontWeight = if (biz.id == activeBusiness.id) FontWeight.Bold else FontWeight.Normal)
                                Text(biz.state ?: "Nigeria", style = MaterialTheme.typography.labelSmall)
                            }
                        },
                        onClick = {
                            showBizMenu = false
                            onSwitchBusiness(biz.id)
                        }
                    )
                }
                HorizontalDivider()
                DropdownMenuItem(
                    leadingIcon = { Icon(Icons.Rounded.AddBusiness, contentDescription = null) },
                    text = { Text("Create another business") },
                    onClick = {
                        showBizMenu = false
                        onCreateNewBusiness()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!collapsed) {
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (moduleQuery.isEmpty()) {
                            Text(
                                text = "Find module (e.g. Stock, Rider)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = moduleQuery,
                            onValueChange = { moduleQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sidebar_module_search_input")
                        )
                    }
                    if (moduleQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { moduleQuery = "" }
                                .padding(2.dp)
                                .testTag("sidebar_clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Consolidated 6-Section Navigation
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            groupedDestinations.forEachIndexed { index, (section, items) ->
                if (!collapsed) {
                    if (index > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text(
                        text = section.title,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = Color.White.copy(alpha = 0.74f),
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("section_${section.name.lowercase()}")
                    )
                } else if (index > 0) {
                    HorizontalDivider(
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                items.forEach { dest ->
                    val permitted = actingRole.canAccessRoute(dest.route)
                    val alertCount = if (dest.route == Routes.NOTIFICATIONS) unreadAlertsCount else 0
                    SidebarNavRow(
                        dest = dest,
                        selected = currentRoute == dest.route,
                        collapsed = collapsed,
                        permitted = permitted,
                        badgeCount = alertCount,
                        primaryColor = tokens.primaryBrand,
                        onClick = { onNavigate(dest.route) }
                    )
                }

                // Sign Out / Exit Device Mode belongs inside ACCOUNT & CONFIGURATION
                if (section == NavSection.ACCOUNT_CONFIGURATION) {
                    val signOutLabel = if (isCloudAuthenticated) "Sign Out" else "Exit Device Mode"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onSignOut)
                            .padding(horizontal = if (collapsed) 0.dp else 14.dp)
                            .testTag("sign_out_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = signOutLabel,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(20.dp)
                        )
                        AnimatedVisibility(visible = !collapsed) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = signOutLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFFCA5A5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
        Spacer(modifier = Modifier.height(10.dp))

        // Quick Light / Dark Mode Switch
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleThemeMode)
                .padding(horizontal = if (collapsed) 0.dp else 12.dp)
                .testTag("sidebar_theme_toggle_button")
        ) {
            Icon(
                imageVector = if (tokens.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                contentDescription = if (tokens.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                tint = tokens.heroHighlight,
                modifier = Modifier.size(18.dp)
            )
            if (!collapsed) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (tokens.isDark) "Switch to Light Mode" else "Switch to Dark Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        // Bottom Account / Device Status Area
        if (!collapsed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onNavigate(Routes.ACCOUNT_PROFILE) }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (isCloudAuthenticated) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                    contentDescription = if (isCloudAuthenticated) "Cloud synced" else "Device Mode",
                    tint = if (isCloudAuthenticated) tokens.heroHighlight else Color(0xFFFBBF24),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCloudAuthenticated) {
                            "Cloud Synced · ${userAccount?.planEnum()?.displayName ?: "Free"}"
                        } else {
                            "Device Mode (Unsynced)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (userAccount != null) {
                        Text(
                            text = "${userAccount.remainingCredits()} / ${userAccount.aiCreditsLimit} AI credits left",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (!isCloudAuthenticated) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(tokens.primaryBrand)
                    .clickable(onClick = onSignInWithGoogle)
                    .padding(horizontal = if (collapsed) 0.dp else 14.dp)
                    .testTag("sidebar_google_signin_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Login,
                    contentDescription = "Sign in with Google",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                if (!collapsed) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Sign in with Google",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarNavRow(
    dest: NavDestination,
    selected: Boolean,
    collapsed: Boolean,
    permitted: Boolean,
    badgeCount: Int,
    primaryColor: Color,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) primaryColor else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "sidebar_row_bg"
    )
    val fg = when {
        selected -> Color.White
        permitted -> Color.White.copy(alpha = 0.82f)
        else -> Color.White.copy(alpha = 0.42f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = if (collapsed) 0.dp else 14.dp)
            .testTag(dest.testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
    ) {
        Icon(
            imageVector = dest.icon,
            contentDescription = dest.label,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        AnimatedVisibility(visible = !collapsed) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!permitted) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Role restricted",
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier.size(14.dp)
                    )
                } else if (badgeCount > 0) {
                    Surface(
                        color = Color(0xFFB91C1C),
                        shape = CircleShape
                    ) {
                        Text(
                            text = badgeCount.coerceAtMost(99).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
