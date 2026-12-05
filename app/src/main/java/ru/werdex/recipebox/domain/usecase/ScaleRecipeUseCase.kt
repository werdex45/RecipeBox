package ru.werdex.recipebox.domain.usecase

import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.util.UNIT_TO_TASTE
import ru.werdex.recipebox.domain.util.roundAmount

class ScaleRecipeUseCase {

    operator fun invoke(recipe: Recipe, factor: Double): List<RecipeIngredient> {
        if (factor <= 0.0 || factor == 1.0) return recipe.ingredients

        return recipe.ingredients.map { item ->
            if (item.unit == UNIT_TO_TASTE) {
                item
            } else {
                item.copy(amount = roundAmount(item.amount * factor, item.unit))
            }
        }
    }

    fun scaledServings(recipe: Recipe, factor: Double): Int? {
        if (recipe.servingsEstimated) return null
        return Math.round(recipe.servings * factor).toInt().coerceAtLeast(1)
    }
}