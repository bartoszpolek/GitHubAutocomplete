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
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class RemoteGitHubSearchRepositoryTest {
    private val api = mockk<GitHubApi>()
    private lateinit var repository: RemoteGitHubSearchRepository

    @Before
    fun setUp() {
        repository = RemoteGitHubSearchRepository(
            api = api,
        )
    }

    @Test
    fun `user search sends a login-qualified query`() = runTest {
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
    fun `user search maps API users to domain models`() = runTest {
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
    fun `repository search sends a name-qualified query`() = runTest {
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
    fun `repository search maps API repositories to domain models`() = runTest {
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
    fun `successful response without a body returns unexpected error`() = runTest {
        givenUsersResponseWithoutBody()

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.Unexpected),
            result,
        )
    }

    @Test
    fun `network failure returns network unavailable error`() = runTest {
        coEvery { api.searchUsers(any(), any(), any()) } throws IOException()

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable),
            result,
        )
    }

    @Test
    fun `non-network exception returns unexpected error`() = runTest {
        coEvery { api.searchRepositories(any(), any(), any()) } throws IllegalStateException()

        val result = repository.searchRepositories("kotlin")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.Unexpected),
            result,
        )
    }

    @Test
    fun `HTTP 422 response returns invalid query error`() = runTest {
        givenUsersError(statusCode = 422)

        val result = repository.searchUsers("invalid query")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.InvalidQuery),
            result,
        )
    }

    @Test
    fun `HTTP 503 response returns service unavailable error`() = runTest {
        givenUsersError(statusCode = 503)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.ServiceUnavailable),
            result,
        )
    }

    @Test
    fun `HTTP 429 response returns rate limited error`() = runTest {
        givenUsersError(statusCode = 429)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.RateLimited),
            result,
        )
    }

    @Test
    fun `HTTP 403 response returns rate limited error`() = runTest {
        givenUsersError(statusCode = 403)

        val result = repository.searchUsers("octocat")

        assertEquals(
            GitHubSearchResult.Failure(GitHubSearchError.RateLimited),
            result,
        )
    }

    private fun givenUsersResponse(
        items: List<GitHubUserDto> = emptyList(),
    ) {
        coEvery { api.searchUsers(any(), any(), any()) } returns Response.success(
            GitHubSearchResponseDto(
                items = items,
            ),
        )
    }

    private fun givenRepositoriesResponse(
        items: List<GitHubRepositoryDto> = emptyList(),
    ) {
        coEvery { api.searchRepositories(any(), any(), any()) } returns Response.success(
            GitHubSearchResponseDto(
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
            Response.success(null)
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
