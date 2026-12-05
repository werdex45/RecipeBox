package ru.werdex.recipebox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: PantryEntity): Long

    @Query("DELETE FROM pantry WHERE id = :id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM pantry")
    suspend fun clear()

    @Query("SELECT * FROM pantry ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<PantryEntity>>

    @Query("SELECT nameSearch FROM pantry")
    suspend fun getAllSearchNames(): List<String>
}