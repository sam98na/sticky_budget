package com.example.simplebudget.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.example.simplebudget.data.db.BudgetDatabase
import com.example.simplebudget.data.model.BudgetCategory
import com.example.simplebudget.data.model.BudgetLog
import com.example.simplebudget.data.model.BudgetSubcategory
import com.example.simplebudget.data.model.CategoryEntity
import com.example.simplebudget.data.model.LogEntity
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import com.example.simplebudget.data.model.SubcategoryEntity
import com.example.simplebudget.ui.theme.AppearanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "budget_prefs")

internal class BudgetRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = BudgetDatabase.getInstance(appContext)
    private val categoryDao = db.categoryDao()
    private val subcategoryDao = db.subcategoryDao()
    private val logDao = db.logDao()
    private val monthlyExpenseDao = db.monthlyExpenseDao()
    private val dataStore = appContext.dataStore

    // ── Preferences keys ────────────────────────────────────────────────────

    companion object {
        private val DAILY_INCOME_KEY = doublePreferencesKey("daily_income")
        private val LEFT_HANDED_KEY = booleanPreferencesKey("left_handed_burst")
        private val APPEARANCE_MODE_KEY = stringPreferencesKey("appearance_mode")
    }

    // ── Conversion helpers ───────────────────────────────────────────────────

    private fun Long.toColor() = Color(this.toULong())
    private fun Color.toLong() = this.value.toLong()

    private fun CategoryEntity.toModel() = BudgetCategory(id, name, colorValue.toColor())
    private fun SubcategoryEntity.toModel() = BudgetSubcategory(id, parentId, name, colorValue.toColor())
    private fun LogEntity.toModel() = BudgetLog(
        id = id,
        date = LocalDate.ofEpochDay(dateEpochDay),
        subcategoryId = subcategoryId,
        subcategoryName = subcategoryName,
        color = colorValue.toColor(),
        amount = amount,
        note = note,
        createdAt = createdAt
    )

    // ── Exposed flows ────────────────────────────────────────────────────────

    val categories: Flow<List<BudgetCategory>> = categoryDao.getAll().map { list ->
        list.map { it.toModel() }
    }

    val subcategories: Flow<List<BudgetSubcategory>> = subcategoryDao.getAll().map { list ->
        list.map { it.toModel() }
    }

    val logs: Flow<List<BudgetLog>> = logDao.getAll().map { list ->
        list.map { it.toModel() }
    }

    val monthlyExpenses: Flow<List<MonthlyExpenseEntity>> = monthlyExpenseDao.getAll()

    val monthlyExpenseTotal: Flow<Double> = monthlyExpenses.map { list ->
        list.sumOf { it.amount }
    }

    val dailyIncome: Flow<Double> = dataStore.data.map { it[DAILY_INCOME_KEY] ?: 212.72 }
    val leftHandedBurst: Flow<Boolean> = dataStore.data.map { it[LEFT_HANDED_KEY] ?: false }

    val appearanceMode: Flow<AppearanceMode> =
        dataStore.data.map { AppearanceMode.fromStored(it[APPEARANCE_MODE_KEY]) }

    // ── Seed on first launch (no default categories) ─────────────────────────

    suspend fun seedIfEmpty() {
        // No default categories — user starts fresh.
        // dailyIncome default is handled by the DataStore key fallback above.
    }

    // ── Category mutations ───────────────────────────────────────────────────

    suspend fun upsertCategory(id: Long, name: String, color: Color) {
        val existing = categoryDao.getById(id)
        val order = existing?.sortOrder ?: (categoryDao.maxSortOrder() + 1)
        categoryDao.upsert(CategoryEntity(id, name, color.toLong(), order))
    }

    suspend fun removeCategory(categoryId: Long) {
        categoryDao.deleteById(categoryId)
        subcategoryDao.deleteByParentId(categoryId)
    }

    suspend fun nextCategoryId(): Long = (categoryDao.maxId() ?: 0L) + 1L

    // ── Subcategory mutations ────────────────────────────────────────────────

    suspend fun upsertSubcategory(id: Long, parentId: Long, name: String, color: Color) {
        val existing = subcategoryDao.getById(id)
        val order = existing?.sortOrder
            ?: (subcategoryDao.maxSortOrderForParent(parentId) + 1)
        subcategoryDao.upsert(SubcategoryEntity(id, parentId, name, color.toLong(), order))
    }

    suspend fun setCategoryOrder(orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                categoryDao.updateSortOrder(id, index)
            }
        }
    }

    suspend fun setSubcategoryOrder(parentId: Long, orderedIds: List<Long>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                val row = subcategoryDao.getById(id)
                if (row != null && row.parentId == parentId) {
                    subcategoryDao.updateSortOrder(id, index)
                }
            }
        }
    }

    suspend fun removeSubcategory(subcategoryId: Long) {
        subcategoryDao.deleteById(subcategoryId)
    }

    suspend fun nextSubcategoryId(): Long = (subcategoryDao.maxId() ?: 0L) + 1L

    // ── Log mutations ────────────────────────────────────────────────────────

    suspend fun insertLog(
        date: LocalDate,
        subcategoryId: Long,
        subcategoryName: String,
        color: Color,
        amount: Double,
        note: String,
        createdAt: Long
    ) {
        logDao.insert(
            LogEntity(
                dateEpochDay = date.toEpochDay(),
                subcategoryId = subcategoryId,
                subcategoryName = subcategoryName,
                colorValue = color.toLong(),
                amount = amount,
                note = note,
                createdAt = createdAt
            )
        )
    }

    suspend fun updateLog(id: Long, amount: Double, note: String) {
        logDao.updateLog(id, amount, note)
    }

    suspend fun deleteLog(id: Long) {
        logDao.deleteById(id)
    }

    // ── Monthly expense mutations ────────────────────────────────────────────

    suspend fun addMonthlyExpense(label: String, amount: Double) {
        monthlyExpenseDao.insert(
            MonthlyExpenseEntity(
                label = label,
                amount = amount,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateMonthlyExpense(id: Long, label: String, amount: Double) {
        monthlyExpenseDao.update(id, label, amount)
    }

    suspend fun removeMonthlyExpense(id: Long) {
        monthlyExpenseDao.deleteById(id)
    }

    // ── Settings mutations ───────────────────────────────────────────────────

    suspend fun setDailyIncome(value: Double) {
        dataStore.edit { it[DAILY_INCOME_KEY] = value }
    }

    suspend fun setLeftHandedBurst(value: Boolean) {
        dataStore.edit { it[LEFT_HANDED_KEY] = value }
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.edit { it[APPEARANCE_MODE_KEY] = mode.toStoredName() }
    }

    // ── Import (full restore) ────────────────────────────────────────────────

    suspend fun importReplaceMetadata(
        categories: List<CategoryEntity>,
        subcategories: List<SubcategoryEntity>,
        monthlyExpenses: List<MonthlyExpenseEntity>,
        dailyIncome: Double
    ) {
        categoryDao.deleteAll()
        subcategoryDao.deleteAll()
        monthlyExpenseDao.deleteAll()
        categoryDao.upsertAll(categories)
        subcategoryDao.upsertAll(subcategories)
        monthlyExpenseDao.insertAll(monthlyExpenses)
        dataStore.edit { prefs ->
            prefs[DAILY_INCOME_KEY] = dailyIncome
        }
    }

    suspend fun importReplaceLogs(logs: List<LogEntity>) {
        logDao.deleteAll()
        logDao.insertAll(logs)
    }
}
