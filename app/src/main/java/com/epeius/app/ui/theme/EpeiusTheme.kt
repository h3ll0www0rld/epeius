package com.epeius.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.epeius.app.data.model.ThemeMode

private val FallbackDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB4C8FF),
    onPrimary = Color(0xFF0A2458),
    primaryContainer = Color(0xFF213B75),
    onPrimaryContainer = Color(0xFFDBE2FF),
    secondary = Color(0xFFBCC4DC),
    onSecondary = Color(0xFF262E41),
    secondaryContainer = Color(0xFF3C4458),
    onSecondaryContainer = Color(0xFFD8E0F9),
    background = Color(0xFF181C24),
    surface = Color(0xFF181C24),
    surfaceContainerLowest = Color(0xFF13171F),
    surfaceContainerLow = Color(0xFF1E232D),
    surfaceContainer = Color(0xFF242A36),
    surfaceContainerHigh = Color(0xFF2E3545),
    surfaceContainerHighest = Color(0xFF384052),
    onSurface = Color(0xFFE2E6EF),
    onSurfaceVariant = Color(0xFF9EA6B6),
    outline = Color(0xFF727A8A),
    outlineVariant = Color(0xFF3B4354),
    error = Color(0xFFFFB4AB)
)

private val FallbackLightColorScheme = lightColorScheme(
    primary = Color(0xFF2D55B3),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBE2FF),
    onPrimaryContainer = Color(0xFF081B4A),
    secondary = Color(0xFF535D74),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8E0F9),
    onSecondaryContainer = Color(0xFF101A2E),
    background = Color(0xFFEAEEF5),
    surface = Color(0xFFEAEEF5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F5FA),
    surfaceContainer = Color(0xFFFAFBFD),
    surfaceContainerHigh = Color(0xFFE1E6F0),
    surfaceContainerHighest = Color(0xFFD6DCE9),
    onSurface = Color(0xFF171B22),
    onSurfaceVariant = Color(0xFF5A6272),
    outline = Color(0xFF747C8C),
    outlineVariant = Color(0xFFCDD4E2),
    error = Color(0xFFBA1A1A)
)

val LatencyLow = Color(0xFF2E9E5B)
val LatencyMedium = Color(0xFFD18A1F)
val LatencyHigh = Color(0xFFC9443A)

val TabularTextStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontFeatureSettings = "tnum",
    fontSize = 13.sp,
    lineHeight = 18.sp
)

private val EpeiusTypography = Typography(
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

internal fun tuneDynamicColorScheme(base: ColorScheme, darkTheme: Boolean): ColorScheme =
    if (darkTheme) {
        val canvas = lerp(base.surfaceContainer, base.surfaceContainerHigh, 0.25f)
        val nested = lerp(base.surfaceContainer, base.surfaceContainerHigh, 0.65f)
        val card = lerp(base.surfaceContainerHigh, base.surfaceContainerHighest, 0.55f)
        val high = lerp(base.surfaceContainerHighest, base.onSurface, 0.08f)
        val highest = lerp(base.surfaceContainerHighest, base.onSurface, 0.16f)
        base.copy(
            background = canvas,
            surface = canvas,
            surfaceContainerLowest = base.surfaceContainerLow,
            surfaceContainerLow = nested,
            surfaceContainer = card,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            outlineVariant = lerp(base.outlineVariant, base.onSurfaceVariant, 0.18f)
        )
    } else {
        val canvas = lerp(base.surfaceContainer, base.surfaceContainerHigh, 0.45f)
        val card = lerp(base.surfaceContainerLowest, base.surface, 0.20f)
        base.copy(
            background = canvas,
            surface = canvas,
            surfaceContainerLow = base.surfaceContainerLow,
            surfaceContainer = card,
            surfaceContainerHigh = base.surfaceContainerHigh,
            surfaceContainerHighest = base.surfaceContainerHighest
        )
    }

@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EpeiusTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = themeMode.isDark()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && darkTheme -> tuneDynamicColorScheme(dynamicDarkColorScheme(context), true)
        dynamicColor && !darkTheme -> tuneDynamicColorScheme(dynamicLightColorScheme(context), false)
        darkTheme -> FallbackDarkColorScheme
        else -> FallbackLightColorScheme
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = EpeiusTypography,
        content = content
    )
}
