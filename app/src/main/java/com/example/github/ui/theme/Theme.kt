package com.example.github.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = GitHubBlueDark,
    onPrimary = GitHubCanvasDark,
    secondary = GitHubBlueDark,
    background = GitHubCanvasDark,
    onBackground = GitHubInkDark,
    surface = GitHubSurfaceDark,
    onSurface = GitHubInkDark,
    surfaceVariant = GitHubBorderDark,
    onSurfaceVariant = GitHubMutedDark,
    outline = GitHubBorderDark,
    outlineVariant = GitHubBorderDark,
    error = GitHubErrorDark,
)

private val LightColorScheme = lightColorScheme(
    primary = GitHubBlue,
    onPrimary = GitHubSurface,
    secondary = GitHubBlue,
    background = GitHubCanvas,
    onBackground = GitHubInk,
    surface = GitHubSurface,
    onSurface = GitHubInk,
    surfaceVariant = GitHubCanvas,
    onSurfaceVariant = GitHubMuted,
    outline = GitHubBorder,
    outlineVariant = GitHubBorder,
    error = GitHubError,
)

@Composable
fun GitHubTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
