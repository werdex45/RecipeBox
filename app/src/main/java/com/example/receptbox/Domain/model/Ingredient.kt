package com.example.receptbox.Domain.model

data class Ingredient(
    val id: Int,
    val name: String,
    val amount: Double,
    val unit: String
)