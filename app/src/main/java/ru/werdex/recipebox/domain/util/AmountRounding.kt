package ru.werdex.recipebox.domain.util

const val UNIT_TO_TASTE = "по вкусу"

private val countableUnits = setOf("", "шт.", "зубч.", "пучок", "ломт.", "банка")

private val quarterUnits = setOf("ч. л.", "ст. л.", "стак.")

private val wholeOnlyPrefixes = listOf(
    "яйц", "яичн", "желтк", "перепел", "сосис", "сардел",
    "булоч", "лавров", "гвоздик", "корж", "котлет", "тортил", "лаваш"
)

private val wholeOnlyWords = setOf("белок", "белки", "белка", "желток", "желтки")

private fun isWholeOnly(name: String): Boolean {
    val words = name.lowercase().split(" ", ",", "(", ")").filter { it.isNotEmpty() }
    return words.any { word ->
        word in wholeOnlyWords || wholeOnlyPrefixes.any { word.startsWith(it) }
    }
}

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

fun roundIngredientAmount(amount: Double, unit: String, name: String): Double {
    val u = unit.lowercase().trim()
    if ((u == "" || u == "шт.") && isWholeOnly(name)) {
        return Math.round(amount).toDouble().coerceAtLeast(1.0)
    }
    if (u in quarterUnits) {
        val quarters = Math.round(amount * 4) / 4.0
        return if (quarters < 0.25) 0.25 else quarters
    }
    return roundAmount(amount, unit)
}