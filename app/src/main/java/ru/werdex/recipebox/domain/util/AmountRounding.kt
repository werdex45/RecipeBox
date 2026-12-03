package ru.werdex.recipebox.domain.util

private val countableUnits = setOf(
    "", "large", "medium", "small", "piece", "pieces",
    "clove", "cloves", "bunch", "bunches", "slice", "slices", "can", "cans"
)

fun roundAmount(amount: Double, unit: String): Double {
    val u = unit.lowercase().trim()
    return when {
        u == "g" || u == "ml" -> {
            if (amount < 10) {
                Math.round(amount * 10) / 10.0
            } else {
                (Math.round(amount / 5.0) * 5).toDouble()
            }
        }
        u in countableUnits -> {
            val halves = Math.round(amount * 2) / 2.0
            if (halves < 0.5) 0.5 else halves
        }
        else -> Math.round(amount * 100) / 100.0
    }
}