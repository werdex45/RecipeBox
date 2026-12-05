package ru.werdex.recipebox.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.werdex.recipebox.domain.model.RecipeListItem

interface FavoritesRepository {

    fun observeFavorites(): Flow<List<RecipeListItem>>

    fun observeIsFavorite(recipeId: Int): Flow<Boolean>

    suspend fun add(recipeId: Int)

    suspend fun remove(recipeId: Int)
}