package com.marginalreader.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marginalreader.app.data.preferences.ThemeMode
import com.marginalreader.app.ui.navigation.MarginalReaderApp
import com.marginalreader.app.ui.theme.MarginalReaderTheme
import com.marginalreader.app.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()

    private val launchViewModel: LaunchViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A restored activity still has its old intent; its place is already saved.
        if (savedInstanceState == null) openTarget(intent)
        updateExternalLaunchChrome(launchViewModel.launch.value.let { it == null || it.route != null })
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
                    val launch by launchViewModel.launch.collectAsStateWithLifecycle()
                    val isExternalLaunch = launch == null || launch?.route != null
                    LaunchedEffect(isExternalLaunch) {
                        updateExternalLaunchChrome(isExternalLaunch)
                    }
                    launch.let {
                        if (it == null) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        } else {
                            key(it.serial) {
                                MarginalReaderApp(
                                    startRoute = it.route,
                                    onExit = {
                                        if (it.route != null) finishAndRemoveTask() else finish()
                                    },
                                )
                            }
                            LaunchedEffect(it) { if (it.missed) showMissed() }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!openTarget(intent)) launchViewModel.openFrontPage()
        updateExternalLaunchChrome(launchViewModel.launch.value.let { it == null || it.route != null })
    }

    /**
     * Configures system chrome for externally opened articles: disables recents task snapshots
     * (so the previous article never flashes on the next tap) and uses a shrink-and-fade close
     * transition instead of a sideways slide when returning to an opaque launcher reader page.
     */
    private fun updateExternalLaunchChrome(isExternal: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!isExternal)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (isExternal) {
                overrideActivityTransition(
                    OVERRIDE_TRANSITION_CLOSE,
                    R.anim.article_close_enter,
                    R.anim.article_close_exit,
                )
            } else {
                clearOverrideActivityTransition(OVERRIDE_TRANSITION_CLOSE)
            }
        }
    }

    /** Opens what [intent] names, if anything. */
    private fun openTarget(intent: Intent?): Boolean {
        if (intent == null) return false
        val url = runCatching { intent.getStringExtra(EXTRA_OPEN_URL) }.getOrNull()
        val openType = runCatching { intent.getStringExtra(EXTRA_OPEN_TYPE) }.getOrNull()
        val postId = runCatching { intent.getLongExtra(EXTRA_OPEN_POST_ID, -1L) }.getOrDefault(-1L)
        when {
            url != null && !com.marginalreader.app.data.remote.ApprovedUrls.isApproved(url) -> return false
            url != null && openType == OPEN_TYPE_EPISODE -> launchViewModel.openConversation(url)
            url != null -> launchViewModel.openPost(url)
            postId >= 0L -> launchViewModel.openPostId(postId)
            else -> return false
        }
        return true
    }

    private fun showMissed() {
        Toast.makeText(this, "Couldn't find that post. Here are the latest.", Toast.LENGTH_LONG).show()
    }

    companion object {
        const val EXTRA_OPEN_TYPE = "open_type"
        const val EXTRA_OPEN_URL = "open_url"
        const val EXTRA_OPEN_POST_ID = "open_post_id"
        const val OPEN_TYPE_POST = "post"
        const val OPEN_TYPE_EPISODE = "episode"
    }
}
