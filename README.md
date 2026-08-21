# GitHub Autocomplete

A native Android autocomplete screen that searches public GitHub users and repositories. It does not use an autocomplete library. Search behavior, state management, cancellation, and UI states are implemented in the app.

## Features

- Starts searching after three non-whitespace characters.
- Searches users and repositories concurrently.
- Debounces input for 500 ms and cancels obsolete work.
- Combines results, sorts them alphabetically, and displays at most 50 items.
- Handles loading, empty, error, and rate-limit states.
- Supports light/dark themes, large screens, and TalkBack.
- Keeps the reusable component independent from Hilt, Activity, and navigation.

## Architecture

```mermaid
flowchart LR
    Activity[MainActivity] --> Route[GitHubSearchRoute]
    Route --> Screen[Search screen and component]
    Route --> VM[GitHubSearchViewModel]
    VM --> UseCase[SearchGitHubUseCase]
    UseCase --> Repository[GitHubSearchRepository]
    Repository --> API[GitHub REST API]
```

- `GitHubSearchViewModel` owns the query, debounce, cancellation, retry, and `SearchUiState`.
- `SearchGitHubUseCase` runs both searches and combines, sorts, and limits their results.
- `GitHubSearchRepository` separates the domain from Retrofit and HTTP details.
- `GitHubAutocomplete` receives state and explicit `onQueryChange`, `onClear`, `onRetry`, and `onResultClick` callbacks. It does not depend on the screen's `SearchIntent`, Hilt, Activity, navigation, or network access, so it can be reused, tested, and previewed independently.

## Key decisions and trade-offs

### Rapid input

Every valid query waits for 500 ms after the user stops typing. A new query cancels the previous delay or active request, and old results cannot replace results for the current query.

### Two search requests

Users and repositories are fetched at the same time so results arrive faster. This means that every accepted query uses two Search API requests. Debounce and cancellation help avoid unnecessary requests.

If either request fails, the whole search shows an error. This keeps the behavior simple and consistent, but results from the successful request are not shown.

### Result limit and sorting

Both endpoints receive `per_page=50`. Their first pages are merged, sorted by repository name or user login, and globally limited to 50 items.

GitHub ranks search results by relevance, so alphabetical ordering applies only to the fetched results, not to every matching item on GitHub.

### Dispatcher choice for mapping

DTO mapping is intentionally performed inline. Each response contains at most 50 items and the mapping only copies a few fields, so switching to `Dispatchers.Default` would add a context switch, a qualifier, and test setup without a meaningful performance benefit. If the result limit grows substantially or mapping becomes CPU-intensive, the transformation should be measured and then moved to an injected background dispatcher with `withContext`.

### Hilt, navigation, and result selection

Hilt is used to keep production dependency setup centralized and separate from the feature code.

No navigation framework is used because the app has one screen. The component returns the selected item, and the Activity decides how to open its URL.

The click callback receives the full `GitHubSearchItem`, not only its URL. This keeps the component reusable because the host can decide what to do with the selected item later. In this sample, `MainActivity` opens `htmlUrl` in the browser, but another host could navigate to a details screen, save the item, or perform a different action.

## Error handling

The data layer converts network and HTTP failures into a small domain error model. The ViewModel maps that error to `SearchStatus.Error`, and the UI displays a message from Android string resources. This keeps Retrofit exceptions and HTTP details out of the UI.

- `IOException` becomes `NetworkUnavailable`.
- HTTP `403` and `429` become `RateLimited`.
- HTTP `422` becomes `InvalidQuery`.
- HTTP `5xx` becomes `ServiceUnavailable`.
- Missing response bodies and unexpected exceptions become `Unexpected`.

`CancellationException` is rethrown because cancelling an old search is expected behavior, not an error that should be shown to the user.

The app uses unauthenticated requests, which have a lower limit than authenticated requests. GitHub also has a separate, stricter limit for its Search API.

Currently, HTTP `403` and `429` are mapped to a general `RateLimited` error. The app does not automatically retry because retrying without respecting GitHub headers could make the limit condition worse.

Useful references:

- [GitHub REST API rate limits](https://docs.github.com/en/rest/using-the-rest-api/rate-limits-for-the-rest-api)
- [GitHub REST API best practices](https://docs.github.com/en/rest/using-the-rest-api/best-practices-for-using-the-rest-api)

## Testing

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
./gradlew assembleDebugAndroidTest
```

The tests cover repository error mapping, result ordering and limits, ViewModel states, debounce, cancellation, retry, and reusable Compose UI behavior.

GitHub Actions runs unit tests, Android Lint, and the debug build. It publishes test reports, lint reports, and the debug APK as workflow artifacts.

## Possible improvements

- Read `Retry-After`, `X-RateLimit-Remaining`, and `X-RateLimit-Reset` from rate-limit responses.
- Carry an optional retry time in the domain error and show a message such as "Try again at 14:32".
- Disable retry until the reported reset time and keep the cooldown across query changes.
- Add short-lived caching for repeated normalized queries.
- Add screenshot regression tests for themes, screen sizes, and large fonts.
