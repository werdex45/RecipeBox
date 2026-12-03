package ru.werdex.recipebox.data.remote.dto

data class IngredientDto(
    val id: Int,
    val name: String,
    val amount: Double,
    val unit: String,
    val measures: MeasuresDto?
)