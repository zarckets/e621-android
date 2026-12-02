package com.e621.net.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class E6ElevationTest {

    @Test
    fun `levels map onto the documented container roles`() {
        val scheme = lightColorScheme()
        assertEquals(scheme.surfaceContainerLowest, SurfaceLevel.Lowest.colors(scheme).container)
        assertEquals(scheme.surfaceContainerLow, SurfaceLevel.Low.colors(scheme).container)
        assertEquals(scheme.surfaceContainer, SurfaceLevel.Base.colors(scheme).container)
        assertEquals(scheme.surfaceContainerHigh, SurfaceLevel.High.colors(scheme).container)
        assertEquals(scheme.surfaceContainerHighest, SurfaceLevel.Highest.colors(scheme).container)
    }

    @Test
    fun `dark levels stay monotonic`() {
        val scheme = darkColorScheme()
        val containers = SurfaceLevel.containers.map { it.colors(scheme).container }
        assertEquals(containers.size, containers.distinct().size)
    }

    @Test
    fun `higher levels use the stronger outline`() {
        val scheme = lightColorScheme()
        assertEquals(scheme.outlineVariant, SurfaceLevel.Base.colors(scheme).outline)
        assertEquals(scheme.outline, SurfaceLevel.Highest.colors(scheme).outline)
        assertNotEquals(
            SurfaceLevel.Base.colors(scheme).outline,
            SurfaceLevel.Highest.colors(scheme).outline
        )
    }

    @Test
    fun `containers list excludes the flat planes`() {
        assertEquals(4, SurfaceLevel.containers.size)
        assertEquals(
            listOf(SurfaceLevel.Low, SurfaceLevel.Base, SurfaceLevel.High, SurfaceLevel.Highest),
            SurfaceLevel.containers
        )
    }
}
