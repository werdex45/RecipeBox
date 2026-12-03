package ru.werdex.recipebox.domain.model

data class Recipe(
    val id: Int,
    val title: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val mealTypes: List<MealType>,
    val freeFrom: List<Allergen>,
    val ingredients: List<RecipeIngredient>,
    val steps: List<CookingStep>
)