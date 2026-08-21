package com.example.github.domain.repository

import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchResult
import com.example.github.domain.model.GitHubUser

interface GitHubSearchRepository {
    suspend fun searchUsers(query: String): GitHubSearchResult<GitHubUser>

    suspend fun searchRepositories(query: String): GitHubSearchResult<GitHubRepository>
}
