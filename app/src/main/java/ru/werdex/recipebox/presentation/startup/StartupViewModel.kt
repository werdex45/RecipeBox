package ru.werdex.recipebox.presentation.startup

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.repository.SettingsRepository

private val recipeImportMutex = Mutex()

internal sealed interface StartupUiState {
    data object Checking : StartupUiState
    data class ChooseAllergens(val selection: AllergenSelection) : StartupUiState
    data object Ready : StartupUiState
}

internal class StartupViewModel(
    private val prepareData: suspend ((Int) -> Unit) -> Unit,
    private val settings: SettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<StartupUiState>(StartupUiState.Checking)
    val uiState = _uiState.asStateFlow()

    private val _recipesReady = MutableStateFlow(false)
    val recipesReady = _recipesReady.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = retryStartup {
                if (settings.observeOnboardingDone().first()) {
                    StartupUiState.Ready
                } else {
                    StartupUiState.ChooseAllergens(
                        AllergenSelection(settings.observeAllergens().first())
                    )
                }
            }
        }
        viewModelScope.launch {
            retryStartup { recipeImportMutex.withLock { prepareData {} } }
            _recipesReady.value = true
        }
    }

    fun toggleAllergen(allergen: Allergen) {
        val state = _uiState.value as? StartupUiState.ChooseAllergens ?: return
        _uiState.value = state.copy(selection = state.selection.toggle(allergen))
    }

    fun completeOnboarding(saveSelection: Boolean) {
        val state = _uiState.value as? StartupUiState.ChooseAllergens ?: return
        if (state.selection.isSaving) return

        _uiState.value = state.copy(selection = state.selection.saving())
        viewModelScope.launch {
            try {
                if (saveSelection) settings.setAllergens(state.selection.selected)
                settings.setOnboardingDone()
                _uiState.value = StartupUiState.Ready
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = state.copy(selection = state.selection.copy(saveFailed = true))
            }
        }
    }

    private suspend fun <T> retryStartup(operation: suspend () -> T): T {
        var delayMillis = 1_000L
        while (true) {
            try {
                return operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.w("RecipeBoxStartup", "Startup operation will be retried", failure)
                delay(delayMillis)
                delayMillis = (delayMillis * 2).coerceAtMost(30_000L)
            }
        }
    }
}
