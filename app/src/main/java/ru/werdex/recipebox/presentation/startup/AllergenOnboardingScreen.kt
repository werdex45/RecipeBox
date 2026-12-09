package ru.werdex.recipebox.presentation.startup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.presentation.labelRes
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun AllergenOnboardingScreen(
    state: StartupUiState.ChooseAllergens,
    onToggleAllergen: (Allergen) -> Unit,
    onContinue: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.extraLarge)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = Spacing.extraLarge)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(bottom = Spacing.large),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small)
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_allergens_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = stringResource(R.string.onboarding_allergens_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(Allergen.entries, key = { it.name }) { allergen ->
                val checked = allergen in state.selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = checked,
                            enabled = !state.isSaving,
                            role = Role.Checkbox,
                            onValueChange = { onToggleAllergen(allergen) }
                        )
                        .padding(vertical = Spacing.large),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium)
                ) {
                    Checkbox(checked = checked, onCheckedChange = null, enabled = !state.isSaving)
                    Text(
                        text = stringResource(allergen.labelRes()),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(vertical = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            if (state.saveFailed) {
                Text(
                    text = stringResource(R.string.onboarding_save_error),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            Button(
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isSaving
            ) {
                val label = when {
                    state.isSaving -> R.string.onboarding_saving
                    state.saveFailed -> R.string.action_retry
                    state.selected.isEmpty() -> R.string.onboarding_skip
                    else -> R.string.action_next
                }
                Text(stringResource(label))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AllergenOnboardingPreview() {
    RecipeBoxTheme {
        Surface {
            AllergenOnboardingScreen(
                state = StartupUiState.ChooseAllergens(setOf(Allergen.PEANUT, Allergen.SESAME)),
                onToggleAllergen = {},
                onContinue = {}
            )
        }
    }
}
