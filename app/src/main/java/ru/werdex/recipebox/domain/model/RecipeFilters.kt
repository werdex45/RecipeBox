package ru.werdex.recipebox.domain.model

data class RecipeFilters(
    val query: String = "",
    val allergens: Set<Allergen> = emptySet(),
    val includeIngredients: List<String> = emptyList(),
    val mealType: MealType? = null,
    val maxCookingTime: Int? = null,
    val dishType: DishType? = null
)
