package ru.werdex.recipebox.presentation.recipe

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.Ingredient
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.model.RecipeIngredient
import ru.werdex.recipebox.domain.util.formatIngredient
import ru.werdex.recipebox.presentation.AppViewModelProvider
import ru.werdex.recipebox.presentation.labelRes
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.RecipeFlowButton
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.browseRim
import ru.werdex.recipebox.ui.components.EmptyContent
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.RecipeImage
import ru.werdex.recipebox.ui.components.recipeTimeLabel
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing
import java.text.NumberFormat

@Composable
internal fun RecipeDetailsRoute(onBack: () -> Unit, onStartCooking: () -> Unit) {
    val model: RecipeDetailsViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val state by model.uiState.collectAsStateWithLifecycle()
    val isFavorite by model.isFavorite.collectAsStateWithLifecycle(initialValue = null)
    val savingFavorite by model.savingFavorite.collectAsStateWithLifecycle()
    val favoriteError by model.favoriteError.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val errorMessage = stringResource(R.string.favorite_save_error)
    LaunchedEffect(favoriteError) {
        if (favoriteError) {
            snackbar.showSnackbar(errorMessage)
            model.dismissFavoriteError()
        }
    }
    Box(Modifier.fillMaxSize()) {
        RecipeDetailsScreen(state, onBack, model::reload, model::changePortions, onStartCooking) {
            val selected = isFavorite == true
            IconToggleButton(
                checked = selected,
                enabled = isFavorite != null && !savingFavorite,
                onCheckedChange = { model.toggleFavorite() }
            ) {
                Icon(
                    painterResource(if (selected) R.drawable.ic_favorite else R.drawable.ic_favorite_outline),
                    contentDescription = stringResource(
                        if (selected) R.string.favorite_remove else R.string.favorite_add
                    ),
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun RecipeDetailsScreen(
    state: RecipeDetailsUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPortions: (Int) -> Unit,
    onStartCooking: () -> Unit = {},
    favoriteButton: @Composable () -> Unit = {}
) {
    BrowseBackground {
        when (state) {
            RecipeDetailsUiState.Loading -> LoadingContent(stringResource(R.string.recipe_details_loading))
            RecipeDetailsUiState.Failed -> ErrorContent(stringResource(R.string.recipe_details_error), onRetry)
            RecipeDetailsUiState.Missing -> EmptyContent(
                stringResource(R.string.recipe_details_missing),
                stringResource(R.string.recipe_details_missing_message),
                stringResource(R.string.action_back),
                onBack
            )
            is RecipeDetailsUiState.Ready -> RecipeDetailsContent(state, onPortions, onStartCooking, favoriteButton)
        }
    }
}

@Composable
private fun RecipeDetailsContent(
    state: RecipeDetailsUiState.Ready,
    onPortions: (Int) -> Unit,
    onStartCooking: () -> Unit,
    favoriteButton: @Composable () -> Unit
) {
    val recipe = state.recipe
    val hasCookingSteps = recipe.steps.isNotEmpty()
    var footerHeight by remember { mutableIntStateOf(0) }
    val footerHalf = if (hasCookingSteps) with(LocalDensity.current) { footerHeight.toDp() / 2 } else 0.dp
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(bottom = footerHalf).clipToBounds(),
            contentPadding = PaddingValues(
                start = Spacing.extraLarge,
                end = Spacing.extraLarge,
                bottom = Spacing.large + footerHalf
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.large)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                    Box {
                        RecipeImage(recipe.imageUrl, Modifier.clip(MaterialTheme.shapes.extraLarge))
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.medium),
                            shape = RecipeBoxPill,
                            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
                            border = BorderStroke(1.dp, browseRim())
                        ) { favoriteButton() }
                    }
                    Text(recipe.title, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (recipe.cookingTime > 0) {
                            Surface(
                                modifier = Modifier.weight(0.38f, fill = false),
                                shape = RecipeBoxPill,
                                color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, browseRim())
                            ) {
                                Row(
                                    Modifier.padding(horizontal = Spacing.small, vertical = Spacing.medium),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(painterResource(R.drawable.ic_clock), contentDescription = null, Modifier.size(18.dp))
                                    val style = MaterialTheme.typography.labelLarge
                                    Text(
                                        recipeTimeLabel(recipe.cookingTime, recipe.cookingTimeEstimated),
                                        modifier = Modifier.weight(1f, fill = false),
                                        style = style,
                                        maxLines = 1,
                                        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize)
                                    )
                                }
                            }
                        }
                        PortionSelector(state, onPortions, Modifier.weight(0.62f, fill = false))
                    }
                    if (state.servings == null) {
                        Text(
                            stringResource(R.string.recipe_portions_unknown),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            if (recipe.description.isNotBlank()) {
                item { Text(recipe.description, style = MaterialTheme.typography.bodyLarge) }
            }
            if (recipe.ingredients.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.recipe_ingredients), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                }
                item {
                    BrowsePanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.large)) {
                            if (state.available.isNotEmpty()) {
                                IngredientGroup(R.string.recipe_ingredients_available, state.available)
                            }
                            if (state.available.isNotEmpty() && state.missing.isNotEmpty()) HorizontalDivider()
                            if (state.missing.isNotEmpty()) {
                                IngredientGroup(if (state.pantryKnown) R.string.recipe_ingredients_missing else null, state.missing)
                            }
                        }
                    }
                }
            }
            if (recipe.allergens.isNotEmpty()) {
                item {
                    val labels = recipe.allergens.distinct().map { stringResource(it.labelRes()) }
                    BrowsePanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Spacing.large), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                            Text(stringResource(R.string.recipe_allergens), style = MaterialTheme.typography.titleMedium)
                            Text(labels.joinToString(), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (hasCookingSteps) {
            RecipeFlowButton(
                onClick = onStartCooking,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .onSizeChanged { footerHeight = it.height }
                    .padding(horizontal = Spacing.extraLarge, vertical = Spacing.small)
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.cooking_start))
                    Icon(painterResource(R.drawable.ic_forward), null, Modifier.align(Alignment.CenterEnd))
                }
            }
        }
    }
}

@Composable
private fun PortionSelector(state: RecipeDetailsUiState.Ready, onPortions: (Int) -> Unit, modifier: Modifier = Modifier) {
    val servings = state.servings
    val configuration = LocalConfiguration.current
    val format = remember(configuration) { NumberFormat.getNumberInstance() }
    val value = if (servings == null) {
        stringResource(R.string.recipe_portion_multiplier, format.format(state.factor))
    } else {
        pluralStringResource(R.plurals.recipe_portion_count, servings, servings)
    }
    val compactValue = if (servings == null) "×${format.format(state.factor)}" else format.format(servings)
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    val resources = LocalContext.current.resources
    val measurer = rememberTextMeasurer()
    val maxUnits = state.recipe.maximumPortionUnits
    val baseUnits = state.recipe.basePortionUnits
    val estimated = servings == null
    val labelWidth = remember(measurer, style, configuration, maxUnits, baseUnits, estimated) {
        val width = (1..maxUnits).maxOf { units ->
            val label = if (estimated) {
                resources.getString(R.string.recipe_portion_multiplier, format.format(units.toDouble() / baseUnits))
            } else {
                resources.getQuantityString(R.plurals.recipe_portion_count, units, units)
            }
            measurer.measure(label, style = style, maxLines = 1, skipCache = true).size.width
        }
        with(density) { width.toDp() }
    }
    Surface(
        modifier = modifier,
        shape = RecipeBoxPill,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, browseRim())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PortionButton(R.string.recipe_decrease_portions, R.string.recipe_minus, state.canDecrease) {
                onPortions(-1)
            }
            BoxWithConstraints(
                modifier = Modifier.weight(1f, fill = false).width(labelWidth),
                contentAlignment = Alignment.Center
            ) {
                // Choose the format for the whole range so it stays stable as portions change.
                val compact = constraints.maxWidth < with(density) { labelWidth.roundToPx() }
                Text(
                    text = if (compact) compactValue else value,
                    modifier = if (compact) {
                        Modifier.clearAndSetSemantics { contentDescription = value }
                    } else {
                        Modifier
                    },
                    style = style,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            PortionButton(R.string.recipe_increase_portions, R.string.recipe_plus, state.canIncrease) {
                onPortions(1)
            }
        }
    }
}

@Composable
private fun PortionButton(labelRes: Int, symbolRes: Int, enabled: Boolean, onClick: () -> Unit) {
    val label = stringResource(labelRes)
    IconButton(onClick = onClick, enabled = enabled) {
        Text(
            stringResource(symbolRes),
            modifier = Modifier.clearAndSetSemantics { contentDescription = label },
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
private fun IngredientGroup(titleRes: Int?, ingredients: List<RecipeIngredient>) {
        Column(Modifier.fillMaxWidth()) {
            if (titleRes != null) {
                Text(
                    stringResource(titleRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = Spacing.small, bottom = Spacing.extraSmall)
                )
            }
            ingredients.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.small),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.ingredient.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    Text(
                        formatIngredient(item.amount, item.unit),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
}

@PreviewLightDark
@Composable
private fun RecipeDetailsPreview() {
    val tomato = RecipeIngredient(Ingredient(1, stringResource(R.string.preview_ingredient)), 2.0, "")
    val recipe = Recipe(
        id = 1, title = stringResource(R.string.recipe_preview_title), description = "",
        imageUrl = null, cookingTime = 30, servings = 2, servingsEstimated = false,
        mealTypes = emptyList(), allergens = listOf(Allergen.DAIRY), ingredients = listOf(tomato), steps = emptyList()
    )
    RecipeBoxTheme {
        RecipeDetailsScreen(
            RecipeDetailsUiState.Ready(recipe, 2, 1.0, 2, true, true, listOf(tomato), emptyList(), true),
            {}, {}, {}
        )
    }
}
