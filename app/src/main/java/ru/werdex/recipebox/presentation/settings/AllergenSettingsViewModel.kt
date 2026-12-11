package ru.werdex.recipebox.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.repository.SettingsRepository
import ru.werdex.recipebox.presentation.startup.AllergenSelection

internal sealed interface AllergenSettingsState {
    data object Loading : AllergenSettingsState
    data object Unavailable : AllergenSettingsState
    data class Editing(val selection: AllergenSelection) : AllergenSettingsState
    data object Saved : AllergenSettingsState
}

internal class AllergenSettingsViewModel(private val settings: SettingsRepository) : ViewModel() {
    private val _state = MutableStateFlow<AllergenSettingsState>(AllergenSettingsState.Loading)
    val state = _state.asStateFlow()

    init { load() }

    fun retry() {
        if (_state.value == AllergenSettingsState.Unavailable) load()
    }

    private fun load() {
        _state.value = AllergenSettingsState.Loading
        viewModelScope.launch {
            try {
                _state.value = AllergenSettingsState.Editing(
                    AllergenSelection(settings.observeAllergens().first())
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = AllergenSettingsState.Unavailable
            }
        }
    }

    fun toggle(allergen: Allergen) {
        val current = _state.value as? AllergenSettingsState.Editing ?: return
        _state.value = current.copy(selection = current.selection.toggle(allergen))
    }

    fun save() {
        val current = _state.value as? AllergenSettingsState.Editing ?: return
        if (current.selection.isSaving) return

        _state.value = current.copy(selection = current.selection.saving())
        viewModelScope.launch {
            try {
                settings.setAllergens(current.selection.selected)
                _state.value = AllergenSettingsState.Saved
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = current.copy(selection = current.selection.copy(saveFailed = true))
            }
        }
    }
}
