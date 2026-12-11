package ru.werdex.recipebox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE recipeId = :recipeId")
    suspend fun delete(recipeId: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE recipeId = :recipeId)")
    fun observeIsFavorite(recipeId: Int): Flow<Boolean>

    @Query(
        "SELECT r.id AS id, r.title AS title, r.imageUrl AS imageUrl, " +
                "r.cookingTime AS cookingTime, r.cookingTimeEstimated AS cookingTimeEstimated, " +
                "r.servings AS servings, r.servingsEstimated AS servingsEstimated, r.mealTypes AS mealTypes " +
                "FROM favorites f INNER JOIN recipes r ON r.id = f.recipeId " +
                "ORDER BY f.addedAt DESC"
    )
    fun observeFavorites(): Flow<List<RecipeListRow>>
}
