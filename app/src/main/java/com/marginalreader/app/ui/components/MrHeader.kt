package com.marginalreader.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.MrInk
import com.marginalreader.app.ui.theme.RobotoFlex

/**
 * Compact masthead for the chronological Feed. Styled after the site's
 * masthead treatment but carries the app's own name and a descriptive
 * tagline — the site's wordmark and slogan are its trademarks and are
 * deliberately not reproduced.
 */
@Composable
fun MrHeader(
    modifier: Modifier = Modifier,
    onTitleClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    MrTopRibbon(
        modifier = modifier,
        containerColor = MrGreen,
        contentColor = MrInk,
        actions = actions,
    ) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Column(
                modifier = if (onTitleClick != null) {
                    Modifier.clickable(onClick = onTitleClick)
                } else {
                    Modifier
                },
            ) {
                Row {
                    Text(
                        "MARGINAL",
                        fontFamily = RobotoFlex,
                        fontWeight = FontWeight.Normal,
                        fontSize = 21.sp,
                        lineHeight = 22.sp,
                        color = MrInk,
                    )
                    Text(
                        "READER",
                        fontFamily = RobotoFlex,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        lineHeight = 22.sp,
                        color = MrInk,
                    )
                }
                Text(
                    "AN UNOFFICIAL MARGINAL REVOLUTION READER.",
                    fontFamily = RobotoFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.sp,
                    lineHeight = 9.sp,
                    letterSpacing = 1.2.sp,
                    color = MrInk,
                )
            }
        }
    }
}

@Composable
fun MrTopRibbon(
    modifier: Modifier = Modifier,
    containerColor: Color = MrGreen,
    contentColor: Color = MrInk,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                content()
                actions()
            }
        }
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(12.dp)
                .background(Color.Black),
        )
    }
}
