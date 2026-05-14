package com.example.simplebudget.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.simplebudget.ui.DarkBudgetPalette
import com.example.simplebudget.ui.DimBudgetPalette
import com.example.simplebudget.ui.LightBudgetPalette
import com.example.simplebudget.ui.LocalBudgetPalette

private val DarkColorScheme = darkColorScheme(
    primary = LedgerGreen80,
    secondary = SlateBlue80,
    tertiary = ReceiptGold80,
    background = PaperDark,
    surface = Color(0xFF182018),
    surfaceVariant = Color(0xFF2B332B),
    onPrimary = Color(0xFF0E2113),
    onSecondary = Color(0xFF15222B),
    onTertiary = Color(0xFF2B2100),
    onBackground = Color(0xFFE7EEE4),
    onSurface = Color(0xFFE7EEE4),
    onSurfaceVariant = Color(0xFFC5D0C3)
)

private val DimColorScheme = darkColorScheme(
    primary = LedgerGreen80,
    secondary = SlateBlue80,
    tertiary = ReceiptGold80,
    background = Color(0xFF2E2C28),
    surface = Color(0xFF3A3834),
    surfaceVariant = Color(0xFF4A4742),
    onPrimary = Color(0xFF0E2113),
    onSecondary = Color(0xFF15222B),
    onTertiary = Color(0xFF2B2100),
    onBackground = Color(0xFFE8E4DD),
    onSurface = Color(0xFFE8E4DD),
    onSurfaceVariant = Color(0xFFC8C4BC),
    outline = Color(0xFF7E7B75)
)

private val LightColorScheme = lightColorScheme(
    primary = LedgerGreen40,
    secondary = SlateBlue40,
    tertiary = ReceiptGold40,
    background = Paper,
    surface = Color(0xFFFFFCF4),
    surfaceVariant = Mist,
    primaryContainer = Color(0xFFD9EEDD),
    secondaryContainer = Color(0xFFDDE8EF),
    tertiaryContainer = Color(0xFFFFECB7),
    onPrimary = Color(0xFFF8FFF8),
    onSecondary = Color(0xFFF7FBFF),
    onTertiary = Color(0xFFFFFBEE),
    onBackground = Ink,
    onSurface = Ink,
    onSurfaceVariant = Color(0xFF4D5A4D),
    onPrimaryContainer = Color(0xFF17351F),
    onSecondaryContainer = Color(0xFF1D3340),
    onTertiaryContainer = Color(0xFF443300),
    outline = Color(0xFF738071)
)

@Composable
internal fun SimpleBudgetTheme(
    appearanceMode: AppearanceMode = AppearanceMode.Light,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            when (appearanceMode) {
                AppearanceMode.Light -> dynamicLightColorScheme(context)
                AppearanceMode.Dim, AppearanceMode.Dark -> dynamicDarkColorScheme(context)
            }
        }
        appearanceMode == AppearanceMode.Dark -> DarkColorScheme
        appearanceMode == AppearanceMode.Dim -> DimColorScheme
        else -> LightColorScheme
    }

    val budgetPalette = when (appearanceMode) {
        AppearanceMode.Light -> LightBudgetPalette
        AppearanceMode.Dim -> DimBudgetPalette
        AppearanceMode.Dark -> DarkBudgetPalette
    }

    CompositionLocalProvider(LocalBudgetPalette provides budgetPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
