package com.e621.net.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

@Immutable
data class SurfaceColors(
    val container: Color,
    val content: Color,
    val onContainerVariant: Color,
    val outline: Color,
)

enum class SurfaceLevel {
    Lowest,
    Low,
    Base,
    High,
    Highest,
    ;

    companion object {

        val containers: List<SurfaceLevel> = listOf(Low, Base, High, Highest)
    }
}

fun SurfaceLevel.colors(scheme: ColorScheme): SurfaceColors = when (this) {
    SurfaceLevel.Lowest -> SurfaceColors(
        container = scheme.surfaceContainerLowest,
        content = scheme.onSurface,
        onContainerVariant = scheme.onSurfaceVariant,
        outline = scheme.outlineVariant,
    )

    SurfaceLevel.Low -> SurfaceColors(
        container = scheme.surfaceContainerLow,
        content = scheme.onSurface,
        onContainerVariant = scheme.onSurfaceVariant,
        outline = scheme.outlineVariant,
    )

    SurfaceLevel.Base -> SurfaceColors(
        container = scheme.surfaceContainer,
        content = scheme.onSurface,
        onContainerVariant = scheme.onSurfaceVariant,
        outline = scheme.outlineVariant,
    )

    SurfaceLevel.High -> SurfaceColors(
        container = scheme.surfaceContainerHigh,
        content = scheme.onSurface,
        onContainerVariant = scheme.onSurfaceVariant,
        outline = scheme.outline,
    )

    SurfaceLevel.Highest -> SurfaceColors(
        container = scheme.surfaceContainerHighest,
        content = scheme.onSurface,
        onContainerVariant = scheme.onSurfaceVariant,
        outline = scheme.outline,
    )
}

@Composable
@ReadOnlyComposable
fun surfaceContainer(level: SurfaceLevel): Color = level.colors(androidx.compose.material3.MaterialTheme.colorScheme).container

@Composable
@ReadOnlyComposable
fun expressiveSurface(level: SurfaceLevel = SurfaceLevel.Base): Color = surfaceContainer(level)
