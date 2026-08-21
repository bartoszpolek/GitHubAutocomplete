package com.example.github.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface GitHubApi {
    @GET("search/users")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("per_page") perPage: Int,
        @Query("page") page: Int = FIRST_PAGE,
    ): Response<GitHubSearchResponseDto<GitHubUserDto>>

    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("per_page") perPage: Int,
        @Query("page") page: Int = FIRST_PAGE,
    ): Response<GitHubSearchResponseDto<GitHubRepositoryDto>>

    companion object {
        private const val FIRST_PAGE = 1
    }
}
