package ru.werdex.recipebox.data.repository

import ru.werdex.recipebox.data.mapper.toDomain
import ru.werdex.recipebox.data.mapper.toListItem
import ru.werdex.recipebox.data.remote.SpoonacularApi
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.RecipeRepository

class RecipeRepositoryImpl(
    private val api: SpoonacularApi
) : RecipeRepository {

    override suspend fun searchRecipes(filters: RecipeFilters): List<RecipeListItem> {
        val response = api.searchRecipes(
            query = filters.query.trim().ifEmpty { null },
            intolerances = filters.allergens
                .map { it.toApiValue() }
                .joinToString(",")
                .ifEmpty { null },
            includeIngredients = filters.includeIngredients
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(",")
                .ifEmpty { null },
            type = filters.mealType?.toApiValue(),
            maxReadyTime = filters.maxCookingTime
        )
        return response.results.map { it.toListItem() }
    }

    override suspend fun getRecipeById(id: Int): Recipe? {
        return api.getRecipeById(id).toDomain()
    }
}

private fun Allergen.toApiValue(): String {
    return name.lowercase().replace('_', ' ')
}

private fun MealType.toApiValue(): String {
    return name.lowercase().replace('_', ' ')
}