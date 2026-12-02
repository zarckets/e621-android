package com.e621.net.ui.theme

import android.app.Activity
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun isSystemReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f) == 0f
    }
}

@Composable
fun E6Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    reducedMotion: Boolean = false,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme: ColorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> E6DarkColorScheme
        else -> E6LightColorScheme
    }

    val systemReduced = isSystemReducedMotion()
    val lessMotion = reducedMotion || systemReduced

    val motionScheme: MotionScheme = remember(lessMotion) {
        if (lessMotion) MotionScheme.standard() else MotionScheme.expressive()
    }
    val motion = remember(motionScheme, lessMotion) { E6Motion(motionScheme, lessMotion) }
    val haptics = rememberE6Haptics(enabled = hapticsEnabled)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = motionScheme,
        shapes = E6MaterialShapes,
        typography = E6Typography,
    ) {
        CompositionLocalProvider(
            LocalE6Colors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
            LocalE6Shapes provides E6ShapesDefaults,
            LocalE6Motion provides motion,
            LocalE6TextStyles provides E6TextStylesDefaults,
            LocalE6Dimens provides E6DimensDefaults,
            LocalE6Haptics provides haptics,
            content = content
        )
    }
}

val currentExtendedColors: E6ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Colors.current

val currentShapes: E6Shapes
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Shapes.current

val currentMotion: E6Motion
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Motion.current

val currentTextStyles: E6TextStyles
    @Composable
    @ReadOnlyComposable
    get() = LocalE6TextStyles.current

val currentHaptics: E6Haptics
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Haptics.current

val currentDimens: E6Dimens
    @Composable
    @ReadOnlyComposable
    get() = LocalE6Dimens.current
