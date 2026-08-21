
package com.example.github

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import com.example.github.presentation.GitHubSearchRoute
import com.example.github.ui.theme.GitHubTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GitHubTheme {
                GitHubApp()
            }
        }
    }
}

@Composable
fun GitHubApp() {
    val uriHandler = LocalUriHandler.current
    GitHubSearchRoute(
        onResultClick = { uriHandler.openUri(it.htmlUrl) },
    )
}
