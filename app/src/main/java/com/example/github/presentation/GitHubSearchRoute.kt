package com.example.github.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.github.domain.model.GitHubSearchItem

@Composable
fun GitHubSearchRoute(
    onResultClick: (GitHubSearchItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GitHubSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    GitHubSearchScreen(
        state = state,
        onIntent = viewModel::onIntent,
        onResultClick = onResultClick,
        modifier = modifier,
    )
}
