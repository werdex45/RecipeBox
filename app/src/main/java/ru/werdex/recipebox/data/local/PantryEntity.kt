package ru.werdex.recipebox.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pantry",
    indices = [Index(value = ["nameSearch"], unique = true)]
)
data class PantryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val nameSearch: String,
    val addedAt: Long
)