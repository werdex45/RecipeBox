package ru.werdex.recipebox.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.werdex.recipebox.domain.model.PantryItem

interface PantryRepository {

    fun observeItems(): Flow<List<PantryItem>>

    suspend fun add(name: String)

    suspend fun remove(id: Int)

    suspend fun clear()
}