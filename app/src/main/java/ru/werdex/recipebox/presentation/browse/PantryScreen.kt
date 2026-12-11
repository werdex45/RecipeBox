package ru.werdex.recipebox.presentation.browse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.PantryItem
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.RecipeFlowButton
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.EmptyContent
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.browseFieldColors
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun PantryRoute(
    dockInset: Dp,
    recipesReady: Boolean,
    timerShortcut: @Composable () -> Unit,
    onFindRecipes: () -> Unit
) {
    val model: PantryViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    PantryScreen(
        state, model::updateName, model::addProduct, model::removeProduct, model::clearProducts, model::observeProducts,
        onFindRecipes, dockInset, recipesReady, timerShortcut
    )
}

@Composable
private fun PantryScreen(
    state: PantryUiState,
    onName: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onClear: () -> Unit,
    onRetry: () -> Unit,
    onFindRecipes: () -> Unit,
    dockInset: Dp = 0.dp,
    recipesReady: Boolean = true,
    timerShortcut: @Composable () -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    if (confirmClear && state.products.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.pantry_clear_title)) },
            text = { Text(stringResource(R.string.pantry_clear_message)) },
            confirmButton = {
                TextButton(
                    enabled = !state.changing,
                    onClick = {
                        confirmClear = false
                        onClear()
                    }
                ) { Text(stringResource(R.string.pantry_clear_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.pantry_clear_cancel)) }
            }
        )
    }
    BrowseBackground {
        Column(
            Modifier.fillMaxSize()
                .padding(horizontal = Spacing.extraLarge)
                .padding(bottom = dockInset)
                .consumeWindowInsets(PaddingValues(bottom = dockInset))
                .imePadding()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(top = Spacing.extraLarge),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.section_pantry),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Black
                )
                timerShortcut()
            }
            Text(
                stringResource(R.string.pantry_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.small, bottom = Spacing.extraLarge)
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = onName,
                modifier = Modifier.fillMaxWidth(),
                enabled = recipesReady && !state.changing && !state.loading && !state.loadFailed,
                placeholder = { Text(stringResource(R.string.pantry_name)) },
                singleLine = true,
                shape = RecipeBoxPill,
                colors = browseFieldColors(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
            )
            if (state.suggestions.isNotEmpty()) {
                BrowsePanel(Modifier.fillMaxWidth().padding(top = Spacing.small)) {
                    LazyColumn(Modifier.heightIn(max = 180.dp)) {
                        items(state.suggestions.size) { index ->
                            val suggestion = state.suggestions[index]
                            TextButton(
                                onClick = {
                                    onAdd(suggestion)
                                    keyboard?.hide()
                                },
                                enabled = !state.changing,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(suggestion) }
                        }
                    }
                }
            } else {
                val hint = when {
                    !recipesReady -> R.string.search_loading
                    state.suggesting -> R.string.pantry_catalog_loading
                    state.suggestionsFailed -> R.string.pantry_catalog_error
                    state.name.count(Char::isLetterOrDigit) >= 2 -> R.string.pantry_catalog_empty
                    else -> null
                }
                if (hint != null) {
                    Text(
                        stringResource(hint),
                        Modifier.padding(top = Spacing.small),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (state.suggestionsFailed) {
                    TextButton(onClick = { onName(state.name) }) { Text(stringResource(R.string.action_retry)) }
                }
            }
            if (state.changeFailed) {
                Text(
                    stringResource(R.string.pantry_change_error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = Spacing.small)
                )
            }

            when {
                state.loading -> LoadingContent(stringResource(R.string.pantry_loading))
                state.loadFailed -> ErrorContent(stringResource(R.string.pantry_load_error), onRetry)
                state.products.isEmpty() -> EmptyContent(
                    stringResource(R.string.pantry_empty_title), stringResource(R.string.pantry_empty_message)
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        contentPadding = PaddingValues(top = Spacing.extraLarge, bottom = Spacing.large),
                        verticalArrangement = Arrangement.spacedBy(Spacing.medium)
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.pantry_in_stock),
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Surface(shape = RecipeBoxPill, color = MaterialTheme.colorScheme.secondaryContainer) {
                                    Text(
                                        stringResource(R.string.pantry_count, state.products.size),
                                        Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.extraSmall),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                TextButton(onClick = { confirmClear = true }, enabled = !state.changing) {
                                    Text(stringResource(R.string.pantry_clear_title))
                                }
                            }
                        }
                        item {
                            BrowsePanel(Modifier.fillMaxWidth()) {
                                Column {
                                    state.products.forEachIndexed { index, product ->
                                        if (index > 0) HorizontalDivider(Modifier.padding(horizontal = Spacing.large))
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = Spacing.large),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(product.name, Modifier.weight(1f).padding(vertical = Spacing.medium))
                                            val removeLabel = stringResource(R.string.pantry_remove_product, product.name)
                                            IconButton(
                                                onClick = { onRemove(product.id) }, enabled = !state.changing,
                                                modifier = Modifier.semantics { contentDescription = removeLabel }
                                            ) { Text(stringResource(R.string.action_remove_symbol)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    RecipeFlowButton(
                        onClick = onFindRecipes,
                        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.large),
                        enabled = !state.changing
                    ) { Text(stringResource(R.string.pantry_find_recipes)) }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun PantryScreenPreview() {
    RecipeBoxTheme {
        PantryScreen(
            PantryUiState(products = listOf(PantryItem(1, stringResource(R.string.preview_ingredient), 0)), loading = false),
            {}, {}, {}, {}, {}, {}
        )
    }
}
