package ru.werdex.recipebox.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.PantryMatch
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.presentation.recipe.FavoritesUiState
import ru.werdex.recipebox.presentation.recipe.FavoritesViewModel
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.EmptyContent
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.RecipeCard
import ru.werdex.recipebox.ui.components.GlassFilterChip
import ru.werdex.recipebox.ui.components.browseFieldColors
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing
import java.time.LocalDate

@Composable
internal fun RecipeSearchRoute(
    model: RecipeSearchViewModel,
    dockInset: Dp,
    onOpenPantry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllergens: () -> Unit,
    onOpenRecipe: (Int) -> Unit,
    timerShortcut: @Composable () -> Unit
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    val favorites: FavoritesViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val pantry: PantryViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val pantryState by pantry.uiState.collectAsStateWithLifecycle()
    val favoritesState by favorites.uiState.collectAsStateWithLifecycle()
    val saving by favorites.saving.collectAsStateWithLifecycle()
    val failed by favorites.saveFailed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val error = stringResource(R.string.favorite_save_error)
    LaunchedEffect(failed) {
        if (failed) {
            snackbar.showSnackbar(error)
            favorites.clearSaveError()
        }
    }
    Box {
        RecipeSearchScreen(
            state = state,
            onQuery = model::updateQuery,
            onSearch = model::applyFilters,
            onSubmitQuery = model::submitQuery,
            onClearQuery = model::clearQuery,
            onPantrySearch = {
                when {
                    state.mode == SearchMode.Pantry -> model.leavePantrySearch()
                    pantryState.loadFailed -> onOpenPantry()
                    pantryState.products.isEmpty() -> onOpenPantry()
                    else -> model.showPantryMatches()
                }
            },
            pantryToggleEnabled = state.mode == SearchMode.Pantry || !pantryState.loading,
            onRetry = model::refresh,
            onLoadMore = model::loadMore,
            onOpenPantry = onOpenPantry,
            onOpenSettings = onOpenSettings,
            onOpenAllergens = onOpenAllergens,
            onOpenRecipe = onOpenRecipe,
            timerShortcut = timerShortcut,
            dockInset = dockInset,
            pantryProducts = pantryState.products.map { it.name },
            favoriteButton = { id ->
                val saved = favoritesState as? FavoritesUiState.Ready
                val selected = saved?.recipes?.any { it.id == id } == true
                IconToggleButton(
                    checked = selected,
                    enabled = saved != null && !saving,
                    onCheckedChange = { favorites.setFavorite(id, it) }
                ) {
                    Icon(
                        painterResource(if (selected) R.drawable.ic_favorite else R.drawable.ic_favorite_outline),
                        stringResource(if (selected) R.string.favorite_remove else R.string.favorite_add)
                    )
                }
            }
        )
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = dockInset))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeSearchScreen(
    state: RecipeSearchUiState,
    onQuery: (String) -> Unit,
    onSearch: (RecipeFilters) -> Unit,
    onClearQuery: () -> Unit,
    onPantrySearch: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPantry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRecipe: (Int) -> Unit,
    onSubmitQuery: () -> Unit = {},
    onOpenAllergens: () -> Unit = {},
    favoriteButton: (@Composable (Int) -> Unit)? = null,
    pantryProducts: List<String> = emptyList(),
    dockInset: Dp = 0.dp,
    pantryToggleEnabled: Boolean = true,
    timerShortcut: @Composable () -> Unit = {}
) {
    var showFilters by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        onSubmitQuery()
    }
    val title = when (state.mode) {
        SearchMode.Browse -> R.string.search_landing_title
        SearchMode.Filtered -> R.string.search_results_title
        SearchMode.Pantry -> R.string.search_pantry_results
    }
    BrowseBackground {
        val hasResults = !state.loading && state.results.isNotEmpty()
        SearchViewport(
            modifier = Modifier.fillMaxSize()
                .padding(horizontal = Spacing.extraLarge)
                .padding(bottom = if (hasResults) 0.dp else dockInset),
            overlapFeed = hasResults,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.large, bottom = Spacing.large),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.small)
                ) {
                    val titleStyle = if (state.mode == SearchMode.Browse) MaterialTheme.typography.displayMedium
                    else MaterialTheme.typography.headlineMedium
                    Text(
                        stringResource(title),
                        Modifier.weight(1f),
                        style = titleStyle,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = titleStyle.fontSize)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (state.mode == SearchMode.Browse) {
                            IconButton(onClick = onOpenSettings) {
                                Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.section_settings))
                            }
                        }
                        timerShortcut()
                    }
                }
            },
            field = {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQuery,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.search_query_label)) },
                    singleLine = true,
                    shape = RecipeBoxPill,
                    colors = browseFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    leadingIcon = {
                        IconButton(onClick = submit) {
                            Icon(painterResource(R.drawable.ic_search), stringResource(R.string.search_submit))
                        }
                    },
                    trailingIcon = if (state.query.isNotBlank()) {
                        {
                            val label = stringResource(R.string.search_clear)
                            IconButton(onClick = onClearQuery, modifier = Modifier.semantics { contentDescription = label }) {
                                Text(stringResource(R.string.action_remove_symbol))
                            }
                        }
                    } else null
                )
            },
            controls = {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.small, bottom = Spacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.small)
                ) {
                    GlassFilterChip(
                        selected = state.filters.copy(query = "") != RecipeFilters(),
                        onClick = {
                            keyboard?.hide()
                            showFilters = true
                        },
                        label = { Text(stringResource(R.string.search_filters)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_filters), contentDescription = null) }
                    )
                    GlassFilterChip(
                        selected = state.mode == SearchMode.Pantry,
                        enabled = pantryToggleEnabled,
                        lightSelection = true,
                        onClick = {
                            keyboard?.hide()
                            onPantrySearch()
                        },
                        label = { Text(stringResource(R.string.search_from_pantry)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_pantry), contentDescription = null) }
                    )
                    if (state.mode != SearchMode.Browse && !state.loading && state.results.isNotEmpty()) {
                        Row(Modifier.align(Alignment.CenterVertically), horizontalArrangement = Arrangement.End) {
                            val count = state.results.size
                            Text(
                                if (state.hasMore) stringResource(R.string.search_visible_count, count)
                                else pluralStringResource(R.plurals.search_result_count, count, count),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        ) { headerOverlap ->
            when {
                state.loading -> LoadingContent(stringResource(R.string.search_loading))
                state.failed && state.results.isEmpty() -> ErrorContent(stringResource(R.string.search_error), onRetry)
                state.results.isEmpty() && state.mode == SearchMode.Pantry -> EmptyContent(
                    stringResource(R.string.search_no_pantry_results),
                    stringResource(R.string.search_no_pantry_results_message),
                    stringResource(R.string.section_pantry), onOpenPantry
                )
                state.results.isEmpty() -> EmptyContent(
                    stringResource(R.string.search_empty_title), stringResource(R.string.search_empty_message)
                )
                else -> key(state.resultsRevision) {
                    SearchResults(state, onLoadMore, onOpenRecipe, favoriteButton, dockInset, headerOverlap)
                }
            }
        }
    }
    if (showFilters) {
        RecipeFiltersSheet(
            initial = state.filtersForQuery,
            savedAllergens = state.savedAllergens,
            pantryProducts = pantryProducts,
            onDismiss = { showFilters = false },
            onOpenAllergens = {
                showFilters = false
                onOpenAllergens()
            },
            onApply = { filters ->
                showFilters = false
                onSearch(filters)
            }
        )
    }
}

@Composable
private fun SearchViewport(
    modifier: Modifier,
    overlapFeed: Boolean,
    title: @Composable () -> Unit,
    field: @Composable () -> Unit,
    controls: @Composable () -> Unit,
    feed: @Composable (Dp) -> Unit
) {
    SubcomposeLayout(modifier) { constraints ->
        val wrap = constraints.copy(minHeight = 0)
        val titlePlaceable = subcompose("title", title).single().measure(wrap)
        val fieldPlaceable = subcompose("field", field).single().measure(wrap)
        val controlsPlaceable = subcompose("controls", controls).single().measure(wrap)
        val controlsTop = titlePlaceable.height + fieldPlaceable.height
        val headerBottom = controlsTop + controlsPlaceable.height
        val feedTop = if (overlapFeed) controlsTop - fieldPlaceable.height / 2 else headerBottom
        val headerOverlap = (headerBottom - feedTop).toDp()
        val feedPlaceable = subcompose("feed") { feed(headerOverlap) }.single().measure(
            wrap.copy(maxHeight = (constraints.maxHeight - feedTop).coerceAtLeast(0))
        )

        layout(constraints.maxWidth, constraints.maxHeight) {
            // Draw controls over the feed in the overlap, keeping their text and touch targets sharp.
            feedPlaceable.placeRelative(0, feedTop)
            titlePlaceable.placeRelative(0, 0)
            fieldPlaceable.placeRelative(0, titlePlaceable.height)
            controlsPlaceable.placeRelative(0, controlsTop)
        }
    }
}

@Composable
private fun SearchResults(
    state: RecipeSearchUiState,
    onLoadMore: () -> Unit,
    onOpenRecipe: (Int) -> Unit,
    favoriteButton: (@Composable (Int) -> Unit)?,
    dockInset: Dp,
    headerOverlap: Dp
) {
    // Keep the daily recipe stable when more pages arrive.
    val candidates = state.results.take(24)
    val featured = if (state.mode == SearchMode.Browse && candidates.isNotEmpty()) {
        candidates[Math.floorMod(LocalDate.now().toEpochDay(), candidates.size.toLong()).toInt()]
    } else {
        null
    }
    val recipes = if (featured == null) state.results
    else listOf(featured) + state.results.filterNot { it.id == featured.id }
    LazyColumn(
        modifier = Modifier.fillMaxSize().progressiveRecipeBlur(headerOverlap + Spacing.small),
        contentPadding = PaddingValues(
            top = headerOverlap + Spacing.medium,
            bottom = Spacing.extraLarge + dockInset
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
    ) {
        if (state.mode == SearchMode.Browse) {
            item {
                Text(
                    stringResource(R.string.search_suggestions),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        items(recipes, key = { it.id }) { recipe ->
            Column {
                RecipeCard(
                    recipe,
                    onClick = { onOpenRecipe(recipe.id) },
                    favoriteAction = if (favoriteButton == null) null else {
                        { favoriteButton(recipe.id) }
                    },
                    highlighted = recipe.id == featured?.id
                )
                state.matches[recipe.id]?.let { PantryMatchSummary(it) }
            }
        }
        if (state.hasMore) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onLoadMore, enabled = !state.loadingMore) {
                        Text(stringResource(when {
                            state.loadingMore -> R.string.search_loading_more
                            state.failed -> R.string.action_retry
                            else -> R.string.search_more
                        }))
                    }
                }
            }
        }
    }
}

@Composable
private fun PantryMatchSummary(match: PantryMatch) {
    val missing = match.missing
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.extraSmall),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.padding(Spacing.medium), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
            Text(pluralStringResource(R.plurals.pantry_matched_count, match.matchedCount, match.matchedCount))
            Text(
                if (missing.isEmpty()) stringResource(R.string.pantry_all_available)
                else stringResource(R.string.pantry_missing, missing.joinToString()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun RecipeSearchPreview() {
    val recipe = RecipeListItem(1, stringResource(R.string.recipe_preview_title), null, 25, 2, emptyList())
    RecipeBoxTheme {
        RecipeSearchScreen(RecipeSearchUiState(results = listOf(recipe), loading = false), {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
