package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CyanBright,
    onPrimary = IndigoDeep,
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = CyanBright,
    secondary = AmberLight,
    onSecondary = IndigoDeep,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberLight,
    tertiary = EmeraldSuccess,
    onTertiary = IndigoDeep,
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = EmeraldSuccess,
    background = IndigoDeep,
    onBackground = TextPrimaryDark,
    surface = IndigoSurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = IndigoSurfaceElevatedDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateDarkOutline,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralError
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = IndigoPrimaryContainerLight,
    onPrimaryContainer = IndigoPrimaryLight,
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanContainerLight,
    onSecondaryContainer = IndigoDeep,
    tertiary = AmberGold,
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = IndigoDeep,
    background = SlateLightBg,
    onBackground = TextPrimaryLight,
    surface = SlateLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateLightVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = SlateLightOutline,
    error = CoralError,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = CoralError
)

val StudyMissionShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyMissionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = StudyMissionTypography,
        shapes = StudyMissionShapes,
        content = content
    )
}
