package com.example.simplebudget.ui

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.simplebudget.data.BudgetRepository
import com.example.simplebudget.ui.theme.AppearanceMode
import com.example.simplebudget.data.model.BudgetCategory
import com.example.simplebudget.data.model.BudgetLog
import com.example.simplebudget.data.model.BudgetSubcategory
import com.example.simplebudget.data.model.CategoryEntity
import com.example.simplebudget.data.model.LogEntity
import com.example.simplebudget.data.model.MonthlyExpenseEntity
import com.example.simplebudget.data.model.SubcategoryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

internal class BudgetViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = BudgetRepository(application)

    val categories: StateFlow<List<BudgetCategory>> = repo.categories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val subcategories: StateFlow<List<BudgetSubcategory>> = repo.subcategories
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val logs: StateFlow<List<BudgetLog>> = repo.logs
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val monthlyExpenses: StateFlow<List<MonthlyExpenseEntity>> = repo.monthlyExpenses
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyIncome: StateFlow<Double> = repo.dailyIncome
        .stateIn(viewModelScope, SharingStarted.Eagerly, 212.72)

    val monthlyExpenseTotal: StateFlow<Double> = repo.monthlyExpenseTotal
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0.0)

    val leftHandedBurst: StateFlow<Boolean> = repo.leftHandedBurst
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val appearanceMode: StateFlow<AppearanceMode> = repo.appearanceMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppearanceMode.Light)

    init {
        viewModelScope.launch { repo.seedIfEmpty() }
    }

    // ── Category ─────────────────────────────────────────────────────────────

    fun addCategory(name: String, color: Color) = viewModelScope.launch {
        val id = repo.nextCategoryId()
        repo.upsertCategory(id, name, color)
    }

    fun removeCategory(categoryId: Long) = viewModelScope.launch {
        repo.removeCategory(categoryId)
    }

    // ── Subcategory ──────────────────────────────────────────────────────────

    fun addSubcategory(parentId: Long, name: String, color: Color) = viewModelScope.launch {
        val id = repo.nextSubcategoryId()
        repo.upsertSubcategory(id, parentId, name, color)
    }

    fun removeSubcategory(subcategoryId: Long) = viewModelScope.launch {
        repo.removeSubcategory(subcategoryId)
    }

    fun setCategoryOrder(orderedIds: List<Long>) = viewModelScope.launch {
        repo.setCategoryOrder(orderedIds)
    }

    fun setSubcategoryOrder(parentId: Long, orderedIds: List<Long>) = viewModelScope.launch {
        repo.setSubcategoryOrder(parentId, orderedIds)
    }

    // ── Log ──────────────────────────────────────────────────────────────────

    fun addLog(sub: BudgetSubcategory, date: LocalDate, amount: Double, note: String) =
        viewModelScope.launch {
            repo.insertLog(
                date = date,
                subcategoryId = sub.id,
                subcategoryName = sub.name,
                color = sub.color,
                amount = amount,
                note = note,
                createdAt = System.currentTimeMillis()
            )
        }

    fun updateLog(id: Long, amount: Double, note: String) = viewModelScope.launch {
        repo.updateLog(id, amount, note)
    }

    fun deleteLog(id: Long) = viewModelScope.launch {
        repo.deleteLog(id)
    }

    // ── Monthly expenses ─────────────────────────────────────────────────────

    fun addMonthlyExpense(label: String, amount: Double) = viewModelScope.launch {
        repo.addMonthlyExpense(label, amount)
    }

    fun updateMonthlyExpense(id: Long, label: String, amount: Double) = viewModelScope.launch {
        repo.updateMonthlyExpense(id, label, amount)
    }

    fun removeMonthlyExpense(id: Long) = viewModelScope.launch {
        repo.removeMonthlyExpense(id)
    }

    // ── Settings ─────────────────────────────────────────────────────────────

    fun setDailyIncome(value: Double) = viewModelScope.launch {
        repo.setDailyIncome(value)
    }

    fun setLeftHandedBurst(value: Boolean) = viewModelScope.launch {
        repo.setLeftHandedBurst(value)
    }

    fun setAppearanceMode(mode: AppearanceMode) = viewModelScope.launch {
        repo.setAppearanceMode(mode)
    }

    // ── Import ───────────────────────────────────────────────────────────────

    fun importReplaceMetadata(
        categories: List<CategoryEntity>,
        subcategories: List<SubcategoryEntity>,
        monthlyExpenses: List<MonthlyExpenseEntity>,
        dailyIncome: Double,
        onComplete: () -> Unit
    ) = viewModelScope.launch {
        repo.importReplaceMetadata(categories, subcategories, monthlyExpenses, dailyIncome)
        onComplete()
    }

    fun importReplaceLogs(logs: List<LogEntity>, onComplete: () -> Unit) = viewModelScope.launch {
        repo.importReplaceLogs(logs)
        onComplete()
    }
}
