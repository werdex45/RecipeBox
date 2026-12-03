package ru.werdex.recipebox.data.remote.dto

data class StepDto(
    val number: Int,
    val step: String,
    val length: StepLengthDto?
)