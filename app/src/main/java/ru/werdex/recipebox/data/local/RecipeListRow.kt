package ru.werdex.recipebox.data.local

data class RecipeListRow(
    val id: Int,
    val title: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val cookingTimeEstimated: Boolean,
    val servings: Int,
    val servingsEstimated: Boolean,
    val mealTypes: String
)
