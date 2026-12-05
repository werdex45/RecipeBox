package ru.werdex.recipebox.domain.util

const val UNIT_TO_TASTE = "по вкусу"

private val countableUnits = setOf("", "шт.", "зубч.", "пучок", "ломт.", "банка")

fun roundAmount(amount: Double, unit: String): Double {
    val u = unit.lowercase().trim()
    return when {
        u == "г" || u == "мл" -> {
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