package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.di.AppContainer
import com.example.domain.model.UserRole
import com.example.domain.security.RolePermissions
import com.example.ui.navigation.RouteBillDetail
import com.example.ui.navigation.RouteBills
import com.example.ui.navigation.RouteCatalogue
import com.example.ui.navigation.RouteDashboard
import com.example.ui.navigation.RouteHistory
import com.example.ui.navigation.RouteManageTables
import com.example.ui.navigation.RouteMore
import com.example.ui.navigation.RouteOrderDetail
import com.example.ui.navigation.RouteOrderTaking
import com.example.ui.navigation.RouteOrders
import com.example.ui.navigation.RouteSettings
import com.example.ui.navigation.RouteStatistics
import com.example.ui.navigation.RouteStocks
import com.example.ui.navigation.RouteTables
import com.example.ui.navigation.RouteUsers
import com.example.ui.screens.BillDetailScreen
import com.example.ui.screens.BillsScreen
import com.example.ui.screens.CatalogueScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ManageZonesTablesScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrderTakingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.StocksScreen
import com.example.ui.screens.TablesScreen
import com.example.ui.screens.UsersScreen
import com.example.ui.viewmodel.ClyoViewModelFactory
import com.example.ui.viewmodel.ManagementViewModel
import com.example.ui.viewmodel.OperationsViewModel
import com.example.ui.viewmodel.SessionViewModel

private data class TopNavItem(
  val label: String,
  val route: Any,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

@Composable
fun ClyoApp(appContainer: AppContainer) {
  val factory = remember(appContainer) { ClyoViewModelFactory(appContainer) }
  val sessionViewModel: SessionViewModel = viewModel(factory = factory)
  val operationsViewModel: OperationsViewModel = viewModel(factory = factory)
  val managementViewModel: ManagementViewModel = viewModel(factory = factory)

  val sessionState by sessionViewModel.uiState.collectAsStateWithLifecycle()
  val opsState by operationsViewModel.uiState.collectAsStateWithLifecycle()
  val mgmtState by managementViewModel.uiState.collectAsStateWithLifecycle()

  if (sessionState.isLoading) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
      CircularProgressIndicator()
    }
    return
  }

  val currentUser = sessionState.currentUser
  if (currentUser == null) {
    LoginScreen(
      sessionState = sessionState,
      onLogin = sessionViewModel::login,
      onSetupAdmin = sessionViewModel::setupInitialAdmin,
      onLoadDemo = { sessionViewModel.loadDemoDataset(autoSignIn = true) },
      onClearError = sessionViewModel::clearAuthError,
    )
    return
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(sessionState.feedbackMessage) {
    sessionState.feedbackMessage?.let {
      snackbarHostState.showSnackbar(it)
      sessionViewModel.clearFeedback()
    }
  }
  LaunchedEffect(opsState.feedbackMessage, opsState.errorMessage) {
    opsState.feedbackMessage?.let {
      snackbarHostState.showSnackbar(it)
      operationsViewModel.clearMessages()
    }
    opsState.errorMessage?.let {
      snackbarHostState.showSnackbar(it)
      operationsViewModel.clearMessages()
    }
  }
  LaunchedEffect(mgmtState.feedbackMessage, mgmtState.errorMessage) {
    mgmtState.feedbackMessage?.let {
      snackbarHostState.showSnackbar(it)
      managementViewModel.clearMessages()
    }
    mgmtState.errorMessage?.let {
      snackbarHostState.showSnackbar(it)
      managementViewModel.clearMessages()
    }
  }

  val navItems = remember(currentUser.role) {
    buildList {
      add(TopNavItem("Accueil", RouteDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard))
      if (currentUser.role == UserRole.ADMIN || currentUser.role == UserRole.WAITER) {
        add(TopNavItem("Tables", RouteTables, Icons.Filled.TableRestaurant, Icons.Outlined.TableRestaurant))
      }
      add(TopNavItem("Commandes", RouteOrders, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong))
      if (RolePermissions.canManageBillsAndPayments(currentUser.role)) {
        add(TopNavItem("Additions", RouteBills, Icons.Filled.Payments, Icons.Outlined.Payments))
      } else {
        add(TopNavItem("Carte", RouteCatalogue, Icons.Filled.RestaurantMenu, Icons.Outlined.RestaurantMenu))
      }
      add(TopNavItem("Plus", RouteMore, Icons.Filled.Menu, Icons.Outlined.Menu))
    }
  }

  val showMainChrome = currentDestination?.let { dest ->
    navItems.any { dest.hasRoute(it.route::class) }
  } ?: true

  fun navigateTopLevel(route: Any) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 720.dp

    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (showMainChrome && !useRail) {
          NavigationBar {
            navItems.forEach { item ->
              val selected = currentDestination?.hasRoute(item.route::class) == true
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (showMainChrome && useRail) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navItems.forEach { item ->
              val selected = currentDestination?.hasRoute(item.route::class) == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTopLevel(item.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                  )
                },
                label = { Text(item.label) },
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = RouteDashboard,
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        ) {
          composable<RouteDashboard> {
            DashboardScreen(
              currentUser = currentUser,
              uiState = opsState,
              isDemoActive = sessionState.demoUserCount > 0,
              onOpenNewOrder = {
                operationsViewModel.clearCart()
                navController.navigate(RouteOrderTaking())
              },
              onOpenTables = { navigateTopLevel(RouteTables) },
              onOpenBills = { navigateTopLevel(RouteBills) },
              onOpenOrderDetail = { orderId -> navController.navigate(RouteOrderDetail(orderId)) },
              onOpenStocks = { navController.navigate(RouteStocks) },
              onOpenStats = { navController.navigate(RouteStatistics) },
            )
          }

          composable<RouteTables> {
            TablesScreen(
              currentUser = currentUser,
              uiState = opsState,
              onStartOrderForTable = { tableId, defaultCovers ->
                operationsViewModel.startOrderForTable(tableId, defaultCovers)
                navController.navigate(RouteOrderTaking(tableId = tableId))
              },
              onRequestBill = { tableId ->
                operationsViewModel.requestBillForTable(currentUser, tableId)
              },
              onOpenBill = { billId -> navController.navigate(RouteBillDetail(billId)) },
              onOpenOrderDetail = { orderId -> navController.navigate(RouteOrderDetail(orderId)) },
              onManageZonesAndTables = { navController.navigate(RouteManageTables) },
            )
          }

          composable<RouteOrderTaking> { backStackEntry ->
            val route = backStackEntry.toRoute<RouteOrderTaking>()
            LaunchedEffect(route.tableId, route.orderId) {
              if (route.orderId > 0L) {
                val target = opsState.orders.firstOrNull { it.order.id == route.orderId }
                if (target != null && opsState.cart.targetOrderId != route.orderId) {
                  operationsViewModel.startAddingToOrder(target)
                }
              } else if (route.tableId > 0L && opsState.cart.selectedTableId == null) {
                operationsViewModel.startOrderForTable(route.tableId)
              }
            }
            OrderTakingScreen(
              currentUser = currentUser,
              uiState = opsState,
              onSelectTable = operationsViewModel::selectTableForCart,
              onUpdateCovers = operationsViewModel::updateCartCovers,
              onUpdateNotes = operationsViewModel::updateCartNotes,
              onAddProduct = operationsViewModel::addProductToCart,
              onUpdateLineQty = operationsViewModel::updateCartLineQuantity,
              onRemoveLine = operationsViewModel::removeCartLine,
              onSubmitOrder = {
                operationsViewModel.submitCurrentCart(currentUser) { orderId ->
                  navController.navigate(RouteOrderDetail(orderId)) {
                    popUpTo<RouteOrderTaking> { inclusive = true }
                  }
                }
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteOrders> {
            OrdersScreen(
              currentUser = currentUser,
              uiState = opsState,
              onOpenOrderDetail = { orderId -> navController.navigate(RouteOrderDetail(orderId)) },
              onOpenNewOrder = {
                operationsViewModel.clearCart()
                navController.navigate(RouteOrderTaking())
              },
            )
          }

          composable<RouteOrderDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<RouteOrderDetail>()
            val details by operationsViewModel.observeOrder(route.orderId)
              .collectAsStateWithLifecycle(initialValue = null)
            val linkedBill = details?.order?.billId?.let { bid ->
              opsState.bills.firstOrNull { it.bill.id == bid }?.bill
            }
            OrderDetailScreen(
              currentUser = currentUser,
              orderDetails = details,
              billStatus = linkedBill?.status,
              settings = opsState.settings,
              onUpdateStatus = { newStatus ->
                operationsViewModel.updateOrderStatus(currentUser, route.orderId, newStatus)
              },
              onAddItems = { ord ->
                operationsViewModel.startAddingToOrder(ord)
                navController.navigate(RouteOrderTaking(tableId = ord.order.tableId, orderId = ord.order.id))
              },
              onCancelOrder = { reason ->
                operationsViewModel.cancelOrder(currentUser, route.orderId, reason)
              },
              onOpenBill = { billId -> navController.navigate(RouteBillDetail(billId)) },
              onRequestBill = { tableId -> operationsViewModel.requestBillForTable(currentUser, tableId) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteBills> {
            BillsScreen(
              uiState = opsState,
              onOpenBill = { billId -> navController.navigate(RouteBillDetail(billId)) },
            )
          }

          composable<RouteBillDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<RouteBillDetail>()
            val billWithPayments by operationsViewModel.observeBill(route.billId)
              .collectAsStateWithLifecycle(initialValue = null)
            val linkedOrders = remember(opsState.orders, route.billId) {
              opsState.orders.filter { it.order.billId == route.billId }
            }
            BillDetailScreen(
              currentUser = currentUser,
              billWithPayments = billWithPayments,
              linkedOrders = linkedOrders,
              settings = opsState.settings,
              onApplyDiscount = { minor, label ->
                operationsViewModel.applyDiscount(currentUser, route.billId, minor, label)
              },
              onUpdateSplitCount = { splitCount ->
                operationsViewModel.setBillSplitCount(currentUser, route.billId, splitCount)
              },
              onRecordPayment = { amountMinor, method, refNote, key ->
                operationsViewModel.recordPayment(
                  actor = currentUser,
                  billId = route.billId,
                  amountMinor = amountMinor,
                  method = method,
                  referenceNote = refNote,
                  idempotencyKey = key,
                )
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteCatalogue> {
            CatalogueScreen(
              currentUser = currentUser,
              uiState = mgmtState,
              onSaveCategory = { id, name, desc, order ->
                managementViewModel.saveCategory(currentUser, id, name, desc, order)
              },
              onDeleteCategory = { id -> managementViewModel.deleteCategory(currentUser, id) },
              onSaveProduct = { id, catId, name, desc, priceMinor, img, avail, track, initStock, threshold, opts ->
                managementViewModel.saveProduct(
                  actor = currentUser,
                  productId = id,
                  categoryId = catId,
                  name = name,
                  description = desc,
                  priceMinor = priceMinor,
                  imageUri = img,
                  isAvailable = avail,
                  trackStock = track,
                  initialStock = initStock,
                  lowStockThreshold = threshold,
                  options = opts,
                )
              },
              onToggleAvailability = { prod ->
                managementViewModel.toggleProductAvailability(currentUser, prod)
              },
              onDeleteProduct = { id -> managementViewModel.deleteProduct(currentUser, id) },
            )
          }

          composable<RouteMore> {
            MoreHubScreen(
              currentUser = currentUser,
              onOpenCatalogue = { navController.navigate(RouteCatalogue) },
              onOpenHistory = { navController.navigate(RouteHistory) },
              onOpenStocks = { navController.navigate(RouteStocks) },
              onOpenStatistics = { navController.navigate(RouteStatistics) },
              onOpenManageTables = { navController.navigate(RouteManageTables) },
              onOpenUsers = { navController.navigate(RouteUsers) },
              onOpenSettings = { navController.navigate(RouteSettings) },
              onLogout = { sessionViewModel.logout() },
            )
          }

          composable<RouteHistory> {
            HistoryScreen(
              uiState = opsState,
              users = mgmtState.users,
              onOpenOrderDetail = { orderId -> navController.navigate(RouteOrderDetail(orderId)) },
              onOpenBill = { billId -> navController.navigate(RouteBillDetail(billId)) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteStocks> {
            StocksScreen(
              uiState = mgmtState,
              onAdjustStock = { productId, type, value, isAbs, reason ->
                managementViewModel.adjustStock(currentUser, productId, type, value, isAbs, reason)
              },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteStatistics> {
            StatisticsScreen(
              uiState = opsState,
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteUsers> {
            UsersScreen(
              currentUser = currentUser,
              uiState = mgmtState,
              onCreateUser = { username, fullName, role, password ->
                managementViewModel.createUser(currentUser, username, fullName, role, password)
              },
              onUpdateUser = { id, fullName, role, isActive, newPassword ->
                managementViewModel.updateUser(currentUser, id, fullName, role, isActive, newPassword)
              },
              onDeleteUser = { id -> managementViewModel.deleteUser(currentUser, id) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteManageTables> {
            ManageZonesTablesScreen(
              uiState = mgmtState,
              onSaveZone = { id, name, order -> managementViewModel.saveZone(currentUser, id, name, order) },
              onDeleteZone = { zone -> managementViewModel.deleteZone(currentUser, zone) },
              onSaveTable = { id, zoneId, name, cap -> managementViewModel.saveTable(currentUser, id, zoneId, name, cap) },
              onDeleteTable = { table -> managementViewModel.deleteTable(currentUser, table) },
              onBack = { navController.popBackStack() },
            )
          }

          composable<RouteSettings> {
            SettingsScreen(
              settings = sessionState.settings,
              hasDemoData = sessionState.demoUserCount > 0 ||
                mgmtState.products.any { it.product.isDemo } ||
                mgmtState.zones.any { it.isDemo },
              onSaveSettings = { newSettings -> sessionViewModel.saveSettings(currentUser, newSettings) },
              onLoadDemo = { sessionViewModel.loadDemoDataset(autoSignIn = false) },
              onClearDemo = { sessionViewModel.clearDemoDataset(currentUser) },
              onBack = { navController.popBackStack() },
            )
          }
        }
      }
    }
  }
}
