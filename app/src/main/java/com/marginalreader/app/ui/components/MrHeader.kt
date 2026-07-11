package com.marginalreader.app.ui.components

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.marginalreader.app.R
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.MrInk

/** Compact Marginal Revolution masthead for the chronological Feed. */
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
            Image(
                painter = painterResource(R.drawable.mr_logo),
                contentDescription = "Marginal Revolution",
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                colorFilter = ColorFilter.tint(MrInk),
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(26.dp)
                    .then(
                        if (onTitleClick != null) {
                            Modifier.clickable(onClick = onTitleClick)
                        } else {
                            Modifier
                        },
                    ),
            )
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
