package ru.werdex.recipebox.domain.model

data class RecipeListItem(
    val id: Int,
    val title: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val mealTypes: List<MealType>,
    val cookingTimeEstimated: Boolean = false,
    val servingsEstimated: Boolean = false
)
