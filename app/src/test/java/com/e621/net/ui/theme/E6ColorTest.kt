package com.e621.net.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class E6ColorTest {

    @Test
    fun `light scheme exposes the full surface container ramp`() {
        val scheme = E6LightColorScheme
        assertEquals(scheme.surface, scheme.background)
        assertNotEquals(scheme.surfaceContainerLowest, scheme.surfaceContainerLow)
        assertNotEquals(scheme.surfaceContainerLow, scheme.surfaceContainer)
        assertNotEquals(scheme.surfaceContainer, scheme.surfaceContainerHigh)
        assertNotEquals(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)
    }

    @Test
    fun `dark scheme exposes the full surface container ramp`() {
        val scheme = E6DarkColorScheme
        assertEquals(scheme.surface, scheme.background)
        assertNotEquals(scheme.surfaceContainerLowest, scheme.surfaceContainerLow)
        assertNotEquals(scheme.surfaceContainerLow, scheme.surfaceContainer)
        assertNotEquals(scheme.surfaceContainer, scheme.surfaceContainerHigh)
        assertNotEquals(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest)
    }

    @Test
    fun `light container ramp gets lighter with elevation`() {
        val scheme = E6LightColorScheme
        assertTrue(luminance(scheme.surfaceContainerLowest) > luminance(scheme.surfaceContainerLow))
        assertTrue(luminance(scheme.surfaceContainerLow) > luminance(scheme.surfaceContainer))
        assertTrue(luminance(scheme.surfaceContainer) > luminance(scheme.surfaceContainerHigh))
        assertTrue(luminance(scheme.surfaceContainerHigh) > luminance(scheme.surfaceContainerHighest))
    }

    @Test
    fun `dark container ramp gets lighter with elevation`() {
        val scheme = E6DarkColorScheme
        assertTrue(luminance(scheme.surfaceContainerLowest) < luminance(scheme.surfaceContainerLow))
        assertTrue(luminance(scheme.surfaceContainerLow) < luminance(scheme.surfaceContainer))
        assertTrue(luminance(scheme.surfaceContainer) < luminance(scheme.surfaceContainerHigh))
        assertTrue(luminance(scheme.surfaceContainerHigh) < luminance(scheme.surfaceContainerHighest))
    }

    @Test
    fun `primary pairs clear 4_5 to 1 contrast in both schemes`() {
        listOf(E6LightColorScheme, E6DarkColorScheme).forEach { scheme ->
            assertTrue(
                "primary/onPrimary ${contrast(scheme.primary, scheme.onPrimary)}",
                contrast(scheme.primary, scheme.onPrimary) >= 4.5f
            )
            assertTrue(
                "surface/onSurface ${contrast(scheme.surface, scheme.onSurface)}",
                contrast(scheme.surface, scheme.onSurface) >= 4.5f
            )
            assertTrue(
                "surfaceContainer/onSurface ${contrast(scheme.surfaceContainer, scheme.onSurface)}",
                contrast(scheme.surfaceContainer, scheme.onSurface) >= 4.5f
            )
        }
    }

    @Test
    fun `error pairs clear 4_5 to 1 contrast in both schemes`() {
        listOf(E6LightColorScheme, E6DarkColorScheme).forEach { scheme ->
            assertTrue(contrast(scheme.error, scheme.onError) >= 4.5f)
        }
    }

    @Test
    fun `rating colors stay distinguishable from the page surface`() {
        listOf(LightExtendedColors, DarkExtendedColors).forEach { colors ->
            listOf(
                colors.ratingSafe,
                colors.ratingQuestionable,
                colors.ratingExplicit
            ).forEach { rating ->
                assertNotEquals(rating, colors.shimmerBase)
            }
            assertNotEquals(colors.ratingSafe, colors.ratingQuestionable)
            assertNotEquals(colors.ratingQuestionable, colors.ratingExplicit)
            assertNotEquals(colors.ratingSafe, colors.ratingExplicit)
        }
    }

    @Test
    fun `tag category colors are all distinct`() {
        listOf(LightExtendedColors, DarkExtendedColors).forEach { colors ->
            val all = listOf(
                colors.tagArtist,
                colors.tagCharacter,
                colors.tagCopyright,
                colors.tagSpecies,
                colors.tagGeneral,
                colors.tagMeta,
                colors.tagLore,
                colors.tagInvalid
            )
            assertEquals(all.size, all.distinct().size)
        }
    }

    private fun luminance(color: Color): Float {
        fun channel(value: Float): Float {
            val v = if (value <= 0.03928f) value / 12.92f else Math.pow(
                ((value + 0.055f) / 1.055f).toDouble(),
                2.4
            ).toFloat()
            return v
        }
        return 0.2126f * channel(color.red) +
            0.7152f * channel(color.green) +
            0.0722f * channel(color.blue)
    }

    private fun contrast(foreground: Color, background: Color): Float {
        val lighter = maxOf(luminance(foreground), luminance(background))
        val darker = minOf(luminance(foreground), luminance(background))
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
