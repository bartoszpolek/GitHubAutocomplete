package com.example.github.data.repository

import com.example.github.data.remote.GitHubApi
import com.example.github.data.remote.GitHubOwnerDto
import com.example.github.data.remote.GitHubRepositoryDto
import com.example.github.data.remote.GitHubSearchResponseDto
import com.example.github.data.remote.GitHubUserDto
import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteGitHubSearchRepositoryTest {
    private val api = mockk<GitHubApi>()
    private lateinit var testDispatcher: TestDispatcher
    private lateinit var repository: RemoteGitHubSearchRepository

    @Before
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        repository = RemoteGitHubSearchRepository(
            api = api,
            defaultDispatcher = testDispatcher,
        )
    }

    @Test
    fun `user search sends a login-qualified query`() = runTest(testDispatcher) {
        givenUsersResponse()

        repository.searchUsers("octocat")

        coVerify(exactly = 1) {
            api.searchUsers(
                query = "octocat in:login",
                perPage = 50,
                page = 1,
            )
        }
    }

    @Test
    fun `user search maps API users to domain models`() = runTest(testDispatcher) {
        givenUsersResponse(items = listOf(octocatUserDto()))

        val result = repository.searchUsers("octocat").requireSuccess()

        assertEquals(
            GitHubUser(
                id = 1,
                login = "octocat",
                avatarUrl = "https://avatars.githubusercontent.com/u/1",
                htmlUrl = "https://github.com/octocat",
                accountType = GitHubAccountType.USER,
            ),
            result.items.single(),
        )
    }

    @Test
    fun `repository search sends a name-qualified query`() = runTest(testDispatcher) {
        givenRepositoriesResponse()

        repository.searchRepositories("kotlin")

        coVerify(exactly = 1) {
            api.searchRepositories(
                query = "kotlin in:name",
                perPage = 50,
                page = 1,
            )
        }
    }

    @Test
    fun `repository search maps API repositories to domain models`() = runTest(testDispatcher) {
        givenRepositoriesResponse(items = listOf(helloWorldRepositoryDto()))

        val result = repository.searchRepositories("hello").requireSuccess()

        assertEquals(
            GitHubRepository(
                id = 10,
                name = "Hello-World",
                fullName = "octocat/Hello-World",
                ownerLogin = "octocat",
                ownerAvatarUrl = "https://avatars.githubusercontent.com/u/1",
                description = "My first repository",
                htmlUrl = "https://github.com/octocat/Hello-World",
            ),
            result.items.single(),
        )
    }

    @Test
    fun `partial GitHub response remains marked as incomplete`() = runTest(testDispatcher) {
        givenUsersResponse(isIncomplete = true)

        val result = repository.searchUsers("octocat").requireSuccess()

        assertTrue(result.isIncomplete)
    }

    @Test
    fun `successful response without a body returns unexpected error`() = runTest(testDispatcher) {
        givenUsersResponseWithoutBody()

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.Unexpected),
            result,
        )
    }

    @Test
    fun `network failure returns network unavailable error`() = runTest(testDispatcher) {
        coEvery { api.searchUsers(any(), any(), any()) } throws IOException()

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable),
            result,
        )
    }

    @Test
    fun `non-network exception returns unexpected error`() = runTest(testDispatcher) {
        coEvery { api.searchRepositories(any(), any(), any()) } throws IllegalStateException()

        val result = repository.searchRepositories("kotlin")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.Unexpected),
            result,
        )
    }

    @Test
    fun `HTTP 422 response returns invalid query error`() = runTest(testDispatcher) {
        givenUsersError(statusCode = 422)

        val result = repository.searchUsers("invalid query")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.InvalidQuery),
            result,
        )
    }

    @Test
    fun `HTTP 503 response returns service unavailable error`() = runTest(testDispatcher) {
        givenUsersError(statusCode = 503)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.ServiceUnavailable),
            result,
        )
    }

    @Test
    fun `HTTP 429 response returns rate limited error`() = runTest(testDispatcher) {
        givenUsersError(statusCode = 429)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.RateLimited),
            result,
        )
    }

    @Test
    fun `HTTP 403 response returns rate limited error`() = runTest(testDispatcher) {
        givenUsersError(statusCode = 403)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.RateLimited),
            result,
        )
    }

    private fun givenUsersResponse(
        items: List<GitHubUserDto> = emptyList(),
        isIncomplete: Boolean = false,
    ) {
        coEvery { api.searchUsers(any(), any(), any()) } returns Response.success(
            GitHubSearchResponseDto(
                isIncomplete = isIncomplete,
                items = items,
            ),
        )
    }

    private fun givenRepositoriesResponse(
        items: List<GitHubRepositoryDto> = emptyList(),
    ) {
        coEvery { api.searchRepositories(any(), any(), any()) } returns Response.success(
            GitHubSearchResponseDto(
                isIncomplete = false,
                items = items,
            ),
        )
    }

    private fun givenUsersError(statusCode: Int) {
        coEvery { api.searchUsers(any(), any(), any()) } returns Response.error(
            statusCode,
            "".toResponseBody(),
        )
    }

    private fun givenUsersResponseWithoutBody() {
        coEvery { api.searchUsers(any(), any(), any()) } returns
            Response.success<GitHubSearchResponseDto<GitHubUserDto>>(null)
    }

    private fun octocatUserDto() = GitHubUserDto(
        id = 1,
        login = "octocat",
        avatarUrl = "https://avatars.githubusercontent.com/u/1",
        htmlUrl = "https://github.com/octocat",
        type = "User",
    )

    private fun helloWorldRepositoryDto() = GitHubRepositoryDto(
        id = 10,
        name = "Hello-World",
        fullName = "octocat/Hello-World",
        owner = GitHubOwnerDto(
            login = "octocat",
            avatarUrl = "https://avatars.githubusercontent.com/u/1",
        ),
        description = "My first repository",
        htmlUrl = "https://github.com/octocat/Hello-World",
    )

    private fun <T> GitHubSearchResult<T>.requireSuccess(): GitHubSearchResult.Success<T> = when (this) {
        is GitHubSearchResult.Success -> this
        is GitHubSearchResult.Failure -> throw AssertionError("Expected success but was $this")
    }
}
