package com.marginalreader.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.marginalreader.app.data.preferences.LineSpacingOption
import com.marginalreader.app.data.preferences.ReadingPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import kotlin.math.roundToInt

/** Compact reading-preferences sheet shared by article and transcript readers. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingPreferencesSheet(
    textScale: Float,
    lineSpacing: LineSpacingOption,
    themeMode: ThemeMode,
    onTextScaleChange: (Float) -> Unit,
    onLineSpacingChange: (LineSpacingOption) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Reading preferences",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (textScale != ReadingPreferences.DEFAULT_SCALE || lineSpacing != LineSpacingOption.NORMAL) {
                    TextButton(
                        onClick = {
                            onTextScaleChange(ReadingPreferences.DEFAULT_SCALE)
                            onLineSpacingChange(LineSpacingOption.NORMAL)
                        },
                    ) {
                        Text("Reset")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Text size", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(
                    "${(textScale * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = textScale,
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    onTextScaleChange(snapped)
                },
                valueRange = ReadingPreferences.MIN_SCALE..ReadingPreferences.MAX_SCALE,
                steps = 12,
            )

            Spacer(Modifier.height(8.dp))
            Text("Line spacing", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineSpacingOption.entries.forEach { option ->
                    FilterChip(
                        selected = lineSpacing == option,
                        onClick = { onLineSpacingChange(option) },
                        label = { Text(option.label) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Theme", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}
