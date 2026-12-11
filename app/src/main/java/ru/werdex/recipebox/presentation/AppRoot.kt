package ru.werdex.recipebox.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.CookingNavigationMode
import ru.werdex.recipebox.domain.model.ThemeMode
import ru.werdex.recipebox.navigation.Cooking
import ru.werdex.recipebox.navigation.RecipeBoxNavigation
import ru.werdex.recipebox.presentation.startup.AllergenPicker
import ru.werdex.recipebox.presentation.startup.StartupUiState
import ru.werdex.recipebox.presentation.startup.StartupViewModel
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.BrowseBackground

@Composable
internal fun AppRoot(
    themeMode: ThemeMode,
    onThemeChange: suspend (ThemeMode) -> Unit,
    cookingNavigation: CookingNavigationMode,
    onCookingNavigationChange: suspend (CookingNavigationMode) -> Unit,
    pendingTimerStep: Cooking?,
    onTimerStepOpened: (Cooking) -> Unit
) {
    val model: StartupViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    val recipesReady by model.recipesReady.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize()) {
        when (val current = state) {
            StartupUiState.Ready -> RecipeBoxNavigation(
                recipesReady, themeMode, onThemeChange, cookingNavigation, onCookingNavigationChange,
                pendingTimerStep, onTimerStepOpened
            )
            else -> BrowseBackground {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                    when (current) {
                        StartupUiState.Checking -> LoadingContent(stringResource(R.string.app_name))
                        is StartupUiState.ChooseAllergens -> AllergenPicker(
                            state = current.selection,
                            onToggle = model::toggleAllergen,
                            onConfirm = { model.completeOnboarding(saveSelection = true) },
                            onSkip = { model.completeOnboarding(saveSelection = false) }
                        )

                        StartupUiState.Ready -> Unit
                    }
                }
            }
        }
    }
}
