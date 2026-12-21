package com.manayam.app.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.manayam.app.core.model.OrderDetail
import com.manayam.app.core.model.OrderKind
import com.manayam.app.di.AppContainer
import com.manayam.app.ui.dashboard.DashboardScreen
import com.manayam.app.ui.dashboard.DashboardViewModel
import com.manayam.app.ui.finance.FinanceHubScreen
import com.manayam.app.ui.finance.FinanceViewModel
import com.manayam.app.ui.menu.MenuEditorScreen
import com.manayam.app.ui.menu.MenuManagementScreen
import com.manayam.app.ui.menu.MenuViewModel
import com.manayam.app.ui.preorder.PreOrderDetailScreen
import com.manayam.app.ui.preorder.PreOrderFormScreen
import com.manayam.app.ui.preorder.PreOrderListScreen
import com.manayam.app.ui.preorder.PreOrderViewModel
import com.manayam.app.ui.recap.QuickRecapScreen
import com.manayam.app.ui.recap.RecapViewModel
import com.manayam.app.ui.recap.SalesHistoryScreen
import com.manayam.app.ui.settings.PinLockCallbacks
import com.manayam.app.ui.settings.SettingsScreen
import com.manayam.app.ui.settings.SettingsViewModel
import com.manayam.app.ui.theme.LocalAdaptiveLayout
import kotlinx.coroutines.launch

object AppRoutes {
    const val DASHBOARD = "dashboard"

    const val RECAP_ARG_EDIT_ORDER_ID = "editOrderId"
    const val RECAP_PATTERN = "recap?$RECAP_ARG_EDIT_ORDER_ID={$RECAP_ARG_EDIT_ORDER_ID}"
    const val RECAP = "recap"
    fun recapEditRoute(orderId: Long): String = "recap?$RECAP_ARG_EDIT_ORDER_ID=$orderId"

    const val SALES_HISTORY = "sales_history"

    const val PREORDERS = "preorders"

    const val PREORDER_FORM_ARG_EDIT_ORDER_ID = "editOrderId"
    const val PREORDER_FORM_PATTERN =
        "preorder_form?$PREORDER_FORM_ARG_EDIT_ORDER_ID={$PREORDER_FORM_ARG_EDIT_ORDER_ID}"
    const val PREORDER_FORM = "preorder_form"
    fun preOrderEditRoute(orderId: Long): String =
        "preorder_form?$PREORDER_FORM_ARG_EDIT_ORDER_ID=$orderId"

    const val PREORDER_DETAIL_ARG_ORDER_ID = "orderId"
    const val PREORDER_DETAIL_PATTERN = "preorder_detail/{$PREORDER_DETAIL_ARG_ORDER_ID}"
    fun preOrderDetailRoute(orderId: Long): String = "preorder_detail/$orderId"

    const val MENU = "menu"

    const val MENU_EDITOR_ARG_ITEM_ID = "menuItemId"
    const val MENU_EDITOR_PATTERN = "menu_editor?$MENU_EDITOR_ARG_ITEM_ID={$MENU_EDITOR_ARG_ITEM_ID}"
    const val MENU_EDITOR_NEW = "menu_editor"
    fun menuEditorRoute(menuItemId: Long): String = "menu_editor?$MENU_EDITOR_ARG_ITEM_ID=$menuItemId"

    const val FINANCE_ARG_INITIAL_TAB = "initialTab"
    const val FINANCE_PATTERN = "finance/{$FINANCE_ARG_INITIAL_TAB}"
    fun financeRoute(initialTab: Int = 0): String = "finance/${initialTab.coerceIn(0, 2)}"

    const val SETTINGS = "settings"
}

private enum class TopLevelDestination(
    val route: String,
    val matchRoute: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(
        route = AppRoutes.DASHBOARD,
        matchRoute = AppRoutes.DASHBOARD,
        label = "Beranda",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    RECAP(
        route = AppRoutes.RECAP,
        matchRoute = AppRoutes.RECAP_PATTERN,
        label = "Catat",
        selectedIcon = Icons.AutoMirrored.Rounded.ReceiptLong,
        unselectedIcon = Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    PREORDERS(
        route = AppRoutes.PREORDERS,
        matchRoute = AppRoutes.PREORDERS,
        label = "Pesanan",
        selectedIcon = Icons.Rounded.EventAvailable,
        unselectedIcon = Icons.Outlined.EventAvailable
    ),
    MENU(
        route = AppRoutes.MENU,
        matchRoute = AppRoutes.MENU,
        label = "Menu",
        selectedIcon = Icons.Rounded.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu
    ),
    FINANCE(
        route = AppRoutes.financeRoute(0),
        matchRoute = AppRoutes.FINANCE_PATTERN,
        label = "Uang",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    )
}

@Composable
fun ManaYamNavGraph(
    container: AppContainer,
    pinLockCallbacks: PinLockCallbacks,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val adaptive = LocalAdaptiveLayout.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val recapEditOrderId = backStackEntry?.arguments
        ?.takeIf { currentRoute == AppRoutes.RECAP_PATTERN }
        ?.getLong(AppRoutes.RECAP_ARG_EDIT_ORDER_ID, -1L)
        ?.takeIf { it > 0L }

    val showNavigationChrome = when (currentRoute) {
        AppRoutes.DASHBOARD,
        AppRoutes.PREORDERS,
        AppRoutes.MENU,
        AppRoutes.FINANCE_PATTERN -> true
        AppRoutes.RECAP_PATTERN -> recapEditOrderId == null
        else -> false
    }

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { destination ->
        val isCurrentMatch = currentDestination?.hierarchy?.any {
            it.route == destination.matchRoute
        } == true
        val isEditingRecap = currentRoute == AppRoutes.RECAP_PATTERN && recapEditOrderId != null
        if (!(isCurrentMatch && !isEditingRecap)) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val shareInvoiceImage: (OrderDetail) -> Unit = remember(container, context, scope) {
        { order ->
            scope.launch {
                container.shareOrderInvoicePng(context, order)
                    .onSuccess { launched ->
                        if (!launched) {
                            Toast.makeText(
                                context,
                                "Belum ada aplikasi di HP untuk mengirim gambar nota.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    .onFailure { error ->
                        Toast.makeText(
                            context,
                            error.message?.takeIf { it.isNotBlank() }
                                ?: "Gagal membuat gambar nota. Silakan coba lagi.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }
    }

    val dashboardFactory = remember(container) {
        DashboardViewModel.factory(
            reportRepository = container.reportRepository,
            orderRepository = container.orderRepository,
            inventoryRepository = container.inventoryRepository,
            preferencesRepository = container.preferencesRepository
        )
    }
    val recapFactory = remember(container) {
        RecapViewModel.factory(
            channelRepository = container.channelRepository,
            menuRepository = container.menuRepository,
            orderRepository = container.orderRepository,
            inventoryRepository = container.inventoryRepository,
            preferencesRepository = container.preferencesRepository,
            documentExportService = container.documentExportService,
            thermalPrinterService = container.thermalPrinterService
        )
    }
    val preOrderFactory = remember(container) {
        PreOrderViewModel.factory(
            channelRepository = container.channelRepository,
            menuRepository = container.menuRepository,
            orderRepository = container.orderRepository,
            reportRepository = container.reportRepository,
            preferencesRepository = container.preferencesRepository,
            documentExportService = container.documentExportService,
            thermalPrinterService = container.thermalPrinterService
        )
    }
    val menuFactory = remember(container) {
        MenuViewModel.factory(
            menuRepository = container.menuRepository,
            channelRepository = container.channelRepository,
            inventoryRepository = container.inventoryRepository
        )
    }
    val financeFactory = remember(container) {
        FinanceViewModel.factory(
            expenseRepository = container.expenseRepository,
            inventoryRepository = container.inventoryRepository,
            reportRepository = container.reportRepository,
            orderRepository = container.orderRepository,
            preferencesRepository = container.preferencesRepository,
            documentExportService = container.documentExportService,
            thermalPrinterService = container.thermalPrinterService
        )
    }
    val settingsFactory = remember(container) {
        SettingsViewModel.factory(
            preferencesRepository = container.preferencesRepository,
            channelRepository = container.channelRepository,
            backupRepository = container.backupRepository,
            thermalPrinterService = container.thermalPrinterService
        )
    }

    val navHostContent: @Composable (Modifier) -> Unit = { hostModifier ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.DASHBOARD,
            modifier = hostModifier
        ) {
            composable(AppRoutes.DASHBOARD) {
                val vm: DashboardViewModel = viewModel(factory = dashboardFactory)
                DashboardScreen(
                    viewModel = vm,
                    onOpenQuickRecap = { navigateToTopLevel(TopLevelDestination.RECAP) },
                    onOpenNewPreOrder = { navController.navigate(AppRoutes.PREORDER_FORM) },
                    onOpenPreOrders = { navigateToTopLevel(TopLevelDestination.PREORDERS) },
                    onOpenPreOrderDetail = { orderId ->
                        navController.navigate(AppRoutes.preOrderDetailRoute(orderId))
                    },
                    onOpenInventory = {
                        navController.navigate(AppRoutes.financeRoute(1)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
                )
            }

            composable(
                route = AppRoutes.RECAP_PATTERN,
                arguments = listOf(
                    navArgument(AppRoutes.RECAP_ARG_EDIT_ORDER_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val vm: RecapViewModel = viewModel(factory = recapFactory)
                val editOrderId = entry.arguments
                    ?.getLong(AppRoutes.RECAP_ARG_EDIT_ORDER_ID, -1L)
                    ?.takeIf { it > 0L }

                QuickRecapScreen(
                    viewModel = vm,
                    editOrderId = editOrderId,
                    onNavigateBack = if (editOrderId != null) {
                        { navController.popBackStack() }
                    } else {
                        null
                    },
                    onOpenHistory = { navController.navigate(AppRoutes.SALES_HISTORY) },
                    onShareInvoiceImage = shareInvoiceImage
                )
            }

            composable(AppRoutes.SALES_HISTORY) {
                val vm: RecapViewModel = viewModel(factory = recapFactory)
                SalesHistoryScreen(
                    viewModel = vm,
                    onNavigateBack = { navController.popBackStack() },
                    onEditOrder = { order ->
                        when (order.orderKind) {
                            OrderKind.DAILY_RECAP -> {
                                navController.navigate(AppRoutes.recapEditRoute(order.id))
                            }
                            OrderKind.PRE_ORDER -> {
                                navController.navigate(AppRoutes.preOrderEditRoute(order.id))
                            }
                        }
                    },
                    onShareInvoiceImage = shareInvoiceImage
                )
            }

            composable(AppRoutes.PREORDERS) {
                val vm: PreOrderViewModel = viewModel(factory = preOrderFactory)
                PreOrderListScreen(
                    viewModel = vm,
                    onNewPreOrder = { navController.navigate(AppRoutes.PREORDER_FORM) },
                    onOpenPreOrderDetail = { orderId ->
                        navController.navigate(AppRoutes.preOrderDetailRoute(orderId))
                    }
                )
            }

            composable(
                route = AppRoutes.PREORDER_FORM_PATTERN,
                arguments = listOf(
                    navArgument(AppRoutes.PREORDER_FORM_ARG_EDIT_ORDER_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val vm: PreOrderViewModel = viewModel(factory = preOrderFactory)
                val editOrderId = entry.arguments
                    ?.getLong(AppRoutes.PREORDER_FORM_ARG_EDIT_ORDER_ID, -1L)
                    ?.takeIf { it > 0L }

                PreOrderFormScreen(
                    viewModel = vm,
                    editOrderId = editOrderId,
                    onNavigateBack = { navController.popBackStack() },
                    onSaved = { savedOrderId ->
                        val previousEntry = navController.previousBackStackEntry
                        val returnedToSameDetail = editOrderId != null &&
                            previousEntry?.destination?.route == AppRoutes.PREORDER_DETAIL_PATTERN &&
                            previousEntry.arguments?.getLong(
                                AppRoutes.PREORDER_DETAIL_ARG_ORDER_ID,
                                -1L
                            ) == savedOrderId
                        if (returnedToSameDetail) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(AppRoutes.preOrderDetailRoute(savedOrderId)) {
                                popUpTo(AppRoutes.PREORDER_FORM_PATTERN) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                )
            }

            composable(
                route = AppRoutes.PREORDER_DETAIL_PATTERN,
                arguments = listOf(
                    navArgument(AppRoutes.PREORDER_DETAIL_ARG_ORDER_ID) {
                        type = NavType.LongType
                    }
                )
            ) { entry ->
                val vm: PreOrderViewModel = viewModel(factory = preOrderFactory)
                val orderId = entry.arguments
                    ?.getLong(AppRoutes.PREORDER_DETAIL_ARG_ORDER_ID, -1L)
                    ?: -1L

                PreOrderDetailScreen(
                    viewModel = vm,
                    orderId = orderId,
                    onNavigateBack = { navController.popBackStack() },
                    onEditPreOrder = { targetOrderId ->
                        navController.navigate(AppRoutes.preOrderEditRoute(targetOrderId))
                    },
                    onShareInvoiceImage = shareInvoiceImage
                )
            }

            composable(AppRoutes.MENU) {
                val vm: MenuViewModel = viewModel(factory = menuFactory)
                MenuManagementScreen(
                    viewModel = vm,
                    onAddMenu = { navController.navigate(AppRoutes.MENU_EDITOR_NEW) },
                    onEditMenu = { itemId ->
                        navController.navigate(AppRoutes.menuEditorRoute(itemId))
                    }
                )
            }

            composable(
                route = AppRoutes.MENU_EDITOR_PATTERN,
                arguments = listOf(
                    navArgument(AppRoutes.MENU_EDITOR_ARG_ITEM_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { entry ->
                val vm: MenuViewModel = viewModel(factory = menuFactory)
                val menuItemId = entry.arguments
                    ?.getLong(AppRoutes.MENU_EDITOR_ARG_ITEM_ID, -1L)
                    ?.takeIf { it > 0L }

                MenuEditorScreen(
                    viewModel = vm,
                    menuItemId = menuItemId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AppRoutes.FINANCE_PATTERN,
                arguments = listOf(
                    navArgument(AppRoutes.FINANCE_ARG_INITIAL_TAB) {
                        type = NavType.IntType
                        defaultValue = 0
                    }
                )
            ) { entry ->
                val vm: FinanceViewModel = viewModel(factory = financeFactory)
                val initialTab = entry.arguments
                    ?.getInt(AppRoutes.FINANCE_ARG_INITIAL_TAB, 0)
                    ?.coerceIn(0, 2)
                    ?: 0

                FinanceHubScreen(
                    viewModel = vm,
                    initialTab = initialTab
                )
            }

            composable(AppRoutes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = settingsFactory)
                SettingsScreen(
                    viewModel = vm,
                    pinLockCallbacks = pinLockCallbacks,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }

    if (adaptive.isTablet) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (showNavigationChrome) {
                ManaYamNavigationRail(
                    selectedDestination = TopLevelDestination.entries.firstOrNull { destination ->
                        currentDestination?.hierarchy?.any { it.route == destination.matchRoute } == true
                    },
                    onSelectDestination = navigateToTopLevel
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            val hostModifier = if (showNavigationChrome) {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .consumeWindowInsets(
                        WindowInsets.systemBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Start)
                    )
            } else {
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            }
            navHostContent(hostModifier)
        }
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showNavigationChrome) {
                    ManaYamBottomNavigationBar(
                        selectedDestination = TopLevelDestination.entries.firstOrNull { destination ->
                            currentDestination?.hierarchy?.any { it.route == destination.matchRoute } == true
                        },
                        onSelectDestination = navigateToTopLevel
                    )
                }
            }
        ) { innerPadding ->
            val hostModifier = if (showNavigationChrome) {
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            } else {
                Modifier.fillMaxSize()
            }
            navHostContent(hostModifier)
        }
    }
}

@Composable
private fun ManaYamBottomNavigationBar(
    selectedDestination: TopLevelDestination?,
    onSelectDestination: (TopLevelDestination) -> Unit
) {
    Surface(
        tonalElevation = 2.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            TopLevelDestination.entries.forEach { destination ->
                val selected = selectedDestination == destination
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectDestination(destination) },
                    icon = {
                        Icon(
                            imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                            contentDescription = destination.label
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun ManaYamNavigationRail(
    selectedDestination: TopLevelDestination?,
    onSelectDestination: (TopLevelDestination) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "MY",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(
                    text = "ManaYam",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        TopLevelDestination.entries.forEach { destination ->
            val selected = selectedDestination == destination
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                        contentDescription = destination.label
                    )
                },
                label = {
                    Text(
                        text = destination.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
