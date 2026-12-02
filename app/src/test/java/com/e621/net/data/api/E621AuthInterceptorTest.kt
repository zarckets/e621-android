package com.e621.net.data.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class E621AuthInterceptorTest {
    @Test
    fun `user agent removes header control characters`() {
        assertEquals("customagent", sanitizeUserAgent("custom\r\nagent"))
    }

    @Test
    fun `user agent is bounded`() {
        assertTrue(sanitizeUserAgent("a".repeat(500)).length <= 160)
    }

    @Test
    fun `credit suffix survives a long user agent`() {

        val agent = withCreditSuffix("a".repeat(500), "someone")
        assertTrue(agent.length <= 160)
        assertTrue(agent.endsWith(" (by someone on e621)"))
    }
}
