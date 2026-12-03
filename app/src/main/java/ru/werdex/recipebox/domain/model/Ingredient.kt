package ru.werdex.recipebox.domain.model

data class Ingredient(
    val id: Int,
    val name: String,
    val amount: Double,
    val unit: String
)