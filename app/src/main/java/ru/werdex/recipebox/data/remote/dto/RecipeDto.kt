package ru.werdex.recipebox.data.remote.dto

data class RecipeDto(
    val id: Int,
    val title: String,
    val image: String?,
    val readyInMinutes: Int,
    val servings: Int,
    val summary: String?,
    val dishTypes: List<String>?,
    val glutenFree: Boolean?,
    val dairyFree: Boolean?,
    val extendedIngredients: List<IngredientDto>?,
    val analyzedInstructions: List<InstructionDto>?
)