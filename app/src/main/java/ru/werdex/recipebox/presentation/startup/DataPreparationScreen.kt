package ru.werdex.recipebox.presentation.startup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.werdex.recipebox.R
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun DataPreparationScreen(
    state: StartupUiState.Preparation,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.large)
        ) {
            when (state) {
                is StartupUiState.Preparation.Importing -> {
                    Text(
                        text = stringResource(R.string.preparation_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text(
                        text = stringResource(R.string.preparation_progress, state.importedRecipes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                StartupUiState.Preparation.Failed -> {
                    Text(
                        text = stringResource(R.string.preparation_error),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Button(onClick = onRetry) {
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DataPreparationPreview() {
    RecipeBoxTheme {
        Surface {
            DataPreparationScreen(StartupUiState.Preparation.Importing(12_500), onRetry = {})
        }
    }
}
