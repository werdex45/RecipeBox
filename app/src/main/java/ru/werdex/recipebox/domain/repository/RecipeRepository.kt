package ru.werdex.recipebox.domain.repository

import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.PantryMatch
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem

interface RecipeRepository {

    suspend fun searchRecipes(
        filters: RecipeFilters,
        offset: Int = 0,
        limit: Int = 30
    ): List<RecipeListItem>

    suspend fun getRecipeById(id: Int): Recipe?

    suspend fun searchByPantry(
        pantryNames: List<String>,
        allergens: Set<Allergen>
    ): List<PantryMatch>
}