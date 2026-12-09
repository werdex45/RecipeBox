package ru.werdex.recipebox.presentation.startup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.repository.SettingsRepository

internal sealed interface StartupUiState {
    data object Checking : StartupUiState

    sealed interface Preparation : StartupUiState {
        data class Importing(val importedRecipes: Int = 0) : Preparation
        data object Failed : Preparation
    }

    data class ChooseAllergens(
        val selected: Set<Allergen>,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false
    ) : StartupUiState

    data object Ready : StartupUiState
}

internal class StartupViewModel(
    private val prepareData: suspend ((Int) -> Unit) -> Unit,
    private val settings: SettingsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<StartupUiState>(StartupUiState.Checking)
    val uiState = _uiState.asStateFlow()

    init {
        prepare()
    }

    fun retryPreparation() {
        if (_uiState.value == StartupUiState.Preparation.Failed) {
            prepare()
        }
    }

    fun toggleAllergen(allergen: Allergen) {
        val state = _uiState.value as? StartupUiState.ChooseAllergens ?: return
        if (state.isSaving) return

        val selected = if (allergen in state.selected) {
            state.selected - allergen
        } else {
            state.selected + allergen
        }
        _uiState.value = state.copy(selected = selected, saveFailed = false)
    }

    fun completeOnboarding() {
        val state = _uiState.value as? StartupUiState.ChooseAllergens ?: return
        if (state.isSaving) return

        _uiState.value = state.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                settings.setAllergens(state.selected)
                settings.setOnboardingDone()
                _uiState.value = StartupUiState.Ready
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = state.copy(saveFailed = true)
            }
        }
    }

    private fun prepare() {
        _uiState.value = StartupUiState.Checking
        viewModelScope.launch {
            try {
                val onboardingDone = settings.observeOnboardingDone().first()
                if (!onboardingDone) {
                    _uiState.value = StartupUiState.Preparation.Importing()
                }
                prepareData { count ->
                    _uiState.value = StartupUiState.Preparation.Importing(count)
                }
                _uiState.value = if (onboardingDone) {
                    StartupUiState.Ready
                } else {
                    StartupUiState.ChooseAllergens(settings.observeAllergens().first())
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = StartupUiState.Preparation.Failed
            }
        }
    }
}
