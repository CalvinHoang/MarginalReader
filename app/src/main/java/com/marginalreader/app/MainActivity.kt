package com.marginalreader.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.notifications.PendingOpen
import com.marginalreader.app.notifications.PendingOpenHolder
import com.marginalreader.app.ui.navigation.MarginalReaderApp
import com.marginalreader.app.ui.theme.MarginalReaderTheme
import com.marginalreader.app.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()

    @Inject
    lateinit var pendingOpenHolder: PendingOpenHolder

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureNotificationTarget(intent)
        enableEdgeToEdge()
        setContent {
            val themeMode by themeViewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            MarginalReaderTheme(darkTheme = darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MarginalReaderApp(pendingOpenHolder)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        captureNotificationTarget(intent)
    }

    private fun captureNotificationTarget(intent: Intent?) {
        val type = intent?.getStringExtra(EXTRA_OPEN_TYPE) ?: return
        val url = intent.getStringExtra(EXTRA_OPEN_URL) ?: return
        pendingOpenHolder.set(PendingOpen(type, url))
        intent.removeExtra(EXTRA_OPEN_TYPE)
    }

    companion object {
        const val EXTRA_OPEN_TYPE = "open_type"
        const val EXTRA_OPEN_URL = "open_url"
        const val OPEN_TYPE_POST = "post"
        const val OPEN_TYPE_EPISODE = "episode"
    }
}
