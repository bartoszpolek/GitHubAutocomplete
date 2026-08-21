package com.example.github.presentation.search

import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem

data class SearchUiState(
    val query: String = "",
    val status: SearchStatus = SearchStatus.Idle,
)

sealed interface SearchStatus {
    data object Idle : SearchStatus

    data class TooShort(
        val remainingCharacters: Int,
    ) : SearchStatus

    data object Waiting : SearchStatus

    data object Loading : SearchStatus

    data class Results(
        val items: List<GitHubSearchItem>,
    ) : SearchStatus

    data object Empty : SearchStatus

    data class Error(
        val error: GitHubSearchError,
    ) : SearchStatus
}
