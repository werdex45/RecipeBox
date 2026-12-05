package ru.werdex.recipebox.data.local

data class RecipePantryRow(
    val id: Int,
    val title: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val mealTypes: String,
    val ingredientsSearch: String,
    val matched: Int
)