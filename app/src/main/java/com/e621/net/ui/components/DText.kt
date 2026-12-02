package com.e621.net.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withAnnotation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.e621.net.ui.theme.LocalE6Colors
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.LocalE6Shapes
import com.e621.net.ui.theme.RadiusLarge
import com.e621.net.ui.theme.RadiusMedium
import com.e621.net.ui.theme.RadiusSmall
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.SurfaceLevel
import com.e621.net.ui.theme.colors
import com.e621.net.ui.theme.currentHaptics
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.eyebrow
import com.e621.net.ui.theme.monoCode

object DTextParser {

    const val TAG_ANNOTATION = "tag"

    const val SPOILER_MASK = "█"

    private val ALL_MARKUP = Regex(
        "\\[code\\]([\\s\\S]*?)\\[/code]" +
            "|\\[spoiler\\]([\\s\\S]*?)\\[/spoiler]" +
            "|\\[url=([^\\]]+)\\]([\\s\\S]*?)\\[/url]" +
            "|(?<![\"'])(https?://[^\\s<>\\[\"]+)" +
            "|\\{\\{([^}|]+?)(?:\\|([^}]+?))?\\}\\}" +
            "|(?m)^h([1-6])\\.\\s+(.+)$" +
            "|(?m)^\\*\\s+(.+)$" +
            "|\\[section(,expanded)?=([^\\]]*)\\]([\\s\\S]*?)\\[/section]" +
            "|\\[quote(?:=([^\\]]*))?\\]([\\s\\S]*?)\\[/quote]" +
            "|\\[(b|i|u|s)\\]([\\s\\S]*?)\\[/\\16]"
    )

    private val stripRemainderRegex = Regex(
        "\\[/?(?:b|i|u|s|code|spoiler|quote|section|url|sub|sup|h[1-6])\\b[^\\]]*]",
        RegexOption.IGNORE_CASE
    )
    private val entityRegex = Regex("""&(gt|lt|amp|quot|apos);""")

    data class SectionBlock(
        val title: String,
        val body: String,
        val initiallyExpanded: Boolean
    )

    data class QuoteBlock(
        val author: String? = null,
        val body: String
    )

    sealed class Segment {
        data class Plain(val text: String) : Segment()
        data class Tag(val query: String, val label: String) : Segment()
        data class Bold(val text: String) : Segment()
        data class Italic(val text: String) : Segment()
        data class Underline(val text: String) : Segment()
        data class Strike(val text: String) : Segment()
        data class Heading(val text: String, val level: Int) : Segment()
        data class Bullet(val text: String) : Segment()
        data class Code(val text: String) : Segment()
        data class Spoiler(val text: String) : Segment()
        data class Link(val label: String, val url: String) : Segment()
        data class Newline(val count: Int) : Segment()
        data class Section(val block: SectionBlock) : Segment()
        data class Quote(val block: QuoteBlock) : Segment()
    }

    data class ParsedDText(val segments: List<Segment>)

    fun stripRemainder(text: String): String =
        decodeEntities(text.replace(stripRemainderRegex, ""))

    private fun decodeEntities(text: String): String = text.replace(entityRegex) { match ->
        when (match.value) {
            "&gt;" -> ">"
            "&lt;" -> "<"
            "&amp;" -> "&"
            "&quot;" -> "\""
            "&apos;" -> "'"
            else -> match.value
        }
    }

    fun parse(text: String): ParsedDText {
        val segments = mutableListOf<Segment>()
        var cursor = 0

        fun appendPlain(raw: String) {
            if (raw.isEmpty()) return
            segments.addAll(plainToSegments(raw))
        }

        for (match in ALL_MARKUP.findAll(text)) {
            appendPlain(text.substring(cursor, match.range.first))
            val captured = match.groups
            val g = match.groupValues
            when {
                captured[1] != null -> segments.add(Segment.Code(g[1]))
                captured[2] != null -> segments.add(Segment.Spoiler(g[2]))
                captured[3] != null -> emitLink(segments, g[4], g[3])
                captured[5] != null -> {

                    val raw = g[5]
                    val trimmed = raw.trimEnd { it in ".,;:!?)]}\"'" }
                    if (trimmed.isEmpty()) {
                        appendPlain(raw)
                    } else {
                        segments.add(Segment.Link(trimmed, trimmed))
                        if (trimmed.length < raw.length) appendPlain(raw.substring(trimmed.length))
                    }
                }

                captured[6] != null -> {
                    val query = g[6].trim()
                    segments.add(Segment.Tag(query, stripRemainder(g[7]).trim().ifEmpty { query }))
                }

                captured[8] != null -> {
                    segments.add(Segment.Heading(stripRemainder(g[9]), g[8].toIntOrNull() ?: 1))
                    segments.add(Segment.Newline(1))
                }

                captured[10] != null -> {
                    segments.add(Segment.Bullet(stripRemainder(g[10])))
                    segments.add(Segment.Newline(1))
                }

                captured[13] != null -> segments.add(
                    Segment.Section(
                        SectionBlock(
                            title = stripRemainder(g[12].trim()).ifEmpty { "Section" },
                            body = g[13],
                            initiallyExpanded = captured[11] != null
                        )
                    )
                )

                captured[15] != null -> segments.add(
                    Segment.Quote(
                        QuoteBlock(
                            author = captured[14]?.value?.trim()?.takeIf(String::isNotBlank),
                            body = stripRemainder(g[15].trim())
                        )
                    )
                )

                captured[16] != null -> {
                    val body = stripRemainder(g[17])
                    when (g[16]) {
                        "b" -> segments.add(Segment.Bold(body))
                        "i" -> segments.add(Segment.Italic(body))
                        "u" -> segments.add(Segment.Underline(body))
                        else -> segments.add(Segment.Strike(body))
                    }
                }
            }
            cursor = match.range.last + 1
        }
        appendPlain(text.substring(cursor))

        return ParsedDText(coalescePlains(segments))
    }

    private fun emitLink(segments: MutableList<Segment>, label: String, url: String) {
        val safeLabel = stripRemainder(label.trim()).ifEmpty { url }
        if (isSafeExternalUrl(url)) {
            segments.add(Segment.Link(safeLabel, url))
        } else {
            segments.add(Segment.Plain(safeLabel))
        }
    }

    private fun coalescePlains(input: List<Segment>): List<Segment> {
        if (input.size < 2) return input
        val output = mutableListOf<Segment>()
        val pending = StringBuilder()
        fun flush() {
            if (pending.isNotEmpty()) {
                output.add(Segment.Plain(pending.toString()))
                pending.clear()
            }
        }
        for (segment in input) {
            if (segment is Segment.Plain) {
                pending.append(segment.text)
            } else {
                flush()
                output.add(segment)
            }
        }
        flush()
        return output
    }

    private fun plainToSegments(text: String): List<Segment> {
        val cleaned = stripRemainder(text)
        return if (cleaned.isEmpty()) emptyList() else listOf(Segment.Plain(cleaned))
    }

    private fun isSafeExternalUrl(url: String): Boolean =
        runCatching { Uri.parse(url).scheme?.lowercase() in setOf("http", "https") }
            .getOrDefault(false)
}

fun spoilerMask(text: String): String =
    DTextParser.SPOILER_MASK.repeat(text.trim().length.coerceIn(4, 24))

@Composable
fun DTextBody(
    text: String,
    modifier: Modifier = Modifier,
    onTagClick: (String) -> Unit = {}
) {
    if (text.isBlank()) return

    val parsed = remember(text) { DTextParser.parse(text) }
    val context = LocalContext.current

    val openUrl: (String) -> Unit = { url ->
        val uri = runCatching { Uri.parse(url) }.getOrNull()
        if (uri?.scheme?.lowercase() in setOf("http", "https")) {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, uri)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                context.startActivity(intent)
            }.onFailure {
                android.widget.Toast.makeText(
                    context,
                    "No app can open this link",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Column(modifier = modifier) {
        DTextRenderSegments(
            segments = parsed.segments,
            onTagClick = onTagClick,
            onUrlClick = openUrl
        )
    }
}

@Composable
private fun DTextRenderSegments(
    segments: List<DTextParser.Segment>,
    onTagClick: (String) -> Unit,
    onUrlClick: (String) -> Unit
) {
    var index = 0
    while (index < segments.size) {
        when (val segment = segments[index]) {
            is DTextParser.Segment.Newline -> {
                Spacer(modifier = Modifier.height(Space.xs))
                index++
            }

            is DTextParser.Segment.Heading -> {
                HeadingBlock(text = segment.text)
                index++
            }

            is DTextParser.Segment.Bullet -> {
                BulletBlock(text = segment.text)
                index++
            }

            is DTextParser.Segment.Code -> {
                CodeBlock(text = segment.text)
                index++
            }

            is DTextParser.Segment.Spoiler -> {
                SpoilerBlock(text = segment.text)
                index++
            }

            is DTextParser.Segment.Link -> {
                LinkBlock(label = segment.label, onClick = { onUrlClick(segment.url) })
                index++
            }

            is DTextParser.Segment.Section -> {
                Spacer(modifier = Modifier.height(Space.sm))
                SectionBlock(section = segment.block, onTagClick = onTagClick)
                index++
            }

            is DTextParser.Segment.Quote -> {
                Spacer(modifier = Modifier.height(Space.sm))
                QuoteBlockCard(quote = segment.block, onTagClick = onTagClick)
                index++
            }

            else -> {
                val inlineGroup = mutableListOf<DTextParser.Segment>()
                while (index < segments.size) {
                    val current = segments[index]
                    if (current is DTextParser.Segment.Plain ||
                        current is DTextParser.Segment.Tag ||
                        current is DTextParser.Segment.Bold ||
                        current is DTextParser.Segment.Italic ||
                        current is DTextParser.Segment.Underline ||
                        current is DTextParser.Segment.Strike
                    ) {
                        inlineGroup.add(current)
                        index++
                    } else {
                        break
                    }
                }
                if (inlineGroup.isNotEmpty()) {
                    DTextInlineText(group = inlineGroup, onTagClick = onTagClick)
                }
            }
        }
    }
}

@Composable
private fun HeadingBlock(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(LocalE6Colors.current.linkContent)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = Space.sm)
        )
    }
}

@Composable
private fun BulletBlock(text: String) {
    Row {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = Space.sm)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SpoilerBlock(text: String) {
    var revealed by remember(text) { mutableStateOf(false) }
    val motion = LocalE6Motion.current
    val colors = LocalE6Colors.current
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.98f)

    val background by animateColorAsState(
        targetValue = if (revealed) colors.spoilerRevealed else Color.Transparent,
        animationSpec = motion.effects<Color>(),
        label = "spoilerBackground"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusSmall))
            .background(background)
            .expressiveClickable(pressState) {
                haptics.tick()
                revealed = !revealed
            }
            .padding(horizontal = Space.sm, vertical = Space.xs)
    ) {
        AnimatedContent(
            targetState = revealed,
            transitionSpec = {
                if (targetState) {
                    (fadeIn(motion.phaseFade) + scaleIn(motion.pressBouncy, initialScale = 0.96f)) togetherWith
                        (fadeOut(motion.phaseFadeOut) + scaleOut(motion.pressBouncy, targetScale = 0.96f))
                } else {
                    (fadeIn(motion.phaseFade) + scaleIn(motion.pressBouncy, initialScale = 1.04f)) togetherWith
                        (fadeOut(motion.phaseFadeOut) + scaleOut(motion.pressBouncy, targetScale = 1.04f))
                }
            },
            label = "spoilerReveal"
        ) { isRevealed ->
            Text(
                text = if (isRevealed) text else spoilerMask(text),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isRevealed) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    colors.spoilerBlock
                }
            )
        }
    }
}

@Composable
private fun CodeBlock(text: String) {
    val colors = LocalE6Colors.current
    val haptics = currentHaptics
    val context = LocalContext.current
    val pressState = rememberPressScaleState(pressedScale = 0.99f)
    val lineCount = remember(text) { text.count { it == '\n' } + 1 }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusMedium))
            .background(colors.codeBlockBackground)
            .expressiveClickable(pressState) {
                haptics.hold()
                runCatching {
                    val clipboard = context
                        .getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                        as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("code", text))
                    android.widget.Toast.makeText(
                        context,
                        "Code copied",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .padding(Space.md)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy code",
                tint = colors.codeBlockText.copy(alpha = 0.55f),
                modifier = Modifier
                    .padding(end = Space.xs)
                    .size(14.dp)
            )
            Text(
                text = if (lineCount > 1) "$lineCount lines" else "code",
                style = MaterialTheme.typography.badge,
                color = colors.codeBlockText.copy(alpha = 0.55f)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.monoCode,
            color = colors.codeBlockText,
            modifier = Modifier
                .padding(top = Space.xs)
                .horizontalScroll(rememberScrollState())
        )
    }
}

@Composable
private fun LinkBlock(label: String, onClick: () -> Unit) {
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.98f)
    Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium.copy(
            color = LocalE6Colors.current.linkContent,
            textDecoration = TextDecoration.Underline
        ),
        modifier = Modifier
            .pressScale(pressState)
            .expressiveClickable(pressState) {
                haptics.tick()
                onClick()
            }
    )
}

@Composable
private fun SectionBlock(
    section: DTextParser.SectionBlock,
    onTagClick: (String) -> Unit
) {
    var expanded by remember(section.title, section.body) {
        mutableStateOf(section.initiallyExpanded)
    }
    val motion = LocalE6Motion.current
    val haptics = currentHaptics
    val shapes = LocalE6Shapes.current
    val container = SurfaceLevel.Low.colors(MaterialTheme.colorScheme).container
    val pressState = rememberPressScaleState(pressedScale = 0.985f)
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = motion.spatial<Float>(),
        label = "sectionChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shapes.bentoSecondary)
            .background(container)
            .expressiveClickable(pressState) {
                haptics.detent()
                expanded = !expanded
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.md, vertical = Space.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse section" else "Expand section",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = Space.sm)
                    .size(20.dp)
                    .rotate(rotation)
            )
        }

        AnimatedVisibility(
            visible = expanded && section.body.isNotEmpty(),
            enter = expandVertically(motion.spatial<IntSize>()) + fadeIn(motion.phaseFade),
            exit = shrinkVertically(motion.spatial<IntSize>()) + fadeOut(motion.phaseFadeOut)
        ) {
            DTextBody(
                text = section.body,
                modifier = Modifier.padding(
                    start = Space.md,
                    end = Space.md,
                    bottom = Space.md
                ),
                onTagClick = onTagClick
            )
        }
    }
}

@Composable
fun QuoteBlockCard(
    quote: DTextParser.QuoteBlock,
    onTagClick: (String) -> Unit = {}
) {
    val colors = LocalE6Colors.current
    val container = SurfaceLevel.Base.colors(MaterialTheme.colorScheme).container
    val haptics = currentHaptics
    val pressState = rememberPressScaleState(pressedScale = 0.99f)

    Row(

        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(RadiusLarge))
            .background(container)
            .expressiveClickable(pressState) { haptics.tick() }
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(RadiusLarge))
                .background(colors.quoteBar)
        )
        Column(modifier = Modifier.padding(Space.md)) {
            quote.author?.let { author ->
                Text(
                    text = author.uppercase(),
                    style = MaterialTheme.typography.eyebrow,
                    color = colors.quoteBar
                )
                Spacer(modifier = Modifier.height(Space.xs))
            }
            Text(
                text = quote.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
@Composable
private fun DTextInlineText(
    group: List<DTextParser.Segment>,
    onTagClick: (String) -> Unit
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val linkColor = LocalE6Colors.current.linkContent

    val annotated = remember(group, linkColor) {
        buildAnnotatedString {
            group.forEach { segment ->
                when (segment) {
                    is DTextParser.Segment.Plain -> append(segment.text)

                    is DTextParser.Segment.Tag -> {
                        withAnnotation(DTextParser.TAG_ANNOTATION, segment.query) {
                            withStyle(
                                SpanStyle(
                                    color = linkColor,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append(segment.label)
                            }
                        }
                    }

                    is DTextParser.Segment.Bold ->
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(segment.text) }

                    is DTextParser.Segment.Italic ->
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(segment.text) }

                    is DTextParser.Segment.Underline ->
                        withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { append(segment.text) }

                    is DTextParser.Segment.Strike ->
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append(segment.text) }

                    else -> Unit
                }
            }
        }
    }

    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
        onTextLayout = { layoutResult = it },
        modifier = Modifier.pointerInput(annotated) {
            detectTapGestures { position ->
                val offset = layoutResult?.getOffsetForPosition(position) ?: return@detectTapGestures
                annotated.getStringAnnotations(DTextParser.TAG_ANNOTATION, offset, offset)
                    .firstOrNull()
                    ?.let { onTagClick(it.item) }
            }
        }
    )
}
