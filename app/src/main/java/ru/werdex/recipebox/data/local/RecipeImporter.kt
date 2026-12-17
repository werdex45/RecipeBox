package ru.werdex.recipebox.data.local

import android.content.Context
import androidx.room.withTransaction
import com.google.gson.Gson
import com.google.gson.stream.JsonReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.werdex.recipebox.domain.util.UNIT_TO_TASTE
import ru.werdex.recipebox.domain.util.roundAmount

import java.io.BufferedInputStream
import java.util.zip.GZIPInputStream
import ru.werdex.recipebox.domain.util.stepTimerSeconds

private data class RecipeJson(
    val id: Int?,
    val title: String?,
    val description: String?,
    val imageUrl: String?,
    val cookingTime: Int?,
    val cookingTimeEstimated: Boolean?,
    val servings: Int?,
    val servingsEstimated: Boolean?,
    val mealTypes: List<String>?,
    val allergens: List<String>?,
    val ingredients: List<IngredientJson>?,
    val steps: List<StepJson>?
)

private data class IngredientJson(
    val name: String?,
    val amount: Double?,
    val unit: String?,
    val ingredientId: Int?
)

private data class StepJson(
    val description: String?,
    val timerSeconds: Int?
)

data class StoredIngredient(
    val ingredientId: Int,
    val name: String,
    val amount: Double,
    val unit: String
)

data class StoredStep(
    val number: Int,
    val description: String,
    val timerSeconds: Int?
)

class RecipeImporter(
    private val context: Context,
    private val database: AppDatabase
) {

    private val dao = database.recipeDao()
    private val gson = Gson()
    private val prefs = context.getSharedPreferences("import", Context.MODE_PRIVATE)

    suspend fun importIfNeeded(onProgress: (Int) -> Unit = {}) = withContext(Dispatchers.IO) {
        if (prefs.getBoolean(DONE_KEY, false)) return@withContext
        database.withTransaction { importRecipes(onProgress) }
        prefs.edit().putBoolean(DONE_KEY, true).apply()
    }

    private suspend fun importRecipes(onProgress: (Int) -> Unit) {
        dao.deleteAll()
        var total = 0
        val batch = ArrayList<RecipeEntity>(BATCH_SIZE)

        context.assets.open(ASSET_NAME).use { rawStream ->
            val buffered = BufferedInputStream(rawStream)
            buffered.mark(2)
            val first = buffered.read()
            val second = buffered.read()
            buffered.reset()
            val source = if (first == 0x1f && second == 0x8b) GZIPInputStream(buffered) else buffered

            JsonReader(source.bufferedReader(Charsets.UTF_8)).use { reader ->
                reader.beginArray()
                while (reader.hasNext()) {
                    val json = gson.fromJson<RecipeJson>(reader, RecipeJson::class.java)
                    toEntity(json)?.let { batch.add(it) }
                    if (batch.size >= BATCH_SIZE) {
                        dao.insertAll(batch.toList())
                        total += batch.size
                        batch.clear()
                        onProgress(total)
                    }
                }
                reader.endArray()
            }
        }
        if (batch.isNotEmpty()) {
            dao.insertAll(batch.toList())
            total += batch.size
            onProgress(total)
        }
    }

    private fun toEntity(json: RecipeJson): RecipeEntity? {
        val id = json.id ?: return null
        val title = balanceQuotes(json.title?.trim().orEmpty())
        if (title.isEmpty()) return null

        val ingredients = json.ingredients.orEmpty().mapNotNull { toStoredIngredient(it) }
        val steps = json.steps.orEmpty()
            .filter { !it.description.isNullOrBlank() }
            .mapIndexed { index, step ->
                StoredStep(
                    number = index + 1,
                    description = capitalizeSentences(step.description.orEmpty()),
                    timerSeconds = step.timerSeconds
                )
            }
        val additionalTimeSeconds = steps.sumOf { step ->
            stepTimerSeconds(step.description, step.timerSeconds) ?: 0
        }

        val totalCookingTime = (json.cookingTime ?: 0) +
                (additionalTimeSeconds + 59) / 60
        if (ingredients.isEmpty() || steps.isEmpty()) return null

        return RecipeEntity(
            id = id,
            title = title.replaceFirstChar { it.uppercase() },
            titleSearch = normalize(title),
            description = capitalizeSentences(json.description.orEmpty()),
            imageUrl = json.imageUrl?.takeIf { it.isNotBlank() },
            cookingTime = totalCookingTime,
            cookingTimeEstimated = json.cookingTimeEstimated == true,
            servings = json.servings ?: 4,
            servingsEstimated = json.servingsEstimated ?: (json.servings == null),
            mealTypes = toCsv(fixMealTypes(title, json.mealTypes.orEmpty())),
            allergens = toCsv(json.allergens.orEmpty()),
            ingredientsSearch = normalize(ingredients.joinToString(" | ") { it.name }),
            ingredientsJson = gson.toJson(ingredients),
            stepsJson = gson.toJson(steps)
        )
    }

    private fun toStoredIngredient(item: IngredientJson): StoredIngredient? {
        val name = item.name?.trim().orEmpty()
        if (name.trim('*', ' ', ':').length < 2) return null

        val amount = item.amount ?: 0.0
        val unit = item.unit.orEmpty()
        val isSectionHeader = unit == "servings" && amount == 1.0 &&
                (name.lowercase().startsWith("для ") || name.endsWith(":"))
        if (isSectionHeader) return null

        val (normalizedAmount, normalizedUnit) = normalizeUnit(amount, unit)
        val finalAmount: Double
        val finalUnit: String
        if (normalizedUnit == UNIT_TO_TASTE || normalizedAmount <= 0.0) {
            finalAmount = 1.0
            finalUnit = UNIT_TO_TASTE
        } else {
            finalAmount = roundAmount(normalizedAmount, normalizedUnit)
            finalUnit = normalizedUnit
        }
        return StoredIngredient(
            ingredientId = item.ingredientId ?: name.hashCode(),
            name = name,
            amount = finalAmount,
            unit = finalUnit
        )
    }

    private fun normalizeUnit(amount: Double, unit: String): Pair<Double, String> {
        return when (unit.lowercase().trim()) {
            "г", "г.", "гр", "гр.", "грамм", "граммов", "g" -> amount to "г"
            "кг", "кг.", "килограмм" -> amount * 1000 to "г"
            "мл", "мл.", "миллилитр", "ml" -> amount to "мл"
            "л", "л.", "литр" -> amount * 1000 to "мл"
            "ч. л.", "ч.л.", "ч. ложка", "чайная ложка", "tsp" -> amount to "ч. л."
            "ст. л.", "ст.л.", "ст. ложка", "столовая ложка", "tbsp" -> amount to "ст. л."
            "шт", "шт.", "штука", "piece" -> amount to "шт."
            "стакан", "стакана", "стаканов", "cup" -> amount to "стак."
            "щепотка", "щепотки", "pinch" -> amount to "щепотка"
            "зубчик", "зубчика", "зубчиков", "clove" -> amount to "зубч."
            "пучок", "пучка", "bunch" -> amount to "пучок"
            "ломтик", "ломтика", "ломтиков", "slice" -> amount to "ломт."
            "банка", "банки", "can" -> amount to "банка"
            "servings", "serving", "по вкусу" -> 1.0 to UNIT_TO_TASTE
            else -> normalizeOtherUnit(amount, unit)
        }
    }

    private fun normalizeOtherUnit(amount: Double, unit: String): Pair<Double, String> {
        val u = unit.lowercase().trim()
        return when {
            u.startsWith("зуб") -> amount to "зубч."
            u.startsWith("небольшой пучок") || u.startsWith("пучок") -> amount to "пучок"
            PIECE_PREFIXES.any { u.startsWith(it) } -> amount to "шт."
            else -> amount to unit
        }
    }

    private fun fixMealTypes(title: String, types: List<String>): List<String> {
        if ("DESSERT" !in types) return types
        if (!LIVER.containsMatchIn(title.lowercase())) return types
        val fixed = types.filter { it != "DESSERT" }
        return fixed.ifEmpty { listOf("MAIN_COURSE") }
    }

    private fun capitalizeSentences(text: String): String {
        val trimmed = text.trim()
        val fixed = SENTENCE_START.replace(trimmed) { match ->
            val before = trimmed.substring(0, match.range.first)
                .substringAfterLast(' ')
                .lowercase()
                .trim('(', ')', '.', ',')
            if (match.groupValues[1] == "." && before in ABBREVIATIONS) {
                match.value
            } else {
                match.groupValues[1] + match.groupValues[2] + match.groupValues[3].uppercase()
            }
        }
        return fixed.replaceFirstChar { it.uppercase() }
    }

    private fun toCsv(values: List<String>): String {
        return values.distinct().joinToString(separator = ",", prefix = ",", postfix = ",")
    }

    private fun balanceQuotes(text: String): String {
        var result = text
        if (result.count { it == '"' } % 2 == 1) result += "\""
        val open = result.count { it == '«' }
        val close = result.count { it == '»' }
        if (open > close) result += "»".repeat(open - close)
        return result
    }

    private fun normalize(text: String): String {
        return text.lowercase().replace('ё', 'е')
    }

    private companion object {
        const val ASSET_NAME = "recipes.bin"
        const val DONE_KEY = "recipes_v7_done"
        const val BATCH_SIZE = 500

        val SENTENCE_START = Regex("([.!?])(\\s+)(\\p{L})")
        val ABBREVIATIONS = setOf(
            "ч", "ст", "л", "г", "гр", "мл", "кг", "шт", "т", "д", "п", "см", "мин", "сек"
        )
        val PIECE_PREFIXES = listOf(
            "веточ", "пакет", "головк", "лист", "стебл", "стебел", "пера", "перо",
            "кочан", "полоск", "кусочк", "дольк", "горошин", "упаков"
        )
        val LIVER = Regex(
            "(?<!\\p{L})(?:печень|печени|печенка|печенки|печенку|печенкой|печеночн\\p{L}*)(?!\\p{L})"
        )
    }
}
