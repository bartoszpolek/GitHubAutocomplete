package com.example.github.presentation.search

sealed interface SearchIntent {
    data class QueryChanged(
        val value: String,
    ) : SearchIntent

    data object ClearClicked : SearchIntent

    data object RetryClicked : SearchIntent
}
