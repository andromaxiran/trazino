package com.example.domain

import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.TransactionEntity
import java.util.Calendar
import java.util.TimeZone

object FinanceCalculator {

    fun computeAccountsWithBalances(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): List<AccountWithBalance> {
        val inMap = mutableMapOf<Long, Long>()
        val outMap = mutableMapOf<Long, Long>()
        val countMap = mutableMapOf<Long, Int>()

        for (tx in transactions) {
            when (TransactionType.fromName(tx.type)) {
                TransactionType.INCOME -> {
                    inMap[tx.accountId] = (inMap[tx.accountId] ?: 0L) + tx.amount
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                }
                TransactionType.EXPENSE -> {
                    outMap[tx.accountId] = (outMap[tx.accountId] ?: 0L) + tx.amount
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                }
                TransactionType.TRANSFER -> {
                    outMap[tx.accountId] = (outMap[tx.accountId] ?: 0L) + tx.amount
                    countMap[tx.accountId] = (countMap[tx.accountId] ?: 0) + 1
                    tx.toAccountId?.let { toId ->
                        inMap[toId] = (inMap[toId] ?: 0L) + tx.amount
                        countMap[toId] = (countMap[toId] ?: 0) + 1
                    }
                }
            }
        }

        return accounts.map { acc ->
            val totalIn = inMap[acc.id] ?: 0L
            val totalOut = outMap[acc.id] ?: 0L
            AccountWithBalance(
                id = acc.id,
                name = acc.name,
                type = AccountType.fromName(acc.type),
                initialBalance = acc.initialBalance,
                currentBalance = acc.initialBalance + totalIn - totalOut,
                currency = acc.currency,
                cardLastFour = acc.cardLastFour,
                colorHex = acc.colorHex,
                note = acc.note,
                totalIn = totalIn,
                totalOut = totalOut,
                transactionCount = countMap[acc.id] ?: 0
            )
        }
    }

    fun computeBudgetStatuses(
        year: Int,
        month: Int,
        budgets: List<BudgetEntity>,
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>
    ): List<BudgetStatus> {
        val monthBudgets = budgets.filter { it.jalaliYear == year && it.jalaliMonth == month }
        val monthExpenses = transactions.filter {
            it.jalaliYear == year && it.jalaliMonth == month &&
                TransactionType.fromName(it.type) == TransactionType.EXPENSE
        }
        val totalSpent = monthExpenses.sumOf { it.amount }
        val spentByCategory = monthExpenses.groupBy { it.categoryId ?: -1L }
            .mapValues { entry -> entry.value.sumOf { it.amount } }
        val catMap = categories.associateBy { it.id }

        return monthBudgets.map { budget ->
            val spent = if (budget.categoryId == null) totalSpent else spentByCategory[budget.categoryId] ?: 0L
            val ratio = if (budget.limitAmount > 0L) (spent.toDouble() / budget.limitAmount.toDouble()).toFloat() else 0f
            val state = when {
                ratio >= 1f -> BudgetAlertLevel.EXCEEDED
                ratio >= 0.8f -> BudgetAlertLevel.NEAR_LIMIT
                else -> BudgetAlertLevel.NORMAL
            }
            val cat = budget.categoryId?.let { catMap[it] }
            BudgetStatus(
                budgetId = budget.id,
                categoryId = budget.categoryId,
                categoryName = cat?.name ?: "بودجه کل ماه",
                iconKey = cat?.iconKey ?: "account_balance_wallet",
                colorHex = cat?.colorHex ?: 0xFF0B1F3A,
                limitAmount = budget.limitAmount,
                spentAmount = spent,
                ratio = ratio,
                state = state
            )
        }.sortedWith(compareBy<BudgetStatus> { it.categoryId != null }.thenByDescending { it.ratio })
    }

    fun computeDashboardSummary(
        today: JalaliDate,
        accountsWithBalances: List<AccountWithBalance>,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        budgets: List<BudgetEntity>,
        debts: List<DebtEntity>
    ): DashboardSummary {
        val totalBalance = accountsWithBalances.sumOf { it.currentBalance }
        val prevMonthDate = today.previousMonth()

        val thisMonthTx = transactions.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month }
        val prevMonthTx = transactions.filter { it.jalaliYear == prevMonthDate.year && it.jalaliMonth == prevMonthDate.month }

        val monthlyIncome = thisMonthTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val monthlyExpense = thisMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val monthlySavings = monthlyIncome - monthlyExpense
        val savingsRate = if (monthlyIncome > 0L) (monthlySavings.toDouble() / monthlyIncome.toDouble()) * 100.0 else 0.0

        val prevIncome = prevMonthTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val prevExpense = prevMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

        val totalDebtRemaining = debts.filter { !it.isSettled && it.direction == DebtDirection.DEBT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
        val totalCreditRemaining = debts.filter { !it.isSettled && it.direction == DebtDirection.CREDIT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }

        val budgetStatuses = computeBudgetStatuses(today.year, today.month, budgets, categories, transactions)
        val overallBudgetLimit = budgetStatuses.firstOrNull { it.categoryId == null }?.limitAmount ?: 0L

        val alerts = mutableListOf<FinancialAlert>()
        // Budget alerts
        budgetStatuses.forEach { status ->
            when (status.state) {
                BudgetAlertLevel.EXCEEDED -> alerts.add(
                    FinancialAlert(
                        id = "budget_over_${status.budgetId}",
                        title = "عبور از سقف ${status.categoryName}",
                        subtitle = "${PersianFormat.formatToman(status.spentAmount)} از ${PersianFormat.formatToman(status.limitAmount)}",
                        severity = InsightSeverity.CRITICAL,
                        targetRoute = "budget"
                    )
                )
                BudgetAlertLevel.NEAR_LIMIT -> alerts.add(
                    FinancialAlert(
                        id = "budget_near_${status.budgetId}",
                        title = "نزدیک به سقف ${status.categoryName}",
                        subtitle = "${PersianFormat.formatPercent((status.ratio * 100).toDouble())} مصرف شده",
                        severity = InsightSeverity.WARNING,
                        targetRoute = "budget"
                    )
                )
                BudgetAlertLevel.NORMAL -> Unit
            }
        }

        // Upcoming debt due within 7 days
        val now = System.currentTimeMillis()
        val sevenDaysLater = now + 7L * 24L * 60L * 60L * 1000L
        debts.filter { !it.isSettled && it.dueTimestamp != null && it.dueTimestamp <= sevenDaysLater }
            .sortedBy { it.dueTimestamp }
            .take(2)
            .forEach { debt ->
                val remaining = (debt.totalAmount - debt.paidAmount).coerceAtLeast(0L)
                val overdue = (debt.dueTimestamp ?: 0L) < now
                val label = if (debt.direction == DebtDirection.DEBT.name) "بدهی به" else "طلب از"
                alerts.add(
                    FinancialAlert(
                        id = "debt_due_${debt.id}",
                        title = if (overdue) "سررسید گذشته: $label ${debt.personName}" else "سررسید نزدیک: $label ${debt.personName}",
                        subtitle = PersianFormat.formatToman(remaining),
                        severity = if (overdue) InsightSeverity.CRITICAL else InsightSeverity.WARNING,
                        targetRoute = "debts"
                    )
                )
            }

        // Negative balance alert
        accountsWithBalances.filter { it.currentBalance < 0L }.forEach { acc ->
            alerts.add(
                FinancialAlert(
                    id = "acc_neg_${acc.id}",
                    title = "موجودی منفی در ${acc.name}",
                    subtitle = PersianFormat.formatToman(acc.currentBalance),
                    severity = InsightSeverity.CRITICAL,
                    targetRoute = "accounts"
                )
            )
        }

        val (statusLabel, statusSeverity) = when {
            transactions.isEmpty() && accountsWithBalances.isEmpty() -> "آماده شروع حسابداری" to InsightSeverity.INFO
            monthlyIncome == 0L && monthlyExpense > 0L -> "هشدار: بدون درآمد در این ماه" to InsightSeverity.WARNING
            monthlySavings > 0L && savingsRate >= 20.0 -> "وضعیت مالی عالی" to InsightSeverity.POSITIVE
            monthlySavings >= 0L -> "تراز مالی متعادل" to InsightSeverity.INFO
            else -> "هزینه بیشتر از درآمد این ماه" to InsightSeverity.CRITICAL
        }

        val cashflowSeries = buildLastSixMonthsSeries(today, transactions)
        val topCategories = buildCategoryBreakdown(thisMonthTx, categories)

        return DashboardSummary(
            totalBalance = totalBalance,
            monthlyIncome = monthlyIncome,
            monthlyExpense = monthlyExpense,
            monthlySavings = monthlySavings,
            savingsRatePercent = savingsRate,
            totalDebtRemaining = totalDebtRemaining,
            totalCreditRemaining = totalCreditRemaining,
            previousMonthIncome = prevIncome,
            previousMonthExpense = prevExpense,
            statusLabel = statusLabel,
            statusSeverity = statusSeverity,
            monthlyBudgetLimit = overallBudgetLimit,
            alerts = alerts.take(5),
            cashflowSeries = cashflowSeries,
            topExpenseCategories = topCategories.take(5)
        )
    }

    fun buildLastSixMonthsSeries(
        currentMonth: JalaliDate,
        transactions: List<TransactionEntity>
    ): List<MonthlyCashflowPoint> {
        val months = mutableListOf<JalaliDate>()
        var cursor = JalaliDate(currentMonth.year, currentMonth.month, 1)
        repeat(6) {
            months.add(0, cursor)
            cursor = cursor.previousMonth()
        }
        return months.map { m ->
            val mTx = transactions.filter { it.jalaliYear == m.year && it.jalaliMonth == m.month }
            MonthlyCashflowPoint(
                label = JalaliCalendar.monthName(m.month),
                year = m.year,
                month = m.month,
                income = mTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount },
                expense = mTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
            )
        }
    }

    fun buildCategoryBreakdown(
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>
    ): List<CategoryBreakdown> {
        val expenseTx = transactions.filter { it.type == TransactionType.EXPENSE.name }
        val total = expenseTx.sumOf { it.amount }
        if (total <= 0L) return emptyList()
        val catMap = categories.associateBy { it.id }

        return expenseTx.groupBy { it.categoryId ?: -1L }
            .map { (catId, list) ->
                val sum = list.sumOf { it.amount }
                val cat = catMap[catId]
                CategoryBreakdown(
                    categoryId = catId,
                    categoryName = cat?.name ?: "دسته‌بندی نشده",
                    iconKey = cat?.iconKey ?: "category",
                    colorHex = cat?.colorHex ?: 0xFF64748B,
                    amount = sum,
                    percentage = (sum.toDouble() / total.toDouble() * 100.0).toFloat()
                )
            }
            .sortedByDescending { it.amount }
    }

    fun computeReportSnapshot(
        period: ReportPeriod,
        anchor: JalaliDate,
        transactions: List<TransactionEntity>,
        categories: List<CategoryEntity>,
        debts: List<DebtEntity>
    ): ReportSnapshot {
        val (startMillis, endMillis, prevStart, prevEnd, label) = when (period) {
            ReportPeriod.DAILY -> {
                val s = JalaliCalendar.toStartOfDayMillis(anchor)
                val e = JalaliCalendar.toEndOfDayMillis(anchor)
                val dayMs = 24L * 60L * 60L * 1000L
                PeriodBounds(s, e, s - dayMs, e - dayMs, "گزارش روزانه ${anchor.formatFull()}")
            }
            ReportPeriod.WEEKLY -> {
                val e = JalaliCalendar.toEndOfDayMillis(anchor)
                val dayMs = 24L * 60L * 60L * 1000L
                val s = e - 7L * dayMs + 1L
                PeriodBounds(s, e, s - 7L * dayMs, s - 1L, "گزارش هفتگی منتهی به ${anchor.formatShort()}")
            }
            ReportPeriod.MONTHLY -> {
                val (s, e) = JalaliCalendar.monthRangeMillis(anchor.year, anchor.month)
                val prev = anchor.previousMonth()
                val (ps, pe) = JalaliCalendar.monthRangeMillis(prev.year, prev.month)
                PeriodBounds(s, e, ps, pe, "گزارش ماهانه ${anchor.formatMonthYear()}")
            }
            ReportPeriod.YEARLY -> {
                val (s, e) = JalaliCalendar.yearRangeMillis(anchor.year)
                val (ps, pe) = JalaliCalendar.yearRangeMillis(anchor.year - 1)
                PeriodBounds(s, e, ps, pe, "گزارش سالانه ${PersianFormat.toPersianDigits(anchor.year)}")
            }
        }

        val currentTx = transactions.filter { it.timestamp in startMillis..endMillis }
        val prevTx = transactions.filter { it.timestamp in prevStart..prevEnd }

        val income = currentTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val expense = currentTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val prevIncome = prevTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val prevExpense = prevTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

        val series = when (period) {
            ReportPeriod.YEARLY -> (1..12).map { m ->
                val mTx = transactions.filter { it.jalaliYear == anchor.year && it.jalaliMonth == m }
                MonthlyCashflowPoint(
                    label = JalaliCalendar.monthName(m).take(3),
                    year = anchor.year,
                    month = m,
                    income = mTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount },
                    expense = mTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                )
            }
            ReportPeriod.MONTHLY -> {
                val days = JalaliCalendar.daysInMonth(anchor.year, anchor.month)
                val buckets = listOf(1..6, 7..12, 13..18, 19..24, 25..days)
                buckets.map { range ->
                    val bTx = currentTx.filter { it.jalaliDay in range }
                    MonthlyCashflowPoint(
                        label = "${PersianFormat.toPersianDigits(range.first)}-${PersianFormat.toPersianDigits(range.last)}",
                        year = anchor.year,
                        month = anchor.month,
                        income = bTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount },
                        expense = bTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                    )
                }
            }
            ReportPeriod.WEEKLY -> {
                val cal = Calendar.getInstance(TimeZone.getDefault())
                val dayMs = 24L * 60L * 60L * 1000L
                (6 downTo 0).map { offset ->
                    val dayAnchor = JalaliCalendar.fromTimestamp(endMillis - offset * dayMs)
                    val ds = JalaliCalendar.toStartOfDayMillis(dayAnchor)
                    val de = JalaliCalendar.toEndOfDayMillis(dayAnchor)
                    cal.timeInMillis = ds
                    val dTx = currentTx.filter { it.timestamp in ds..de }
                    MonthlyCashflowPoint(
                        label = JalaliCalendar.weekDayNameFromCalendar(cal.get(Calendar.DAY_OF_WEEK)).take(4),
                        year = dayAnchor.year,
                        month = dayAnchor.month,
                        income = dTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount },
                        expense = dTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
                    )
                }
            }
            ReportPeriod.DAILY -> listOf(
                MonthlyCashflowPoint(
                    label = anchor.formatShort(),
                    year = anchor.year,
                    month = anchor.month,
                    income = income,
                    expense = expense
                )
            )
        }

        val debtRemaining = debts.filter { !it.isSettled && it.direction == DebtDirection.DEBT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
        val creditRemaining = debts.filter { !it.isSettled && it.direction == DebtDirection.CREDIT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }

        return ReportSnapshot(
            periodLabel = label,
            startMillis = startMillis,
            endMillis = endMillis,
            totalIncome = income,
            totalExpense = expense,
            netProfit = income - expense,
            previousIncome = prevIncome,
            previousExpense = prevExpense,
            categoryBreakdowns = buildCategoryBreakdown(currentTx, categories),
            dailySeries = series,
            totalDebtRemaining = debtRemaining,
            totalCreditRemaining = creditRemaining,
            transactionCount = currentTx.size
        )
    }

    private data class PeriodBounds(
        val start: Long,
        val end: Long,
        val prevStart: Long,
        val prevEnd: Long,
        val label: String
    )
}
