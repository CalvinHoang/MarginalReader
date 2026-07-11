package com.marginalreader.app.ui.settings

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.preferences.NotificationPreferences
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val notifyPosts by viewModel.notifyMrPosts.collectAsStateWithLifecycle()
    val notifyEpisodes by viewModel.notifyCwtEpisodes.collectAsStateWithLifecycle()
    val intervalHours by viewModel.checkIntervalHours.collectAsStateWithLifecycle()
    val savedItems by viewModel.savedItems.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showIntervalDialog by remember { mutableStateOf(false) }

    // Enabling a notification toggle on Android 13+ first needs the runtime
    // permission; remember which toggle asked so it flips on after the grant.
    var pendingToggle by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            when (pendingToggle) {
                "posts" -> viewModel.setNotifyMrPosts(true)
                "episodes" -> viewModel.setNotifyCwtEpisodes(true)
            }
        }
        pendingToggle = null
    }

    fun enableWithPermission(toggle: String, enable: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingToggle = toggle
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            enable()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MrGreen,
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black,
                ),
                title = {
                    Text(
                        "Settings",
                        fontFamily = RobotoFlex,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader("Appearance")
            SettingRow(
                icon = Icons.Filled.DarkMode,
                title = "Theme",
                subtitle = when (themeMode) {
                    ThemeMode.SYSTEM -> "Follow system"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                },
            )
            ThemeOptionRow("Follow system", themeMode == ThemeMode.SYSTEM) {
                viewModel.setThemeMode(ThemeMode.SYSTEM)
            }
            ThemeOptionRow("Light", themeMode == ThemeMode.LIGHT) {
                viewModel.setThemeMode(ThemeMode.LIGHT)
            }
            ThemeOptionRow("Dark", themeMode == ThemeMode.DARK) {
                viewModel.setThemeMode(ThemeMode.DARK)
            }

            SectionDivider()
            SectionHeader("Notifications")
            SwitchRow(
                icon = Icons.Filled.Notifications,
                title = "New Marginal Revolution posts",
                subtitle = "Notify when new posts are published",
                checked = notifyPosts,
                onCheckedChange = { checked ->
                    if (checked) {
                        enableWithPermission("posts") { viewModel.setNotifyMrPosts(true) }
                    } else {
                        viewModel.setNotifyMrPosts(false)
                    }
                },
            )
            SwitchRow(
                icon = Icons.Filled.Notifications,
                title = "New Conversations with Tyler episodes",
                subtitle = "Notify when new episodes are published",
                checked = notifyEpisodes,
                onCheckedChange = { checked ->
                    if (checked) {
                        enableWithPermission("episodes") { viewModel.setNotifyCwtEpisodes(true) }
                    } else {
                        viewModel.setNotifyCwtEpisodes(false)
                    }
                },
            )
            SettingRow(
                icon = Icons.Filled.Schedule,
                title = "Check frequency",
                subtitle = intervalLabel(intervalHours),
                enabled = notifyPosts || notifyEpisodes,
                onClick = { showIntervalDialog = true },
            )
            Text(
                "Checks use Android's background scheduler and may be delayed slightly to save battery. The first check after enabling notifications only records the current latest item, so old posts do not trigger a flood of alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 54.dp, vertical = 2.dp),
            )

            SectionDivider()
            SectionHeader("Data")
            SettingRow(
                icon = Icons.Filled.FileDownload,
                title = "Export saved items",
                subtitle = when (val count = savedItems?.size) {
                    null -> "Loading…"
                    0 -> "Nothing saved yet"
                    else -> "$count saved item${if (count == 1) "" else "s"} as JSON"
                },
                enabled = !savedItems.isNullOrEmpty(),
                onClick = {
                    val items = savedItems.orEmpty()
                    viewModel.exportToFile(context, items) { uri ->
                        val exportIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "Marginal Reader saved items")
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri(null, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(exportIntent, "Export saved items"))
                    }
                },
            )

            SectionDivider()
            SettingRow(
                icon = Icons.Filled.Info,
                title = "About",
                subtitle = "App information and privacy policy",
                onClick = onOpenAbout,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showIntervalDialog = false },
            title = { Text("Check frequency") },
            text = {
                Column {
                    NotificationPreferences.INTERVAL_OPTIONS_HOURS.forEach { hours ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = intervalHours == hours, onClick = {
                                    viewModel.setCheckIntervalHours(hours)
                                    showIntervalDialog = false
                                })
                                .padding(vertical = 8.dp),
                        ) {
                            RadioButton(selected = intervalHours == hours, onClick = null)
                            Spacer(Modifier.size(8.dp))
                            Text(intervalLabel(hours))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIntervalDialog = false }) { Text("Done") }
            },
        )
    }
}

private fun intervalLabel(hours: Int): String = when (hours) {
    1 -> "Every hour"
    24 -> "Once a day"
    else -> "Every $hours hours"
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(top = 12.dp),
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val alpha = if (enabled) 1f else 0.4f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.size(16.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            )
        }
    }
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Spacer(Modifier.size(38.dp))
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.size(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}
