package com.example.github.data.remote

import okhttp3.Interceptor
import okhttp3.Response

object GitHubHeadersInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
            .newBuilder()
            .header(ACCEPT_HEADER, GITHUB_JSON_MEDIA_TYPE)
            .header(API_VERSION_HEADER, API_VERSION)
            .header(USER_AGENT_HEADER, USER_AGENT)
            .build()

        return chain.proceed(request)
    }

    private const val ACCEPT_HEADER = "Accept"
    private const val GITHUB_JSON_MEDIA_TYPE = "application/vnd.github+json"
    private const val API_VERSION_HEADER = "X-GitHub-Api-Version"
    private const val API_VERSION = "2026-03-10"
    private const val USER_AGENT_HEADER = "User-Agent"
    private const val USER_AGENT = "GitHubAutocomplete-Android"
}
