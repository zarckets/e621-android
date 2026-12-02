package com.e621.net.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DtoMappersTest {

    @Test
    fun `administrative directives are never shown as the artist`() {

        assertEquals("suirano", displayArtistOf(listOf("conditional_dnp", "suirano")))
        assertEquals("some_artist", displayArtistOf(listOf("sound_warning", "some_artist")))
        assertEquals("some_artist", displayArtistOf(listOf("avoid_posting", "some_artist")))
        assertEquals("some_artist", displayArtistOf(listOf("epilepsy_warning", "some_artist")))
    }

    @Test
    fun `a post that only carries directives has no artist`() {
        assertNull(displayArtistOf(listOf("conditional_dnp")))
        assertNull(displayArtistOf(listOf("conditional_dnp", "sound_warning")))
        assertNull(displayArtistOf(listOf("unknown_artist", "anonymous_artist")))
        assertNull(displayArtistOf(emptyList()))
    }

    @Test
    fun `the first real artist in category order wins`() {
        assertEquals("first_artist", displayArtistOf(listOf("first_artist", "second_artist")))
        assertEquals("second_artist", displayArtistOf(listOf("conditional_dnp", "second_artist")))
    }

    @Test
    fun `matching is case-insensitive because tags arrive lowercased but imports may not`() {
        assertNull(displayArtistOf(listOf("Conditional_DNP")))
        assertEquals("real", displayArtistOf(listOf("SOUND_WARNING", "real")))
    }
}
