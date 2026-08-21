package com.example.github.domain.model

sealed interface GitHubSearchError {
    data object NetworkUnavailable : GitHubSearchError

    data object RateLimited : GitHubSearchError

    data object InvalidQuery : GitHubSearchError

    data object ServiceUnavailable : GitHubSearchError

    data object Unexpected : GitHubSearchError
}
