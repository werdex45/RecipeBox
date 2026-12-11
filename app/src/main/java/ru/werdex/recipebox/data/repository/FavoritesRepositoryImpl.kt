package ru.werdex.recipebox.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.werdex.recipebox.data.local.FavoriteDao
import ru.werdex.recipebox.data.local.FavoriteEntity
import ru.werdex.recipebox.data.local.RecipeListRow
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.FavoritesRepository

class FavoritesRepositoryImpl(
    private val dao: FavoriteDao
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<RecipeListItem>> {
        return dao.observeFavorites().map { rows -> rows.map { it.toListItem() } }
    }

    override fun observeIsFavorite(recipeId: Int): Flow<Boolean> {
        return dao.observeIsFavorite(recipeId)
    }

    override suspend fun add(recipeId: Int) {
        dao.insert(FavoriteEntity(recipeId = recipeId, addedAt = System.currentTimeMillis()))
    }

    override suspend fun remove(recipeId: Int) {
        dao.delete(recipeId)
    }

    private fun RecipeListRow.toListItem(): RecipeListItem {
        return RecipeListItem(
            id = id,
            title = title,
            imageUrl = imageUrl,
            cookingTime = cookingTime,
            cookingTimeEstimated = cookingTimeEstimated,
            servings = servings,
            servingsEstimated = servingsEstimated,
            mealTypes = mealTypes.split(",")
                .filter { it.isNotBlank() }
                .mapNotNull { name -> MealType.entries.firstOrNull { it.name == name } }
        )
    }
}
