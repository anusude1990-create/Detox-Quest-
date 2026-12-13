package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val DetoxDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldBright,
    secondary = ElectricPurple,
    onSecondary = OnElectricPurple,
    secondaryContainer = ElectricPurpleContainer,
    onSecondaryContainer = ElectricPurpleBright,
    tertiary = AmberWarning,
    onTertiary = OnEmerald,
    tertiaryContainer = AmberWarningContainer,
    onTertiaryContainer = AmberWarning,
    error = CoralDanger,
    onError = TextPrimaryDark,
    errorContainer = CoralDangerContainer,
    onErrorContainer = CoralDanger,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline
)

private val DetoxLightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = LightSurface,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = OnEmerald,
    secondary = PurpleLightSecondary,
    onSecondary = LightSurface,
    secondaryContainer = PurpleLightContainer,
    onSecondaryContainer = ElectricPurpleContainer,
    tertiary = AmberWarning,
    error = CoralDanger,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightOutline
)

val DetoxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DetoxQuestTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) DetoxDarkColorScheme else DetoxLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DetoxTypography,
        shapes = DetoxShapes,
        content = content
    )
}
