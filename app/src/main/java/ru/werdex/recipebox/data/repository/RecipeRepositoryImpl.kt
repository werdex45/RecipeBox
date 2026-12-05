package ru.werdex.recipebox.data.repository

import androidx.sqlite.db.SimpleSQLiteQuery
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.werdex.recipebox.data.local.RecipeDao
import ru.werdex.recipebox.data.local.RecipeEntity
import ru.werdex.recipebox.data.local.RecipeListRow
import ru.werdex.recipebox.data.local.StoredIngredient
import ru.werdex.recipebox.data.local.StoredStep
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.CookingStep
import ru.werdex.recipebox.domain.model.Ingredient
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.PantryMatch
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.RecipeRepository

class RecipeRepositoryImpl(
    private val dao: RecipeDao
) : RecipeRepository {

    private val gson = Gson()

    override suspend fun searchRecipes(
        filters: RecipeFilters,
        offset: Int,
        limit: Int
    ): List<RecipeListItem> {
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
            val variants = variantsOf(ingredient)
            if (variants.isNotEmpty()) {
                conditions.add(variantCondition(variants, args))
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
                "FROM recipes$where ORDER BY id " +
                "LIMIT ${limit.coerceIn(1, 100)} OFFSET ${offset.coerceAtLeast(0)}"

        return dao.search(SimpleSQLiteQuery(sql, args.toTypedArray())).map { it.toListItem() }
    }

    override suspend fun searchByPantry(
        pantryNames: List<String>,
        allergens: Set<Allergen>
    ): List<PantryMatch> {
        val terms = pantryTerms(pantryNames)
        if (terms.isEmpty()) return emptyList()

        val args = mutableListOf<Any>()
        val matchedExpression = terms.joinToString(" + ") { variants ->
            "(CASE WHEN ${variantCondition(variants, args)} THEN 1 ELSE 0 END)"
        }

        val conditions = allergens.map {
            args.add("%,${it.name},%")
            "allergens NOT LIKE ?"
        }
        val where = if (conditions.isEmpty()) "" else " WHERE " + conditions.joinToString(" AND ")

        val sql = "SELECT * FROM (" +
                "SELECT id, title, imageUrl, cookingTime, servings, mealTypes, ingredientsSearch, " +
                "($matchedExpression) AS matched FROM recipes$where) " +
                "WHERE matched > 0 ORDER BY matched DESC, LENGTH(ingredientsSearch) ASC " +
                "LIMIT $PANTRY_CANDIDATES"

        val rows = dao.searchPantry(SimpleSQLiteQuery(sql, args.toTypedArray()))

        return withContext(Dispatchers.Default) {
            rows.map { row ->
                val names = row.ingredientsSearch.split(" | ")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                val matchedTerms = terms.count { term -> names.any { matchesTerm(it, term) } }
                val missing = names.filter { name ->
                    !isStaple(name) && !isOptional(name) &&
                            terms.none { term -> matchesTerm(name, term) }
                }
                PantryMatch(
                    recipe = RecipeListItem(
                        id = row.id,
                        title = row.title,
                        imageUrl = row.imageUrl,
                        cookingTime = row.cookingTime,
                        servings = row.servings,
                        mealTypes = parseMealTypes(row.mealTypes)
                    ),
                    matchedCount = matchedTerms,
                    missing = missing.map { name -> name.replaceFirstChar { it.uppercase() } }
                )
            }
                .filter { it.matchedCount > 0 }
                .sortedWith(
                    compareByDescending<PantryMatch> { it.matchedCount }.thenBy { it.missing.size }
                )
                .take(SEARCH_LIMIT)
        }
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

    private fun stemWord(word: String): String {
        return when {
            word.length >= 5 -> word.dropLast(2)
            word.length == 4 -> word.dropLast(1)
            else -> word
        }
    }

    private fun variantsOf(name: String): List<List<String>> {
        val words = name.trim().lowercase().replace('ё', 'е')
            .split(" ")
            .filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()

        for ((index, word) in words.withIndex()) {
            val group = SYNONYM_GROUPS.firstOrNull { members ->
                members.any { stemWord(it) == stemWord(word) }
            } ?: continue
            return group.map { member ->
                words.mapIndexed { i, w -> stemWord(if (i == index) member else w) }
            }.distinct()
        }
        return listOf(words.map { stemWord(it) })
    }

    private fun variantCondition(variants: List<List<String>>, args: MutableList<Any>): String {
        return variants.joinToString(" OR ", prefix = "(", postfix = ")") { variant ->
            variant.joinToString(" AND ", prefix = "(", postfix = ")") { stem ->
                args.add("%$stem%")
                "ingredientsSearch LIKE ?"
            }
        }
    }

    private fun pantryTerms(names: List<String>): List<List<List<String>>> {
        return names
            .map { variantsOf(it) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_PANTRY_ITEMS)
    }

    private fun isStaple(name: String): Boolean {
        val n = name.trim()
        return n == "перец" || n == "зелень" || STAPLE_PREFIXES.any { n.startsWith(it) }
    }

    private fun isOptional(name: String): Boolean {
        return name.contains("по желанию") ||
                name.contains("для подачи") ||
                name.contains("для украшения")
    }

    private fun nameWords(name: String): List<String> {
        return name.split(' ', ',', '(', ')', '/', '-', ';').filter { it.isNotEmpty() }
    }

    private fun matchesTerm(name: String, variants: List<List<String>>): Boolean {
        return variants.any { matchesVariant(name, it) }
    }

    private fun matchesVariant(name: String, variant: List<String>): Boolean {
        val words = nameWords(name)
        if (!variant.all { stem -> words.any { it.startsWith(stem) } }) return false

        val blocked = variant.any { stem ->
            FALSE_FRIENDS[stem]?.any { bad -> words.any { it.startsWith(bad) } } == true
        }
        return !blocked
    }

    private companion object {
        const val SEARCH_LIMIT = 50
        const val PANTRY_CANDIDATES = 400
        const val MAX_PANTRY_ITEMS = 40

        val STAPLE_PREFIXES = listOf(
            "соль", "вода", "перец черн", "перец молот", "перец горош",
            "масло растительное", "масло подсолнечное", "специи"
        )
        val FALSE_FRIENDS = mapOf("кури" to listOf("яйц", "яичн", "бульон"))
        val SYNONYM_GROUPS = listOf(
            listOf("картофель", "картошка"),
            listOf("помидор", "томат"),
            listOf("кабачок", "цуккини"),
            listOf("курица", "курятина", "цыпленок"),
            listOf("свинина", "свиной", "свиная"),
            listOf("говядина", "говяжий", "говяжья"),
            listOf("баранина", "бараний", "баранья"),
            listOf("индейка", "индюшка", "индюшатина")
        )
    }
}