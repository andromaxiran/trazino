package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.TransactionType
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AdvisorScreen
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.BudgetScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionDetailScreen
import com.example.ui.screens.TransactionFormScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.state.MainUiData
import com.example.ui.state.TarazinoViewModel

object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val ACCOUNTS = "accounts"
    const val REPORTS = "reports"
    const val ADVISOR = "advisor"
    const val TX_FORM = "tx_form?type={type}&id={id}"
    const val TX_DETAIL = "tx_detail/{id}"
    const val CATEGORIES = "categories"
    const val BUDGET = "budget"
    const val DEBTS = "debts"
    const val EXPORT = "export"
    const val SETTINGS = "settings"
    const val BACKUP = "backup"

    fun txForm(type: TransactionType = TransactionType.EXPENSE, id: Long = -1L): String =
        "tx_form?type=${type.name}&id=$id"

    fun txDetail(id: Long): String = "tx_detail/$id"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    BottomTab(Routes.HOME, "خانه", Icons.Filled.Home, Icons.Outlined.Home),
    BottomTab(Routes.TRANSACTIONS, "تراکنش‌ها", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    BottomTab(Routes.ACCOUNTS, "حساب‌ها", Icons.Filled.AccountBalance, Icons.Outlined.AccountBalance),
    BottomTab(Routes.REPORTS, "گزارش‌ها", Icons.Filled.BarChart, Icons.Outlined.BarChart),
    BottomTab(Routes.ADVISOR, "مشاور تراز", Icons.Filled.Psychology, Icons.Outlined.Psychology)
)

@Composable
fun TarazinoMainScaffold(
    data: MainUiData,
    viewModel: TarazinoViewModel
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showMainChrome = currentRoute in mainTabs.map { it.route }

    val selectedBudgetMonth by viewModel.selectedBudgetMonth.collectAsStateWithLifecycle()
    val advisorInsights by viewModel.advisorInsights.collectAsStateWithLifecycle()
    val advisorMessages by viewModel.advisorMessages.collectAsStateWithLifecycle()
    val toastMsg by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        toastMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    fun switchTab(route: String) {
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showMainChrome && !isExpanded) {
                    NavigationBar(
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (showMainChrome && isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { switchTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = Routes.HOME) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                data = data,
                                onTogglePrivacy = viewModel::togglePrivacyAmounts,
                                onAddIncome = { navController.navigate(Routes.txForm(TransactionType.INCOME)) },
                                onAddExpense = { navController.navigate(Routes.txForm(TransactionType.EXPENSE)) },
                                onTransfer = { navController.navigate(Routes.txForm(TransactionType.TRANSFER)) },
                                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                                onOpenDebts = { navController.navigate(Routes.DEBTS) },
                                onOpenTransactions = { switchTab(Routes.TRANSACTIONS) },
                                onOpenTransactionDetail = { id -> navController.navigate(Routes.txDetail(id)) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenExport = { navController.navigate(Routes.EXPORT) },
                                onNavigateRoute = { route ->
                                    when (route) {
                                        Routes.ACCOUNTS -> switchTab(Routes.ACCOUNTS)
                                        Routes.BUDGET -> navController.navigate(Routes.BUDGET)
                                        Routes.DEBTS -> navController.navigate(Routes.DEBTS)
                                        else -> navController.navigate(route)
                                    }
                                },
                                onSwitchToClean = { viewModel.wipeAllData(resetOnboarding = false) }
                            )
                        }
                        composable(Routes.TRANSACTIONS) {
                            TransactionsScreen(
                                data = data,
                                onAddTransaction = { t -> navController.navigate(Routes.txForm(t)) },
                                onOpenDetail = { id -> navController.navigate(Routes.txDetail(id)) }
                            )
                        }
                        composable(Routes.ACCOUNTS) {
                            AccountsScreen(
                                data = data,
                                onSaveAccount = { viewModel.saveAccount(it) },
                                onDeleteAccount = viewModel::deleteAccount,
                                onOpenTransfer = { navController.navigate(Routes.txForm(TransactionType.TRANSFER)) },
                                onOpenTransactionDetail = { id -> navController.navigate(Routes.txDetail(id)) }
                            )
                        }
                        composable(Routes.REPORTS) {
                            ReportsScreen(
                                data = data,
                                computeReport = viewModel::computeReport,
                                onOpenExport = { navController.navigate(Routes.EXPORT) },
                                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                                onOpenDebts = { navController.navigate(Routes.DEBTS) }
                            )
                        }
                        composable(Routes.ADVISOR) {
                            AdvisorScreen(
                                insights = advisorInsights,
                                messages = advisorMessages,
                                onAskQuestion = viewModel::askAdvisor,
                                onClearChat = viewModel::clearAdvisorChat
                            )
                        }
                        composable(
                            route = Routes.TX_FORM,
                            arguments = listOf(
                                navArgument("type") { type = NavType.StringType; defaultValue = TransactionType.EXPENSE.name },
                                navArgument("id") { type = NavType.LongType; defaultValue = -1L }
                            )
                        ) { entry ->
                            val typeStr = entry.arguments?.getString("type") ?: TransactionType.EXPENSE.name
                            val id = entry.arguments?.getLong("id") ?: -1L
                            TransactionFormScreen(
                                data = data,
                                initialType = TransactionType.fromName(typeStr),
                                editingTransactionId = id.takeIf { it > 0L },
                                onBack = { navController.popBackStack() },
                                onSave = { tx -> viewModel.saveTransaction(tx) { navController.popBackStack() } },
                                onCopyReceipt = viewModel::copyReceiptImage,
                                onOpenAccounts = { switchTab(Routes.ACCOUNTS) }
                            )
                        }
                        composable(
                            route = Routes.TX_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.LongType })
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: -1L
                            TransactionDetailScreen(
                                data = data,
                                transactionId = id,
                                onBack = { navController.popBackStack() },
                                onEdit = { txId -> navController.navigate(Routes.txForm(id = txId)) },
                                onDelete = { txId -> viewModel.deleteTransaction(txId) { navController.popBackStack() } }
                            )
                        }
                        composable(Routes.CATEGORIES) {
                            CategoriesScreen(
                                data = data,
                                onBack = { navController.popBackStack() },
                                onSaveCategory = { viewModel.saveCategory(it) },
                                onDeleteCategory = viewModel::deleteCategory
                            )
                        }
                        composable(Routes.BUDGET) {
                            BudgetScreen(
                                data = data,
                                selectedMonth = selectedBudgetMonth,
                                onBack = { navController.popBackStack() },
                                onChangeMonth = viewModel::changeBudgetMonth,
                                onSaveBudget = viewModel::saveBudget,
                                onDeleteBudget = viewModel::deleteBudget
                            )
                        }
                        composable(Routes.DEBTS) {
                            DebtsScreen(
                                data = data,
                                onBack = { navController.popBackStack() },
                                onSaveDebt = { viewModel.saveDebt(it) },
                                onDeleteDebt = viewModel::deleteDebt,
                                onRecordPayment = viewModel::recordDebtPayment
                            )
                        }
                        composable(Routes.EXPORT) {
                            ExportScreen(
                                data = data,
                                onBack = { navController.popBackStack() },
                                onGenerateXlsx = viewModel::generateXlsx,
                                onGeneratePdf = { ctx, s, e, lbl -> viewModel.generatePdf(ctx, s, e, lbl) },
                                onMessage = viewModel::postToast
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                data = data,
                                onBack = { navController.popBackStack() },
                                onSetUserName = viewModel::setUserName,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetPin = viewModel::setPin,
                                onClearPin = viewModel::clearPin,
                                onSetBiometric = viewModel::setBiometricEnabled,
                                onUpdateWidgets = viewModel::updateWidgets,
                                onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                                onOpenBudget = { navController.navigate(Routes.BUDGET) },
                                onOpenDebts = { navController.navigate(Routes.DEBTS) },
                                onOpenExport = { navController.navigate(Routes.EXPORT) },
                                onOpenBackup = { navController.navigate(Routes.BACKUP) },
                                onLoadDemo = viewModel::loadDemoMode,
                                onWipeAll = { viewModel.wipeAllData(resetOnboarding = false) }
                            )
                        }
                        composable(Routes.BACKUP) {
                            BackupRestoreScreen(
                                data = data,
                                onBack = { navController.popBackStack() },
                                onCreateBackupJson = viewModel::createBackupJson,
                                onRestoreBackupJson = viewModel::restoreBackupJson,
                                onMessage = viewModel::postToast
                            )
                        }
                    }
                }
            }
        }
    }
}
