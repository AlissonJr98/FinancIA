package com.financia.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val EmeraldPrimary = Color(0xFF00897B)
val EmeraldDark = Color(0xFF00695C)
val EmeraldLight = Color(0xFF26A69A)
val EmeraldNeon = Color(0xFF10B981)

val AmoledBlack = Color(0xFF070B12)
val AmoledCardSurface = Color(0xFF111827)
val AmoledCardVariant = Color(0xFF1E293B)

val IncomeGreen = Color(0xFF16A34A)
val ExpenseRed = Color(0xFFEF4444)
val WarningAmber = Color(0xFFF59E0B)
val AiPurple = Color(0xFF8B5CF6)

enum class AppThemeMode(val label: String, val emoji: String, val subtitle: String) {
    EMERALD_DARK("Esmeralda Neo-Bank", "🌲", "Dark AMOLED com Verde Neon"),
    ULTRAVIOLET("Ultravioleta", "💜", "Roxo Profundo & Neon"),
    GOLD_BLACK("Carvão & Ouro", "✨", "Paleta oficial da logo FinancIA"),
    LIGHT("Clean Light", "☀️", "Modo Claro Moderno");

    companion object {
        fun fromName(name: String): AppThemeMode {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
                ?: if (name.equals("SYSTEM", ignoreCase = true) || name.equals("DARK_AMOLED", ignoreCase = true)) EMERALD_DARK
                else EMERALD_DARK
        }
    }
}

// Tipografia unificada do FinancIA com números tabulares (tnum) para alinhamento monetário perfeito
private val AppFontFamily = FontFamily.SansSerif
private const val TABULAR_NUMS = "tnum"

val FinancIATypography = Typography(
    displaySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    headlineLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = TABULAR_NUMS
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = TABULAR_NUMS
    )
)

val FinancIAShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

// 1. Esmeralda Neo-Bank (Padrão Dark AMOLED)
private val EmeraldColorScheme = darkColorScheme(
    primary = EmeraldNeon,
    onPrimary = Color(0xFF00201A),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = AiPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2E1065),
    onSecondaryContainer = Color(0xFFDDD6FE),
    background = AmoledBlack,
    surface = AmoledCardSurface,
    surfaceVariant = AmoledCardVariant,
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8)
)

// 2. Ultravioleta Premium
private val UltravioletColorScheme = darkColorScheme(
    primary = Color(0xFFA855F7),
    onPrimary = Color(0xFF1E0538),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFC084FC),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF3B0764),
    onSecondaryContainer = Color(0xFFE9D5FF),
    background = Color(0xFF090514),
    surface = Color(0xFF160E29),
    surfaceVariant = Color(0xFF241640),
    onBackground = Color(0xFFFAF5FF),
    onSurface = Color(0xFFF3E8FF),
    onSurfaceVariant = Color(0xFFC4B5FD)
)

// 3. Carvão & Ouro Champanhe (Identidade oficial da Logo FinancIA)
private val GoldBlackColorScheme = darkColorScheme(
    primary = Color(0xFFD8B970),
    onPrimary = Color(0xFF191815),
    primaryContainer = Color(0xFF8F7236),
    onPrimaryContainer = Color(0xFFF6F1E5),
    secondary = Color(0xFFBC9A52),
    onSecondary = Color(0xFF191815),
    secondaryContainer = Color(0xFF3A3528),
    onSecondaryContainer = Color(0xFFF0E0B8),
    background = Color(0xFF191815),
    surface = Color(0xFF2D2C28),
    surfaceVariant = Color(0xFF3A3832),
    onBackground = Color(0xFFF6F1E5),
    onSurface = Color(0xFFF6F1E5),
    onSurfaceVariant = Color(0xFFC8BEAB)
)

// 4. Clean Light
private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2F1),
    onPrimaryContainer = Color(0xFF004D40),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    background = Color(0xFFF8FAFC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE2E8F0),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF475569)
)

@Composable
fun FinancIATheme(
    themeMode: AppThemeMode = AppThemeMode.EMERALD_DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.EMERALD_DARK -> EmeraldColorScheme
        AppThemeMode.ULTRAVIOLET -> UltravioletColorScheme
        AppThemeMode.GOLD_BLACK -> GoldBlackColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = FinancIATypography,
        shapes = FinancIAShapes,
        content = content
    )
}
