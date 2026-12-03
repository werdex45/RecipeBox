package ru.werdex.recipebox.data.mapper

import ru.werdex.recipebox.data.remote.dto.IngredientDto
import ru.werdex.recipebox.data.remote.dto.RecipeDto
import ru.werdex.recipebox.data.remote.dto.StepDto
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.CookingStep
import ru.werdex.recipebox.domain.model.Ingredient
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.util.roundAmount
fun IngredientDto.toDomain(): RecipeIngredient {
    val metric = measures?.metric
    val rawAmount = metric?.amount ?: amount
    val finalUnit = metric?.unitShort ?: unit
    return RecipeIngredient(
        ingredient = Ingredient(id = id, name = name),
        amount = roundAmount(rawAmount, finalUnit),
        unit = finalUnit
    )
}

fun StepDto.toDomain(): CookingStep {
    val seconds = length?.let { len ->
        when (len.unit.lowercase()) {
            "seconds" -> len.number
            "minutes" -> len.number * 60
            "hours" -> len.number * 3600
            else -> null
        }
    }
    return CookingStep(
        number = number,
        description = step,
        timerSeconds = seconds
    )
}

private fun List<String>?.toMealTypes(): List<MealType> {
    return orEmpty().mapNotNull { type ->
        when (type.lowercase()) {
            "breakfast" -> MealType.BREAKFAST
            "main course", "main dish" -> MealType.MAIN_COURSE
            "snack" -> MealType.SNACK
            "dessert" -> MealType.DESSERT
            else -> null
        }
    }.distinct()
}

private fun RecipeDto.toFreeFrom(): List<Allergen> {
    val result = mutableListOf<Allergen>()
    if (glutenFree == true) result.add(Allergen.GLUTEN)
    if (dairyFree == true) result.add(Allergen.DAIRY)
    return result
}

fun RecipeDto.toListItem(): RecipeListItem {
    return RecipeListItem(
        id = id,
        title = title,
        imageUrl = image,
        cookingTime = readyInMinutes,
        servings = servings,
        mealTypes = dishTypes.toMealTypes()
    )
}

fun RecipeDto.toDomain(): Recipe {
    return Recipe(
        id = id,
        title = title,
        description = summary.orEmpty().replace(Regex("<[^>]*>"), ""),
        imageUrl = image,
        cookingTime = readyInMinutes,
        servings = servings,
        mealTypes = dishTypes.toMealTypes(),
        freeFrom = toFreeFrom(),
        ingredients = extendedIngredients.orEmpty().map { it.toDomain() },
        steps = analyzedInstructions.orEmpty()
            .firstOrNull()
            ?.steps
            .orEmpty()
            .map { it.toDomain() }
    )
}