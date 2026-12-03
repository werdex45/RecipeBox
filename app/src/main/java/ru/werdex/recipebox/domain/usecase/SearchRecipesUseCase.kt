package ru.werdex.recipebox.domain.usecase

import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.RecipeRepository

class SearchRecipesUseCase(
    private val repository: RecipeRepository
) {

    suspend operator fun invoke(filters: RecipeFilters = RecipeFilters()): List<RecipeListItem> {
        return repository.searchRecipes(filters)
    }
}