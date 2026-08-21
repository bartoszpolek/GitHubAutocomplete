package com.example.github.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.github.R
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.presentation.SearchIntent
import com.example.github.presentation.SearchStatus
import com.example.github.presentation.SearchUiState

internal const val CLEAR_SEARCH_TAG = "clear_search"
internal const val RETRY_SEARCH_TAG = "retry_search"

@Composable
fun GitHubAutocomplete(
    state: SearchUiState,
    onIntent: (SearchIntent) -> Unit,
    onResultClick: (GitHubSearchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var isSearchFocused by remember { mutableStateOf(false) }

    BackHandler(enabled = isSearchFocused) {
        focusManager.clearFocus()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(focusManager) {
                detectTapGestures { focusManager.clearFocus() }
            },
    ) {
        SearchField(
            query = state.query,
            onQueryChanged = { onIntent(SearchIntent.QueryChanged(it)) },
            onClear = { onIntent(SearchIntent.ClearClicked) },
            onFocusChanged = { isSearchFocused = it },
            focusManager = focusManager,
        )
        Spacer(Modifier.height(12.dp))
        SearchStatusContent(
            status = state.status,
            onRetry = { onIntent(SearchIntent.RetryClicked) },
            onResultClick = {
                focusManager.clearFocus()
                onResultClick(it)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChanged: (String) -> Unit,
    onClear: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    focusManager: FocusManager,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChanged,
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChanged(it.isFocused) },
        label = { Text(stringResource(R.string.search_field_label)) },
        placeholder = { Text(stringResource(R.string.search_field_placeholder)) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.testTag(CLEAR_SEARCH_TAG),
                ) {
                    Text(stringResource(R.string.search_clear))
                }
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
    )
}

@Composable
private fun SearchStatusContent(
    status: SearchStatus,
    onRetry: () -> Unit,
    onResultClick: (GitHubSearchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        SearchStatus.Idle -> StatusMessage(
            text = stringResource(R.string.search_idle_message),
            modifier = modifier,
        )

        is SearchStatus.TooShort -> StatusMessage(
            text = pluralStringResource(
                R.plurals.search_too_short_message,
                status.remainingCharacters,
                status.remainingCharacters,
            ),
            modifier = modifier,
        )

        SearchStatus.Waiting -> StatusMessage(
            text = stringResource(R.string.search_waiting_message),
            modifier = modifier,
        )

        SearchStatus.Loading -> LoadingState(modifier)
        is SearchStatus.Results -> ResultsList(
            items = status.items,
            onResultClick = onResultClick,
            modifier = modifier,
        )

        SearchStatus.Empty -> EmptyState(modifier)
        is SearchStatus.Error -> ErrorState(
            error = status.error,
            onRetry = onRetry,
            modifier = modifier,
        )
    }
}

@Composable
private fun StatusMessage(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopStart,
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.search_loading_message),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ResultsList(
    items: List<GitHubSearchItem>,
    onResultClick: (GitHubSearchItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = pluralStringResource(
                R.plurals.search_results_count,
                items.size,
                items.size,
            ),
            modifier = Modifier
                .padding(bottom = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        LazyColumn(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.stableKey },
            ) { index, item ->
                SearchResultRow(
                    item = item,
                    onClick = { onResultClick(item) },
                )
                if (index < items.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    MessagePanel(
        title = stringResource(R.string.search_empty_title),
        message = stringResource(R.string.search_empty_message),
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun ErrorState(
    error: GitHubSearchError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message = stringResource(
        when (error) {
            GitHubSearchError.NetworkUnavailable -> R.string.search_error_network
            GitHubSearchError.RateLimited -> R.string.search_error_rate_limited
            GitHubSearchError.InvalidQuery -> R.string.search_error_invalid_query
            GitHubSearchError.ServiceUnavailable -> R.string.search_error_service_unavailable
            GitHubSearchError.Unexpected -> R.string.search_error_unexpected
        },
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier.testTag(RETRY_SEARCH_TAG),
        ) {
            Text(stringResource(R.string.search_retry))
        }
    }
}

@Composable
private fun MessagePanel(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}
