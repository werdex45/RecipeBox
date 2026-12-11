package ru.werdex.recipebox.presentation

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import ru.werdex.recipebox.RecipeBoxApp
import ru.werdex.recipebox.navigation.RecipeDetails
import ru.werdex.recipebox.presentation.browse.PantryViewModel
import ru.werdex.recipebox.presentation.browse.RecipeSearchViewModel
import ru.werdex.recipebox.presentation.recipe.FavoritesViewModel
import ru.werdex.recipebox.presentation.recipe.ActiveTimersViewModel
import ru.werdex.recipebox.presentation.recipe.RecipeDetailsViewModel
import ru.werdex.recipebox.presentation.settings.AllergenSettingsViewModel
import ru.werdex.recipebox.presentation.startup.StartupViewModel

internal object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val container = recipeBoxApp.container
            StartupViewModel(container::prepareData, container.settingsRepository)
        }
        initializer { AllergenSettingsViewModel(recipeBoxApp.container.settingsRepository) }
        initializer {
            val container = recipeBoxApp.container
            RecipeSearchViewModel(
                container.searchRecipes::invoke,
                container.findByPantry::invoke,
                container.settingsRepository.observeAllergens(),
                container.pantryRepository.observeItems()
            )
        }
        initializer {
            val container = recipeBoxApp.container
            PantryViewModel(container.pantryRepository, container.ingredientCatalog::suggest)
        }
        initializer { FavoritesViewModel(recipeBoxApp.container.favoritesRepository) }
        initializer { ActiveTimersViewModel(recipeBoxApp.container.timerRepository) }
        initializer {
            val container = recipeBoxApp.container
            val savedState = createSavedStateHandle()
            RecipeDetailsViewModel(
                savedState.toRoute<RecipeDetails>().id,
                savedState,
                container.getRecipeById::invoke,
                container.scaleRecipe,
                container.pantryRepository.observeItems(),
                container.favoritesRepository,
                container.timerRepository
            )
        }
    }
}

private val CreationExtras.recipeBoxApp: RecipeBoxApp
    get() = checkNotNull(this[APPLICATION_KEY]) as RecipeBoxApp
