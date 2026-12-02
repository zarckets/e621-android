package com.e621.net.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RateLimiterTest {

    private class FakeClock {
        var now = 0L
        fun advance(millis: Long) {
            now += millis
        }
    }

    private fun limiter(clock: FakeClock) = RateLimiter.forTesting(clock = { clock.now })

    @Test
    fun `the first request goes out immediately`() {
        val clock = FakeClock()
        assertEquals(0L, limiter(clock).reserve())
    }

    @Test
    fun `back to back requests are spaced by the 500ms floor`() {
        val clock = FakeClock()
        val rateLimiter = limiter(clock)

        assertEquals(0L, rateLimiter.reserve())
        assertEquals(500L, rateLimiter.reserve())
        assertEquals(1_000L, rateLimiter.reserve())
        assertEquals(1_500L, rateLimiter.reserve())
    }

    @Test
    fun `slots are reserved, not merely delayed`() {

        val clock = FakeClock()
        val rateLimiter = limiter(clock)
        val waits = (1..3).map { rateLimiter.reserve() }
        assertEquals(listOf(0L, 500L, 1_000L), waits)
    }

    @Test
    fun `a slow caller does not hold back the next request`() {
        val clock = FakeClock()
        val rateLimiter = limiter(clock)

        assertEquals(0L, rateLimiter.reserve())

        clock.advance(2_000)
        assertEquals(0L, rateLimiter.reserve())
    }

    @Test
    fun `a partially elapsed interval only waits out the remainder`() {
        val clock = FakeClock()
        val rateLimiter = limiter(clock)

        assertEquals(0L, rateLimiter.reserve())
        clock.advance(200)
        assertEquals(300L, rateLimiter.reserve())
    }

    @Test
    fun `concurrent threads receive distinct, ordered slots`() {
        val clock = FakeClock()
        val rateLimiter = limiter(clock)
        val slots = java.util.concurrent.ConcurrentLinkedQueue<Long>()

        val threads = (1..8).map {
            Thread { slots.add(rateLimiter.reserve()) }.apply { start() }
        }
        threads.forEach { it.join() }

        val sorted = slots.toList().sorted()
        assertEquals(8, sorted.size)

        assertEquals(sorted.distinct().size, sorted.size)
        sorted.zipWithNext { earlier, later ->
            assertTrue("gap ${later - earlier} below the floor", later - earlier >= 500L)
        }
    }

    @Test
    fun `the floor matches e621's two requests per second rule`() {
        assertEquals(500L, RateLimiter.MIN_INTERVAL_MS)
    }
}
