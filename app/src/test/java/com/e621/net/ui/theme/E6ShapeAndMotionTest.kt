package com.e621.net.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class E6ShapeTest {

    @Test
    fun `radius scale matches the material expressive shape tokens`() {
        assertEquals(4.dp, RadiusExtraSmall)
        assertEquals(8.dp, RadiusSmall)
        assertEquals(12.dp, RadiusMedium)
        assertEquals(16.dp, RadiusLarge)
        assertEquals(20.dp, RadiusLargeIncreased)
        assertEquals(28.dp, RadiusExtraLarge)
        assertEquals(32.dp, RadiusExtraLargeIncreased)
        assertEquals(48.dp, RadiusExtraExtraLarge)
    }

    @Test
    fun `radius scale is strictly increasing`() {
        val scale = listOf(
            RadiusExtraSmall,
            RadiusSmall,
            RadiusMedium,
            RadiusLarge,
            RadiusLargeIncreased,
            RadiusExtraLarge,
            RadiusExtraLargeIncreased,
            RadiusExtraExtraLarge
        )
        scale.zipWithNext { smaller, larger ->
            assertTrue("$smaller !< $larger", smaller < larger)
        }
    }

    @Test
    fun `material shapes slot receives the expressive scale`() {
        assertEquals(CornerSize(RadiusSmall), E6MaterialShapes.small.topStart)
        assertEquals(CornerSize(RadiusMedium), E6MaterialShapes.medium.topStart)
        assertEquals(CornerSize(RadiusLarge), E6MaterialShapes.large.topStart)
        assertEquals(CornerSize(RadiusExtraLarge), E6MaterialShapes.extraLarge.topStart)
    }

    @Test
    fun `hero container uses the 32dp expressive radius`() {
        assertEquals(CornerSize(32.dp), E6ShapesDefaults.hero.topStart)
        assertNotEquals(E6ShapesDefaults.hero.topStart, E6ShapesDefaults.hero.topEnd)
        assertEquals(CornerSize(48.dp), E6ShapesDefaults.hero.bottomEnd)
    }

    @Test
    fun `sheet only rounds its top corners`() {
        assertEquals(CornerSize(28.dp), E6ShapesDefaults.sheet.topStart)
        assertEquals(CornerSize(0.dp), E6ShapesDefaults.sheet.bottomStart)
        assertEquals(CornerSize(0.dp), E6ShapesDefaults.sheet.bottomEnd)
    }
}

class E6MotionTest {

    @Test
    fun `spatial springs match the expressive motion tokens`() {
        val motion = E6MotionDefaults
        assertSpring(motion.spatialDefault, damping = 0.8f, stiffness = 380f)
        assertSpring(motion.spatialFast, damping = 0.6f, stiffness = 800f)
        assertSpring(motion.spatialSlow, damping = 0.8f, stiffness = 200f)
    }

    @Test
    fun `effects springs match the expressive motion tokens`() {
        val motion = E6MotionDefaults
        assertSpring(motion.effectsDefault, damping = 1.0f, stiffness = 1600f)
        assertSpring(motion.effectsFast, damping = 1.0f, stiffness = 3800f)
        assertSpring(motion.effectsSlow, damping = 1.0f, stiffness = 800f)
    }

    @Test
    fun `press spring is bouncy`() {
        val spec = E6MotionDefaults.pressBouncy
        assertTrue(spec is SpringSpec<*>)
        val spring = spec as SpringSpec<*>
        assertEquals(Spring.DampingRatioMediumBouncy, spring.dampingRatio, 0.001f)
        assertEquals(Spring.StiffnessMediumLow, spring.stiffness, 0.001f)
    }

    @Test
    fun `generic builders produce matching specs`() {
        assertSpring(
            E6MotionDefaults.press<Int>(),
            Spring.DampingRatioMediumBouncy,
            Spring.StiffnessMediumLow
        )
        assertSpring(E6MotionDefaults.spatial<Int>(), damping = 0.8f, stiffness = 380f)
    }

    private fun assertSpring(
        spec: Any,
        damping: Float,
        stiffness: Float,
        tolerance: Float = 0.001f
    ) {
        assertTrue("expected a spring spec, got $spec", spec is SpringSpec<*>)
        val spring = spec as SpringSpec<*>
        assertEquals(damping, spring.dampingRatio, tolerance)
        assertEquals(stiffness, spring.stiffness, tolerance)
    }
}
