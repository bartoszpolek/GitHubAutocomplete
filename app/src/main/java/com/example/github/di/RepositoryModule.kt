package com.example.github.di

import com.example.github.data.repository.RemoteGitHubSearchRepository
import com.example.github.domain.repository.GitHubSearchRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindGitHubSearchRepository(
        repository: RemoteGitHubSearchRepository,
    ): GitHubSearchRepository
}
