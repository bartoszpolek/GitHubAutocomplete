package com.example.github.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.usecase.SearchGitHubUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

internal const val SEARCH_QUERY_KEY = "search_query"

@HiltViewModel
class GitHubSearchViewModel @Inject constructor(
    private val searchGitHub: SearchGitHubUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val restoredQuery: String = savedStateHandle[SEARCH_QUERY_KEY] ?: ""
    private val _uiState = MutableStateFlow(
        SearchUiState(
            query = restoredQuery,
            status = statusBeforeSearch(restoredQuery.trim()),
        ),
    )
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        val query = restoredQuery.trim()
        if (statusBeforeSearch(query) is SearchStatus.Waiting) {
            startSearch(query, withDebounce = true)
        }
    }

    fun onIntent(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> updateQuery(intent.value)
            SearchIntent.ClearClicked -> updateQuery("")
            SearchIntent.RetryClicked -> retry()
        }
    }

    private fun updateQuery(rawQuery: String) {
        savedStateHandle[SEARCH_QUERY_KEY] = rawQuery
        val newNormalizedQuery = rawQuery.trim()

        if (newNormalizedQuery == _uiState.value.query.trim()) {
            _uiState.update { it.copy(query = rawQuery) }
            return
        }

        searchJob?.cancel()
        val status = statusBeforeSearch(newNormalizedQuery)
        _uiState.value = SearchUiState(
            query = rawQuery,
            status = status,
        )

        if (status is SearchStatus.Waiting) {
            startSearch(newNormalizedQuery, withDebounce = true)
        }
    }

    private fun retry() {
        if (_uiState.value.status !is SearchStatus.Error) return

        val query = _uiState.value.query.trim()
        if (statusBeforeSearch(query) is SearchStatus.Waiting) {
            startSearch(query, withDebounce = false)
        }
    }

    private fun startSearch(query: String, withDebounce: Boolean) {
        searchJob?.cancel()
        updateStatus(
            query = query,
            status = if (withDebounce) SearchStatus.Waiting else SearchStatus.Loading,
        )
        searchJob = viewModelScope.launch {
            if (withDebounce) {
                delay(SEARCH_DEBOUNCE)
                updateStatus(query, SearchStatus.Loading)
            }

            val result = searchGitHub(query)
            updateStatus(query, result.toSearchStatus())
        }
    }

    private fun updateStatus(query: String, status: SearchStatus) {
        if (query == _uiState.value.query.trim()) {
            _uiState.update { it.copy(status = status) }
        }
    }

    private fun GitHubSearchResult<GitHubSearchItem>.toSearchStatus(): SearchStatus = when (this) {
        is GitHubSearchResult.Success -> if (items.isEmpty()) {
            SearchStatus.Empty
        } else {
            SearchStatus.Results(items)
        }

        is GitHubSearchResult.Failure -> SearchStatus.Error(error)
    }

    private fun statusBeforeSearch(query: String): SearchStatus = when {
        query.isEmpty() -> SearchStatus.Idle
        query.length < MIN_QUERY_LENGTH -> SearchStatus.TooShort(
            remainingCharacters = MIN_QUERY_LENGTH - query.length,
        )

        else -> SearchStatus.Waiting
    }

    private companion object {
        const val MIN_QUERY_LENGTH = 3
        val SEARCH_DEBOUNCE = 500.milliseconds
    }
}
