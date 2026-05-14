package com.example.simplebudget.data.model

import androidx.compose.ui.graphics.Color
import java.time.LocalDate

internal data class BudgetCategory(
    val id: Long,
    val name: String,
    val color: Color
)

internal data class BudgetSubcategory(
    val id: Long,
    val parentId: Long,
    val name: String,
    val color: Color
)

internal data class BudgetLog(
    val id: Long,
    val date: LocalDate,
    val subcategoryId: Long,
    val subcategoryName: String,
    val color: Color,
    val amount: Double,
    val note: String,
    val createdAt: Long
)
