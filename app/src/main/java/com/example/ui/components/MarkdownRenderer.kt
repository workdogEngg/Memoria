package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val NUMBERED_LIST_REGEX = Regex("^(\\d+\\.)\\s+(.*)$")
private val TABLE_SEPARATOR_REGEX = Regex("^\\|?\\s*:?-+:?\\s*(\\|\\s*:?-+:?\\s*)+\\|?$")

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
            index += 2 // skip header and separator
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
    val styled = remember(text, accentColor) { parseInlineMarkdown(text, accentColor) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
            .background(accentColor.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accentColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = styled,
            color = textColor.copy(alpha = 0.9f),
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

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E1E2E)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle header bar with language tag + copy button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF181825))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "CODE" }.uppercase(),
                    color = Color(0xFF9399B2),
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
                        tint = Color(0xFF9399B2),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            // Horizontally scrollable code body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Text(
                    text = code,
                    color = Color(0xFFCDD6F4),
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
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = textColor.copy(alpha = 0.04f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .border(1.dp, textColor.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            Column {
                // Header Row
                Row(
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.12f))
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

                // Body Rows
                rows.forEachIndexed { rowIndex, row ->
                    if (rowIndex > 0 || headers.isNotEmpty()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = textColor.copy(alpha = 0.12f)
                        )
                    }
                    Row(
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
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

// Parses ***bold italic***, **bold**, *italic*, _italic_, ~~strike~~, `code`, and [link](url)
fun parseInlineMarkdown(text: String, accentColor: Color): AnnotatedString {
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

                // Italic *text* or word-bounded _text_ (preserves snake_case identifiers)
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

                // Links [text](url)
                text[i] == '[' -> {
                    val closeBracket = text.indexOf("]", i + 1)
                    val openParen = if (closeBracket != -1) text.indexOf("(", closeBracket) else -1
                    val closeParen = if (openParen == closeBracket + 1) text.indexOf(")", openParen) else -1

                    if (closeBracket > i + 1 && openParen == closeBracket + 1 && closeParen > openParen) {
                        val linkText = text.substring(i + 1, closeBracket)
                        withStyle(
                            SpanStyle(
                                color = accentColor,
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold
                            )
                        ) {
                            append(linkText)
                        }
                        i = closeParen + 1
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
