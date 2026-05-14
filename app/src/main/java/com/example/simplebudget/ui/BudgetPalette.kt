package com.example.simplebudget.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
internal data class BudgetPalette(
    val ink: Color,
    val paper: Color,
    val balanceGreen: Color,
    val balanceRed: Color,
)

internal val LightBudgetPalette =
    BudgetPalette(
        ink = Color(0xFF141612),
        paper = Color(0xFFFFFCF4),
        balanceGreen = Color(0xFF2F8C4D),
        balanceRed = Color(0xFFC9202D),
    )

internal val DimBudgetPalette =
    BudgetPalette(
        ink = Color(0xFFE8E4DD),
        paper = Color(0xFF2E2C28),
        balanceGreen = Color(0xFF5BC88A),
        balanceRed = Color(0xFFFF6F78),
    )

internal val DarkBudgetPalette =
    BudgetPalette(
        ink = Color(0xFFE7EEE4),
        paper = Color(0xFF111711),
        balanceGreen = Color(0xFF6BC895),
        balanceRed = Color(0xFFFF7A82),
    )

internal val LocalBudgetPalette = compositionLocalOf { LightBudgetPalette }
