package ru.werdex.recipebox.presentation.recipe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.domain.repository.FavoritesRepository
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.EmptyContent
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.RecipeCard
import ru.werdex.recipebox.ui.theme.Spacing

internal sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data object Failed : FavoritesUiState
    data class Ready(val recipes: List<RecipeListItem>) : FavoritesUiState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
internal class FavoritesViewModel(private val repository: FavoritesRepository) : ViewModel() {
    private val attempt = MutableStateFlow(0)
    val uiState = attempt.flatMapLatest {
        repository.observeFavorites()
            .map<List<RecipeListItem>, FavoritesUiState> { FavoritesUiState.Ready(it) }
            .catch { emit(FavoritesUiState.Failed) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FavoritesUiState.Loading)
    private val _saving = MutableStateFlow(false)
    val saving = _saving.asStateFlow()
    private val _saveFailed = MutableStateFlow(false)
    val saveFailed = _saveFailed.asStateFlow()

    fun retry() {
        attempt.update { it + 1 }
    }

    fun setFavorite(id: Int, selected: Boolean) {
        if (_saving.value) return
        _saving.value = true
        viewModelScope.launch {
            try {
                if (selected) repository.add(id) else repository.remove(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _saveFailed.value = true
            } finally {
                _saving.value = false
            }
        }
    }

    fun clearSaveError() {
        _saveFailed.value = false
    }
}

@Composable
internal fun FavoritesRoute(dockInset: Dp, timerShortcut: @Composable () -> Unit, onOpenRecipe: (Int) -> Unit) {
    val model: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    val saving by model.saving.collectAsStateWithLifecycle()
    val saveFailed by model.saveFailed.collectAsStateWithLifecycle()
    BrowseBackground {
        val hasFavorites = (state as? FavoritesUiState.Ready)?.recipes?.isNotEmpty() == true
        Column(Modifier.fillMaxSize().padding(bottom = if (hasFavorites) 0.dp else dockInset)) {
            Column(Modifier.padding(Spacing.extraLarge), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.section_favorites),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold
                    )
                    timerShortcut()
                }
                val count = (state as? FavoritesUiState.Ready)?.recipes?.size ?: 0
                if (count > 0) {
                    Text(pluralStringResource(R.plurals.favorites_count, count, count))
                }
                if (saveFailed) {
                    Text(stringResource(R.string.favorite_save_error), color = MaterialTheme.colorScheme.error)
                }
            }
            when (val current = state) {
                FavoritesUiState.Loading -> LoadingContent(stringResource(R.string.section_favorites))
                FavoritesUiState.Failed -> ErrorContent(stringResource(R.string.favorites_load_error), model::retry)
                is FavoritesUiState.Ready -> if (current.recipes.isEmpty()) {
                    EmptyContent(
                        stringResource(R.string.favorites_empty_title),
                        stringResource(R.string.favorites_empty_message)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = Spacing.extraLarge,
                            end = Spacing.extraLarge,
                            bottom = Spacing.extraLarge + dockInset
                        ),
                        verticalArrangement = Arrangement.spacedBy(Spacing.large)
                    ) {
                        items(current.recipes, key = { it.id }) { recipe ->
                            val remove: @Composable () -> Unit = {
                                IconButton(
                                    onClick = {
                                        model.clearSaveError()
                                        model.setFavorite(recipe.id, false)
                                    },
                                    enabled = !saving
                                ) {
                                    Icon(
                                        painterResource(R.drawable.ic_favorite),
                                        stringResource(R.string.favorite_remove),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            RecipeCard(
                                recipe,
                                onClick = { onOpenRecipe(recipe.id) },
                                favoriteAction = remove
                            )
                        }
                    }
                }
            }
        }
    }
}
