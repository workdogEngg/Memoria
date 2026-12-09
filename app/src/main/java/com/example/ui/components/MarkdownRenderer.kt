package com.example.ui.components

import com.example.ui.theme.LocalFlashDarkTheme

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.util.CardMediaHelper
import com.example.util.LinkPreviewMetadata

private val NUMBERED_LIST_REGEX = Regex("^(\\d+\\.)\\s+(.*)$")
private val TABLE_SEPARATOR_REGEX = Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$")
private val STANDALONE_IMAGE_REGEX = Regex("""^!\[(.*?)]\(([^)\s]+)\)$""")
private val STANDALONE_LINK_REGEX = Regex("""^\[([^\]]+)]\(([^)\s]+)\)$""")
private val STANDALONE_BARE_URL_REGEX = Regex("""^https?://\S+$""", RegexOption.IGNORE_CASE)
private val BARE_URL_TOKEN_REGEX = Regex("""https?://[^\s)\]>]+""", RegexOption.IGNORE_CASE)

private sealed class MarkdownBlock {
    data object Blank : MarkdownBlock()
    data object Divider : MarkdownBlock()
    data class Heading(val level: Int, val text: String) : MarkdownBlock()
    data class BlockQuote(val text: String) : MarkdownBlock()
    data class Bullet(val indentLevel: Int, val text: String) : MarkdownBlock()
    data class Numbered(val indentLevel: Int, val number: String, val text: String) : MarkdownBlock()
    data class Checkbox(val indentLevel: Int, val checked: Boolean, val text: String) : MarkdownBlock()
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock()
    data class Image(val alt: String, val url: String) : MarkdownBlock()
    data class LinkPreview(val label: String?, val url: String) : MarkdownBlock()
    data class Paragraph(val text: String) : MarkdownBlock()
}

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val blocks = remember(markdown) { parseMarkdownBlocks(markdown) }

    Column(modifier = modifier) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Blank -> Spacer(modifier = Modifier.height(6.dp))
                is MarkdownBlock.Divider -> {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = textColor.copy(alpha = 0.18f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                is MarkdownBlock.Heading -> HeadingText(
                    text = block.text,
                    level = block.level,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.BlockQuote -> BlockQuoteView(
                    text = block.text,
                    accentColor = accentColor,
                    textColor = textColor
                )
                is MarkdownBlock.Bullet -> BulletItem(
                    text = block.text,
                    indentLevel = block.indentLevel,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.Numbered -> NumberedItem(
                    number = block.number,
                    text = block.text,
                    indentLevel = block.indentLevel,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.Checkbox -> CheckboxItem(
                    text = block.text,
                    checked = block.checked,
                    indentLevel = block.indentLevel,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.CodeBlock -> CodeBlockView(
                    code = block.code,
                    language = block.language
                )
                is MarkdownBlock.Table -> MarkdownTableView(
                    headers = block.headers,
                    rows = block.rows,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.Image -> MarkdownImageView(
                    alt = block.alt,
                    url = block.url,
                    textColor = textColor
                )
                is MarkdownBlock.LinkPreview -> MarkdownLinkPreviewCard(
                    label = block.label,
                    url = block.url,
                    textColor = textColor,
                    accentColor = accentColor
                )
                is MarkdownBlock.Paragraph -> {
                    val styled = remember(block.text, accentColor) {
                        parseInlineMarkdown(block.text, accentColor)
                    }
                    Text(
                        text = styled,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

private fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val lines = markdown.lines()
    val blocks = mutableListOf<MarkdownBlock>()
    var index = 0

    while (index < lines.size) {
        val rawLine = lines[index]
        val trimmed = rawLine.trim()

        // Fenced code blocks ```
        if (trimmed.startsWith("```")) {
            val language = trimmed.removePrefix("```").trim()
            val codeBuilder = StringBuilder()
            index++
            while (index < lines.size && !lines[index].trim().startsWith("```")) {
                codeBuilder.append(lines[index]).append("\n")
                index++
            }
            if (index < lines.size) index++ // skip closing ```
            blocks.add(
                MarkdownBlock.CodeBlock(
                    language = language,
                    code = codeBuilder.toString().trimEnd()
                )
            )
            continue
        }

        // Markdown pipe table (header row followed by separator row)
        if (
            trimmed.contains("|") &&
            index + 1 < lines.size &&
            TABLE_SEPARATOR_REGEX.matches(lines[index + 1].trim())
        ) {
            val headers = splitTableRow(trimmed)
            index += 2
            val rows = mutableListOf<List<String>>()
            while (index < lines.size) {
                val rowTrimmed = lines[index].trim()
                if (rowTrimmed.isEmpty() || !rowTrimmed.contains("|")) break
                val cells = splitTableRow(rowTrimmed)
                val normalized = List(headers.size) { col -> cells.getOrElse(col) { "" } }
                rows.add(normalized)
                index++
            }
            if (headers.isNotEmpty()) {
                blocks.add(MarkdownBlock.Table(headers = headers, rows = rows))
                continue
            }
        }

        // Consecutive blockquote lines merged into one block
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (index < lines.size && lines[index].trim().startsWith(">")) {
                quoteLines.add(lines[index].trim().removePrefix(">").trim())
                index++
            }
            blocks.add(MarkdownBlock.BlockQuote(quoteLines.joinToString("\n")))
            continue
        }

        // Standalone Markdown image ![alt](url)
        val imageMatch = STANDALONE_IMAGE_REGEX.matchEntire(trimmed)
        if (imageMatch != null) {
            blocks.add(
                MarkdownBlock.Image(
                    alt = imageMatch.groupValues[1].trim(),
                    url = imageMatch.groupValues[2].trim()
                )
            )
            index++
            continue
        }

        // Standalone Markdown link [label](url) -> Rich Preview Card
        val linkMatch = STANDALONE_LINK_REGEX.matchEntire(trimmed)
        if (linkMatch != null) {
            val label = linkMatch.groupValues[1].trim()
            val url = linkMatch.groupValues[2].trim()
            if (url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)) {
                blocks.add(MarkdownBlock.LinkPreview(label = label, url = url))
                index++
                continue
            }
        }

        // Standalone bare URL https://... -> Rich Preview Card
        if (STANDALONE_BARE_URL_REGEX.matches(trimmed)) {
            blocks.add(MarkdownBlock.LinkPreview(label = null, url = trimmed))
            index++
            continue
        }

        val indentLevel = computeIndentLevel(rawLine)
        val numberedMatch = NUMBERED_LIST_REGEX.matchEntire(trimmed)

        when {
            trimmed.isEmpty() -> blocks.add(MarkdownBlock.Blank)
            trimmed.startsWith("#### ") -> blocks.add(MarkdownBlock.Heading(4, trimmed.removePrefix("#### ").trim()))
            trimmed.startsWith("### ") -> blocks.add(MarkdownBlock.Heading(3, trimmed.removePrefix("### ").trim()))
            trimmed.startsWith("## ") -> blocks.add(MarkdownBlock.Heading(2, trimmed.removePrefix("## ").trim()))
            trimmed.startsWith("# ") -> blocks.add(MarkdownBlock.Heading(1, trimmed.removePrefix("# ").trim()))
            trimmed.startsWith("- [x] ", ignoreCase = true) || trimmed.startsWith("* [x] ", ignoreCase = true) -> {
                blocks.add(MarkdownBlock.Checkbox(indentLevel, checked = true, text = trimmed.substring(6).trim()))
            }
            trimmed.startsWith("- [ ] ") || trimmed.startsWith("* [ ] ") -> {
                blocks.add(MarkdownBlock.Checkbox(indentLevel, checked = false, text = trimmed.substring(6).trim()))
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                val bulletText = if (trimmed.startsWith("• ")) trimmed.removePrefix("• ") else trimmed.substring(2)
                blocks.add(MarkdownBlock.Bullet(indentLevel, bulletText.trim()))
            }
            numberedMatch != null -> {
                blocks.add(
                    MarkdownBlock.Numbered(
                        indentLevel = indentLevel,
                        number = numberedMatch.groupValues[1],
                        text = numberedMatch.groupValues[2].trim()
                    )
                )
            }
            trimmed == "---" || trimmed == "***" || trimmed == "___" -> blocks.add(MarkdownBlock.Divider)
            else -> blocks.add(MarkdownBlock.Paragraph(trimmed))
        }
        index++
    }

    return blocks
}

private fun computeIndentLevel(rawLine: String): Int {
    var spaces = 0
    for (ch in rawLine) {
        when (ch) {
            ' ' -> spaces += 1
            '\t' -> spaces += 2
            else -> break
        }
    }
    return (spaces / 2).coerceAtMost(3)
}

private fun splitTableRow(line: String): List<String> {
    var cleaned = line.trim()
    if (cleaned.startsWith("|")) cleaned = cleaned.drop(1)
    if (cleaned.endsWith("|")) cleaned = cleaned.dropLast(1)
    return cleaned.split("|").map { it.trim() }
}

@Composable
private fun MarkdownImageView(
    alt: String,
    url: String,
    textColor: Color
) {
    val context = LocalContext.current
    val resolvedModel = remember(url) { CardMediaHelper.resolveImageModel(context, url) }
    var showFullscreen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = textColor.copy(alpha = 0.05f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, textColor.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
            .clickable { showFullscreen = true }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(resolvedModel)
                    .crossfade(true)
                    .build(),
                contentDescription = alt.ifBlank { "Note image" },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 240.dp)
            )

            if (alt.isNotBlank()) {
                Text(
                    text = alt,
                    color = textColor.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }

    if (showFullscreen) {
        Dialog(
            onDismissRequest = { showFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { showFullscreen = false }
                    .padding(16.dp)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(resolvedModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = alt.ifBlank { "Full image" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center)
                )

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 4.dp)
                ) {
                    IconButton(onClick = { showFullscreen = false }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = Color.White
                        )
                    }
                }

                if (alt.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                    ) {
                        Text(
                            text = alt,
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownLinkPreviewCard(
    label: String?,
    url: String,
    textColor: Color,
    accentColor: Color
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val normalizedUrl = remember(url) { CardMediaHelper.normalizeUrl(url) }
    val ytVideoId = remember(normalizedUrl) { CardMediaHelper.extractYouTubeVideoId(normalizedUrl) }
    val domain = remember(normalizedUrl) { CardMediaHelper.extractDomain(normalizedUrl) }

    var metadata by remember(normalizedUrl) { mutableStateOf<LinkPreviewMetadata?>(null) }

    LaunchedEffect(normalizedUrl) {
        metadata = CardMediaHelper.fetchLinkMetadata(normalizedUrl)
    }

    fun openExternalLink() {
        try {
            uriHandler.openUri(normalizedUrl)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
        }
    }

    if (ytVideoId != null) {
        val thumbUrl = metadata?.imageUrl ?: CardMediaHelper.getYouTubeThumbUrl(ytVideoId)
        val displayTitle = label?.takeIf { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) }
            ?: metadata?.title
            ?: "YouTube Video"
        val channelLabel = metadata?.subtitle?.takeIf { it.isNotBlank() } ?: "youtube.com"

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = textColor.copy(alpha = 0.06f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, textColor.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .clickable { openExternalLink() }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color(0xFF14141A))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(thumbUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.45f)
                                    )
                                )
                            )
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color(0xE6FF0000),
                        modifier = Modifier
                            .size(46.dp)
                            .align(Alignment.Center)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Watch on YouTube",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "YOUTUBE",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            color = textColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = channelLabel,
                            color = textColor.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open video",
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    } else {
        val displayTitle = label?.takeIf { it.isNotBlank() && !it.startsWith("http", ignoreCase = true) }
            ?: metadata?.title
            ?: domain
        val subtitle = metadata?.subtitle?.takeIf { it.isNotBlank() } ?: domain
        val previewImage = metadata?.imageUrl

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accentColor.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .clickable { openExternalLink() }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!previewImage.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(previewImage)
                            .crossfade(true)
                            .build(),
                        contentDescription = displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = accentColor,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open link",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun HeadingText(text: String, level: Int, textColor: Color, accentColor: Color) {
    val style = when (level) {
        1 -> MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 25.sp
        )
        2 -> MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )
        3 -> MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        )
        else -> MaterialTheme.typography.bodyMedium.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
    }

    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Column(modifier = Modifier.padding(top = if (level == 1) 8.dp else 6.dp, bottom = 4.dp)) {
        Text(
            text = styled,
            style = style,
            color = textColor
        )
        if (level == 1) {
            Spacer(modifier = Modifier.height(3.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(2.dp)
                    .background(accentColor.copy(alpha = 0.45f), RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
private fun BlockQuoteView(text: String, accentColor: Color, textColor: Color) {
    val isDark = LocalFlashDarkTheme.current
    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp))
            .background(accentColor.copy(alpha = if (isDark) 0.12f else 0.09f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.5.dp)
                .fillMaxHeight()
                .background(accentColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = styled,
            color = textColor.copy(alpha = 0.92f),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontStyle = FontStyle.Italic,
                lineHeight = 21.sp
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun BulletItem(text: String, indentLevel: Int, textColor: Color, accentColor: Color) {
    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (4 + indentLevel * 14).dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp, end = 8.dp)
                .size(if (indentLevel == 0) 6.dp else 5.dp)
                .background(
                    if (indentLevel == 0) accentColor else accentColor.copy(alpha = 0.65f),
                    CircleShape
                )
        )
        Text(
            text = styled,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NumberedItem(
    number: String,
    text: String,
    indentLevel: Int,
    textColor: Color,
    accentColor: Color
) {
    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (4 + indentLevel * 14).dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = number,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            modifier = Modifier.widthIn(min = 24.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = styled,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CheckboxItem(
    text: String,
    checked: Boolean,
    indentLevel: Int,
    textColor: Color,
    accentColor: Color
) {
    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (indentLevel * 14).dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
            contentDescription = if (checked) "Completed" else "Not completed",
            tint = if (checked) accentColor else textColor.copy(alpha = 0.55f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = styled,
            color = if (checked) textColor.copy(alpha = 0.6f) else textColor,
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 21.sp,
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CodeBlockView(code: String, language: String) {
    val context = LocalContext.current
    val isDark = LocalFlashDarkTheme.current
    val codeSurface = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val headerSurface = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val shape = MaterialTheme.shapes.small

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = shape
            ),
        shape = shape,
        color = codeSurface
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerSurface)
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "CODE" }.uppercase(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Code Snippet", code))
                        Toast.makeText(context, "Code copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Copy code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Text(
                    text = code,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MarkdownTableView(
    headers: List<String>,
    rows: List<List<String>>,
    textColor: Color,
    accentColor: Color
) {
    val shape = MaterialTheme.shapes.small
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = shape
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(vertical = 7.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    headers.forEach { header ->
                        Text(
                            text = parseInlineMarkdown(header, accentColor),
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(min = 84.dp, max = 180.dp)
                        )
                    }
                }

                rows.forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0 || headers.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                    }
                    val rowBg = if (rowIndex % 2 == 1) {
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f)
                    } else {
                        Color.Transparent
                    }
                    Row(
                        modifier = Modifier
                            .background(rowBg)
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { cell ->
                            Text(
                                text = parseInlineMarkdown(cell, accentColor),
                                color = textColor.copy(alpha = 0.92f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.widthIn(min = 84.dp, max = 180.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

// Parses ***bold italic***, **bold**, *italic*, _italic_, ~~strike~~, `code`, clickable [link](url), and bare URLs
fun parseInlineMarkdown(text: String, accentColor: Color): AnnotatedString {
    val linkStyles = TextLinkStyles(
        style = SpanStyle(
            color = accentColor,
            textDecoration = TextDecoration.Underline,
            fontWeight = FontWeight.SemiBold
        )
    )

    return buildAnnotatedString {
        var i = 0
        val len = text.length

        while (i < len) {
            when {
                // Inline code `code`
                text.startsWith("`", i) -> {
                    val endIdx = text.indexOf("`", i + 1)
                    if (endIdx > i + 1) {
                        val codeContent = text.substring(i + 1, endIdx)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = accentColor.copy(alpha = 0.14f),
                                color = accentColor,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(" $codeContent ")
                        }
                        i = endIdx + 1
                    } else if (endIdx == i + 1) {
                        append("``")
                        i += 2
                    } else {
                        append(text[i])
                        i++
                    }
                }

                // Bold + Italic ***text***
                text.startsWith("***", i) -> {
                    val endIdx = text.indexOf("***", i + 3)
                    if (endIdx > i + 3) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 3, endIdx))
                        }
                        i = endIdx + 3
                    } else {
                        append("***")
                        i += 3
                    }
                }

                // Bold **bold** or word-bounded __bold__
                text.startsWith("**", i) ||
                    (text.startsWith("__", i) && (i == 0 || !text[i - 1].isLetterOrDigit())) -> {
                    val delim = text.substring(i, i + 2)
                    val endIdx = text.indexOf(delim, i + 2)
                    val validEnd = endIdx > i + 2 &&
                        (delim == "**" || endIdx + 2 == len || !text[endIdx + 2].isLetterOrDigit())
                    if (validEnd) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(text.substring(i + 2, endIdx))
                        }
                        i = endIdx + 2
                    } else {
                        append(delim)
                        i += 2
                    }
                }

                // Strikethrough ~~text~~
                text.startsWith("~~", i) -> {
                    val endIdx = text.indexOf("~~", i + 2)
                    if (endIdx > i + 2) {
                        withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                            append(text.substring(i + 2, endIdx))
                        }
                        i = endIdx + 2
                    } else {
                        append("~~")
                        i += 2
                    }
                }

                // Italic *text* or word-bounded _text_
                (text[i] == '*' || text[i] == '_') &&
                    (i + 1 < len && text[i + 1] != text[i] && !text[i + 1].isWhitespace()) &&
                    (text[i] == '*' || i == 0 || !text[i - 1].isLetterOrDigit()) -> {
                    val delim = text[i]
                    val endIdx = text.indexOf(delim, i + 1)
                    val validEnd = endIdx > i + 1 &&
                        !text[endIdx - 1].isWhitespace() &&
                        (delim == '*' || endIdx + 1 == len || !text[endIdx + 1].isLetterOrDigit())
                    if (validEnd) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(text.substring(i + 1, endIdx))
                        }
                        i = endIdx + 1
                    } else {
                        append(delim)
                        i++
                    }
                }

                // Clickable Markdown Links [text](url)
                text[i] == '[' -> {
                    val closeBracket = text.indexOf("]", i + 1)
                    val openParen = if (closeBracket != -1) text.indexOf("(", closeBracket) else -1
                    val closeParen = if (openParen == closeBracket + 1) text.indexOf(")", openParen) else -1

                    if (closeBracket > i + 1 && openParen == closeBracket + 1 && closeParen > openParen + 1) {
                        val linkText = text.substring(i + 1, closeBracket)
                        val rawLinkUrl = text.substring(openParen + 1, closeParen).trim()
                        val safeUrl = CardMediaHelper.normalizeUrl(rawLinkUrl)
                        withLink(LinkAnnotation.Url(url = safeUrl, styles = linkStyles)) {
                            append(linkText)
                        }
                        i = closeParen + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }

                // Clickable Bare URLs https://... or http://...
                text.startsWith("https://", i, ignoreCase = true) ||
                    text.startsWith("http://", i, ignoreCase = true) -> {
                    val match = BARE_URL_TOKEN_REGEX.matchAt(text, i)
                    if (match != null) {
                        val rawUrl = match.value.trimEnd('.', ',', ';', '!', '?')
                        withLink(LinkAnnotation.Url(url = rawUrl, styles = linkStyles)) {
                            append(rawUrl)
                        }
                        i += rawUrl.length
                    } else {
                        append(text[i])
                        i++
                    }
                }

                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}
