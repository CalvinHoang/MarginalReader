package com.marginalreader.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
            blocks.forEach { block -> RenderBlock(block, bodyStyle) }
        }
    }
    if (selectable) {
        SelectionContainer(modifier = modifier) { content() }
    } else {
        Box(modifier = modifier) { content() }
    }
}

@Composable
private fun RenderBlock(block: HtmlBlock, bodyStyle: TextStyle) {
    when (block) {
        is HtmlBlock.Paragraph -> LinkedText(block.text, bodyStyle)
        is HtmlBlock.Heading -> LinkedText(
            text = block.text,
            style = bodyStyle.copy(
                fontFamily = RobotoFlex,
                fontWeight = FontWeight.Bold,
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
                block.blocks.forEach { RenderBlock(it, bodyStyle) }
            }
        }
        is HtmlBlock.ListBlock -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            block.items.forEachIndexed { index, item ->
                Row {
                    androidx.compose.material3.Text(
                        text = if (block.ordered) "${index + 1}." else "•",
                        style = bodyStyle,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                    LinkedText(item, bodyStyle)
                }
            }
        }
        is HtmlBlock.Image -> AsyncImage(
            model = block.src,
            contentDescription = block.alt.ifBlank { null },
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
        )
        HtmlBlock.Rule -> HorizontalDivider()
    }
}

@Composable
private fun LinkedText(text: AnnotatedString, style: TextStyle) {
    val uriHandler = LocalUriHandler.current
    ClickableText(
        text = text,
        style = style,
        onClick = { offset ->
            text.getStringAnnotations(URL_TAG, offset, offset).firstOrNull()?.let { annotation ->
                runCatching { uriHandler.openUri(annotation.item) }
            }
        },
    )
}
