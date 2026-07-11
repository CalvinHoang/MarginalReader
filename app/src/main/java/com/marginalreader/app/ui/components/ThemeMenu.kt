package com.marginalreader.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.ui.theme.ThemeViewModel

/**
 * Overflow action for app-level destinations and display preferences.
 */
@Composable
fun ThemeMenu(
    tint: Color = Color.Black,
    onOpenSaved: (() -> Unit)? = null,
    viewModel: ThemeViewModel = hiltViewModel(),
) {
    val mode by viewModel.themeMode.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = "Settings",
                tint = tint,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (onOpenSaved != null) {
                DropdownMenuItem(
                    text = { Text("Saved posts") },
                    onClick = {
                        expanded = false
                        onOpenSaved()
                    },
                    leadingIcon = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                )
            }
            DropdownMenuItem(
                text = { Text("Dark mode") },
                onClick = { viewModel.toggleDarkMode() },
                leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                trailingIcon = {
                    Switch(
                        checked = mode == ThemeMode.DARK,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Use system theme") },
                onClick = {
                    viewModel.setThemeMode(ThemeMode.SYSTEM)
                    expanded = false
                },
                enabled = mode != ThemeMode.SYSTEM,
            )
        }
    }
}
