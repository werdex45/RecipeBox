package ru.werdex.recipebox.domain.usecase

import kotlinx.coroutines.flow.first
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.RecipeRepository
import ru.werdex.recipebox.domain.repository.SettingsRepository

class SearchRecipesUseCase(
    private val repository: RecipeRepository,
    private val settings: SettingsRepository
) {

    suspend operator fun invoke(filters: RecipeFilters = RecipeFilters()): List<RecipeListItem> {
        val savedAllergens = settings.observeAllergens().first()
        return repository.searchRecipes(
            filters.copy(allergens = filters.allergens + savedAllergens)
        )
    }
}