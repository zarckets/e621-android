package com.e621.net.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DTextParserTest {

    @Test
    fun `sections and quotes render inline in document order`() {
        val parsed = DTextParser.parse(
            "A[section=Title]body[/section]B[quote=name]hi[/quote]C"
        )
        val segments = parsed.segments
        assertEquals(5, segments.size)
        assertEquals("A", (segments[0] as DTextParser.Segment.Plain).text)
        val section = segments[1] as DTextParser.Segment.Section
        assertEquals("Title", section.block.title)
        assertEquals("body", section.block.body)
        assertEquals("B", (segments[2] as DTextParser.Segment.Plain).text)
        val quote = segments[3] as DTextParser.Segment.Quote
        assertEquals("name", quote.block.author)
        assertEquals("hi", quote.block.body)
        assertEquals("C", (segments[4] as DTextParser.Segment.Plain).text)
    }

    @Test
    fun `expanded flag and untitled sections parse`() {
        val parsed = DTextParser.parse("[section,expanded=]content[/section]")
        val section = parsed.segments.single() as DTextParser.Segment.Section
        assertTrue(section.block.initiallyExpanded)
        assertEquals("Section", section.block.title)
        assertEquals("content", section.block.body)
    }

    @Test
    fun `quote without author has null name`() {
        val parsed = DTextParser.parse("[quote]just text[/quote]")
        val quote = parsed.segments.single() as DTextParser.Segment.Quote
        assertNull(quote.block.author)
        assertEquals("just text", quote.block.body)
    }

    @Test
    fun `inline formatting tags map to styled segments`() {
        val parsed = DTextParser.parse("[b]bold[/b]{{red_fox}}[i]it[/i]")
        val segments = parsed.segments
        assertEquals(3, segments.size)
        assertEquals("bold", (segments[0] as DTextParser.Segment.Bold).text)
        val tag = segments[1] as DTextParser.Segment.Tag
        assertEquals("red_fox", tag.query)
        assertEquals(tag.query, tag.label)
        assertEquals("it", (segments[2] as DTextParser.Segment.Italic).text)
    }

    @Test
    fun `tag alias label wins when provided`() {
        val parsed = DTextParser.parse("{{canine|Dogs}}")
        val tag = parsed.segments.single() as DTextParser.Segment.Tag
        assertEquals("canine", tag.query)
        assertEquals("Dogs", tag.label)
    }

    @Test
    fun `code bodies are preserved verbatim`() {
        val parsed = DTextParser.parse("[code][b]not bold[/b] {{tag}}[/code]")
        val code = parsed.segments.single() as DTextParser.Segment.Code
        assertEquals("[b]not bold[/b] {{tag}}", code.text)
    }

    @Test
    fun `formatting bodies decode entities exactly once`() {
        val parsed = DTextParser.parse("[b]A &amp; B[/b]")
        assertEquals("A & B", (parsed.segments.single() as DTextParser.Segment.Bold).text)
    }

    @Test
    fun `bare urls drop trailing sentence punctuation`() {
        val parsed = DTextParser.parse("see https://example.com.")
        val link = parsed.segments.filterIsInstance<DTextParser.Segment.Link>().single()
        assertEquals("https://example.com", link.url)
        assertTrue(parsed.segments.any { it is DTextParser.Segment.Plain && it.text == "." })
    }

    @Test
    fun `headings and bullets append a newline`() {
        val parsed = DTextParser.parse("h2. Title\n* item")
        val kinds = parsed.segments.map { it::class }
        assertTrue(kinds.contains(DTextParser.Segment.Heading::class))
        assertTrue(kinds.contains(DTextParser.Segment.Bullet::class))
        assertEquals(2, parsed.segments.count { it is DTextParser.Segment.Newline })
    }
}
