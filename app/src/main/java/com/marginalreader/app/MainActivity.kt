package com.marginalreader.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.marginalreader.app.ui.navigation.MarginalReaderApp
import com.marginalreader.app.ui.theme.MarginalReaderTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MarginalReaderTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MarginalReaderApp()
                }
            }
        }
    }
}
