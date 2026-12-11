package ru.werdex.recipebox.data.repository

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.werdex.recipebox.data.local.RecipeDao
import ru.werdex.recipebox.domain.util.IngredientMatching

internal class IngredientCatalog(private val dao: RecipeDao) {
    private data class Entry(val name: String, val key: List<String>, val frequency: Int)

    private val lock = Mutex()
    private var catalog: List<Entry>? = null

    suspend fun suggest(input: String): List<String> = withContext(Dispatchers.Default) {
        val query = IngredientMatching.key(input)
        if (query.sumOf { it.length } < 2) return@withContext emptyList()
        val entries = lock.withLock {
            catalog ?: buildCatalog().also { if (it.isNotEmpty()) catalog = it }
        }
        entries.asSequence()
            .filter { IngredientMatching.matchesQuery(query, it.key) }
            .sortedWith(compareByDescending<Entry> { it.key == query }
                .thenBy { it.key.size }
                .thenByDescending { it.frequency }
                .thenBy { it.name })
            .take(6)
            .map { it.name.replaceFirstChar(Char::uppercase) }
            .toList()
    }

    private suspend fun buildCatalog(): List<Entry> =
        dao.ingredientNames().asSequence()
            .flatMap { it.splitToSequence(" | ") }
            .map(String::trim)
            .filter(String::isNotEmpty)
            .groupingBy { it }.eachCount()
            .map { (name, count) -> Entry(name, IngredientMatching.key(name), count) }
            .groupBy { it.key }
            .values.map { forms -> forms.maxWith(compareBy<Entry> { it.frequency }.thenByDescending { it.name }) }
}
