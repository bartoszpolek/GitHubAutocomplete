package com.example.github.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubUser
import com.example.github.ui.theme.GitHubTheme

private val previewItems: List<GitHubSearchItem> = listOf(
    GitHubUser(
        id = 1,
        login = "octocat",
        avatarUrl = null,
        htmlUrl = "https://github.com/octocat",
        accountType = GitHubAccountType.USER,
    ),
    GitHubRepository(
        id = 2,
        name = "kotlin",
        fullName = "JetBrains/kotlin",
        ownerLogin = "JetBrains",
        ownerAvatarUrl = null,
        description = "The Kotlin programming language.",
        htmlUrl = "https://github.com/JetBrains/kotlin",
    ),
)

private class SearchStatePreviewProvider : PreviewParameterProvider<SearchUiState> {
    override val values = sequenceOf(
        SearchUiState(),
        SearchUiState(query = "ko", status = SearchStatus.TooShort(1)),
        SearchUiState(query = "kotlin", status = SearchStatus.Waiting),
        SearchUiState(query = "kotlin", status = SearchStatus.Loading),
        SearchUiState(query = "kotlin", status = SearchStatus.Results(previewItems)),
        SearchUiState(query = "missing", status = SearchStatus.Empty),
        SearchUiState(
            query = "kotlin",
            status = SearchStatus.Error(GitHubSearchError.NetworkUnavailable),
        ),
    )
}

@Preview(name = "Compact states", showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun CompactStatePreview(
    @PreviewParameter(SearchStatePreviewProvider::class) state: SearchUiState,
) {
    GitHubTheme(darkTheme = false) {
        GitHubSearchScreen(
            state = state,
            onIntent = {},
            onResultClick = {},
        )
    }
}

@Preview(name = "Expanded results", showBackground = true, widthDp = 840, heightDp = 720)
@Composable
private fun ExpandedResultsPreview() {
    GitHubTheme(darkTheme = false) {
        GitHubSearchScreen(
            state = SearchUiState(
                query = "kotlin",
                status = SearchStatus.Results(previewItems),
            ),
            onIntent = {},
            onResultClick = {},
        )
    }
}
