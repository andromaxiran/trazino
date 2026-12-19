package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.core.JalaliCalendar
import com.example.core.SampleDataSeeder
import com.example.data.local.AccountEntity
import com.example.data.local.AdvisorMessageEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtPaymentEntity
import com.example.data.local.TarazinoDao
import com.example.data.local.TarazinoDatabase
import com.example.data.local.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class TarazinoRepository(private val dao: TarazinoDao) {

    val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
    val budgets: Flow<List<BudgetEntity>> = dao.observeBudgets()
    val debts: Flow<List<DebtEntity>> = dao.observeDebts()
    val debtPayments: Flow<List<DebtPaymentEntity>> = dao.observeAllDebtPayments()
    val advisorMessages: Flow<List<AdvisorMessageEntity>> = dao.observeAdvisorMessages()

    suspend fun ensureDefaultCategories() {
        if (dao.getCategoryCount() == 0) {
            dao.insertCategories(TarazinoDatabase.defaultCategories)
        }
    }

    suspend fun saveAccount(account: AccountEntity): Long {
        return if (account.id == 0L) dao.insertAccount(account)
        else {
            dao.updateAccount(account)
            account.id
        }
    }

    suspend fun deleteAccount(account: AccountEntity) = dao.deleteAccount(account)

    suspend fun saveCategory(category: CategoryEntity): Long {
        return if (category.id == 0L) dao.insertCategory(category)
        else {
            dao.updateCategory(category)
            category.id
        }
    }

    suspend fun deleteCategory(category: CategoryEntity) = dao.deleteCategory(category)

    suspend fun saveTransaction(tx: TransactionEntity): Long {
        val jDate = JalaliCalendar.fromTimestamp(tx.timestamp)
        val normalized = tx.copy(
            jalaliYear = jDate.year,
            jalaliMonth = jDate.month,
            jalaliDay = jDate.day
        )
        return if (normalized.id == 0L) dao.insertTransaction(normalized)
        else {
            dao.updateTransaction(normalized)
            normalized.id
        }
    }

    suspend fun deleteTransactionById(id: Long) = dao.deleteTransactionById(id)

    fun observeTransactionById(id: Long): Flow<TransactionEntity?> = dao.observeTransactionById(id)

    suspend fun saveBudget(categoryId: Long?, limitAmount: Long, year: Int, month: Int) {
        val existing = dao.getAllBudgetsOnce().firstOrNull {
            it.categoryId == categoryId && it.jalaliYear == year && it.jalaliMonth == month
        }
        val entity = BudgetEntity(
            id = existing?.id ?: 0L,
            categoryId = categoryId,
            limitAmount = limitAmount,
            jalaliYear = year,
            jalaliMonth = month
        )
        dao.insertBudget(entity)
    }

    suspend fun deleteBudgetById(id: Long) = dao.deleteBudgetById(id)

    suspend fun saveDebt(debt: DebtEntity): Long {
        return if (debt.id == 0L) dao.insertDebt(debt)
        else {
            dao.updateDebt(debt)
            debt.id
        }
    }

    suspend fun deleteDebt(debt: DebtEntity) = dao.deleteDebt(debt)

    suspend fun recordDebtPayment(debt: DebtEntity, paymentAmount: Long, note: String) {
        val now = System.currentTimeMillis()
        dao.insertDebtPayment(
            DebtPaymentEntity(
                debtId = debt.id,
                amount = paymentAmount,
                timestamp = now,
                note = note.trim()
            )
        )
        val newPaid = (debt.paidAmount + paymentAmount).coerceAtMost(debt.totalAmount)
        dao.updateDebt(debt.copy(paidAmount = newPaid, isSettled = newPaid >= debt.totalAmount))
    }

    suspend fun insertAdvisorMessage(isUser: Boolean, text: String) {
        dao.insertAdvisorMessage(AdvisorMessageEntity(isUser = isUser, text = text))
    }

    suspend fun clearAdvisorMessages() = dao.clearAdvisorMessages()

    suspend fun loadDemoData() = withContext(Dispatchers.IO) {
        clearAllUserData(keepCategories = true)
        SampleDataSeeder.seedDemoData(dao)
    }

    suspend fun clearAllUserData(keepCategories: Boolean = false) = withContext(Dispatchers.IO) {
        dao.clearDebtPayments()
        dao.clearDebts()
        dao.clearBudgets()
        dao.clearTransactions()
        dao.clearAccounts()
        dao.clearAdvisorMessages()
        if (!keepCategories) {
            dao.clearCategories()
            dao.insertCategories(TarazinoDatabase.defaultCategories)
        }
    }

    suspend fun copyReceiptToInternal(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "receipts").apply { mkdirs() }
                val dest = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                } ?: return@runCatching null
                Uri.fromFile(dest).toString()
            }.getOrNull()
        }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("app", "Tarazino")
        root.put("version", 1)
        root.put("createdAt", System.currentTimeMillis())

        root.put("categories", JSONArray().apply {
            dao.getAllCategoriesOnce().forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type)
                    put("iconKey", c.iconKey)
                    put("colorHex", c.colorHex)
                    put("isDefault", c.isDefault)
                })
            }
        })
        root.put("accounts", JSONArray().apply {
            dao.getAllAccountsOnce().forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.type)
                    put("initialBalance", a.initialBalance)
                    put("currency", a.currency)
                    put("cardLastFour", a.cardLastFour)
                    put("colorHex", a.colorHex)
                    put("note", a.note)
                    put("createdAt", a.createdAt)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            dao.getAllTransactionsOnce().forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("amount", t.amount)
                    put("type", t.type)
                    put("categoryId", t.categoryId ?: JSONObject.NULL)
                    put("accountId", t.accountId)
                    put("toAccountId", t.toAccountId ?: JSONObject.NULL)
                    put("timestamp", t.timestamp)
                    put("jalaliYear", t.jalaliYear)
                    put("jalaliMonth", t.jalaliMonth)
                    put("jalaliDay", t.jalaliDay)
                    put("description", t.description)
                    put("tags", t.tags)
                    put("recurrence", t.recurrence)
                    put("createdAt", t.createdAt)
                })
            }
        })
        root.put("budgets", JSONArray().apply {
            dao.getAllBudgetsOnce().forEach { b ->
                put(JSONObject().apply {
                    put("id", b.id)
                    put("categoryId", b.categoryId ?: JSONObject.NULL)
                    put("limitAmount", b.limitAmount)
                    put("jalaliYear", b.jalaliYear)
                    put("jalaliMonth", b.jalaliMonth)
                })
            }
        })
        root.put("debts", JSONArray().apply {
            dao.getAllDebtsOnce().forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("personName", d.personName)
                    put("direction", d.direction)
                    put("totalAmount", d.totalAmount)
                    put("paidAmount", d.paidAmount)
                    put("dueTimestamp", d.dueTimestamp ?: JSONObject.NULL)
                    put("dueJalaliText", d.dueJalaliText)
                    put("description", d.description)
                    put("isSettled", d.isSettled)
                    put("createdAt", d.createdAt)
                })
            }
        })
        root.put("debtPayments", JSONArray().apply {
            dao.getAllDebtPaymentsOnce().forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("debtId", p.debtId)
                    put("amount", p.amount)
                    put("timestamp", p.timestamp)
                    put("note", p.note)
                })
            }
        })
        root.toString(2)
    }

    suspend fun importBackupJson(json: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(json)
            require(root.optString("app") == "Tarazino") { "فرمت فایل پشتیبان متعلق به ترازینو نیست." }

            clearAllUserData(keepCategories = false)
            dao.clearCategories()

            val catArr = root.optJSONArray("categories") ?: JSONArray()
            val cats = (0 until catArr.length()).map { i ->
                val o = catArr.getJSONObject(i)
                CategoryEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    type = o.getString("type"),
                    iconKey = o.getString("iconKey"),
                    colorHex = o.getLong("colorHex"),
                    isDefault = o.optBoolean("isDefault", false)
                )
            }
            if (cats.isNotEmpty()) dao.insertCategories(cats)
            else dao.insertCategories(TarazinoDatabase.defaultCategories)

            val accArr = root.optJSONArray("accounts") ?: JSONArray()
            for (i in 0 until accArr.length()) {
                val o = accArr.getJSONObject(i)
                dao.insertAccount(
                    AccountEntity(
                        id = o.getLong("id"),
                        name = o.getString("name"),
                        type = o.getString("type"),
                        initialBalance = o.getLong("initialBalance"),
                        currency = o.optString("currency", "تومان"),
                        cardLastFour = o.optString("cardLastFour", ""),
                        colorHex = o.optLong("colorHex", 0xFF0B1F3A),
                        note = o.optString("note", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val txList = (0 until txArr.length()).map { i ->
                val o = txArr.getJSONObject(i)
                TransactionEntity(
                    id = o.getLong("id"),
                    title = o.getString("title"),
                    amount = o.getLong("amount"),
                    type = o.getString("type"),
                    categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                    accountId = o.getLong("accountId"),
                    toAccountId = if (o.isNull("toAccountId")) null else o.getLong("toAccountId"),
                    timestamp = o.getLong("timestamp"),
                    jalaliYear = o.getInt("jalaliYear"),
                    jalaliMonth = o.getInt("jalaliMonth"),
                    jalaliDay = o.getInt("jalaliDay"),
                    description = o.optString("description", ""),
                    tags = o.optString("tags", ""),
                    recurrence = o.optString("recurrence", "NONE"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            if (txList.isNotEmpty()) dao.insertTransactions(txList)

            val budArr = root.optJSONArray("budgets") ?: JSONArray()
            val budList = (0 until budArr.length()).map { i ->
                val o = budArr.getJSONObject(i)
                BudgetEntity(
                    id = o.getLong("id"),
                    categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                    limitAmount = o.getLong("limitAmount"),
                    jalaliYear = o.getInt("jalaliYear"),
                    jalaliMonth = o.getInt("jalaliMonth")
                )
            }
            if (budList.isNotEmpty()) dao.insertBudgets(budList)

            val debtArr = root.optJSONArray("debts") ?: JSONArray()
            val debtList = (0 until debtArr.length()).map { i ->
                val o = debtArr.getJSONObject(i)
                DebtEntity(
                    id = o.getLong("id"),
                    personName = o.getString("personName"),
                    direction = o.getString("direction"),
                    totalAmount = o.getLong("totalAmount"),
                    paidAmount = o.optLong("paidAmount", 0L),
                    dueTimestamp = if (o.isNull("dueTimestamp")) null else o.getLong("dueTimestamp"),
                    dueJalaliText = o.optString("dueJalaliText", ""),
                    description = o.optString("description", ""),
                    isSettled = o.optBoolean("isSettled", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            if (debtList.isNotEmpty()) dao.insertDebts(debtList)

            val payArr = root.optJSONArray("debtPayments") ?: JSONArray()
            val payList = (0 until payArr.length()).map { i ->
                val o = payArr.getJSONObject(i)
                DebtPaymentEntity(
                    id = o.getLong("id"),
                    debtId = o.getLong("debtId"),
                    amount = o.getLong("amount"),
                    timestamp = o.getLong("timestamp"),
                    note = o.optString("note", "")
                )
            }
            if (payList.isNotEmpty()) dao.insertDebtPayments(payList)

            "بازیابی با موفقیت انجام شد (${accArr.length()} حساب، ${txArr.length()} تراکنش)"
        }
    }
}
