package com.example.domain

enum class AccountType(val label: String) {
    BANK("حساب بانکی"),
    CASH("کیف پول نقدی"),
    CARD("کارت بانکی"),
    SAVINGS("حساب پس‌انداز"),
    FX("حساب ارزی"),
    INVESTMENT("حساب سرمایه‌گذاری");

    companion object {
        fun fromName(name: String): AccountType = entries.firstOrNull { it.name == name } ?: BANK
    }
}

enum class TransactionType(val label: String) {
    INCOME("درآمد"),
    EXPENSE("هزینه"),
    TRANSFER("انتقال");

    companion object {
        fun fromName(name: String): TransactionType = entries.firstOrNull { it.name == name } ?: EXPENSE
    }
}

enum class RecurrenceType(val label: String) {
    NONE("بدون تکرار"),
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
    YEARLY("سالانه");

    companion object {
        fun fromName(name: String): RecurrenceType = entries.firstOrNull { it.name == name } ?: NONE
    }
}

enum class DebtDirection(val label: String) {
    DEBT("بدهکار هستم"),
    CREDIT("طلبکار هستم");

    companion object {
        fun fromName(name: String): DebtDirection = entries.firstOrNull { it.name == name } ?: DEBT
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("مطابق سیستم"),
    LIGHT("روشن"),
    DARK("تاریک");

    companion object {
        fun fromName(name: String): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class ReportPeriod(val label: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
    YEARLY("سالانه")
}

data class AccountWithBalance(
    val id: Long,
    val name: String,
    val type: AccountType,
    val initialBalance: Long,
    val currentBalance: Long,
    val currency: String,
    val cardLastFour: String,
    val colorHex: Long,
    val note: String,
    val totalIn: Long,
    val totalOut: Long,
    val transactionCount: Int
)

data class CategoryBreakdown(
    val categoryId: Long,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val amount: Long,
    val percentage: Float
)

data class MonthlyCashflowPoint(
    val label: String,
    val year: Int,
    val month: Int,
    val income: Long,
    val expense: Long
)

data class BudgetStatus(
    val budgetId: Long,
    val categoryId: Long?,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val limitAmount: Long,
    val spentAmount: Long,
    val ratio: Float,
    val state: BudgetAlertLevel
)

enum class BudgetAlertLevel { NORMAL, NEAR_LIMIT, EXCEEDED }

data class AdvisorInsight(
    val id: String,
    val title: String,
    val message: String,
    val severity: InsightSeverity,
    val metricLabel: String? = null
)

enum class InsightSeverity { POSITIVE, INFO, WARNING, CRITICAL }

data class FinancialAlert(
    val id: String,
    val title: String,
    val subtitle: String,
    val severity: InsightSeverity,
    val targetRoute: String? = null
)

data class DashboardSummary(
    val totalBalance: Long = 0L,
    val monthlyIncome: Long = 0L,
    val monthlyExpense: Long = 0L,
    val monthlySavings: Long = 0L,
    val savingsRatePercent: Double = 0.0,
    val totalDebtRemaining: Long = 0L,
    val totalCreditRemaining: Long = 0L,
    val previousMonthIncome: Long = 0L,
    val previousMonthExpense: Long = 0L,
    val statusLabel: String = "در حال بررسی",
    val statusSeverity: InsightSeverity = InsightSeverity.INFO,
    val monthlyBudgetLimit: Long = 0L,
    val alerts: List<FinancialAlert> = emptyList(),
    val cashflowSeries: List<MonthlyCashflowPoint> = emptyList(),
    val topExpenseCategories: List<CategoryBreakdown> = emptyList()
)

data class ReportSnapshot(
    val periodLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val totalIncome: Long,
    val totalExpense: Long,
    val netProfit: Long,
    val previousIncome: Long,
    val previousExpense: Long,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val dailySeries: List<MonthlyCashflowPoint>,
    val totalDebtRemaining: Long,
    val totalCreditRemaining: Long,
    val transactionCount: Int
)

data class DashboardWidgets(
    val showCharts: Boolean = true,
    val showAlerts: Boolean = true,
    val showDebts: Boolean = true,
    val showQuickActions: Boolean = true,
    val showRecentTransactions: Boolean = true
)
