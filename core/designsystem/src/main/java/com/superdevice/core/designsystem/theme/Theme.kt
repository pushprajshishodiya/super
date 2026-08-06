package com.superdevice.core.designsystem.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = SuperBluePrimary,
    onPrimary = SuperBlueOnPrimary,
    primaryContainer = SuperBluePrimaryContainer,
    secondary = SuperTeal,
    error = SuperError,
    surface = SuperSurfaceLight,
)

private val DarkColors = darkColorScheme(
    primary = SuperBluePrimary,
    onPrimary = SuperBlueOnPrimary,
    secondary = SuperTeal,
    error = SuperError,
    surface = SuperSurfaceDark,
)

/**
 * App-wide Material 3 theme. Uses dynamic (wallpaper-derived) color on
 * Android 12+ as required, falling back to the fixed brand palette on
 * older OEM skins that don't support it.
 */
@Composable
fun SuperDeviceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SuperDeviceTypography,
        content = content,
    )
}
