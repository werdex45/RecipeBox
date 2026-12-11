package ru.werdex.recipebox.presentation.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.PantryMatch
import ru.werdex.recipebox.domain.model.PantryItem
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem

internal enum class SearchMode { Browse, Filtered, Pantry }

internal data class RecipeSearchUiState(
    val query: String = "",
    val filters: RecipeFilters = RecipeFilters(),
    val savedAllergens: Set<Allergen> = emptySet(),
    val mode: SearchMode = SearchMode.Browse,
    val results: List<RecipeListItem> = emptyList(),
    val resultsRevision: Int = 0,
    val matches: Map<Int, PantryMatch> = emptyMap(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = false,
    val failed: Boolean = false
) {
    val filtersForQuery: RecipeFilters
        get() = if (query.trim() == filters.query) filters else filters.copy(allergens = emptySet())
}

internal class RecipeSearchViewModel(
    private val search: suspend (RecipeFilters, Int, Int) -> List<RecipeListItem>,
    private val findByPantry: suspend (RecipeFilters) -> List<PantryMatch>,
    allergens: Flow<Set<Allergen>>,
    pantry: Flow<List<PantryItem>>
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecipeSearchUiState())
    val uiState = _uiState.asStateFlow()

    private var recipesReady = false
    private var cursor: SearchCursor? = null
    private var request: Job? = null
    private fun RecipeFilters.regularMode(): SearchMode =
        if (this == RecipeFilters()) SearchMode.Browse else SearchMode.Filtered

    init {
        viewModelScope.launch {
            var previous: Set<Allergen>? = null
            allergens.collect { saved ->
                _uiState.update { it.copy(savedAllergens = saved) }
                if (previous != null && previous != saved) refresh()
                previous = saved
            }
        }
        viewModelScope.launch {
            pantry.catch { /* Pantry loading errors are displayed by the pantry screen. */ }
                .collect { if (_uiState.value.mode == SearchMode.Pantry) refresh() }
        }
    }

    fun setRecipesReady(ready: Boolean) {
        if (recipesReady == ready) return
        recipesReady = ready
        refresh()
    }

    fun updateQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun applyFilters(filters: RecipeFilters) {
        _uiState.update {
            val applied = filters.copy(query = it.query.trim())
            it.copy(filters = applied, mode = if (it.mode == SearchMode.Pantry) it.mode else applied.regularMode())
        }
        refresh()
    }

    fun submitQuery() {
        applyFilters(_uiState.value.filtersForQuery)
    }

    fun clearQuery() {
        updateQuery("")
        submitQuery()
    }

    fun showPantryMatches() {
        _uiState.update { it.copy(mode = SearchMode.Pantry) }
        refresh()
    }

    fun leavePantrySearch() {
        if (_uiState.value.mode != SearchMode.Pantry) return
        _uiState.update { it.copy(mode = it.filters.regularMode()) }
        refresh()
    }

    fun refresh() {
        request?.cancel()
        cursor = SearchCursor()
        _uiState.update {
            it.copy(
                results = emptyList(),
                resultsRevision = it.resultsRevision + 1,
                matches = emptyMap(),
                loading = true,
                loadingMore = false,
                hasMore = false,
                failed = false
            )
        }
        if (recipesReady) loadPage(append = false)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.hasMore && !state.loading && !state.loadingMore) loadPage(append = true)
    }

    private fun loadPage(append: Boolean) {
        val state = _uiState.value
        val start = cursor ?: return
        val filters = state.filters
        _uiState.update { it.copy(loadingMore = append, failed = false) }
        request = viewModelScope.launch {
            try {
                val matches = if (state.mode == SearchMode.Pantry) findByPantry(filters) else emptyList()
                val page = if (state.mode == SearchMode.Pantry) {
                    SearchPage(matches.map { it.recipe }, null)
                } else {
                    searchPage(filters, start, state.results)
                }
                ensureActive()
                cursor = page.next
                _uiState.update {
                    it.copy(
                        results = state.results + page.recipes,
                        matches = matches.associateBy { match -> match.recipe.id },
                        loading = false,
                        loadingMore = false,
                        hasMore = page.next != null
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(loading = false, loadingMore = false, failed = true) }
            }
        }
    }

    private suspend fun searchPage(
        filters: RecipeFilters,
        start: SearchCursor,
        previous: List<RecipeListItem>
    ): SearchPage {
        val seen = previous.mapTo(mutableSetOf()) { it.id }
        val results = mutableListOf<RecipeListItem>()
        val query = filters.query
        var next: SearchCursor? = start
        while (next != null && results.size < PAGE_SIZE) {
            val current = next
            val criteria = if (current.byIngredient) {
                filters.copy(query = "", includeIngredients = filters.includeIngredients + query)
            } else filters
            val remaining = PAGE_SIZE - results.size
            val rows = search(criteria, current.offset, remaining + 1)
            val consumed = rows.take(remaining)
            results += consumed.filter { seen.add(it.id) }
            next = when {
                rows.size > remaining -> current.copy(offset = current.offset + consumed.size)
                !current.byIngredient && query.any(Char::isLetterOrDigit) && query.length >= 2 -> SearchCursor(byIngredient = true)
                else -> null
            }
        }
        return SearchPage(results, next)
    }

    private data class SearchCursor(val offset: Int = 0, val byIngredient: Boolean = false)
    private data class SearchPage(val recipes: List<RecipeListItem>, val next: SearchCursor?)

    private companion object {
        const val PAGE_SIZE = 24
    }
}
