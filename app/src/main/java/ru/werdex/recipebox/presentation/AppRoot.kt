package ru.werdex.recipebox.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.presentation.startup.AllergenOnboardingScreen
import ru.werdex.recipebox.presentation.startup.DataPreparationScreen
import ru.werdex.recipebox.presentation.startup.StartupUiState
import ru.werdex.recipebox.presentation.startup.StartupViewModel

@Composable
fun AppRoot() {
    val startupViewModel: StartupViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by startupViewModel.uiState.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            when (val startup = state) {
                is StartupUiState.Preparation -> DataPreparationScreen(
                    state = startup,
                    onRetry = startupViewModel::retryPreparation
                )

                is StartupUiState.ChooseAllergens -> AllergenOnboardingScreen(
                    state = startup,
                    onToggleAllergen = startupViewModel::toggleAllergen,
                    onContinue = startupViewModel::completeOnboarding
                )

                StartupUiState.Checking, StartupUiState.Ready -> Unit
            }
        }
    }
}
