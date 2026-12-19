package com.example.ui.state

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.SecurityHelper
import com.example.data.local.AccountEntity
import com.example.data.local.AdvisorMessageEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtPaymentEntity
import com.example.data.local.TransactionEntity
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.TarazinoRepository
import com.example.domain.AccountWithBalance
import com.example.domain.AdvisorInsight
import com.example.domain.BudgetStatus
import com.example.domain.DashboardSummary
import com.example.domain.DashboardWidgets
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialAdvisorProvider
import com.example.domain.FinancialContextSnapshot
import com.example.domain.ReportPeriod
import com.example.domain.ReportSnapshot
import com.example.domain.ThemeMode
import com.example.export.PdfExporter
import com.example.export.XlsxExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class MainUiData(
    val prefs: AppPreferences = AppPreferences(),
    val accounts: List<AccountEntity> = emptyList(),
    val accountsWithBalances: List<AccountWithBalance> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetStatuses: List<BudgetStatus> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val debtPayments: List<DebtPaymentEntity> = emptyList(),
    val dashboard: DashboardSummary = DashboardSummary(),
    val today: JalaliDate = JalaliCalendar.today(),
    val isReady: Boolean = false
)

class TarazinoViewModel(
    private val repository: TarazinoRepository,
    private val preferencesManager: PreferencesManager,
    private val advisorProvider: FinancialAdvisorProvider
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _selectedBudgetMonth = MutableStateFlow(JalaliCalendar.today())
    val selectedBudgetMonth: StateFlow<JalaliDate> = _selectedBudgetMonth.asStateFlow()

    private val _advisorInsights = MutableStateFlow<List<AdvisorInsight>>(emptyList())
    val advisorInsights: StateFlow<List<AdvisorInsight>> = _advisorInsights.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private data class RawData(
        val prefs: AppPreferences,
        val accounts: List<AccountEntity>,
        val categories: List<CategoryEntity>,
        val transactions: List<TransactionEntity>,
        val budgets: List<BudgetEntity>
    )

    val uiData: StateFlow<MainUiData> = combine(
        combine(
            preferencesManager.preferencesFlow,
            repository.accounts,
            repository.categories,
            repository.transactions,
            repository.budgets
        ) { prefs, accs, cats, txs, buds ->
            RawData(prefs, accs, cats, txs, buds)
        },
        repository.debts,
        repository.debtPayments,
        _selectedBudgetMonth
    ) { raw, debts, payments, budgetMonth ->
        val today = JalaliCalendar.today()
        val accountsWithBalances = FinanceCalculator.computeAccountsWithBalances(raw.accounts, raw.transactions)
        val dashboard = FinanceCalculator.computeDashboardSummary(
            today = today,
            accountsWithBalances = accountsWithBalances,
            transactions = raw.transactions,
            categories = raw.categories,
            budgets = raw.budgets,
            debts = debts
        )
        val budgetStatuses = FinanceCalculator.computeBudgetStatuses(
            year = budgetMonth.year,
            month = budgetMonth.month,
            budgets = raw.budgets,
            categories = raw.categories,
            transactions = raw.transactions
        )
        MainUiData(
            prefs = raw.prefs,
            accounts = raw.accounts,
            accountsWithBalances = accountsWithBalances,
            categories = raw.categories,
            transactions = raw.transactions,
            budgets = raw.budgets,
            budgetStatuses = budgetStatuses,
            debts = debts,
            debtPayments = payments,
            dashboard = dashboard,
            today = today,
            isReady = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiData()
    )

    val advisorMessages: StateFlow<List<AdvisorMessageEntity>> = repository.advisorMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
        }
        viewModelScope.launch {
            uiData.collect { data ->
                if (data.isReady) {
                    val snapshot = FinancialContextSnapshot(
                        today = data.today,
                        accounts = data.accountsWithBalances,
                        transactions = data.transactions,
                        categories = data.categories,
                        budgets = data.budgets,
                        debts = data.debts
                    )
                    _advisorInsights.value = advisorProvider.generateInsights(snapshot)
                }
            }
        }
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun postToast(msg: String) {
        _toastMessage.value = msg
    }

    fun unlockApp() {
        _isUnlocked.value = true
    }

    fun lockAppIfEnabled() {
        if (uiData.value.prefs.isPinEnabled) {
            _isUnlocked.value = false
        }
    }

    fun verifyPin(pin: String): Boolean {
        val prefs = uiData.value.prefs
        val ok = SecurityHelper.verifyPin(pin, prefs.pinSalt, prefs.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun completeOnboarding(userName: String, loadDemo: Boolean) {
        viewModelScope.launch {
            repository.ensureDefaultCategories()
            if (loadDemo) {
                repository.loadDemoData()
            }
            preferencesManager.completeOnboarding(userName, loadDemo)
            _isUnlocked.value = true
        }
    }

    fun loadDemoMode() {
        viewModelScope.launch {
            repository.loadDemoData()
            preferencesManager.setDemoMode(true)
            _toastMessage.value = "داده‌های نمونه (حالت Demo) بارگذاری شد."
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch {
            preferencesManager.setUserName(name)
            _toastMessage.value = "نام کاربری ذخیره شد."
        }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            preferencesManager.setPin(pin)
            _isUnlocked.value = true
            _toastMessage.value = "رمز ورود برنامه فعال شد."
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            preferencesManager.clearPin()
            _toastMessage.value = "قفل برنامه غیرفعال شد."
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setBiometricEnabled(enabled) }
    }

    fun updateWidgets(widgets: DashboardWidgets) {
        viewModelScope.launch { preferencesManager.updateWidgets(widgets) }
    }

    fun togglePrivacyAmounts() {
        viewModelScope.launch {
            preferencesManager.toggleShowAmounts(!uiData.value.prefs.showPrivacyAmounts)
        }
    }

    // Accounts
    fun saveAccount(account: AccountEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAccount(account)
            _toastMessage.value = "حساب «${account.name}» ذخیره شد."
            onDone()
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            val entity = uiData.value.accounts.firstOrNull { it.id == accountId } ?: return@launch
            repository.deleteAccount(entity)
            _toastMessage.value = "حساب حذف شد."
        }
    }

    // Categories
    fun saveCategory(category: CategoryEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCategory(category)
            _toastMessage.value = "دسته‌بندی «${category.name}» ذخیره شد."
            onDone()
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCategory(category)
            _toastMessage.value = "دسته‌بندی حذف شد."
        }
    }

    // Transactions
    fun saveTransaction(tx: TransactionEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveTransaction(tx)
            _toastMessage.value = "تراکنش با موفقیت ثبت شد."
            onDone()
        }
    }

    fun deleteTransaction(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteTransactionById(id)
            _toastMessage.value = "تراکنش حذف شد."
            onDone()
        }
    }

    suspend fun copyReceiptImage(context: Context, uri: Uri): String? =
        repository.copyReceiptToInternal(context, uri)

    fun observeTransaction(id: Long) = repository.observeTransactionById(id)

    // Budgets
    fun changeBudgetMonth(deltaMonths: Int) {
        var cur = _selectedBudgetMonth.value
        repeat(kotlin.math.abs(deltaMonths)) {
            cur = if (deltaMonths > 0) cur.nextMonth() else cur.previousMonth()
        }
        _selectedBudgetMonth.value = cur
    }

    fun saveBudget(categoryId: Long?, limitAmount: Long) {
        viewModelScope.launch {
            val m = _selectedBudgetMonth.value
            repository.saveBudget(categoryId, limitAmount, m.year, m.month)
            _toastMessage.value = "بودجه ذخیره شد."
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudgetById(id)
            _toastMessage.value = "بودجه حذف شد."
        }
    }

    // Debts
    fun saveDebt(debt: DebtEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveDebt(debt)
            _toastMessage.value = "رکورد بدهی/طلب ذخیره شد."
            onDone()
        }
    }

    fun deleteDebt(debt: DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
            _toastMessage.value = "رکورد حذف شد."
        }
    }

    fun recordDebtPayment(debt: DebtEntity, amount: Long, note: String) {
        viewModelScope.launch {
            repository.recordDebtPayment(debt, amount, note)
            _toastMessage.value = "پرداخت ثبت شد."
        }
    }

    // Reports
    fun computeReport(period: ReportPeriod, anchor: JalaliDate): ReportSnapshot {
        val data = uiData.value
        return FinanceCalculator.computeReportSnapshot(
            period = period,
            anchor = anchor,
            transactions = data.transactions,
            categories = data.categories,
            debts = data.debts
        )
    }

    // Advisor
    fun askAdvisor(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.insertAdvisorMessage(isUser = true, text = trimmed)
            val data = uiData.value
            val snapshot = FinancialContextSnapshot(
                today = data.today,
                accounts = data.accountsWithBalances,
                transactions = data.transactions,
                categories = data.categories,
                budgets = data.budgets,
                debts = data.debts
            )
            val reply = advisorProvider.answerQuestion(trimmed, snapshot)
            repository.insertAdvisorMessage(isUser = false, text = reply)
        }
    }

    fun clearAdvisorChat() {
        viewModelScope.launch { repository.clearAdvisorMessages() }
    }

    // Exports
    suspend fun generateXlsx(context: Context, startMillis: Long, endMillis: Long): File {
        val data = uiData.value
        val filteredTx = data.transactions.filter { it.timestamp in startMillis..endMillis }
        val fileName = "tarazino_report_${System.currentTimeMillis()}"
        return XlsxExporter.exportWorkbook(
            context = context,
            fileName = fileName,
            accounts = data.accountsWithBalances,
            transactions = filteredTx,
            categories = data.categories,
            budgets = data.budgetStatuses,
            debts = data.debts
        )
    }

    suspend fun generatePdf(
        context: Context,
        startMillis: Long,
        endMillis: Long,
        rangeLabel: String,
        title: String = "گزارش جامع مالی"
    ): File {
        val data = uiData.value
        val filteredTx = data.transactions.filter { it.timestamp in startMillis..endMillis }
        val inc = filteredTx.filter { it.type == "INCOME" }.sumOf { it.amount }
        val exp = filteredTx.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val breakdown = FinanceCalculator.buildCategoryBreakdown(filteredTx, data.categories)
        val fileName = "tarazino_report_${System.currentTimeMillis()}"
        return PdfExporter.exportFinancialReport(
            context = context,
            fileName = fileName,
            userName = data.prefs.userName,
            reportTitle = title,
            rangeLabel = rangeLabel,
            totalBalance = data.dashboard.totalBalance,
            totalIncome = inc,
            totalExpense = exp,
            debtRemaining = data.dashboard.totalDebtRemaining,
            creditRemaining = data.dashboard.totalCreditRemaining,
            categories = data.categories,
            categoryBreakdowns = breakdown,
            transactions = filteredTx
        )
    }

    // Backup & Restore
    suspend fun createBackupJson(): String = repository.exportBackupJson()

    fun restoreBackupJson(json: String, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            result.onSuccess {
                preferencesManager.setDemoMode(false)
                _toastMessage.value = it
            }.onFailure {
                _toastMessage.value = it.message ?: "خطا در بازیابی نسخه پشتیبان"
            }
            onDone(result)
        }
    }

    fun wipeAllData(resetOnboarding: Boolean = false) {
        viewModelScope.launch {
            repository.clearAllUserData(keepCategories = false)
            if (resetOnboarding) {
                preferencesManager.resetAll()
                _isUnlocked.value = false
            } else {
                preferencesManager.setDemoMode(false)
            }
            _toastMessage.value = "تمام اطلاعات با امنیت حذف شد."
        }
    }

    class Factory(
        private val repository: TarazinoRepository,
        private val preferencesManager: PreferencesManager,
        private val advisorProvider: FinancialAdvisorProvider
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TarazinoViewModel(repository, preferencesManager, advisorProvider) as T
        }
    }
}
