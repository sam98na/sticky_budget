package com.example.simplebudget.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.simplebudget.data.model.CategoryEntity
import com.example.simplebudget.data.model.LogEntity
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import com.example.simplebudget.data.model.SubcategoryEntity

@Database(
    entities = [
        CategoryEntity::class,
        SubcategoryEntity::class,
        LogEntity::class,
        MonthlyExpenseEntity::class
    ],
    version = 3,
    exportSchema = false
)
internal abstract class BudgetDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun subcategoryDao(): SubcategoryDao
    abstract fun logDao(): LogDao
    abstract fun monthlyExpenseDao(): MonthlyExpenseDao

    companion object {
        @Volatile private var INSTANCE: BudgetDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS monthly_expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        label TEXT NOT NULL,
                        amount REAL NOT NULL,
                        createdAt INTEGER NOT NULL
                    )"""
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE subcategories ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.query("SELECT id FROM categories ORDER BY id ASC").use { c ->
                    var o = 0
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        db.execSQL("UPDATE categories SET sortOrder = $o WHERE id = $id")
                        o++
                    }
                }
                db.query("SELECT id, parentId FROM subcategories ORDER BY parentId ASC, id ASC").use { c ->
                    var lastParent = Long.MIN_VALUE
                    var o = 0
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val parentId = c.getLong(1)
                        if (parentId != lastParent) {
                            o = 0
                            lastParent = parentId
                        }
                        db.execSQL("UPDATE subcategories SET sortOrder = $o WHERE id = $id")
                        o++
                    }
                }
            }
        }

        fun getInstance(context: Context): BudgetDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "budget.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
