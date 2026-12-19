package com.example.domain

import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.TransactionEntity
import kotlin.math.abs

data class FinancialContextSnapshot(
    val today: JalaliDate,
    val accounts: List<AccountWithBalance>,
    val transactions: List<TransactionEntity>,
    val categories: List<CategoryEntity>,
    val budgets: List<BudgetEntity>,
    val debts: List<DebtEntity>
)

/**
 * Clean abstraction allowing future plug-in of an opt-in cloud AI API
 * while guaranteeing full offline algorithmic operation by default.
 */
interface FinancialAdvisorProvider {
    suspend fun generateInsights(context: FinancialContextSnapshot): List<AdvisorInsight>
    suspend fun answerQuestion(question: String, context: FinancialContextSnapshot): String
}

class OfflineFinancialAdvisorEngine : FinancialAdvisorProvider {

    override suspend fun generateInsights(context: FinancialContextSnapshot): List<AdvisorInsight> {
        val insights = mutableListOf<AdvisorInsight>()
        val today = context.today
        val prev = today.previousMonth()

        val thisMonthTx = context.transactions.filter {
            it.jalaliYear == today.year && it.jalaliMonth == today.month
        }
        val prevMonthTx = context.transactions.filter {
            it.jalaliYear == prev.year && it.jalaliMonth == prev.month
        }

        val totalBalance = context.accounts.sumOf { it.currentBalance }
        val thisIncome = thisMonthTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val thisExpense = thisMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val prevExpense = prevMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val netSavings = thisIncome - thisExpense

        if (context.transactions.isEmpty()) {
            insights.add(
                AdvisorInsight(
                    id = "insufficient_data",
                    title = "داده کافی برای تحلیل وجود ندارد",
                    message = "برای دریافت تحلیل‌های واقعی از درآمد، هزینه، بودجه و روند پس‌انداز، ابتدا حساب‌ها و چند تراکنش ثبت کنید.",
                    severity = InsightSeverity.INFO
                )
            )
            return insights
        }

        // 1. Income vs Expense Analysis
        if (thisMonthTx.isNotEmpty()) {
            val diff = thisIncome - thisExpense
            if (diff >= 0L) {
                val rate = if (thisIncome > 0L) (diff.toDouble() / thisIncome.toDouble()) * 100.0 else 0.0
                insights.add(
                    AdvisorInsight(
                        id = "monthly_savings",
                        title = "تحلیل تراز و پس‌انداز ماه جاری",
                        message = if (thisIncome > 0L) {
                            "در ${today.formatMonthYear()} تا امروز ${PersianFormat.formatToman(diff)} مازاد (نرخ پس‌انداز ${PersianFormat.formatPercent(rate)}) داشته‌اید."
                        } else {
                            "در ماه جاری هنوز درآمدی ثبت نشده است."
                        },
                        severity = if (rate >= 20.0) InsightSeverity.POSITIVE else InsightSeverity.INFO,
                        metricLabel = PersianFormat.formatToman(diff)
                    )
                )
            } else {
                insights.add(
                    AdvisorInsight(
                        id = "monthly_deficit",
                        title = "هزینه بیشتر از درآمد این ماه",
                        message = "در ${today.formatMonthYear()} هزینه‌های شما ${PersianFormat.formatToman(abs(diff))} از درآمدتان بیشتر بوده است. بازبینی هزینه‌های غیرضروری توصیه می‌شود.",
                        severity = InsightSeverity.CRITICAL,
                        metricLabel = "-${PersianFormat.formatToman(abs(diff))}"
                    )
                )
            }
        }

        // 2. Top expense category
        val breakdown = FinanceCalculator.buildCategoryBreakdown(thisMonthTx, context.categories)
        breakdown.firstOrNull()?.let { top ->
            insights.add(
                AdvisorInsight(
                    id = "top_category",
                    title = "بیشترین سهم هزینه این ماه",
                    message = "بیشترین هزینه در ماه جاری مربوط به دسته «${top.categoryName}» با مبلغ ${PersianFormat.formatToman(top.amount)} (${PersianFormat.formatPercent(top.percentage.toDouble())} از کل هزینه‌ها) بوده است.",
                    severity = InsightSeverity.INFO,
                    metricLabel = PersianFormat.formatPercent(top.percentage.toDouble())
                )
            )
        }

        // 3. Abnormal category increase vs previous month
        if (prevMonthTx.isNotEmpty()) {
            val prevBreakdown = FinanceCalculator.buildCategoryBreakdown(prevMonthTx, context.categories)
                .associateBy { it.categoryId }
            var strongestJump: Triple<String, Double, Long>? = null
            for (cat in breakdown) {
                val pAmt = prevBreakdown[cat.categoryId]?.amount ?: continue
                if (pAmt > 0L && cat.amount > pAmt) {
                    val pctIncrease = ((cat.amount - pAmt).toDouble() / pAmt.toDouble()) * 100.0
                    if (pctIncrease >= 15.0 && (strongestJump == null || pctIncrease > strongestJump.second)) {
                        strongestJump = Triple(cat.categoryName, pctIncrease, cat.amount - pAmt)
                    }
                }
            }
            if (strongestJump != null) {
                val (name, pct, delta) = strongestJump
                insights.add(
                    AdvisorInsight(
                        id = "anomaly_jump",
                        title = "افزایش قابل‌توجه در دسته «$name»",
                        message = "هزینه دسته «$name» نسبت به ماه گذشته ${PersianFormat.formatPercent(pct)} (${PersianFormat.formatToman(delta)}) افزایش یافته است.",
                        severity = InsightSeverity.WARNING,
                        metricLabel = "+${PersianFormat.formatPercent(pct)}"
                    )
                )
            } else if (prevExpense > 0L && thisExpense > prevExpense) {
                val pct = ((thisExpense - prevExpense).toDouble() / prevExpense.toDouble()) * 100.0
                if (pct >= 10.0) {
                    insights.add(
                        AdvisorInsight(
                            id = "total_expense_rise",
                            title = "رشد کل هزینه‌های ماهانه",
                            message = "مجموع هزینه‌های شما نسبت به ماه قبل ${PersianFormat.formatPercent(pct)} بیشتر شده است.",
                            severity = InsightSeverity.WARNING,
                            metricLabel = "+${PersianFormat.formatPercent(pct)}"
                        )
                    )
                }
            }
        }

        // 4. Liquidity projection until end of Jalali month
        val daysInMonth = JalaliCalendar.daysInMonth(today.year, today.month)
        val elapsedDays = today.day.coerceAtLeast(1)
        val remainingDays = (daysInMonth - elapsedDays).coerceAtLeast(0)
        if (thisExpense > 0L && remainingDays > 0) {
            val dailyBurn = thisExpense / elapsedDays
            val projectedRemaining = dailyBurn * remainingDays
            if (totalBalance < projectedRemaining) {
                val shortage = projectedRemaining - totalBalance
                insights.add(
                    AdvisorInsight(
                        id = "liquidity_risk",
                        title = "هشدار کمبود نقدینگی احتمالی",
                        message = "بر اساس میانگین هزینه روزانه ${PersianFormat.formatToman(dailyBurn)}، برای ${PersianFormat.toPersianDigits(remainingDays)} روز باقی‌مانده ممکن است حدود ${PersianFormat.formatToman(shortage)} کسری موجودی داشته باشید.",
                        severity = InsightSeverity.CRITICAL,
                        metricLabel = PersianFormat.formatToman(shortage)
                    )
                )
            } else {
                insights.add(
                    AdvisorInsight(
                        id = "liquidity_ok",
                        title = "وضعیت نقدینگی پایدار است",
                        message = "با توجه به میانگین هزینه روزانه ${PersianFormat.formatToman(dailyBurn)} و موجودی فعلی ${PersianFormat.formatToman(totalBalance)}، موجودی حساب‌ها تا پایان ماه کافی برآورد می‌شود.",
                        severity = InsightSeverity.POSITIVE
                    )
                )
            }
        }

        // 5. Practical 10% savings suggestion based on real non-housing expenses
        val discretionary = breakdown.filter { it.categoryName !in setOf("مسکن", "قبوض", "درمان") }
        val discSum = discretionary.sumOf { it.amount }
        if (discSum > 0L) {
            val saveTen = discSum / 10L
            insights.add(
                AdvisorInsight(
                    id = "save_suggestion",
                    title = "پیشنهاد افزایش پس‌انداز",
                    message = "اگر هزینه‌های انعطاف‌پذیر (خارج از مسکن، قبوض و درمان) را ۱۰٪ کاهش دهید، در این ماه ${PersianFormat.formatToman(saveTen)} بیشتر پس‌انداز خواهید کرد.",
                    severity = InsightSeverity.POSITIVE,
                    metricLabel = PersianFormat.formatToman(saveTen)
                )
            )
        }

        // 6. Budget suggestion if none configured
        val hasBudget = context.budgets.any { it.jalaliYear == today.year && it.jalaliMonth == today.month }
        if (!hasBudget && (thisIncome > 0L || prevExpense > 0L)) {
            val suggested = if (thisIncome > 0L) (thisIncome * 80L) / 100L else prevExpense
            insights.add(
                AdvisorInsight(
                    id = "budget_tip",
                    title = "پیشنهاد تنظیم بودجه ماهانه",
                    message = "هنوز برای این ماه بودجه تعیین نکرده‌اید. بر اساس اطلاعات فعلی شما، پیشنهاد می‌شود سقف هزینه ماهانه را حدود ${PersianFormat.formatToman(suggested)} تنظیم کنید.",
                    severity = InsightSeverity.INFO,
                    metricLabel = PersianFormat.formatToman(suggested)
                )
            )
        }

        // 7. Debt status
        val remainingDebt = context.debts.filter { !it.isSettled && it.direction == DebtDirection.DEBT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
        val remainingCredit = context.debts.filter { !it.isSettled && it.direction == DebtDirection.CREDIT.name }
            .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
        if (remainingDebt > 0L || remainingCredit > 0L) {
            insights.add(
                AdvisorInsight(
                    id = "debt_summary",
                    title = "وضعیت بدهی و طلب",
                    message = "مانده بدهی شما ${PersianFormat.formatToman(remainingDebt)} و مانده طلب شما ${PersianFormat.formatToman(remainingCredit)} است. " +
                        if (remainingDebt > totalBalance) "مجموع بدهی از موجودی نقدی فعلی بیشتر است." else "نقدینگی شما برای پوشش بدهی‌های ثبت‌شده کافی است.",
                    severity = if (remainingDebt > totalBalance) InsightSeverity.WARNING else InsightSeverity.INFO
                )
            )
        }

        return insights
    }

    override suspend fun answerQuestion(question: String, context: FinancialContextSnapshot): String {
        val q = question.trim().lowercase()
        val today = context.today
        val thisMonthTx = context.transactions.filter { it.jalaliYear == today.year && it.jalaliMonth == today.month }
        val prev = today.previousMonth()
        val prevMonthTx = context.transactions.filter { it.jalaliYear == prev.year && it.jalaliMonth == prev.month }

        val totalBalance = context.accounts.sumOf { it.currentBalance }
        val thisIncome = thisMonthTx.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
        val thisExpense = thisMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val prevExpense = prevMonthTx.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
        val breakdown = FinanceCalculator.buildCategoryBreakdown(thisMonthTx, context.categories)

        if (context.accounts.isEmpty() && context.transactions.isEmpty()) {
            return "هنوز هیچ حساب یا تراکنشی ثبت نشده است. پس از ثبت داده‌های واقعی، می‌توانم دقیق به پرسش‌های مالی شما پاسخ دهم."
        }

        return when {
            q.contains("موجودی") || q.contains("پول") || q.contains("چقدر دارم") -> {
                if (context.accounts.isEmpty()) {
                    "هنوز حسابی ثبت نکرده‌اید."
                } else {
                    val details = context.accounts.joinToString("\n") {
                        "• ${it.name}: ${PersianFormat.formatToman(it.currentBalance)}"
                    }
                    "موجودی کل حساب‌های شما ${PersianFormat.formatToman(totalBalance)} است:\n$details"
                }
            }
            q.contains("بیشترین") || q.contains("کجا") || q.contains("دسته") -> {
                val top = breakdown.take(3)
                if (top.isEmpty()) {
                    "در ماه جاری هنوز هزینه‌ای ثبت نشده است."
                } else {
                    val lines = top.mapIndexed { idx, c ->
                        "${PersianFormat.toPersianDigits(idx + 1)}. ${c.categoryName}: ${PersianFormat.formatToman(c.amount)} (${PersianFormat.formatPercent(c.percentage.toDouble())})"
                    }.joinToString("\n")
                    "بیشترین دسته‌های هزینه در ${today.formatMonthYear()}:\n$lines"
                }
            }
            q.contains("پس انداز") || q.contains("پس‌انداز") || q.contains("ذخیره") -> {
                val savings = thisIncome - thisExpense
                if (thisIncome == 0L && thisExpense == 0L) {
                    "برای محاسبه پس‌انداز، داده کافی در این ماه وجود ندارد."
                } else {
                    val rate = if (thisIncome > 0L) (savings.toDouble() / thisIncome.toDouble()) * 100.0 else 0.0
                    val msg = if (savings >= 0L) {
                        "پس‌انداز خالص شما در ماه جاری ${PersianFormat.formatToman(savings)} (${PersianFormat.formatPercent(rate)} از درآمد) است."
                    } else {
                        "در این ماه هزینه‌ها ${PersianFormat.formatToman(abs(savings))} بیشتر از درآمد بوده است و پس‌انداز منفی است."
                    }
                    val discretionary = breakdown.filter { it.categoryName !in setOf("مسکن", "قبوض", "درمان") }.sumOf { it.amount }
                    if (discretionary > 0L) {
                        "$msg\nبا کاهش ۱۰ درصدی هزینه‌های انعطاف‌پذیر، می‌توانید ${PersianFormat.formatToman(discretionary / 10L)} بیشتر ذخیره کنید."
                    } else msg
                }
            }
            q.contains("بدهی") || q.contains("طلب") || q.contains("قرض") -> {
                val debt = context.debts.filter { !it.isSettled && it.direction == DebtDirection.DEBT.name }
                    .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
                val credit = context.debts.filter { !it.isSettled && it.direction == DebtDirection.CREDIT.name }
                    .sumOf { (it.totalAmount - it.paidAmount).coerceAtLeast(0L) }
                "مانده بدهی‌های تسویه‌نشده: ${PersianFormat.formatToman(debt)}\nمانده طلب‌های تسویه‌نشده: ${PersianFormat.formatToman(credit)}\nخالص وضعیت: ${PersianFormat.formatToman(credit - debt)}"
            }
            q.contains("بودجه") -> {
                val statuses = FinanceCalculator.computeBudgetStatuses(today.year, today.month, context.budgets, context.categories, context.transactions)
                if (statuses.isEmpty()) {
                    val suggestion = if (thisIncome > 0L) (thisIncome * 80L) / 100L else thisExpense
                    "برای این ماه بودجه‌ای ثبت نشده است. بر اساس داده‌های فعلی، می‌توانید بودجه پیشنهادی حدود ${PersianFormat.formatToman(suggestion)} را از بخش بودجه‌بندی تنظیم کنید."
                } else {
                    statuses.joinToString("\n") { s ->
                        "• ${s.categoryName}: ${PersianFormat.formatToman(s.spentAmount)} از ${PersianFormat.formatToman(s.limitAmount)} (${PersianFormat.formatPercent((s.ratio * 100).toDouble())})"
                    }
                }
            }
            q.contains("مقایسه") || q.contains("ماه قبل") || q.contains("گذشته") -> {
                if (prevMonthTx.isEmpty()) {
                    "برای مقایسه با ماه قبل، داده کافی در ${prev.formatMonthYear()} ثبت نشده است."
                } else {
                    val diff = thisExpense - prevExpense
                    val pct = if (prevExpense > 0L) (diff.toDouble() / prevExpense.toDouble()) * 100.0 else 0.0
                    val trend = if (diff > 0) "افزایش" else if (diff < 0) "کاهش" else "بدون تغییر"
                    "هزینه ماه جاری: ${PersianFormat.formatToman(thisExpense)}\nهزینه ماه قبل: ${PersianFormat.formatToman(prevExpense)}\nوضعیت: $trend ${PersianFormat.formatToman(abs(diff))} (${PersianFormat.formatPercent(abs(pct))})."
                }
            }
            q.contains("درآمد") || q.contains("هزینه") || q.contains("خلاصه") || q.contains("گزارش") -> {
                "خلاصه ${today.formatMonthYear()}:\n• درآمد کل: ${PersianFormat.formatToman(thisIncome)}\n• هزینه کل: ${PersianFormat.formatToman(thisExpense)}\n• تراز ماه: ${PersianFormat.formatToman(thisIncome - thisExpense)}\n• موجودی فعلی حساب‌ها: ${PersianFormat.formatToman(totalBalance)}"
            }
            else -> {
                "بر اساس داده‌های واقعی ${today.formatMonthYear()}:\n• موجودی کل: ${PersianFormat.formatToman(totalBalance)}\n• درآمد ماه: ${PersianFormat.formatToman(thisIncome)}\n• هزینه ماه: ${PersianFormat.formatToman(thisExpense)}\nمی‌توانید درباره «موجودی»، «بیشترین هزینه»، «پس‌انداز»، «بودجه»، «بدهی و طلب» یا «مقایسه با ماه قبل» بپرسید."
            }
        }
    }
}
