package ru.werdex.recipebox.presentation.recipe

import androidx.lifecycle.SavedStateHandle
import ru.werdex.recipebox.domain.util.IngredientMatching
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.PantryItem
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.repository.FavoritesRepository
import ru.werdex.recipebox.domain.repository.TimerRepository
import ru.werdex.recipebox.domain.usecase.ScaleRecipeUseCase

internal sealed interface RecipeDetailsUiState {
    data object Loading : RecipeDetailsUiState
    data object Missing : RecipeDetailsUiState
    data object Failed : RecipeDetailsUiState
    data class Ready(
        val recipe: Recipe,
        val portionUnits: Int,
        val factor: Double,
        val servings: Int?,
        val canDecrease: Boolean,
        val canIncrease: Boolean,
        val available: List<RecipeIngredient>,
        val missing: List<RecipeIngredient>,
        val pantryKnown: Boolean
    ) : RecipeDetailsUiState
}

internal class RecipeDetailsViewModel(
    private val recipeId: Int,
    private val savedState: SavedStateHandle,
    private val getRecipe: suspend (Int) -> Recipe?,
    private val scaleRecipe: ScaleRecipeUseCase,
    pantry: Flow<List<PantryItem>>,
    private val favorites: FavoritesRepository,
    private val timerRepository: TimerRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow<RecipeDetailsUiState>(RecipeDetailsUiState.Loading)
    val uiState = _uiState.asStateFlow()
    private val favoriteStatus: Flow<Boolean?> = favorites.observeIsFavorite(recipeId)
    val isFavorite = favoriteStatus.catch { emit(null) }
    private val _savingFavorite = MutableStateFlow(false)
    val savingFavorite = _savingFavorite.asStateFlow()
    private val _favoriteError = MutableStateFlow(false)
    val favoriteError = _favoriteError.asStateFlow()
    val timers = timerRepository.observeTimers().catch { emit(emptyList()) }
    private val _updatingTimer = MutableStateFlow(false)
    val updatingTimer = _updatingTimer.asStateFlow()
    private val _timerError = MutableStateFlow(false)
    val timerError = _timerError.asStateFlow()
    private var pantryTerms: List<List<List<String>>>? = null

    init {
        reload()
        viewModelScope.launch {
            pantry.catch { emitPantry(null) }.collect { products ->
                emitPantry(products.map { IngredientMatching.variantsOf(it.name) }.filter { it.isNotEmpty() })
            }
        }
    }

    fun reload() {
        viewModelScope.launch {
            _uiState.value = RecipeDetailsUiState.Loading
            try {
                val loaded = getRecipe(recipeId)
                if (loaded == null) {
                    _uiState.value = RecipeDetailsUiState.Missing
                } else {
                    publish(loaded)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.value = RecipeDetailsUiState.Failed
            }
        }
    }

    fun changePortions(delta: Int) {
        val current = _uiState.value as? RecipeDetailsUiState.Ready ?: return
        val updated = current.portionUnits + delta
        if (updated !in 1..current.recipe.maximumPortionUnits) return
        savedState[PORTIONS_KEY] = updated
        publish(current.recipe)
    }

    fun toggleFavorite() {
        if (_savingFavorite.value) return
        _savingFavorite.value = true
        viewModelScope.launch {
            try {
                if (favorites.observeIsFavorite(recipeId).first()) {
                    favorites.remove(recipeId)
                } else {
                    favorites.add(recipeId)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _favoriteError.value = true
            } finally {
                _savingFavorite.value = false
            }
        }
    }

    fun dismissFavoriteError() {
        _favoriteError.value = false
    }

    fun updateTimer(stepNumber: Int, cancel: Boolean) {
        val recipe = (_uiState.value as? RecipeDetailsUiState.Ready)?.recipe ?: return
        val seconds = recipe.steps.firstOrNull { it.number == stepNumber }?.timerSeconds ?: return
        if (_updatingTimer.value) return
        _updatingTimer.value = true
        _timerError.value = false
        viewModelScope.launch {
            try {
                if (cancel) {
                    timerRepository.cancel(recipeId, stepNumber)
                } else {
                    timerRepository.start(recipeId, recipe.title, stepNumber, seconds)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _timerError.value = true
            } finally {
                _updatingTimer.value = false
            }
        }
    }

    private fun emitPantry(names: List<List<List<String>>>?) {
        pantryTerms = names
        val current = _uiState.value as? RecipeDetailsUiState.Ready ?: return
        publish(current.recipe)
    }

    private fun publish(recipe: Recipe) {
        val units = (savedState.get<Int>(PORTIONS_KEY) ?: recipe.basePortionUnits)
            .coerceIn(1, recipe.maximumPortionUnits)
        val factor = units.toDouble() / recipe.basePortionUnits
        val pantry = pantryTerms
        val (available, missing) = scaleRecipe(recipe, factor).partition { item ->
            pantry?.any { IngredientMatching.matchesTerm(item.ingredient.name, it) } == true
        }
        _uiState.update {
            RecipeDetailsUiState.Ready(
                recipe = recipe,
                portionUnits = units,
                factor = factor,
                servings = if (recipe.servings > 0) scaleRecipe.scaledServings(recipe, factor) else null,
                canDecrease = units > 1,
                canIncrease = units < recipe.maximumPortionUnits,
                available = available,
                missing = missing,
                pantryKnown = pantry != null
            )
        }
    }
}

private const val PORTIONS_KEY = "recipe_portion_units"
internal val Recipe.basePortionUnits get() = if (servingsEstimated || servings < 1) 2 else servings
internal val Recipe.maximumPortionUnits get() = if (servingsEstimated || servings < 1) 10 else maxOf(99, servings)
