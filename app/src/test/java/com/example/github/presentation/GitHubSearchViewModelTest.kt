package com.example.github.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser
import com.example.github.domain.usecase.SearchGitHubUseCase
import com.example.github.testutil.MainDispatcherRule
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class GitHubSearchViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val searchGitHub = mockk<SearchGitHubUseCase>()
    private lateinit var viewModel: GitHubSearchViewModel

    @Before
    fun setUp() {
        viewModel = GitHubSearchViewModel(
            searchGitHub = searchGitHub,
            savedStateHandle = SavedStateHandle(),
        )
    }

    @Test
    fun `short and blank queries do not start a search`() = runViewModelTest {
        viewModel.uiState.test {
            assertEquals(SearchStatus.Idle, awaitItem().status)

            viewModel.onIntent(SearchIntent.QueryChanged("ab"))
            assertEquals(SearchStatus.TooShort(remainingCharacters = 1), awaitItem().status)

            viewModel.onIntent(SearchIntent.QueryChanged("   "))
            assertEquals(SearchStatus.Idle, awaitItem().status)

            coVerify(exactly = 0) { searchGitHub(any()) }
        }
    }

    @Test
    fun `search starts after debounce and shows its result`() = runViewModelTest {
        val response = CompletableDeferred<GitHubSearchResult<GitHubSearchItem>>()
        coEvery { searchGitHub("octocat") } coAnswers { response.await() }

        viewModel.uiState.test {
            awaitItem()
            viewModel.onIntent(SearchIntent.QueryChanged("  octocat  "))
            assertEquals(SearchStatus.Waiting, awaitItem().status)

            advanceTimeBy(499.milliseconds)
            runCurrent()
            coVerify(exactly = 0) { searchGitHub(any()) }

            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(SearchStatus.Loading, awaitItem().status)

            response.complete(success(user("octocat")))
            runCurrent()

            val results = awaitStatus<SearchStatus.Results>()
            assertEquals(listOf("octocat"), results.items.map(GitHubSearchItem::sortKey))
        }
    }

    @Test
    fun `latest query replaces an unfinished search`() = runViewModelTest {
        val firstResponse = CompletableDeferred<GitHubSearchResult<GitHubSearchItem>>()
        val latestResponse = CompletableDeferred<GitHubSearchResult<GitHubSearchItem>>()
        coEvery { searchGitHub("abc") } coAnswers { firstResponse.await() }
        coEvery { searchGitHub("abcd") } coAnswers { latestResponse.await() }

        viewModel.uiState.test {
            awaitItem()
            viewModel.onIntent(SearchIntent.QueryChanged("abc"))
            assertEquals(SearchStatus.Waiting, awaitItem().status)
            advanceTimeBy(500.milliseconds)
            runCurrent()
            assertEquals(SearchStatus.Loading, awaitItem().status)

            viewModel.onIntent(SearchIntent.QueryChanged("abcd"))
            assertEquals(SearchStatus.Waiting, awaitItem().status)
            advanceTimeBy(500.milliseconds)
            runCurrent()
            assertEquals(SearchStatus.Loading, awaitItem().status)

            latestResponse.complete(success(user("latest")))
            runCurrent()
            val results = awaitStatus<SearchStatus.Results>()
            assertEquals(listOf("latest"), results.items.map(GitHubSearchItem::sortKey))

            firstResponse.complete(success(user("stale")))
            runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun `clearing the query removes previous results`() = runViewModelTest {
        coEvery { searchGitHub("octocat") } returns success(user("octocat"))

        viewModel.uiState.test {
            awaitItem()
            viewModel.onIntent(SearchIntent.QueryChanged("octocat"))
            awaitStatus<SearchStatus.Waiting>()
            advanceTimeBy(500.milliseconds)
            runCurrent()
            awaitStatus<SearchStatus.Results>()

            viewModel.onIntent(SearchIntent.ClearClicked)

            assertEquals(SearchUiState(), awaitItem())
        }
    }

    @Test
    fun `empty response shows the empty state`() = runViewModelTest {
        coEvery { searchGitHub("missing") } returns success()

        viewModel.uiState.test {
            awaitItem()
            viewModel.onIntent(SearchIntent.QueryChanged("missing"))
            awaitStatus<SearchStatus.Waiting>()
            advanceTimeBy(500.milliseconds)
            runCurrent()

            awaitStatus<SearchStatus.Empty>()
        }
    }

    @Test
    fun `retry repeats a failed search without another debounce`() = runViewModelTest {
        coEvery { searchGitHub("octocat") } returnsMany listOf(
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable),
            success(user("octocat")),
        )

        viewModel.uiState.test {
            awaitItem()
            viewModel.onIntent(SearchIntent.QueryChanged("octocat"))
            awaitStatus<SearchStatus.Waiting>()
            advanceTimeBy(500.milliseconds)
            runCurrent()
            assertEquals(
                GitHubSearchError.NetworkUnavailable,
                awaitStatus<SearchStatus.Error>().error,
            )

            viewModel.onIntent(SearchIntent.RetryClicked)
            runCurrent()

            awaitStatus<SearchStatus.Results>()
            coVerify(exactly = 2) { searchGitHub("octocat") }
        }
    }

    private fun runViewModelTest(testBody: suspend TestScope.() -> Unit) = runTest(
        context = mainDispatcherRule.testDispatcher,
    ) {
        testBody()
    }

    private suspend inline fun <reified T : SearchStatus> ReceiveTurbine<SearchUiState>.awaitStatus(): T {
        while (true) {
            val status = awaitItem().status
            if (status is T) return status
        }
    }

    private fun success(
        vararg items: GitHubSearchItem,
    ): GitHubSearchResult.Success<GitHubSearchItem> = GitHubSearchResult.Success(items.toList())

    private fun user(login: String) = GitHubUser(
        id = login.hashCode().toLong(),
        login = login,
        avatarUrl = null,
        htmlUrl = "https://github.com/$login",
        accountType = GitHubAccountType.USER,
    )
}
