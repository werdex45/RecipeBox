package ru.werdex.recipebox.domain.model

data class CookingTimer(
    val recipeId: Int,
    val recipeTitle: String,
    val stepNumber: Int,
    val endTimeMillis: Long
) {
    fun remainingMillis(nowMillis: Long): Long {
        return (endTimeMillis - nowMillis).coerceAtLeast(0L)
    }
}