package com.marginalreader.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.marginalreader.app.ui.theme.Merriweather
import com.marginalreader.app.ui.theme.MrGreenSoft
import com.marginalreader.app.ui.theme.RobotoFlex

/**
 * Renders post or comment HTML as native Compose UI. Post bodies default to
 * Merriweather at the site's generous line height (`.hentry p`); pass [OpenSans]
 * and a smaller size for comments, which the site sets in its UI font.
 */
@Composable
fun HtmlContent(
    html: String,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily = Merriweather,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    lineHeight: androidx.compose.ui.unit.TextUnit = 27.sp,
    selectable: Boolean = false,
    highlightQuery: String = "",
) {
    val linkColor = MaterialTheme.colorScheme.tertiary
    val blocks = remember(html, linkColor) { parseHtmlBlocks(html, linkColor) }
    val bodyStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = MaterialTheme.colorScheme.onSurface,
    )
    val content: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            blocks.forEach { block ->
                RenderHtmlBlock(
                    block = block,
                    bodyStyle = bodyStyle,
                    highlightQuery = highlightQuery,
                )
            }
        }
    }
    if (selectable) {
        SelectableSurface(modifier = modifier) { content() }
    } else {
        Box(modifier = modifier) { content() }
    }
}

@Composable
fun RenderHtmlBlock(
    block: HtmlBlock,
    bodyStyle: TextStyle,
    highlightQuery: String = "",
) {
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    when (block) {
        is HtmlBlock.Paragraph -> LinkedText(
            text = block.text.highlightMatches(highlightQuery, highlightColor),
            style = bodyStyle,
        )
        is HtmlBlock.Heading -> LinkedText(
            text = block.text.highlightMatches(highlightQuery, highlightColor),
            style = bodyStyle.copy(
                fontFamily = RobotoFlex,
                fontWeight = FontWeight.Medium,
                fontSize = when (block.level) {
                    1 -> 24.sp
                    2 -> 22.sp
                    3 -> 20.sp
                    4 -> 18.sp
                    else -> 16.sp
                },
                lineHeight = 30.sp,
            ),
        )
        is HtmlBlock.Quote -> Row(Modifier.height(IntrinsicSize.Min)) {
            // Mirrors the site's blockquote: soft-green left border, indented text.
            Box(
                Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(MrGreenSoft)
            )
            Column(
                Modifier.padding(start = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                block.blocks.forEach {
                    RenderHtmlBlock(
                        block = it,
                        bodyStyle = bodyStyle,
                        highlightQuery = highlightQuery,
                    )
                }
            }
        }
        is HtmlBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            block.items.forEachIndexed { index, item ->
                Row {
                    Text(
                        text = if (block.ordered) "${index + 1}." else "•",
                        style = bodyStyle,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    LinkedText(
                        text = item.highlightMatches(highlightQuery, highlightColor),
                        style = bodyStyle,
                    )
                }
            }
        }
        is HtmlBlock.Image -> AsyncImage(
            model = block.src,
            contentDescription = block.alt.ifBlank { null },
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
        )
        is HtmlBlock.Embed -> {
            val uriHandler = LocalUriHandler.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clickable { uriHandler.openUri(block.url) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = block.thumbnailUrl,
                    contentDescription = "Play video",
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                Icon(
                    Icons.Filled.PlayCircleOutline,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(64.dp),
                )
            }
        }
        HtmlBlock.Rule -> HorizontalDivider()
    }
}

@Composable
private fun LinkedText(text: AnnotatedString, style: TextStyle) {
    Text(
        text = text,
        style = style,
    )
}
