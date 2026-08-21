package com.example.github.domain.model

sealed interface GitHubSearchResult<out T> {
    data class Success<T>(
        val items: List<T>,
        val isIncomplete: Boolean,
    ) : GitHubSearchResult<T>

    data class Failure(
        val error: GitHubSearchError,
    ) : GitHubSearchResult<Nothing>
}
