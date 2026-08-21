package com.example.github.domain.usecase

import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser
import com.example.github.domain.repository.GitHubSearchRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchGitHubUseCaseTest {
    private val repository = mockk<GitHubSearchRepository>()
    private lateinit var searchGitHub: SearchGitHubUseCase

    @Before
    fun setUp() {
        coEvery { repository.searchUsers(any()) } returns usersSuccess()
        coEvery { repository.searchRepositories(any()) } returns repositoriesSuccess()
        searchGitHub = SearchGitHubUseCase(repository)
    }

    @Test
    fun `combines users and repositories in alphabetical order`() = runTest {
        givenUsers(user(id = 1, login = "zeta"), user(id = 2, login = "alpha"))
        givenRepositories(repository(id = 3, name = "Beta"), repository(id = 4, name = "aardvark"))

        val result = searchGitHub("android").requireSuccess()

        assertEquals(
            listOf("aardvark", "alpha", "Beta", "zeta"),
            result.items.map(GitHubSearchItem::sortKey),
        )
    }

    @Test
    fun `sorting is deterministic when names differ only by letter case or item type`() = runTest {
        givenUsers(
            user(id = 7, login = "alpha"),
            user(id = 3, login = "Alpha"),
        )
        givenRepositories(repository(id = 7, name = "alpha"))

        val result = searchGitHub("alpha").requireSuccess()

        assertEquals(
            listOf("user:3", "repo:7", "user:7"),
            result.items.map(GitHubSearchItem::stableKey),
        )
    }

    @Test
    fun `combined result contains at most fifty items`() = runTest {
        givenUsers(*Array(30) { index -> user(id = index.toLong(), login = "user-$index") })
        givenRepositories(
            *Array(30) { index -> repository(id = index.toLong(), name = "repository-$index") },
        )

        val result = searchGitHub("popular").requireSuccess()

        assertEquals(50, result.items.size)
    }

    @Test
    fun `same query is sent to user and repository searches`() = runTest {
        searchGitHub("android")

        coVerify(exactly = 1) { repository.searchUsers("android") }
        coVerify(exactly = 1) { repository.searchRepositories("android") }
    }

    @Test
    fun `empty responses produce an empty successful result`() = runTest {
        val result = searchGitHub("missing").requireSuccess()

        assertTrue(result.items.isEmpty())
    }

    @Test
    fun `user search failure prevents returning repository results`() = runTest {
        coEvery { repository.searchUsers(any()) } returns
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable)
        givenRepositories(repository(id = 1, name = "available-result"))

        val result = searchGitHub("android")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable),
            result,
        )
    }

    @Test
    fun `repository search failure prevents returning user results`() = runTest {
        givenUsers(user(id = 1, login = "available-user"))
        coEvery { repository.searchRepositories(any()) } returns
            GitHubSearchResult.Failure(GitHubSearchError.ServiceUnavailable)

        val result = searchGitHub("android")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.ServiceUnavailable),
            result,
        )
    }

    private fun givenUsers(vararg users: GitHubUser) {
        coEvery { repository.searchUsers(any()) } returns usersSuccess(users.toList())
    }

    private fun givenRepositories(vararg repositories: GitHubRepository) {
        coEvery { repository.searchRepositories(any()) } returns repositoriesSuccess(repositories.toList())
    }

    private fun usersSuccess(
        items: List<GitHubUser> = emptyList(),
    ) = GitHubSearchResult.Success(items = items)

    private fun repositoriesSuccess(
        items: List<GitHubRepository> = emptyList(),
    ) = GitHubSearchResult.Success(items = items)

    private fun user(id: Long, login: String) = GitHubUser(
        id = id,
        login = login,
        avatarUrl = null,
        htmlUrl = "https://github.com/$login",
        accountType = GitHubAccountType.USER,
    )

    private fun repository(id: Long, name: String) = GitHubRepository(
        id = id,
        name = name,
        fullName = "owner/$name",
        ownerLogin = "owner",
        ownerAvatarUrl = null,
        description = null,
        htmlUrl = "https://github.com/owner/$name",
    )

    private fun GitHubSearchResult<GitHubSearchItem>.requireSuccess() = when (this) {
        is GitHubSearchResult.Success -> this
        is GitHubSearchResult.Failure -> throw AssertionError("Expected success but was $this")
    }
}
