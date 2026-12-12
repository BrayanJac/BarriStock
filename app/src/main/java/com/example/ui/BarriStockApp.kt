package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.BarriStockRepository
import com.example.model.DailyStats
import com.example.model.Product
import com.example.model.StockMovement
import com.example.model.UiState
import com.example.ui.components.BarriStockBottomNav
import com.example.ui.components.BarriStockDetailTopBar
import com.example.ui.components.BarriStockTopBar
import com.example.ui.components.NavTab
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.DailyReportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductReportScreen
import com.example.ui.screens.PurchasesScreen
import com.example.ui.screens.SaleDraftScreen
import com.example.ui.screens.VoiceSaleScreen
import com.example.viewmodel.BarriStockViewModel

object BarriStockRoutes {
    const val HOME = "home"
    const val INVENTORY = "inventory"
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val VOICE_SALE = "voice_sale"
    const val SALE_DRAFT = "sale_draft"
    const val PURCHASES = "purchases"
    const val ALERTS = "alerts"
    const val DAILY_REPORT = "daily_report"
    const val PRODUCT_REPORT = "product_report"

    fun productDetail(productId: String): String = "product_detail/$productId"
}

@Composable
fun BarriStockRoot() {
    val viewModel: BarriStockViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                BarriStockViewModel(BarriStockRepository(app))
            }
        }
    )

    val isUnlocked by viewModel.isRegisterUnlocked.collectAsStateWithLifecycle()
    val keyError by viewModel.keyError.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val movementsState by viewModel.movementsState.collectAsStateWithLifecycle()
    val dailyStatsState by viewModel.dailyStatsState.collectAsStateWithLifecycle()
    val inventoryFilter by viewModel.inventoryFilter.collectAsStateWithLifecycle()
    val voiceTranscript by viewModel.voiceTranscript.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val draftItems by viewModel.draftItems.collectAsStateWithLifecycle()
    val saleConfirmed by viewModel.saleConfirmed.collectAsStateWithLifecycle()
    val purchaseQuantities by viewModel.purchaseQuantities.collectAsStateWithLifecycle()
    val purchaseConfirmed by viewModel.purchaseConfirmed.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    if (!isUnlocked) {
        LoginScreen(
            keyError = keyError,
            onFingerprintSuccess = viewModel::unlockWithFingerprint,
            onSubmitKey = viewModel::unlockWithKey,
            onClearKeyError = viewModel::clearKeyError
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BarriStockRoutes.HOME

    fun navigateToMenuRoot(destination: String) {
        if (currentRoute == destination) return
        navController.navigate(destination) {
            popUpTo(destination) {
                inclusive = true
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }

    fun navigateTopTab(tab: NavTab) {
        when (tab) {
            NavTab.VOICE_SALE -> {
                if (currentRoute != BarriStockRoutes.VOICE_SALE) {
                    navController.navigate(BarriStockRoutes.VOICE_SALE) {
                        launchSingleTop = true
                    }
                }
            }
            NavTab.HOME -> {
                if (currentRoute != BarriStockRoutes.HOME) {
                    val popped = navController.popBackStack(BarriStockRoutes.HOME, inclusive = false)
                    if (!popped) {
                        navController.navigate(BarriStockRoutes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                }
            }
            NavTab.INVENTORY -> navigateToMenuRoot(BarriStockRoutes.INVENTORY)
            NavTab.PURCHASES -> navigateToMenuRoot(BarriStockRoutes.PURCHASES)
            NavTab.REPORTS -> navigateToMenuRoot(BarriStockRoutes.DAILY_REPORT)
        }
    }

    val products: List<Product> = (productsState as? UiState.Success)?.data ?: emptyList()
    val movements: List<StockMovement> = (movementsState as? UiState.Success)?.data ?: emptyList()
    val dailyStats: DailyStats = (dailyStatsState as? UiState.Success)?.data ?: DailyStats()
    val lowStockCount = products.count { it.isLowStock }

    val showSharedChrome = currentRoute != BarriStockRoutes.VOICE_SALE &&
        currentRoute != BarriStockRoutes.SALE_DRAFT &&
        !currentRoute.startsWith("product_detail/")

    val activeTab = when (currentRoute) {
        BarriStockRoutes.HOME -> NavTab.HOME
        BarriStockRoutes.INVENTORY -> NavTab.INVENTORY
        BarriStockRoutes.PURCHASES -> NavTab.PURCHASES
        BarriStockRoutes.DAILY_REPORT, BarriStockRoutes.PRODUCT_REPORT -> NavTab.REPORTS
        else -> NavTab.HOME
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0),
        topBar = {
            if (showSharedChrome) {
                BarriStockTopBar(
                    hasLowStockAlert = lowStockCount > 0,
                    onAlertsClick = {
                        if (currentRoute == BarriStockRoutes.ALERTS) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(BarriStockRoutes.ALERTS) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onAccountClick = viewModel::lockRegister
                )
            }
        },
        bottomBar = {
            if (showSharedChrome) {
                BarriStockBottomNav(
                    activeTab = activeTab,
                    onNavigate = ::navigateTopTab
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (productsState is UiState.Loading && products.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (productsState is UiState.Error && products.isEmpty()) {
                val err = (productsState as UiState.Error).message
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                NavHost(
                    navController = navController,
                    startDestination = BarriStockRoutes.HOME
                ) {
                    composable(BarriStockRoutes.HOME) {
                        HomeScreen(
                            dailyStats = dailyStats,
                            lowStockCount = lowStockCount,
                            onOpenVoiceSale = { navController.navigate(BarriStockRoutes.VOICE_SALE) },
                            onOpenInventory = { navigateTopTab(NavTab.INVENTORY) },
                            onOpenPurchases = { navigateTopTab(NavTab.PURCHASES) },
                            onOpenAlerts = {
                                navController.navigate(BarriStockRoutes.ALERTS) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenReports = { navigateTopTab(NavTab.REPORTS) }
                        )
                    }

                    composable(BarriStockRoutes.INVENTORY) {
                        InventoryScreen(
                            products = products,
                            filter = inventoryFilter,
                            isSubmitting = isSubmitting,
                            onFilterChange = viewModel::setInventoryFilter,
                            onProductClick = { productId ->
                                navController.navigate(BarriStockRoutes.productDetail(productId))
                            },
                            onAddProduct = viewModel::addProduct
                        )
                    }

                    composable(
                        route = BarriStockRoutes.PRODUCT_DETAIL,
                        arguments = listOf(navArgument("productId") { type = NavType.StringType })
                    ) { entry ->
                        val productId = entry.arguments?.getString("productId") ?: ""
                        val selectedProduct = products.firstOrNull { it.id == productId }
                        Scaffold(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentWindowInsets = WindowInsets(0),
                            topBar = {
                                BarriStockDetailTopBar(
                                    title = "Detalle de producto",
                                    onBackClick = { navController.popBackStack() },
                                    trailingContent = {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shape = CircleShape,
                                            onClick = {
                                                viewModel.prefillRestockProduct(productId)
                                                navigateTopTab(NavTab.PURCHASES)
                                            }
                                        ) {
                                            Text(
                                                text = "Reabastecer",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                BarriStockBottomNav(
                                    activeTab = NavTab.INVENTORY,
                                    onNavigate = ::navigateTopTab
                                )
                            }
                        ) { detailPadding ->
                            ProductDetailScreen(
                                product = selectedProduct,
                                movements = movements,
                                onRestockClick = { id ->
                                    viewModel.prefillRestockProduct(id)
                                    navigateTopTab(NavTab.PURCHASES)
                                },
                                modifier = Modifier.padding(detailPadding)
                            )
                        }
                    }

                    composable(BarriStockRoutes.VOICE_SALE) {
                        VoiceSaleScreen(
                            transcript = voiceTranscript,
                            isListening = isListening,
                            onBackClick = { navController.popBackStack() },
                            onSetListening = viewModel::setListening,
                            onTranscriptChanged = viewModel::updateVoiceTranscript,
                            onCycleSamplePhrase = viewModel::cycleSampleVoicePhrase,
                            onViewDraftClick = {
                                viewModel.prepareDraftFromTranscript(products)
                                navController.navigate(BarriStockRoutes.SALE_DRAFT)
                            }
                        )
                    }

                    composable(BarriStockRoutes.SALE_DRAFT) {
                        LaunchedEffect(products) {
                            viewModel.ensureDraftPopulated(products)
                        }
                        SaleDraftScreen(
                            draftItems = draftItems,
                            saleConfirmed = saleConfirmed,
                            isSubmitting = isSubmitting,
                            actionError = actionError,
                            onBackClick = { navController.popBackStack() },
                            onMicClick = { navController.popBackStack() },
                            onQuantityDelta = viewModel::updateDraftQuantity,
                            onConfirmSale = { viewModel.confirmSale(products, dailyStats) },
                            onViewReportClick = {
                                viewModel.resetSaleConfirmation()
                                navController.navigate(BarriStockRoutes.DAILY_REPORT) {
                                    popUpTo(BarriStockRoutes.HOME) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(BarriStockRoutes.PURCHASES) {
                        PurchasesScreen(
                            products = products,
                            purchaseQuantities = purchaseQuantities,
                            purchaseConfirmed = purchaseConfirmed,
                            isSubmitting = isSubmitting,
                            actionError = actionError,
                            onQuantityDelta = viewModel::updatePurchaseQuantity,
                            onQuantityTyped = viewModel::setPurchaseQuantity,
                            onRegisterPurchase = { viewModel.registerPurchase(products, dailyStats) },
                            onGoToInventory = {
                                viewModel.resetPurchaseConfirmation()
                                navigateTopTab(NavTab.INVENTORY)
                            }
                        )
                    }

                    composable(BarriStockRoutes.ALERTS) {
                        AlertsScreen(
                            products = products,
                            onRestockProduct = { productId ->
                                viewModel.prefillRestockProduct(productId)
                                navigateTopTab(NavTab.PURCHASES)
                            }
                        )
                    }

                    composable(BarriStockRoutes.DAILY_REPORT) {
                        DailyReportScreen(
                            dailyStats = dailyStats,
                            onOpenProductReport = {
                                navController.navigate(BarriStockRoutes.PRODUCT_REPORT) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable(BarriStockRoutes.PRODUCT_REPORT) {
                        ProductReportScreen(
                            products = products,
                            onBackToSummary = {
                                val popped = navController.popBackStack(BarriStockRoutes.DAILY_REPORT, inclusive = false)
                                if (!popped) {
                                    navigateToMenuRoot(BarriStockRoutes.DAILY_REPORT)
                                }
                            },
                            onProductClick = { productId ->
                                navController.navigate(BarriStockRoutes.productDetail(productId))
                            }
                        )
                    }
                }
            }
        }
    }
}
