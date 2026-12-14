package com.husnitalip.rekodauto.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Amber = Color(0xFFF5B13D)
val AmberDeep = Color(0xFFE08E0B)
val Navy = Color(0xFF0B1220)
val NavySurface = Color(0xFF131C2E)
val NavyElevated = Color(0xFF1B2640)
val Sky = Color(0xFF7DD3FC)
val Danger = Color(0xFFFF6B6B)
val Success = Color(0xFF4ADE80)
val Warning = Color(0xFFFBBF24)

private val Dark = darkColorScheme(
    primary = Amber, onPrimary = Color(0xFF1F1400),
    primaryContainer = Color(0xFF3A2A0A), onPrimaryContainer = Color(0xFFFFDDA0),
    secondary = Sky, onSecondary = Color(0xFF00263A),
    secondaryContainer = Color(0xFF16324A), onSecondaryContainer = Color(0xFFCDEBFF),
    background = Navy, onBackground = Color(0xFFE7EAF2),
    surface = Navy, onSurface = Color(0xFFE7EAF2),
    surfaceVariant = NavyElevated, onSurfaceVariant = Color(0xFF9AA4B8),
    surfaceContainerLowest = Color(0xFF080D18), surfaceContainerLow = Color(0xFF101828),
    surfaceContainer = NavySurface, surfaceContainerHigh = NavyElevated, surfaceContainerHighest = Color(0xFF232F4B),
    outline = Color(0xFF3A4660), outlineVariant = Color(0xFF263149),
    error = Danger, onError = Color(0xFF2D0000),
)

private val Light = lightColorScheme(
    primary = Color(0xFFB86E00), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE6BF), onPrimaryContainer = Color(0xFF3A2400),
    secondary = Color(0xFF0369A1), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6EEFF), onSecondaryContainer = Color(0xFF00243A),
    background = Color(0xFFF5F6FA), onBackground = Color(0xFF111827),
    surface = Color(0xFFF5F6FA), onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9ECF3), onSurfaceVariant = Color(0xFF5B6478),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFBFD),
    surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFF0F2F7), surfaceContainerHighest = Color(0xFFE6E9F0),
    outline = Color(0xFFC6CCD8), outlineVariant = Color(0xFFE2E6EE),
    error = Color(0xFFD32F2F),
)

@Immutable
data class Extras(val hero: Brush, val gold: Brush, val isDark: Boolean)

val LocalExtras = staticCompositionLocalOf {
    Extras(Brush.linearGradient(listOf(Navy, NavyElevated)), Brush.linearGradient(listOf(Amber, AmberDeep)), true)
}

private val AppTypography = Typography().let { t ->
    val f = FontFamily.Default
    t.copy(
        displaySmall = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
        headlineMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.3).sp),
        headlineSmall = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
        titleLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        labelLarge = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.2.sp),
        labelSmall = TextStyle(fontFamily = f, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.8.sp),
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(24.dp),
)

@Composable
fun RekodAutoTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val extras = if (dark) Extras(
        hero = Brush.linearGradient(listOf(Color(0xFF1E2A47), Color(0xFF0F1628), Color(0xFF2A1F0A))),
        gold = Brush.linearGradient(listOf(Amber, AmberDeep)),
        isDark = true,
    ) else Extras(
        hero = Brush.linearGradient(listOf(Color(0xFF16213A), Color(0xFF24345A), Color(0xFF5A3E10))),
        gold = Brush.linearGradient(listOf(Amber, AmberDeep)),
        isDark = false,
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalExtras provides extras) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, shapes = AppShapes, content = content)
    }
}
