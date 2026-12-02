package com.e621.net.data.api

import android.os.SystemClock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RateLimiter @Inject constructor() {

    private var clock: () -> Long = { SystemClock.elapsedRealtime() }
    private var sleeper: (Long) -> Unit = { millis -> Thread.sleep(millis) }

    private var nextSlotAt = 0L

    fun acquire() {
        val waitMs = reserve()
        if (waitMs > 0L) sleeper(waitMs)
    }

    fun reserve(): Long = synchronized(this) {
        val now = clock()
        val scheduled = if (nextSlotAt > now) nextSlotAt else now
        val wait = (scheduled - now).coerceAtLeast(0L)
        nextSlotAt = scheduled + MIN_INTERVAL_MS
        wait
    }

    companion object {

        const val MIN_INTERVAL_MS = 500L

        internal fun forTesting(clock: () -> Long, sleeper: (Long) -> Unit = {}): RateLimiter =
            RateLimiter().apply {
                this.clock = clock
                this.sleeper = sleeper
            }
    }
}
