package ru.werdex.recipebox.presentation.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.R
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.presentation.startup.AllergenPicker
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent

@Composable
internal fun AllergenSettingsRoute(onSaved: () -> Unit) {
    val model: AllergenSettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by model.state.collectAsStateWithLifecycle()
    when (val current = state) {
        AllergenSettingsState.Loading -> LoadingContent(stringResource(R.string.settings_allergens))
        AllergenSettingsState.Unavailable -> ErrorContent(
            message = stringResource(R.string.settings_allergens_error),
            onRetry = model::retry
        )

        is AllergenSettingsState.Editing -> AllergenPicker(
            state = current.selection,
            onToggle = model::toggle,
            onConfirm = model::save
        )

        AllergenSettingsState.Saved -> LaunchedEffect(Unit) { onSaved() }
    }
}
