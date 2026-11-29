package com.example.receptbox.Domain.model

data class Recipe(
    val id: Int,
    val title: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val ingredients: List<Ingredient>,
    val instructions: List<String>
)