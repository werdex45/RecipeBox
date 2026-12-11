package ru.werdex.recipebox.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.werdex.recipebox.R
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun LoadingContent(message: String) {
    CenteredContent {
        CircularProgressIndicator()
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun EmptyContent(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    CenteredContent {
        Text(title, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall)
        Text(
            message,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
internal fun ErrorContent(message: String, onRetry: () -> Unit) {
    CenteredContent {
        Text(message, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
        Button(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
    }
}

@Composable
private fun CenteredContent(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(Spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { content() }
    }
}

@PreviewLightDark
@Composable
private fun LoadingPreview() {
    RecipeBoxTheme { Surface { LoadingContent(stringResource(R.string.search_loading)) } }
}

@PreviewLightDark
@Composable
private fun EmptyPreview() {
    RecipeBoxTheme {
        Surface {
            EmptyContent(stringResource(R.string.favorites_empty_title), stringResource(R.string.favorites_empty_message))
        }
    }
}

@PreviewLightDark
@Composable
private fun ErrorPreview() {
    RecipeBoxTheme { Surface { ErrorContent(stringResource(R.string.settings_allergens_error), onRetry = {}) } }
}
