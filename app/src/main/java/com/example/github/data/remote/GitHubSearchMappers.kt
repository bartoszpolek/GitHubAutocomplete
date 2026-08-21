package com.example.github.data.remote

import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubUser

internal fun GitHubUserDto.toDomain(): GitHubUser = GitHubUser(
    id = id,
    login = login,
    avatarUrl = avatarUrl,
    htmlUrl = htmlUrl,
    accountType = when {
        type.equals("user", ignoreCase = true) -> GitHubAccountType.USER
        type.equals("organization", ignoreCase = true) -> GitHubAccountType.ORGANIZATION
        else -> GitHubAccountType.OTHER
    },
)

internal fun GitHubRepositoryDto.toDomain(): GitHubRepository = GitHubRepository(
    id = id,
    name = name,
    fullName = fullName,
    ownerLogin = owner.login,
    ownerAvatarUrl = owner.avatarUrl,
    description = description,
    htmlUrl = htmlUrl,
)
