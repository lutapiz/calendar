package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AlmanacColors(
    val diaryAccent: Color,
    val diaryContainer: Color,
    val onDiaryContainer: Color,
    val reminderAccent: Color,
    val reminderContainer: Color,
    val onReminderContainer: Color,
    val holidayAccent: Color,
    val holidayWash: Color,
    val kasavuGold: Color,
    val kasavuContainer: Color,
    val onKasavuContainer: Color,
    val auspiciousGreen: Color,
    val auspiciousContainer: Color,
    val subtleText: Color
)

private val LightAlmanacColors = AlmanacColors(
    diaryAccent = DiaryIndigo,
    diaryContainer = DiaryIndigoContainer,
    onDiaryContainer = OnDiaryIndigoContainer,
    reminderAccent = ReminderAmber,
    reminderContainer = ReminderAmberContainer,
    onReminderContainer = OnReminderAmberContainer,
    holidayAccent = KumkumRedBright,
    holidayWash = HolidayWash,
    kasavuGold = KasavuGold,
    kasavuContainer = KasavuGoldContainer,
    onKasavuContainer = OnKasavuGoldContainer,
    auspiciousGreen = AuspiciousGreen,
    auspiciousContainer = AuspiciousGreenContainer,
    subtleText = InkSubtle
)

private val DarkAlmanacColors = AlmanacColors(
    diaryAccent = DiaryIndigoDark,
    diaryContainer = DiaryIndigoDarkContainer,
    onDiaryContainer = DiaryIndigoContainer,
    reminderAccent = ReminderAmberDark,
    reminderContainer = ReminderAmberDarkContainer,
    onReminderContainer = ReminderAmberContainer,
    holidayAccent = KumkumRedDark,
    holidayWash = HolidayWashDark,
    kasavuGold = KasavuGoldDark,
    kasavuContainer = KasavuGoldDarkContainer,
    onKasavuContainer = KasavuGoldContainer,
    auspiciousGreen = Color(0xFF95D5B2),
    auspiciousContainer = Color(0xFF1B4332),
    subtleText = DarkInkMuted
)

val LocalAlmanacColors = staticCompositionLocalOf { LightAlmanacColors }

private val LightColorScheme = lightColorScheme(
    primary = KumkumRed,
    onPrimary = Color.White,
    primaryContainer = KumkumRedContainer,
    onPrimaryContainer = OnKumkumRedContainer,
    secondary = DiaryIndigo,
    onSecondary = Color.White,
    secondaryContainer = DiaryIndigoContainer,
    onSecondaryContainer = OnDiaryIndigoContainer,
    tertiary = KasavuGold,
    onTertiary = Color.White,
    tertiaryContainer = KasavuGoldContainer,
    onTertiaryContainer = OnKasavuGoldContainer,
    background = PaperIvory,
    onBackground = InkCharcoal,
    surface = PaperIvory,
    onSurface = InkCharcoal,
    surfaceVariant = PaperSubtle,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PaperCard,
    surfaceContainerLow = PaperSubtle,
    surfaceContainer = PaperVariant,
    surfaceContainerHigh = Color(0xFFE6DCCB),
    surfaceContainerHighest = Color(0xFFDFD3BF),
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = KumkumRedBright,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = KumkumRedDark,
    onPrimary = Color(0xFF690005),
    primaryContainer = KumkumRedDarkContainer,
    onPrimaryContainer = KumkumRedContainer,
    secondary = DiaryIndigoDark,
    onSecondary = Color(0xFF002D69),
    secondaryContainer = DiaryIndigoDarkContainer,
    onSecondaryContainer = DiaryIndigoContainer,
    tertiary = KasavuGoldDark,
    onTertiary = Color(0xFF3E2C00),
    tertiaryContainer = KasavuGoldDarkContainer,
    onTertiaryContainer = KasavuGoldContainer,
    background = DarkCanvas,
    onBackground = DarkInk,
    surface = DarkCanvas,
    onSurface = DarkInk,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceHigh,
    surfaceContainerHigh = DarkSurfaceHighest,
    surfaceContainerHighest = Color(0xFF3E362E),
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = KumkumRedDark,
    onError = Color(0xFF690005)
)

private val AlmanacShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object AlmanacTheme {
    val colors: AlmanacColors
        @Composable get() = LocalAlmanacColors.current
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val almanacColors = if (darkTheme) DarkAlmanacColors else LightAlmanacColors

    CompositionLocalProvider(LocalAlmanacColors provides almanacColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AlmanacShapes,
            content = content
        )
    }
}
