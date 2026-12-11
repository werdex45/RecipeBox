package ru.werdex.recipebox.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: Int,
    val title: String,
    val titleSearch: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    @ColumnInfo(defaultValue = "1") val cookingTimeEstimated: Boolean,
    val servings: Int,
    val servingsEstimated: Boolean,
    val mealTypes: String,
    val allergens: String,
    val ingredientsSearch: String,
    val ingredientsJson: String,
    val stepsJson: String
)
