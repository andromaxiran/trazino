package com.example.core

import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtPaymentEntity
import com.example.data.local.TarazinoDao
import com.example.data.local.TarazinoDatabase
import com.example.data.local.TransactionEntity
import com.example.domain.AccountType
import com.example.domain.DebtDirection
import com.example.domain.RecurrenceType
import com.example.domain.TransactionType

/**
 * Seeds realistic Persian Demo Mode data ONLY when the user explicitly opts into Demo Mode.
 * All balances and summaries remain strictly derived from these stored Room rows.
 */
object SampleDataSeeder {
    suspend fun seedDemoData(dao: TarazinoDao) {
        if (dao.getCategoryCount() == 0) {
            dao.insertCategories(TarazinoDatabase.defaultCategories)
        }
        val categories = dao.getAllCategoriesOnce().associateBy { it.name }

        val accMellat = dao.insertAccount(
            AccountEntity(
                name = "حساب جاری ملت",
                type = AccountType.BANK.name,
                initialBalance = 42_500_000L,
                cardLastFour = "4821",
                colorHex = 0xFF0B1F3A,
                note = "حساب اصلی حقوق و پرداخت‌ها"
            )
        )
        val accBlu = dao.insertAccount(
            AccountEntity(
                name = "بلوبانک پس‌انداز",
                type = AccountType.SAVINGS.name,
                initialBalance = 68_000_000L,
                cardLastFour = "9104",
                colorHex = 0xFF059669,
                note = "صندوق اضطراری و پس‌انداز ماهانه"
            )
        )
        val accCash = dao.insertAccount(
            AccountEntity(
                name = "کیف پول نقدی",
                type = AccountType.CASH.name,
                initialBalance = 3_200_000L,
                colorHex = 0xFFD97706,
                note = "هزینه‌های روزمره نقدی"
            )
        )
        val accInvest = dao.insertAccount(
            AccountEntity(
                name = "صندوق سرمایه‌گذاری",
                type = AccountType.INVESTMENT.name,
                initialBalance = 120_000_000L,
                colorHex = 0xFF4F46E5,
                note = "درآمد ثابت و سهام"
            )
        )

        val today = JalaliCalendar.today()
        val prev = today.previousMonth()
        val prev2 = prev.previousMonth()

        fun tx(
            title: String,
            amount: Long,
            type: TransactionType,
            catName: String?,
            accountId: Long,
            date: JalaliDate,
            hour: Int = 12,
            toAccountId: Long? = null,
            desc: String = "",
            tags: String = "",
            recurrence: RecurrenceType = RecurrenceType.NONE
        ): TransactionEntity {
            val safeDay = date.day.coerceIn(1, JalaliCalendar.daysInMonth(date.year, date.month))
            val safeDate = JalaliDate(date.year, date.month, safeDay)
            return TransactionEntity(
                title = title,
                amount = amount,
                type = type.name,
                categoryId = catName?.let { categories[it]?.id },
                accountId = accountId,
                toAccountId = toAccountId,
                timestamp = JalaliCalendar.toMillis(safeDate, hour, 30),
                jalaliYear = safeDate.year,
                jalaliMonth = safeDate.month,
                jalaliDay = safeDate.day,
                description = desc,
                tags = tags,
                recurrence = recurrence.name
            )
        }

        val list = listOf(
            // Current month
            tx("حقوق ماهانه", 48_000_000L, TransactionType.INCOME, "حقوق", accMellat, JalaliDate(today.year, today.month, 1), 9, desc = "واریز حقوق شرکت", recurrence = RecurrenceType.MONTHLY),
            tx("فروش پروژه طراحی", 14_500_000L, TransactionType.INCOME, "فروش", accMellat, JalaliDate(today.year, today.month, minOf(6, today.day)), 15, tags = "کسب‌وکار,پروژه"),
            tx("اجاره منزل", 16_000_000L, TransactionType.EXPENSE, "مسکن", accMellat, JalaliDate(today.year, today.month, 2), 11, recurrence = RecurrenceType.MONTHLY),
            tx("خرید سوپرمارکت", 3_850_000L, TransactionType.EXPENSE, "خوراک", accMellat, JalaliDate(today.year, today.month, minOf(4, today.day)), 18, tags = "خانه"),
            tx("رستوران و کافه", 2_450_000L, TransactionType.EXPENSE, "خوراک", accCash, JalaliDate(today.year, today.month, minOf(8, today.day)), 20, tags = "دورهمی"),
            tx("قبض برق و اینترنت", 1_120_000L, TransactionType.EXPENSE, "قبوض", accMellat, JalaliDate(today.year, today.month, minOf(5, today.day)), 10, recurrence = RecurrenceType.MONTHLY),
            tx("اسنپ و سوخت", 1_650_000L, TransactionType.EXPENSE, "حمل‌ونقل", accMellat, JalaliDate(today.year, today.month, minOf(9, today.day)), 8),
            tx("دوره آنلاین برنامه‌نویسی", 2_900_000L, TransactionType.EXPENSE, "آموزش", accBlu, JalaliDate(today.year, today.month, minOf(7, today.day)), 14),
            tx("انتقال به پس‌انداز", 12_000_000L, TransactionType.TRANSFER, null, accMellat, JalaliDate(today.year, today.month, minOf(3, today.day)), 13, toAccountId = accBlu, desc = "ذخیره ماهانه"),
            tx("خرید پوشاک", 4_200_000L, TransactionType.EXPENSE, "خرید", accMellat, JalaliDate(today.year, today.month, minOf(today.day, 11)), 17),
            tx("داروخانه و ویزیت", 980_000L, TransactionType.EXPENSE, "درمان", accCash, JalaliDate(today.year, today.month, minOf(today.day, 12)), 11),
            tx("سود صندوق درآمد ثابت", 3_600_000L, TransactionType.INCOME, "سرمایه‌گذاری", accInvest, JalaliDate(today.year, today.month, 1), 10),
            // Previous month
            tx("حقوق ماه گذشته", 46_000_000L, TransactionType.INCOME, "حقوق", accMellat, JalaliDate(prev.year, prev.month, 1), 9),
            tx("اجاره منزل", 16_000_000L, TransactionType.EXPENSE, "مسکن", accMellat, JalaliDate(prev.year, prev.month, 2), 11),
            tx("خوراک و فروشگاه", 4_600_000L, TransactionType.EXPENSE, "خوراک", accMellat, JalaliDate(prev.year, prev.month, 10), 18),
            tx("حمل‌ونقل", 1_400_000L, TransactionType.EXPENSE, "حمل‌ونقل", accCash, JalaliDate(prev.year, prev.month, 14), 9),
            tx("قبوض ماه قبل", 950_000L, TransactionType.EXPENSE, "قبوض", accMellat, JalaliDate(prev.year, prev.month, 18), 10),
            tx("تفریح و سینما", 1_800_000L, TransactionType.EXPENSE, "تفریح", accMellat, JalaliDate(prev.year, prev.month, 22), 19),
            tx("فروش جانبی", 8_500_000L, TransactionType.INCOME, "فروش", accMellat, JalaliDate(prev.year, prev.month, 20), 14),
            // 2 months ago
            tx("حقوق", 46_000_000L, TransactionType.INCOME, "حقوق", accMellat, JalaliDate(prev2.year, prev2.month, 1), 9),
            tx("اجاره منزل", 16_000_000L, TransactionType.EXPENSE, "مسکن", accMellat, JalaliDate(prev2.year, prev2.month, 2), 11),
            tx("خوراک", 5_100_000L, TransactionType.EXPENSE, "خوراک", accMellat, JalaliDate(prev2.year, prev2.month, 12), 18),
            tx("درمان", 2_200_000L, TransactionType.EXPENSE, "درمان", accMellat, JalaliDate(prev2.year, prev2.month, 19), 15)
        )
        dao.insertTransactions(list)

        // Budgets for current month
        val budgets = listOfNotNull(
            BudgetEntity(categoryId = null, limitAmount = 40_000_000L, jalaliYear = today.year, jalaliMonth = today.month),
            categories["خوراک"]?.let { BudgetEntity(categoryId = it.id, limitAmount = 7_000_000L, jalaliYear = today.year, jalaliMonth = today.month) },
            categories["خرید"]?.let { BudgetEntity(categoryId = it.id, limitAmount = 4_500_000L, jalaliYear = today.year, jalaliMonth = today.month) },
            categories["حمل‌ونقل"]?.let { BudgetEntity(categoryId = it.id, limitAmount = 2_500_000L, jalaliYear = today.year, jalaliMonth = today.month) }
        )
        dao.insertBudgets(budgets)

        // Debts & Credits
        val fourDaysLater = System.currentTimeMillis() + 4L * 24L * 60L * 60L * 1000L
        val twentyDaysLater = System.currentTimeMillis() + 20L * 24L * 60L * 60L * 1000L
        val debtId = dao.insertDebt(
            DebtEntity(
                personName = "محمد رضایی",
                direction = DebtDirection.DEBT.name,
                totalAmount = 12_000_000L,
                paidAmount = 4_000_000L,
                dueTimestamp = fourDaysLater,
                dueJalaliText = JalaliCalendar.fromTimestamp(fourDaysLater).formatFull(),
                description = "قسط باقی‌مانده خرید تجهیزات کاری"
            )
        )
        dao.insertDebtPayment(
            DebtPaymentEntity(
                debtId = debtId,
                amount = 4_000_000L,
                timestamp = System.currentTimeMillis() - 10L * 24L * 60L * 60L * 1000L,
                note = "پرداخت مرحله اول"
            )
        )
        dao.insertDebt(
            DebtEntity(
                personName = "شرکت آریا",
                direction = DebtDirection.CREDIT.name,
                totalAmount = 18_500_000L,
                paidAmount = 0L,
                dueTimestamp = twentyDaysLater,
                dueJalaliText = JalaliCalendar.fromTimestamp(twentyDaysLater).formatFull(),
                description = "فاکتور خدمات مشاوره"
            )
        )
    }
}
