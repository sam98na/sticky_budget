package com.example.stickybudget.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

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
fun StickyBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}