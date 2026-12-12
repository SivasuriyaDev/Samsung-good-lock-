package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = OneUiBlueDark,
    onPrimary = OneUiOnBlueDark,
    primaryContainer = OneUiBlueContainerDark,
    onPrimaryContainer = OneUiOnBlueContainerDark,
    secondary = OneUiCyanDark,
    onSecondary = OneUiOnCyanDark,
    secondaryContainer = OneUiCyanContainerDark,
    onSecondaryContainer = OneUiOnCyanContainerDark,
    tertiary = OneUiTertiaryDark,
    background = OneUiBgDark,
    surface = OneUiSurfaceDark,
    surfaceVariant = OneUiSurfaceVariantDark,
    onBackground = OneUiOnSurfaceDark,
    onSurface = OneUiOnSurfaceDark,
    onSurfaceVariant = OneUiOnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = OneUiBlueLight,
    onPrimary = OneUiOnBlueLight,
    primaryContainer = OneUiBlueContainerLight,
    onPrimaryContainer = OneUiOnBlueContainerLight,
    secondary = OneUiCyanLight,
    onSecondary = OneUiOnCyanLight,
    secondaryContainer = OneUiCyanContainerLight,
    onSecondaryContainer = OneUiOnCyanContainerLight,
    tertiary = OneUiTertiaryLight,
    background = OneUiBgLight,
    surface = OneUiSurfaceLight,
    surfaceVariant = OneUiSurfaceVariantLight,
    onBackground = OneUiOnSurfaceLight,
    onSurface = OneUiOnSurfaceLight,
    onSurfaceVariant = OneUiOnSurfaceVariantLight
)

val OneUiShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun OneTweakTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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
        shapes = OneUiShapes,
        content = content
    )
}
