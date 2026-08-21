package com.example.github.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.github.R
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.presentation.components.GitHubAutocomplete

@Composable
fun GitHubSearchScreen(
    state: SearchUiState,
    onIntent: (SearchIntent) -> Unit,
    onResultClick: (GitHubSearchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 24.dp),
            ) {
                Text(
                    text = stringResource(R.string.search_title),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(20.dp))
                GitHubAutocomplete(
                    state = state,
                    onQueryChange = { onIntent(SearchIntent.QueryChanged(it)) },
                    onClear = { onIntent(SearchIntent.ClearClicked) },
                    onRetry = { onIntent(SearchIntent.RetryClicked) },
                    onResultClick = onResultClick,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
