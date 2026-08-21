package com.example.github.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.github.R
import com.example.github.domain.model.GitHubAccountType
import com.example.github.domain.model.GitHubRepository
import com.example.github.domain.model.GitHubSearchError
import com.example.github.domain.model.GitHubSearchItem
import com.example.github.domain.model.GitHubUser
import com.example.github.presentation.SearchIntent
import com.example.github.presentation.SearchStatus
import com.example.github.presentation.SearchUiState
import com.example.github.ui.theme.GitHubTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GitHubAutocompleteTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `typing and clearing a query updates the search field`() {
        composeRule.setContent {
            var state by remember { mutableStateOf(SearchUiState()) }

            GitHubTheme {
                GitHubAutocomplete(
                    state = state,
                    onIntent = { intent ->
                        state = when (intent) {
                            is SearchIntent.QueryChanged -> state.copy(query = intent.value)
                            SearchIntent.ClearClicked -> SearchUiState()
                            SearchIntent.RetryClicked -> state
                        }
                    },
                    onResultClick = {},
                )
            }
        }

        composeRule.onNode(hasSetTextAction()).performTextInput("android")
        composeRule.onNode(hasSetTextAction()).assertTextEquals("android")

        composeRule.onNodeWithTag(CLEAR_SEARCH_TAG).performClick()

        composeRule.onNode(hasSetTextAction()).assertTextEquals("")
    }

    @Test
    fun `results show their type and can be selected`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val user = GitHubUser(
            id = 1,
            login = "alice-dev",
            avatarUrl = null,
            htmlUrl = "https://github.com/alice-dev",
            accountType = GitHubAccountType.USER,
        )
        val repository = GitHubRepository(
            id = 2,
            name = "compose-search",
            fullName = "sample/compose-search",
            ownerLogin = "sample",
            ownerAvatarUrl = null,
            description = "A small search component",
            htmlUrl = "https://github.com/sample/compose-search",
        )
        var selectedItem: GitHubSearchItem? = null

        composeRule.setContent {
            GitHubTheme {
                GitHubAutocomplete(
                    state = SearchUiState(
                        query = "compose",
                        status = SearchStatus.Results(listOf(user, repository)),
                    ),
                    onIntent = {},
                    onResultClick = { selectedItem = it },
                )
            }
        }

        composeRule
            .onNodeWithText(context.getString(R.string.search_result_user))
            .assertIsDisplayed()
        composeRule
            .onNodeWithText(context.getString(R.string.search_result_repository))
            .assertIsDisplayed()

        composeRule.onNodeWithText(repository.fullName).performClick()

        composeRule.runOnIdle {
            assertEquals(repository, selectedItem)
        }
    }

    @Test
    fun `an error shows its cause and allows another attempt`() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var retryCount = 0

        composeRule.setContent {
            GitHubTheme {
                GitHubAutocomplete(
                    state = SearchUiState(
                        query = "android",
                        status = SearchStatus.Error(GitHubSearchError.NetworkUnavailable),
                    ),
                    onIntent = { intent ->
                        if (intent == SearchIntent.RetryClicked) retryCount++
                    },
                    onResultClick = {},
                )
            }
        }

        composeRule
            .onNodeWithText(context.getString(R.string.search_error_network))
            .assertIsDisplayed()

        composeRule.onNodeWithTag(RETRY_SEARCH_TAG).performClick()

        composeRule.runOnIdle {
            assertEquals(1, retryCount)
        }
    }
}
