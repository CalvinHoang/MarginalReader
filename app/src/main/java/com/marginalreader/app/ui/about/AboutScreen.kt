package com.marginalreader.app.ui.about

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.recoverCatching { error ->
            if (error is PackageManager.NameNotFoundException) "Unknown" else throw error
        }.getOrDefault("Unknown")
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MrGreen,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                ),
                title = {
                    Text(
                        "About",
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AboutSection(
                title = "Marginal Reader",
                body = "A lightweight reader for Marginal Revolution posts and comments, with local saving, sharing, search, and export tools.",
            )
            AboutSection(
                title = "Content Sources",
                body = "Posts and comments are loaded from marginalrevolution.com. Conversations links open conversationswithtyler.com. This app is an independent reader and is not affiliated with or endorsed by Marginal Revolution, Mercatus Center, or Conversations with Tyler.",
            )
            AboutSection(
                title = "Privacy Policy",
                body = "Marginal Reader stores saved posts, saved comments, theme preference, and export data locally on your device. The app does not require an account, does not sell personal data, and does not send saved items to a developer server. Network requests are made to load public Marginal Revolution content, images, and links you choose to open. Exports are user-initiated through Android's share sheet.",
            )
            AboutSection(
                title = "Data Retention and Deletion",
                body = "Saved items remain on your device until you remove them in the Saved screen or uninstall the app. There is no app account to delete.",
            )
            AboutSection(
                title = "Security",
                body = "Public site content is loaded over HTTPS where available. Saved items are kept in the app's local database on the device.",
            )
            AboutSection(
                title = "Privacy Contact",
                body = "For privacy or support inquiries, contact the developer using the support email listed on the app's Google Play listing.",
            )
            AboutSection(
                title = "Open Source Notices",
                body = "This app uses AndroidX, Jetpack Compose, Material Icons, Hilt, Room, OkHttp, Kotlin serialization, jsoup, Coil, and core library desugaring. See each project's license notices for details.",
            )
            AboutSection(title = "Version", body = versionName ?: "Unknown")
        }
    }
}

@Composable
private fun AboutSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
