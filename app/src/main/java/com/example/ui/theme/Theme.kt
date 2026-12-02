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
data class RawatKuStatusColors(
    val safeBg: Color,
    val safeFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val urgentBg: Color,
    val urgentFg: Color,
    val cardSurface: Color,
    val subtleSurface: Color
)

val LocalRawatKuStatusColors = staticCompositionLocalOf {
    RawatKuStatusColors(
        safeBg = SoftSageMist,
        safeFg = DeepForestSage,
        warningBg = SoftHoneyContainer,
        warningFg = DeepOchre,
        urgentBg = SoftBlushErrorContainer,
        urgentFg = DeepBrick,
        cardSurface = PureSoftIvory,
        subtleSurface = WarmLinenSurface
    )
}

private val LightColorScheme = lightColorScheme(
    primary = BotanicalSagePrimary,
    onPrimary = OnSagePrimary,
    primaryContainer = SoftSageMist,
    onPrimaryContainer = DeepForestSage,
    secondary = WarmTerracottaSecondary,
    onSecondary = OnTerracotta,
    secondaryContainer = SoftClayContainer,
    onSecondaryContainer = DeepClay,
    tertiary = WarmOchreTertiary,
    onTertiary = OnOchre,
    tertiaryContainer = SoftHoneyContainer,
    onTertiaryContainer = DeepOchre,
    error = SoftBrickError,
    onError = OnBrickError,
    errorContainer = SoftBlushErrorContainer,
    onErrorContainer = DeepBrick,
    background = WarmCreamBackground,
    onBackground = DeepEspressoText,
    surface = PureSoftIvory,
    onSurface = DeepEspressoText,
    surfaceVariant = WarmLinenSurface,
    onSurfaceVariant = MutedOliveSlate,
    surfaceContainerLowest = PureSoftIvory,
    surfaceContainerLow = WarmCreamBackground,
    surfaceContainer = WarmLinenSurface,
    surfaceContainerHigh = WarmSandContainer,
    outline = MutedOliveSlate,
    outlineVariant = SoftSandOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = LightSagePrimary,
    onPrimary = OnLightSage,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = LightSageText,
    secondary = LightTerracottaSecondary,
    onSecondary = OnLightTerracotta,
    secondaryContainer = DarkClayContainer,
    onSecondaryContainer = LightClayText,
    tertiary = LightOchreTertiary,
    onTertiary = OnLightOchre,
    tertiaryContainer = DarkOchreContainer,
    onTertiaryContainer = LightOchreText,
    error = LightBrickError,
    onError = OnLightBrick,
    errorContainer = DarkBrickContainer,
    onErrorContainer = LightBrickText,
    background = DarkForestBackground,
    onBackground = WarmIvoryText,
    surface = DarkForestSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DarkForestContainer,
    onSurfaceVariant = MutedSageGray,
    surfaceContainerLowest = DarkForestBackground,
    surfaceContainerLow = DarkForestSurface,
    surfaceContainer = DarkForestContainer,
    surfaceContainerHigh = Color(0xFF303B35),
    outline = MutedSageGray,
    outlineVariant = DarkForestOutline
)

private val RawatKuShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RawatKuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val statusColors = if (darkTheme) {
        RawatKuStatusColors(
            safeBg = DarkSageContainer,
            safeFg = LightSageText,
            warningBg = DarkOchreContainer,
            warningFg = LightOchreText,
            urgentBg = DarkBrickContainer,
            urgentFg = LightBrickText,
            cardSurface = DarkForestSurface,
            subtleSurface = DarkForestContainer
        )
    } else {
        RawatKuStatusColors(
            safeBg = SoftSageMist,
            safeFg = DeepForestSage,
            warningBg = SoftHoneyContainer,
            warningFg = DeepOchre,
            urgentBg = SoftBlushErrorContainer,
            urgentFg = DeepBrick,
            cardSurface = PureSoftIvory,
            subtleSurface = WarmLinenSurface
        )
    }

    CompositionLocalProvider(LocalRawatKuStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RawatKuTypography,
            shapes = RawatKuShapes,
            content = content
        )
    }
}
