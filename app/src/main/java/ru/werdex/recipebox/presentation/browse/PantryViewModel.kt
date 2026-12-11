package ru.werdex.recipebox.presentation.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.werdex.recipebox.domain.model.PantryItem
import ru.werdex.recipebox.domain.repository.PantryRepository
import ru.werdex.recipebox.domain.util.IngredientMatching

internal data class PantryUiState(
    val products: List<PantryItem> = emptyList(),
    val name: String = "",
    val suggestions: List<String> = emptyList(),
    val suggesting: Boolean = false,
    val suggestionsFailed: Boolean = false,
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val changing: Boolean = false,
    val changeFailed: Boolean = false
)

internal class PantryViewModel(
    private val repository: PantryRepository,
    private val suggestIngredients: suspend (String) -> List<String>
) : ViewModel() {
    private val _uiState = MutableStateFlow(PantryUiState())
    val uiState = _uiState.asStateFlow()
    private var observation: Job? = null
    private var suggestionRequest: Job? = null

    init {
        observeProducts()
    }

    fun observeProducts() {
        observation?.cancel()
        _uiState.update { it.copy(loading = true, loadFailed = false) }
        observation = viewModelScope.launch {
            try {
                repository.observeItems().collect { products ->
                    _uiState.update { it.copy(products = products, loading = false) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(loading = false, loadFailed = true) }
            }
        }
    }

    fun updateName(name: String) {
        suggestionRequest?.cancel()
        val canSearch = IngredientMatching.key(name).sumOf { it.length } >= 2
        _uiState.update {
            it.copy(name = name, suggestions = emptyList(), suggesting = canSearch, suggestionsFailed = false, changeFailed = false)
        }
        if (!canSearch) return
        suggestionRequest = viewModelScope.launch {
            try {
                delay(120)
                val suggestions = suggestIngredients(name)
                ensureActive()
                _uiState.update { it.copy(suggestions = suggestions, suggesting = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(suggesting = false, suggestionsFailed = true) }
            }
        }
    }

    fun addProduct(suggestion: String) {
        val state = _uiState.value
        if (suggestion !in state.suggestions) return
        val key = IngredientMatching.key(suggestion)
        changeProducts {
            if (state.products.none { IngredientMatching.key(it.name) == key }) {
                repository.add(suggestion)
            }
            if (_uiState.value.name == state.name) updateName("")
        }
    }

    fun removeProduct(id: Int) = changeProducts { repository.remove(id) }

    fun clearProducts() {
        if (_uiState.value.products.isEmpty()) return
        changeProducts { repository.clear() }
    }

    private fun changeProducts(change: suspend () -> Unit) {
        if (_uiState.value.changing) return
        _uiState.update { it.copy(changing = true, changeFailed = false) }
        viewModelScope.launch {
            try {
                change()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(changeFailed = true) }
            } finally {
                _uiState.update { it.copy(changing = false) }
            }
        }
    }
}
