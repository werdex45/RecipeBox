package ru.werdex.recipebox.domain.model

data class CookingStep(
    val number: Int,
    val description: String,
    val timerSeconds: Int?
)