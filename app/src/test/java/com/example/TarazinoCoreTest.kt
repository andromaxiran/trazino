package com.example

import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianFormat
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.domain.AccountType
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialContextSnapshot
import com.example.domain.OfflineFinancialAdvisorEngine
import com.example.domain.TransactionType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TarazinoCoreTest {

    @Test
    fun jalaliRoundTripConversion_isAccurate() {
        val sample = JalaliDate(1405, 9, 28)
        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(sample.year, sample.month, sample.day)
        val back = JalaliCalendar.gregorianToJalali(gy, gm, gd)
        assertEquals(sample, back)
    }

    @Test
    fun persianFormat_formatsGroupedTomanAndParsesPersianDigits() {
        assertEquals("۱۲٬۳۴۵٬۰۰۰ تومان", PersianFormat.formatToman(12_345_000L))
        assertEquals(12_345_000L, PersianFormat.parseLongInput("۱۲٬۳۴۵٬۰۰۰"))
    }

    @Test
    fun balanceCalculation_handlesIncomeExpenseAndTransfersExactly() {
        val accA = AccountEntity(id = 1L, name = "ملت", type = AccountType.BANK.name, initialBalance = 10_000_000L)
        val accB = AccountEntity(id = 2L, name = "پس‌انداز", type = AccountType.SAVINGS.name, initialBalance = 2_000_000L)
        val txs = listOf(
            TransactionEntity(1, "حقوق", 5_000_000L, TransactionType.INCOME.name, null, 1L, null, 1L, 1405, 9, 1),
            TransactionEntity(2, "اجاره", 3_500_000L, TransactionType.EXPENSE.name, null, 1L, null, 2L, 1405, 9, 2),
            TransactionEntity(3, "انتقال", 1_500_000L, TransactionType.TRANSFER.name, null, 1L, 2L, 3L, 1405, 9, 3)
        )
        val computed = FinanceCalculator.computeAccountsWithBalances(listOf(accA, accB), txs)
        assertEquals(10_000_000L, computed.first { it.id == 1L }.currentBalance)
        assertEquals(3_500_000L, computed.first { it.id == 2L }.currentBalance)
        assertEquals(13_500_000L, computed.sumOf { it.currentBalance })
    }

    @Test
    fun advisorEngine_usesOnlyRealDataAndHandlesEmptyGracefully() = runTest {
        val engine = OfflineFinancialAdvisorEngine()
        val emptySnapshot = FinancialContextSnapshot(
            today = JalaliDate(1405, 9, 28),
            accounts = emptyList(),
            transactions = emptyList(),
            categories = emptyList(),
            budgets = emptyList(),
            debts = emptyList()
        )
        val emptyInsights = engine.generateInsights(emptySnapshot)
        assertEquals("insufficient_data", emptyInsights.first().id)

        val food = CategoryEntity(id = 10L, name = "خوراک", type = "EXPENSE", iconKey = "restaurant", colorHex = 0xFFEA580C)
        val acc = AccountEntity(id = 1L, name = "کارت", type = AccountType.CARD.name, initialBalance = 1_000_000L)
        val txs = listOf(
            TransactionEntity(1, "حقوق", 20_000_000L, TransactionType.INCOME.name, null, 1L, null, 1L, 1405, 9, 1),
            TransactionEntity(2, "خوراک", 4_000_000L, TransactionType.EXPENSE.name, 10L, 1L, null, 2L, 1405, 9, 5)
        )
        val snapshot = FinancialContextSnapshot(
            today = JalaliDate(1405, 9, 28),
            accounts = FinanceCalculator.computeAccountsWithBalances(listOf(acc), txs),
            transactions = txs,
            categories = listOf(food),
            budgets = emptyList(),
            debts = emptyList()
        )
        val insights = engine.generateInsights(snapshot)
        assertTrue(insights.any { it.id == "top_category" && it.message.contains("خوراک") })
        val reply = engine.answerQuestion("بیشترین هزینه کجا بوده؟", snapshot)
        assertTrue(reply.contains("خوراک"))
    }
}
