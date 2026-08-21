package com.example.github.domain.usecase

import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser
import com.example.github.domain.repository.GitHubSearchRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject

class SearchGitHubUseCase @Inject constructor(
    private val repository: GitHubSearchRepository,
) {
    suspend operator fun invoke(query: String): GitHubSearchResult<GitHubSearchItem> = coroutineScope {
        val users = async { repository.searchUsers(query) }
        val repositories = async { repository.searchRepositories(query) }

        combine(
            usersResult = users.await(),
            repositoriesResult = repositories.await(),
        )
    }

    private fun combine(
        usersResult: GitHubSearchResult<GitHubUser>,
        repositoriesResult: GitHubSearchResult<GitHubRepository>,
    ): GitHubSearchResult<GitHubSearchItem> = when (usersResult) {
        is GitHubSearchResult.Failure -> usersResult
        is GitHubSearchResult.Success -> when (repositoriesResult) {
            is GitHubSearchResult.Failure -> repositoriesResult
            is GitHubSearchResult.Success -> combineSuccessfulResults(
                usersResult = usersResult,
                repositoriesResult = repositoriesResult,
            )
        }
    }

    private fun combineSuccessfulResults(
        usersResult: GitHubSearchResult.Success<GitHubUser>,
        repositoriesResult: GitHubSearchResult.Success<GitHubRepository>,
    ): GitHubSearchResult.Success<GitHubSearchItem> {
        val combinedItems = buildList {
            addAll(usersResult.items)
            addAll(repositoriesResult.items)
        }

        return GitHubSearchResult.Success(
            items = combinedItems
                .sortedWith(SEARCH_ITEM_COMPARATOR)
                .take(MAX_COMBINED_RESULTS),
        )
    }

    private companion object {
        const val MAX_COMBINED_RESULTS = 50

        val SEARCH_ITEM_COMPARATOR: Comparator<GitHubSearchItem> =
            compareBy(String.CASE_INSENSITIVE_ORDER, GitHubSearchItem::sortKey)
                .thenBy(GitHubSearchItem::sortKey)
                .thenBy(GitHubSearchItem::stableKey)
    }
}
