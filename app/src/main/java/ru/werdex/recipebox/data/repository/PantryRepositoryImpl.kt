package ru.werdex.recipebox.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.werdex.recipebox.data.local.PantryDao
import ru.werdex.recipebox.data.local.PantryEntity
import ru.werdex.recipebox.domain.model.PantryItem
import ru.werdex.recipebox.domain.repository.PantryRepository

class PantryRepositoryImpl(
    private val dao: PantryDao
) : PantryRepository {

    override fun observeItems(): Flow<List<PantryItem>> {
        return dao.observeAll().map { rows ->
            rows.map { PantryItem(id = it.id, name = it.name, addedAt = it.addedAt) }
        }
    }

    override suspend fun add(name: String) {
        val cleaned = name.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH)
        if (cleaned.isEmpty()) return

        dao.insert(
            PantryEntity(
                name = cleaned.replaceFirstChar { it.uppercase() },
                nameSearch = cleaned.lowercase().replace('ё', 'е'),
                addedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun remove(id: Int) {
        dao.delete(id)
    }

    override suspend fun clear() {
        dao.clear()
    }

    private companion object {
        const val MAX_NAME_LENGTH = 60
    }
}