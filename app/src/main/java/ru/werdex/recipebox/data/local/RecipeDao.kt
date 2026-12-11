package ru.werdex.recipebox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery

@Dao
interface RecipeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recipes: List<RecipeEntity>)

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    @Query("SELECT ingredientsSearch FROM recipes")
    suspend fun ingredientNames(): List<String>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getById(id: Int): RecipeEntity?

    @Query("DELETE FROM recipes")
    suspend fun deleteAll()
    @RawQuery
    suspend fun search(query: SupportSQLiteQuery): List<RecipeListRow>

    @RawQuery
    suspend fun searchPantry(query: SupportSQLiteQuery): List<RecipePantryRow>
}
