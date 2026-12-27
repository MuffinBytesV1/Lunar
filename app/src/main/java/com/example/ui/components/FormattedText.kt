package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.ui.theme.NexisBlack
import com.example.ui.theme.NexisBorderSubtle
import com.example.ui.theme.NexisCharcoal
import com.example.ui.theme.NexisMonoFontFamily
import com.example.ui.theme.NexisOrangeBright
import com.example.ui.theme.NexisOrangeContainer
import com.example.ui.theme.NexisSerifFontFamily
import com.example.ui.theme.NexisSurfaceElevated
import com.example.ui.theme.NexisTextMuted
import com.example.ui.theme.NexisTextPrimary
import com.example.ui.theme.NexisTextSecondary

private sealed interface TextBlock {
    data class Paragraph(val text: String) : TextBlock
    data class Heading(val text: String) : TextBlock
    data class Bullet(val text: String) : TextBlock
    data class Code(val language: String, val content: String) : TextBlock
    data class Image(val alt: String, val url: String) : TextBlock
}

private val MARKDOWN_IMAGE_REGEX = Regex("!\\[([^\\]]*)\\]\\((https?://[^\\s)]+)\\)")

/**
 * Lightweight Markdown-lite serif renderer tailored for Lunar's replies:
 * renders fenced code blocks in JetBrains Mono, headings, bullet lists,
 * clickable URLs, inline online images via Coil, **bold**, *italic*, and inline `code`.
 */
@Composable
fun NexisFormattedMessage(
    text: String,
    textColor: Color = NexisTextPrimary,
    modifier: Modifier = Modifier,
) {
    val blocks = remember(text) { parseBlocks(text) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is TextBlock.Heading -> {
                    Text(
                        text = buildInlineStyled(block.text, textColor),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = NexisSerifFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = textColor,
                        ),
                    )
                }

                is TextBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 9.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(NexisOrangeBright)
                        )
                        Text(
                            text = buildInlineStyled(block.text, textColor),
                            style = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is TextBlock.Image -> {
                    OnlineImageCard(alt = block.alt, url = block.url)
                }

                is TextBlock.Code -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NexisBlack)
                            .border(1.dp, NexisBorderSubtle, RoundedCornerShape(14.dp)),
                    ) {
                        if (block.language.isNotBlank()) {
                            Text(
                                text = block.language.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NexisTextMuted,
                                    letterSpacing = 0.8.sp,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = if (block.language.isNotBlank()) 6.dp else 10.dp)
                                .padding(bottom = 4.dp),
                        ) {
                            Text(
                                text = block.content,
                                fontFamily = NexisMonoFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = NexisOrangeBright.copy(alpha = 0.92f),
                            )
                        }
                    }
                }

                is TextBlock.Paragraph -> {
                    Text(
                        text = buildInlineStyled(block.text, textColor),
                        style = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineImageCard(
    alt: String,
    url: String,
) {
    val context = LocalContext.current
    var isLoading by remember(url) { mutableStateOf(true) }
    var loadError by remember(url) { mutableStateOf(false) }
    var showFullScreen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NexisSurfaceElevated,
        border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !loadError) { showFullScreen = true },
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 280.dp)
                    .background(NexisBlack),
                contentAlignment = Alignment.Center,
            ) {
                if (!loadError) {
                    AsyncImage(
                        model = url,
                        contentDescription = alt.ifBlank { "Online image" },
                        contentScale = ContentScale.Crop,
                        onLoading = {
                            isLoading = true
                            loadError = false
                        },
                        onSuccess = {
                            isLoading = false
                            loadError = false
                        },
                        onError = {
                            isLoading = false
                            loadError = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp, max = 280.dp),
                    )
                }
                if (isLoading) {
                    CircularProgressIndicator(
                        color = NexisOrangeBright,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(28.dp),
                    )
                } else if (loadError) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrokenImage,
                            contentDescription = null,
                            tint = NexisTextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Tap to open image in browser",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexisTextSecondary,
                            modifier = Modifier.clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = alt.ifBlank { "Online image" },
                    style = MaterialTheme.typography.labelMedium,
                    color = NexisTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = "Open image source",
                        tint = NexisOrangeBright,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }

    if (showFullScreen) {
        Dialog(
            onDismissRequest = { showFullScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NexisBlack.copy(alpha = 0.96f))
                    .padding(16.dp),
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = alt.ifBlank { "Fullscreen image" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NexisCharcoal.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NexisOrangeBright.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = "Open in browser",
                                tint = NexisOrangeBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { showFullScreen = false }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close preview",
                                tint = NexisTextPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseBlocks(raw: String): List<TextBlock> {
    val lines = raw.lines()
    val result = mutableListOf<TextBlock>()
    val paragraphBuffer = mutableListOf<String>()
    val codeBuffer = mutableListOf<String>()
    var inCode = false
    var codeLang = ""

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            result.add(TextBlock.Paragraph(paragraphBuffer.joinToString("\n")))
            paragraphBuffer.clear()
        }
    }

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (inCode) {
                result.add(TextBlock.Code(codeLang, codeBuffer.joinToString("\n")))
                codeBuffer.clear()
                inCode = false
                codeLang = ""
            } else {
                flushParagraph()
                inCode = true
                codeLang = trimmed.removePrefix("```").trim()
            }
            continue
        }

        if (inCode) {
            codeBuffer.add(line)
            continue
        }

        val imgMatch = MARKDOWN_IMAGE_REGEX.find(trimmed)
        when {
            trimmed.isBlank() -> flushParagraph()
            imgMatch != null && trimmed.replace(MARKDOWN_IMAGE_REGEX, "").isBlank() -> {
                flushParagraph()
                MARKDOWN_IMAGE_REGEX.findAll(trimmed).forEach { m ->
                    result.add(TextBlock.Image(alt = m.groupValues[1].trim(), url = m.groupValues[2].trim()))
                }
            }
            imgMatch != null -> {
                val cleanedLine = trimmed.replace(MARKDOWN_IMAGE_REGEX, "").trim()
                if (cleanedLine.isNotEmpty()) {
                    paragraphBuffer.add(cleanedLine)
                }
                flushParagraph()
                MARKDOWN_IMAGE_REGEX.findAll(trimmed).forEach { m ->
                    result.add(TextBlock.Image(alt = m.groupValues[1].trim(), url = m.groupValues[2].trim()))
                }
            }
            trimmed.startsWith("#") -> {
                flushParagraph()
                result.add(TextBlock.Heading(trimmed.trimStart('#').trim()))
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                flushParagraph()
                result.add(TextBlock.Bullet(trimmed.drop(2).trim()))
            }
            else -> paragraphBuffer.add(line)
        }
    }

    if (inCode && codeBuffer.isNotEmpty()) {
        result.add(TextBlock.Code(codeLang, codeBuffer.joinToString("\n")))
    }
    flushParagraph()
    return result
}

private fun buildInlineStyled(input: String, baseColor: Color): AnnotatedString =
    buildAnnotatedString {
        var i = 0
        while (i < input.length) {
            when {
                input.startsWith("**", i) -> {
                    val end = input.indexOf("**", i + 2)
                    if (end != -1) {
                        val segment = input.substring(i + 2, end)
                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = baseColor))
                        append(segment)
                        pop()
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }
                input[i] == '`' -> {
                    val end = input.indexOf('`', i + 1)
                    if (end != -1) {
                        val segment = input.substring(i + 1, end)
                        pushStyle(
                            SpanStyle(
                                fontFamily = NexisMonoFontFamily,
                                fontSize = 13.sp,
                                color = NexisOrangeBright,
                                background = NexisOrangeContainer,
                            )
                        )
                        append(" $segment ")
                        pop()
                        i = end + 1
                    } else {
                        append('`')
                        i += 1
                    }
                }
                input[i] == '*' -> {
                    val end = input.indexOf('*', i + 1)
                    if (end != -1 && end > i + 1) {
                        val segment = input.substring(i + 1, end)
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(segment)
                        pop()
                        i = end + 1
                    } else {
                        append('*')
                        i += 1
                    }
                }
                input.startsWith("https://", i) || input.startsWith("http://", i) -> {
                    var end = i
                    while (end < input.length && !input[end].isWhitespace() && input[end] !in charArrayOf(')', ']', '>', '"', '\'')) {
                        end++
                    }
                    // Strip trailing sentence punctuation
                    while (end > i && input[end - 1] in charArrayOf('.', ',', ';', '!', '?')) {
                        end--
                    }
                    val url = input.substring(i, end)
                    val linkStyle = TextLinkStyles(
                        style = SpanStyle(
                            color = NexisOrangeBright,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium,
                        )
                    )
                    pushLink(LinkAnnotation.Url(url = url, styles = linkStyle))
                    append(url)
                    pop()
                    i = end
                }
                else -> {
                    append(input[i])
                    i += 1
                }
            }
        }
    }
