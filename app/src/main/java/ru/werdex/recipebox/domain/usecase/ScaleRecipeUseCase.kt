package ru.werdex.recipebox.domain.usecase

import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.util.roundAmount

class ScaleRecipeUseCase {

    operator fun invoke(recipe: Recipe, targetServings: Int): List<RecipeIngredient> {
        if (targetServings <= 0 || recipe.servings <= 0) return recipe.ingredients

        val factor = targetServings.toDouble() / recipe.servings
        return recipe.ingredients.map { item ->
            if (item.unit.lowercase().trim() == "servings") {
                item
            } else {
                item.copy(amount = roundAmount(item.amount * factor, item.unit))
            }
        }
    }
}