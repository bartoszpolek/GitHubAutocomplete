package com.example.github.domain.model

sealed interface GitHubSearchItem {
    val id: Long
    val stableKey: String
    val sortKey: String
    val htmlUrl: String
}

data class GitHubUser(
    override val id: Long,
    val login: String,
    val avatarUrl: String?,
    override val htmlUrl: String,
    val accountType: GitHubAccountType,
) : GitHubSearchItem {
    override val stableKey: String = "user:$id"
    override val sortKey: String = login
}

data class GitHubRepository(
    override val id: Long,
    val name: String,
    val fullName: String,
    val ownerLogin: String,
    val ownerAvatarUrl: String?,
    val description: String?,
    override val htmlUrl: String,
) : GitHubSearchItem {
    override val stableKey: String = "repo:$id"
    override val sortKey: String = name
}

enum class GitHubAccountType {
    USER,
    ORGANIZATION,
    OTHER,
}
