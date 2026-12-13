package ru.werdex.recipebox.presentation.startup

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.presentation.labelRes
import ru.werdex.recipebox.ui.components.BrowseButton
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.BrowseSecondaryButton
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun AllergenPicker(
    state: AllergenSelection,
    onToggle: (Allergen) -> Unit,
    onConfirm: () -> Unit,
    onSkip: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.extraLarge)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = Spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            item {
                Column(
                    modifier = Modifier.padding(bottom = Spacing.large),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small)
                ) {
                    if (onSkip != null) {
                        Text(
                            text = stringResource(R.string.onboarding_allergens_title),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.onboarding_allergens_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                BrowsePanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = Spacing.large, vertical = Spacing.small)) {
                        Allergen.entries.forEachIndexed { index, allergen ->
                            if (index > 0) HorizontalDivider()
                            val checked = allergen in state.selected
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    .toggleable(
                                        value = checked,
                                        enabled = !state.isSaving,
                                        role = Role.Checkbox,
                                        onValueChange = { onToggle(allergen) }
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.medium)
                            ) {
                                Text(
                                    text = stringResource(allergen.labelRes()),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal
                                )
                                Checkbox(checked = checked, onCheckedChange = null, enabled = !state.isSaving)
                            }
                        }
                    }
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                if (onSkip != null) {
                    BrowseSecondaryButton(
                        onClick = onSkip,
                        modifier = Modifier.weight(1f),
                        enabled = !state.isSaving
                    ) { OnboardingActionLabel(stringResource(R.string.onboarding_skip)) }
                }
                BrowseButton(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    enabled = !state.isSaving
                ) {
                    val label = when {
                        state.isSaving -> R.string.onboarding_saving
                        state.saveFailed -> R.string.action_retry
                        onSkip == null -> R.string.action_save
                        else -> R.string.action_next
                    }
                    OnboardingActionLabel(stringResource(label))
                }
            }
        }
    }
}

@Composable
private fun OnboardingActionLabel(label: String) {
    Text(
        label,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 10.sp,
            maxFontSize = MaterialTheme.typography.labelLarge.fontSize
        )
    )
}

@PreviewLightDark
@Composable
private fun AllergenOnboardingPreview() {
    RecipeBoxTheme {
        Surface {
            AllergenPicker(
                state = AllergenSelection(setOf(Allergen.PEANUT, Allergen.SESAME)),
                onToggle = {},
                onConfirm = {},
                onSkip = {}
            )
        }
    }
}
