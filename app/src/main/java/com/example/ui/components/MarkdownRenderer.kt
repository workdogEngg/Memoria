package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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

@Composable
fun MarkdownRenderer(
    markdown: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val lines = markdown.lines()
    var inCodeBlock = false
    val codeBlockBuilder = StringBuilder()
    var codeLanguage = ""

    Column(modifier = modifier) {
        var index = 0
        while (index < lines.size) {
            val line = lines[index]
            val trimmed = line.trim()

            // Handle code block fences ```
            if (trimmed.startsWith("```")) {
                if (inCodeBlock) {
                    // Close code block
                    CodeBlock(
                        code = codeBlockBuilder.toString().trimEnd(),
                        language = codeLanguage
                    )
                    codeBlockBuilder.clear()
                    inCodeBlock = false
                    codeLanguage = ""
                } else {
                    // Start code block
                    inCodeBlock = true
                    codeLanguage = trimmed.removePrefix("```").trim()
                }
                index++
                continue
            }

            if (inCodeBlock) {
                codeBlockBuilder.append(line).append("\n")
                index++
                continue
            }

            // Regular Markdown parsing
            when {
                trimmed.isEmpty() -> {
                    Spacer(modifier = Modifier.height(6.dp))
                }
                trimmed.startsWith("# ") -> {
                    HeadingText(
                        text = trimmed.removePrefix("# ").trim(),
                        level = 1,
                        textColor = textColor
                    )
                }
                trimmed.startsWith("## ") -> {
                    HeadingText(
                        text = trimmed.removePrefix("## ").trim(),
                        level = 2,
                        textColor = textColor
                    )
                }
                trimmed.startsWith("### ") -> {
                    HeadingText(
                        text = trimmed.removePrefix("### ").trim(),
                        level = 3,
                        textColor = textColor
                    )
                }
                trimmed.startsWith("> ") -> {
                    BlockQuote(
                        text = trimmed.removePrefix("> ").trim(),
                        accentColor = accentColor,
                        textColor = textColor
                    )
                }
                trimmed.startsWith("- [x] ") || trimmed.startsWith("* [x] ") -> {
                    CheckboxItem(
                        text = trimmed.substring(6).trim(),
                        checked = true,
                        textColor = textColor,
                        accentColor = accentColor
                    )
                }
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("* [ ] ") -> {
                    CheckboxItem(
                        text = trimmed.substring(6).trim(),
                        checked = false,
                        textColor = textColor,
                        accentColor = accentColor
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                    val bulletText = if (trimmed.startsWith("• ")) trimmed.removePrefix("• ") else trimmed.substring(2)
                    BulletItem(
                        text = bulletText.trim(),
                        textColor = textColor,
                        accentColor = accentColor
                    )
                }
                trimmed.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val numPrefix = trimmed.substringBefore(". ") + "."
                    val content = trimmed.substringAfter(". ")
                    NumberedItem(
                        number = numPrefix,
                        text = content.trim(),
                        textColor = textColor,
                        accentColor = accentColor
                    )
                }
                trimmed == "---" || trimmed == "***" || trimmed == "___" -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(1.dp)
                            .background(textColor.copy(alpha = 0.2f))
                    )
                }
                else -> {
                    // Regular paragraph with inline markdown
                    Text(
                        text = parseInlineMarkdown(trimmed, accentColor),
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
            index++
        }

        // Flush unclosed code block if file ended inside one
        if (inCodeBlock && codeBlockBuilder.isNotEmpty()) {
            CodeBlock(
                code = codeBlockBuilder.toString().trimEnd(),
                language = codeLanguage
            )
        }
    }
}

@Composable
private fun HeadingText(text: String, level: Int, textColor: Color) {
    val style = when (level) {
        1 -> MaterialTheme.typography.titleLarge.copy(
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp
        )
        2 -> MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 23.sp
        )
        else -> MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp
        )
    }

    Text(
        text = parseInlineMarkdown(text, textColor),
        style = style,
        color = textColor,
        modifier = Modifier.padding(top = if (level == 1) 8.dp else 6.dp, bottom = 4.dp)
    )
}

@Composable
private fun BlockQuote(text: String, accentColor: Color, textColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
            .background(accentColor.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(28.dp)
                .background(accentColor, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = parseInlineMarkdown(text, accentColor),
            color = textColor.copy(alpha = 0.9f),
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic)
        )
    }
}

@Composable
private fun BulletItem(text: String, textColor: Color, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp, end = 8.dp)
                .size(6.dp)
                .background(accentColor, CircleShape)
        )
        Text(
            text = parseInlineMarkdown(text, accentColor),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun NumberedItem(number: String, text: String, textColor: Color, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = number,
            color = accentColor,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(24.dp)
        )
        Text(
            text = parseInlineMarkdown(text, accentColor),
            color = textColor,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CheckboxItem(text: String, checked: Boolean, textColor: Color, accentColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
            contentDescription = if (checked) "Completed" else "Not completed",
            tint = if (checked) accentColor else textColor.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = parseInlineMarkdown(text, accentColor),
            color = if (checked) textColor.copy(alpha = 0.6f) else textColor,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None
            )
        )
    }
}

@Composable
private fun CodeBlock(code: String, language: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF1E1E2E)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            if (language.isNotEmpty()) {
                Text(
                    text = language.uppercase(),
                    color = Color(0xFF9399B2),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                text = code,
                color = Color(0xFFCDD6F4),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

// Parses **bold**, *italic*, `code`, and [link](url)
fun parseInlineMarkdown(text: String, accentColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        val len = text.length

        while (i < len) {
            when {
                // Inline code `code`
                text.startsWith("`", i) -> {
                    val endIdx = text.indexOf("`", i + 1)
                    if (endIdx != -1) {
                        val codeContent = text.substring(i + 1, endIdx)
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = accentColor.copy(alpha = 0.15f),
                                color = accentColor,
                                fontWeight = FontWeight.Medium
                            )
                        ) {
                            append(" $codeContent ")
                        }
                        i = endIdx + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                // Bold **bold** or __bold__
                text.startsWith("**", i) || text.startsWith("__", i) -> {
                    val delim = text.substring(i, i + 2)
                    val endIdx = text.indexOf(delim, i + 2)
                    if (endIdx != -1) {
                        val boldContent = text.substring(i + 2, endIdx)
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(boldContent)
                        }
                        i = endIdx + 2
                    } else {
                        append(delim)
                        i += 2
                    }
                }
                // Italic *italic* or _italic_ (single asterisk/underscore not followed by another)
                (text.startsWith("*", i) || text.startsWith("_", i)) &&
                        (i + 1 >= len || (text[i + 1] != '*' && text[i + 1] != '_')) -> {
                    val delim = text[i].toString()
                    val endIdx = text.indexOf(delim, i + 1)
                    if (endIdx != -1 && endIdx > i + 1) {
                        val italicContent = text.substring(i + 1, endIdx)
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            append(italicContent)
                        }
                        i = endIdx + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                // Links [text](url)
                text.startsWith("[", i) -> {
                    val closeBracket = text.indexOf("]", i)
                    val openParen = if (closeBracket != -1) text.indexOf("(", closeBracket) else -1
                    val closeParen = if (openParen == closeBracket + 1) text.indexOf(")", openParen) else -1

                    if (closeBracket != -1 && openParen != -1 && closeParen != -1) {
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
