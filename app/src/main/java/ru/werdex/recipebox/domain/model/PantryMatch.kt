package ru.werdex.recipebox.domain.model

data class PantryMatch(
    val recipe: RecipeListItem,
    val matchedCount: Int,
    val missing: List<String>
)