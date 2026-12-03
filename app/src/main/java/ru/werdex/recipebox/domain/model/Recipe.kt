package ru.werdex.recipebox.domain.model

data class Recipe(
    val id: Int,
    val title: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val ingredients: List<ru.werdex.recipebox.domain.model.Ingredient>,
    val instructions: List<String>
)