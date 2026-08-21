package com.example.github.data.repository

import com.example.github.data.remote.GitHubApi
import com.example.github.data.remote.GitHubSearchResponseDto
import com.example.github.data.remote.toDomain
import com.example.github.di.DefaultDispatcher
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser
import com.example.github.domain.repository.GitHubSearchRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class RemoteGitHubSearchRepository @Inject constructor(
    private val api: GitHubApi,
    @param:DefaultDispatcher
    private val defaultDispatcher: CoroutineDispatcher,
) : GitHubSearchRepository {
    override suspend fun searchUsers(query: String): GitHubSearchResult<GitHubUser> = executeSearch(
        request = {
            api.searchUsers(
                query = "$query in:login",
                perPage = RESULTS_PER_REQUEST,
            )
        },
        transform = { it.toDomain() },
    )

    override suspend fun searchRepositories(query: String): GitHubSearchResult<GitHubRepository> = executeSearch(
        request = {
            api.searchRepositories(
                query = "$query in:name",
                perPage = RESULTS_PER_REQUEST,
            )
        },
        transform = { it.toDomain() },
    )

    private suspend fun <Dto, Domain> executeSearch(
        request: suspend () -> Response<GitHubSearchResponseDto<Dto>>,
        transform: (Dto) -> Domain,
    ): GitHubSearchResult<Domain> {
        return try {
            val response = request()
            if (!response.isSuccessful) {
                return GitHubSearchResult.Failure(response.toSearchError())
            }

            val body = response.body()
                ?: return GitHubSearchResult.Failure(GitHubSearchError.Unexpected)

            GitHubSearchResult.Success(
                // Keep mapping off the main thread if the result limit or mapper complexity grows.
                items = withContext(defaultDispatcher) {
                    body.items.map(transform)
                },
                isIncomplete = body.isIncomplete,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: IOException) {
            GitHubSearchResult.Failure(GitHubSearchError.NetworkUnavailable)
        } catch (_: Exception) {
            GitHubSearchResult.Failure(GitHubSearchError.Unexpected)
        }
    }

    private fun Response<*>.toSearchError(): GitHubSearchError = when (code()) {
        403, 429 -> GitHubSearchError.RateLimited
        422 -> GitHubSearchError.InvalidQuery
        in 500..599 -> GitHubSearchError.ServiceUnavailable
        else -> GitHubSearchError.Unexpected
    }

    private companion object {
        const val RESULTS_PER_REQUEST = 50
    }
}
