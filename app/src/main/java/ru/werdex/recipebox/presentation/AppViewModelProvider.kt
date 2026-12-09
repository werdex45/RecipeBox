package ru.werdex.recipebox.presentation

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import ru.werdex.recipebox.RecipeBoxApp
import ru.werdex.recipebox.presentation.startup.StartupViewModel

internal object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val application = checkNotNull(this[APPLICATION_KEY]) as RecipeBoxApp
            val container = application.container
            StartupViewModel(
                prepareData = container::prepareData,
                settings = container.settingsRepository
            )
        }
    }
}
