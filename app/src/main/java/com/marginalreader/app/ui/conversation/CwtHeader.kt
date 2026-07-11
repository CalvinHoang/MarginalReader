package com.marginalreader.app.ui.conversation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marginalreader.app.ui.theme.RobotoFlex

private val CwtPurple = Color(0xFF5A2D83)
private val CwtTeal = Color(0xFF00A7B5)
private val CwtInk = Color.White
private val CwtAccent = Color(0xFF26325E)

@Composable
fun CwtHeader(
    modifier: Modifier = Modifier,
    navigationIcon: @Composable RowScope.() -> Unit = {},
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to CwtPurple,
                    1f to CwtTeal,
                ),
            )
            .statusBarsPadding(),
    ) {
        CompositionLocalProvider(LocalContentColor provides CwtInk) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                navigationIcon()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onTitleClick != null) {
                                Modifier.clickable(onClick = onTitleClick)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Conversations\nwith Tyler",
                            fontFamily = RobotoFlex,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            lineHeight = 16.sp,
                            color = CwtInk,
                            modifier = Modifier.weight(1f),
                        )
                        CwtMark(Modifier.size(34.dp))
                    }
                }
                Spacer(Modifier.size(8.dp))
                actions()
            }
        }
        Spacer(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(CwtAccent.copy(alpha = 0.55f)),
        )
    }
}

@Composable
private fun CwtMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.14f
        val left = size.width * 0.08f
        val top = size.height * 0.08f
        val arcSize = Size(size.width * 0.82f, size.height * 0.84f)
        repeat(3) { index ->
            val inset = index * size.minDimension * 0.18f
            drawArc(
                color = CwtInk,
                startAngle = 66f,
                sweepAngle = 228f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(left + inset, top + inset),
                size = Size(arcSize.width - inset * 2f, arcSize.height - inset * 2f),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
    }
}
