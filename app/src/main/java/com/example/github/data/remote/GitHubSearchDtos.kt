package com.example.github.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GitHubSearchResponseDto<T>(
    @SerialName("incomplete_results")
    val isIncomplete: Boolean,
    val items: List<T>,
)

@Serializable
data class GitHubUserDto(
    val id: Long,
    val login: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("html_url")
    val htmlUrl: String,
    val type: String,
)

@Serializable
data class GitHubRepositoryDto(
    val id: Long,
    val name: String,
    @SerialName("full_name")
    val fullName: String,
    val owner: GitHubOwnerDto,
    val description: String? = null,
    @SerialName("html_url")
    val htmlUrl: String,
)

@Serializable
data class GitHubOwnerDto(
    val login: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
)
