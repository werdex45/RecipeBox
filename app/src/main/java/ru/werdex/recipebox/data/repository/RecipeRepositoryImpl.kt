package ru.werdex.recipebox.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import ru.werdex.recipebox.data.local.RecipeDao
import ru.werdex.recipebox.data.local.RecipeEntity
import ru.werdex.recipebox.data.local.RecipeListRow
import ru.werdex.recipebox.data.local.StoredIngredient
import ru.werdex.recipebox.data.local.StoredStep
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.CookingStep
import ru.werdex.recipebox.domain.model.Ingredient
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.RecipeRepository

class RecipeRepositoryImpl(
    private val dao: RecipeDao
) : RecipeRepository {

    private val gson = Gson()

    override suspend fun searchRecipes(filters: RecipeFilters): List<RecipeListItem> {
        val conditions = mutableListOf<String>()
        val args = mutableListOf<Any>()

        val query = searchStem(filters.query)
        if (query.isNotEmpty()) {
            conditions.add("titleSearch LIKE ?")
            args.add("%$query%")
        }
        for (allergen in filters.allergens) {
            conditions.add("allergens NOT LIKE ?")
            args.add("%,${allergen.name},%")
        }
        for (ingredient in filters.includeIngredients) {
            val stem = searchStem(ingredient)
            if (stem.isNotEmpty()) {
                conditions.add("ingredientsSearch LIKE ?")
                args.add("%$stem%")
            }
        }
        filters.mealType?.let {
            conditions.add("mealTypes LIKE ?")
            args.add("%,${it.name},%")
        }
        filters.maxCookingTime?.let {
            conditions.add("cookingTime <= ?")
            args.add(it)
        }

        val where = if (conditions.isEmpty()) "" else " WHERE " + conditions.joinToString(" AND ")
        val sql = "SELECT id, title, imageUrl, cookingTime, servings, mealTypes " +
                "FROM recipes$where ORDER BY id LIMIT $SEARCH_LIMIT"

        return dao.search(SimpleSQLiteQuery(sql, args.toTypedArray())).map { it.toListItem() }
    }

    override suspend fun getRecipeById(id: Int): Recipe? {
        return dao.getById(id)?.toRecipe()
    }

    private fun RecipeListRow.toListItem(): RecipeListItem {
        return RecipeListItem(
            id = id,
            title = title,
            imageUrl = imageUrl,
            cookingTime = cookingTime,
            servings = servings,
            mealTypes = parseMealTypes(mealTypes)
        )
    }

    private fun RecipeEntity.toRecipe(): Recipe {
        val ingredientList: List<StoredIngredient> = gson.fromJson(
            ingredientsJson,
            object : TypeToken<List<StoredIngredient>>() {}.type
        ) ?: emptyList()
        val stepList: List<StoredStep> = gson.fromJson(
            stepsJson,
            object : TypeToken<List<StoredStep>>() {}.type
        ) ?: emptyList()

        return Recipe(
            id = id,
            title = title,
            description = description,
            imageUrl = imageUrl,
            cookingTime = cookingTime,
            servings = servings,
            servingsEstimated = servingsEstimated,
            mealTypes = parseMealTypes(mealTypes),
            allergens = parseAllergens(allergens),
            ingredients = ingredientList.map {
                RecipeIngredient(
                    ingredient = Ingredient(id = it.ingredientId, name = it.name),
                    amount = it.amount,
                    unit = it.unit
                )
            },
            steps = stepList.map {
                CookingStep(
                    number = it.number,
                    description = it.description,
                    timerSeconds = it.timerSeconds
                )
            }
        )
    }

    private fun parseMealTypes(csv: String): List<MealType> {
        return csv.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { name -> MealType.entries.firstOrNull { it.name == name } }
    }

    private fun parseAllergens(csv: String): List<Allergen> {
        return csv.split(",")
            .filter { it.isNotBlank() }
            .mapNotNull { name -> Allergen.entries.firstOrNull { it.name == name } }
    }

    private fun searchStem(text: String): String {
        val normalized = text.trim().lowercase().replace('ё', 'е')
        return if (normalized.length >= 6) normalized.dropLast(2) else normalized
    }

    private companion object {
        const val SEARCH_LIMIT = 50
    }
}