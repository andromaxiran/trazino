package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        AdvisorMessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TarazinoDatabase : RoomDatabase() {
    abstract fun dao(): TarazinoDao

    companion object {
        @Volatile
        private var INSTANCE: TarazinoDatabase? = null

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(name = "خوراک", type = "EXPENSE", iconKey = "restaurant", colorHex = 0xFFEA580C, isDefault = true),
            CategoryEntity(name = "مسکن", type = "EXPENSE", iconKey = "home", colorHex = 0xFF2563EB, isDefault = true),
            CategoryEntity(name = "حمل‌ونقل", type = "EXPENSE", iconKey = "directions_car", colorHex = 0xFF0891B2, isDefault = true),
            CategoryEntity(name = "درمان", type = "EXPENSE", iconKey = "medical_services", colorHex = 0xFFE11D48, isDefault = true),
            CategoryEntity(name = "خرید", type = "EXPENSE", iconKey = "shopping_bag", colorHex = 0xFF9333EA, isDefault = true),
            CategoryEntity(name = "حقوق", type = "INCOME", iconKey = "payments", colorHex = 0xFF10B981, isDefault = true),
            CategoryEntity(name = "فروش", type = "INCOME", iconKey = "storefront", colorHex = 0xFF059669, isDefault = true),
            CategoryEntity(name = "سرمایه‌گذاری", type = "BOTH", iconKey = "trending_up", colorHex = 0xFFD97706, isDefault = true),
            CategoryEntity(name = "آموزش", type = "EXPENSE", iconKey = "school", colorHex = 0xFF4F46E5, isDefault = true),
            CategoryEntity(name = "تفریح", type = "EXPENSE", iconKey = "sports_esports", colorHex = 0xFFEC4899, isDefault = true),
            CategoryEntity(name = "قبوض", type = "EXPENSE", iconKey = "receipt_long", colorHex = 0xFF475569, isDefault = true),
            CategoryEntity(name = "سایر", type = "BOTH", iconKey = "category", colorHex = 0xFF64748B, isDefault = true)
        )

        fun getInstance(context: Context): TarazinoDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    TarazinoDatabase::class.java,
                    "tarazino_db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                getInstance(context).dao().insertCategories(defaultCategories)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
