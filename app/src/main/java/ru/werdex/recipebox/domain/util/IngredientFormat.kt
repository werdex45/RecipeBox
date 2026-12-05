package ru.werdex.recipebox.domain.util

fun formatIngredient(amount: Double, unit: String): String {
    if (unit == UNIT_TO_TASTE) return UNIT_TO_TASTE

    val number = if (amount % 1.0 == 0.0) {
        amount.toInt().toString()
    } else {
        amount.toString().replace('.', ',')
    }
    return if (unit.isEmpty()) number else "$number $unit"
}