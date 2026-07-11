package com.marginalreader.app.ui.about

import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.marginalreader.app.ui.theme.MrGreen
import com.marginalreader.app.ui.theme.RobotoFlex

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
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
                    titleContentColor = Color.Black,
                    navigationIconContentColor = Color.Black,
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
            AboutHero(versionName ?: "Unknown")
            AboutSection(
                title = "Content sources",
                body = "Posts and comments are loaded from marginalrevolution.com. Conversations links open conversationswithtyler.com. This app is not affiliated with or endorsed by Marginal Revolution, Mercatus Center, or Conversations with Tyler.",
            )
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Read on the web", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { uriHandler.openUri("https://marginalrevolution.com") }) {
                        Text("Marginal Revolution")
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.padding(start = 6.dp))
                    }
                    TextButton(onClick = { uriHandler.openUri("https://conversationswithtyler.com") }) {
                        Text("Conversations with Tyler")
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("Contact", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Questions or feedback? Get in touch by email.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    TextButton(onClick = { uriHandler.openUri("mailto:calvinhoang07@gmail.com") }) {
                        Text("calvinhoang07@gmail.com")
                    }
                }
            }
            AboutSection(
                title = "Privacy policy",
                body = "Marginal Reader stores saved posts, saved comments, theme preference, and export data locally on your device. The app does not require an account, sell personal data, or send saved items to a developer server. Network requests load public content, images, and links you choose to open. Exports are user-initiated through Android's share sheet.",
            )
            AboutSection(
                title = "Data retention and deletion",
                body = "Saved items remain on your device until you remove them in Saved or uninstall the app. There is no app account to delete.",
            )
            AboutSection(
                title = "Security",
                body = "Public site content is loaded over HTTPS where available. Saved items are kept in the app's local database on the device.",
            )
            AboutSection(
                title = "Open source notices",
                body = "This app uses AndroidX, Jetpack Compose, Material Icons, Hilt, Room, OkHttp, Kotlin serialization, jsoup, Coil, and core library desugaring. See each project's license notices for details.",
            )
            AboutSection(title = "Version", body = versionName ?: "Unknown")
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AboutHero(versionName: String) {
    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Spacer(
                Modifier
                    .fillMaxWidth(0.38f)
                    .height(5.dp)
                    .background(MrGreen),
            )
            Text(
                "MARGINAL READER",
                fontFamily = RobotoFlex,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 25.sp,
            )
            Text(
                "Version $versionName",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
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
