package ru.werdex.recipebox.presentation.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.MealType
import ru.werdex.recipebox.domain.model.DishType
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.presentation.labelRes
import ru.werdex.recipebox.ui.components.GlassActionButton
import ru.werdex.recipebox.ui.components.BrowseSecondaryButton
import ru.werdex.recipebox.ui.components.browseChipColors
import ru.werdex.recipebox.ui.components.browseFieldColors
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecipeFiltersSheet(
    initial: RecipeFilters,
    savedAllergens: Set<Allergen>,
    pantryProducts: List<String>,
    onDismiss: () -> Unit,
    onOpenAllergens: () -> Unit,
    onApply: (RecipeFilters) -> Unit
) {
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val bottomInset = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }
    val handleHeight = Spacing.medium * 2 + 4.dp
    val maxFormHeight = (windowHeight * 0.74f - handleHeight - bottomInset).coerceAtLeast(0.dp)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = {
            Box(
                Modifier.padding(vertical = Spacing.medium).size(width = 48.dp, height = 4.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, RecipeBoxPill)
            )
        }
    ) {
        RecipeFilterForm(
            initial, pantryProducts, onDismiss, onOpenAllergens, onApply,
            savedAllergens = savedAllergens,
            modifier = Modifier.heightIn(max = maxFormHeight)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipeFilterForm(
    initial: RecipeFilters,
    pantryProducts: List<String>,
    onDismiss: () -> Unit,
    onOpenAllergens: () -> Unit,
    onApply: (RecipeFilters) -> Unit,
    modifier: Modifier = Modifier,
    savedAllergens: Set<Allergen> = emptySet()
) {
    var filters by remember(initial) { mutableStateOf(initial) }
    var showTemporaryAllergens by rememberSaveable { mutableStateOf(initial.allergens.isNotEmpty()) }
    var ingredient by remember { mutableStateOf("") }
    var minutesInput by rememberSaveable(initial.maxCookingTime) {
        mutableStateOf(initial.maxCookingTime?.toString().orEmpty())
    }
    val maxMinutes = minutesInput.trim().takeIf { value -> value.all(Char::isDigit) }
        ?.toIntOrNull()?.takeIf { it > 0 }
    val invalidTime = minutesInput.isNotBlank() && maxMinutes == null
    val addIngredient: () -> Unit = {
        val name = ingredient.trim().replace(Regex("\\s+"), " ")
        if (name.any(Char::isLetterOrDigit) && name.length >= 2) {
            if (filters.includeIngredients.none { it.equals(name, ignoreCase = true) }) {
                filters = filters.copy(includeIngredients = filters.includeIngredients + name)
            }
            ingredient = ""
        }
    }
    Column(
        modifier = modifier.fillMaxWidth().imePadding()
            .padding(horizontal = Spacing.extraLarge).padding(bottom = Spacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.search_filters), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onDismiss) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.action_close), Modifier.size(28.dp))
            }
        }
        Column(
            Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.small)
        ) {
            TextButton(onClick = onOpenAllergens) {
                Text(stringResource(R.string.search_open_allergen_settings))
                Icon(painterResource(R.drawable.ic_forward), contentDescription = null, Modifier.padding(start = Spacing.small))
            }
            TextButton(onClick = { showTemporaryAllergens = !showTemporaryAllergens }) {
                Text(stringResource(R.string.search_temporary_allergens), Modifier.weight(1f, fill = false))
                Icon(
                    painterResource(R.drawable.ic_forward),
                    contentDescription = null,
                    modifier = Modifier.padding(start = Spacing.small).rotate(if (showTemporaryAllergens) 90f else 0f)
                )
            }
            if (showTemporaryAllergens) {
                if (savedAllergens.isNotEmpty()) {
                    Text(stringResource(R.string.search_temporary_allergens_hint), style = MaterialTheme.typography.bodySmall)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Allergen.entries.forEach { allergen ->
                        val saved = allergen in savedAllergens
                        val selected = saved || allergen in filters.allergens
                        FilterChip(
                            selected = selected,
                            enabled = !saved,
                            onClick = {
                                val exclusions = if (selected) filters.allergens - allergen else filters.allergens + allergen
                                filters = filters.copy(allergens = exclusions)
                            },
                            label = { Text(stringResource(allergen.labelRes())) },
                            leadingIcon = if (selected) { { FilterCheck() } } else null,
                            shape = RecipeBoxPill,
                            colors = browseChipColors()
                        )
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = Spacing.small))
            }
            Text(stringResource(R.string.search_meal_type), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                DishType.entries.forEach { type ->
                    val selected = filters.dishType == type
                    FilterChip(
                        selected = selected,
                        onClick = { filters = filters.copy(dishType = type.takeUnless { selected }) },
                        label = { Text(stringResource(type.labelRes())) },
                        leadingIcon = if (selected) { { FilterCheck() } } else null,
                        shape = RecipeBoxPill,
                        colors = browseChipColors()
                    )
                }
            }
            Text(stringResource(R.string.search_catalog_category), style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                MealType.entries.forEach { meal ->
                    FilterChip(
                        selected = filters.mealType == meal,
                        onClick = { filters = filters.copy(mealType = meal.takeUnless { filters.mealType == it }) },
                        label = { Text(stringResource(meal.labelRes())) },
                        leadingIcon = if (filters.mealType == meal) { { FilterCheck() } } else null,
                        shape = RecipeBoxPill,
                        colors = browseChipColors()
                    )
                }
            }
            HorizontalDivider(Modifier.padding(vertical = Spacing.small))
            Text(stringResource(R.string.search_cook_time), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = minutesInput,
                onValueChange = { minutesInput = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.search_max_cooking_minutes)) },
                supportingText = {
                    Text(stringResource(if (invalidTime) R.string.search_invalid_minutes else R.string.search_no_time_limit_hint))
                },
                isError = invalidTime,
                singleLine = true,
                shape = RecipeBoxPill,
                colors = browseFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
            )
            HorizontalDivider(Modifier.padding(vertical = Spacing.small))
            Text(stringResource(R.string.search_filter_ingredients), style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ingredient,
                    onValueChange = { ingredient = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text(stringResource(R.string.search_add_product)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    singleLine = true,
                    shape = RecipeBoxPill,
                    colors = browseFieldColors(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addIngredient() }),
                    trailingIcon = if (ingredient.length >= 2) {
                        { TextButton(onClick = addIngredient) { Text(stringResource(R.string.action_add)) } }
                    } else null
                )
            }
            val ingredientOptions = (filters.includeIngredients + pantryProducts).distinctBy { it.lowercase() }
            if (ingredientOptions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    ingredientOptions.forEach { name ->
                        val selected = filters.includeIngredients.any { it.equals(name, ignoreCase = true) }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val picks = if (selected) filters.includeIngredients.filterNot { it.equals(name, ignoreCase = true) }
                                else filters.includeIngredients + name
                                filters = filters.copy(includeIngredients = picks)
                            },
                            label = { Text(name) },
                            leadingIcon = if (selected) { { FilterCheck() } } else null,
                            shape = RecipeBoxPill,
                            colors = browseChipColors()
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrowseSecondaryButton(onClick = {
                filters = RecipeFilters()
                ingredient = ""
                minutesInput = ""
            }) {
                Text(stringResource(R.string.search_reset_filters))
            }
            GlassActionButton(
                onClick = {
                    addIngredient()
                    onApply(filters.copy(maxCookingTime = maxMinutes))
                },
                modifier = Modifier.weight(1f),
                enabled = !invalidTime
            ) {
                Text(stringResource(R.string.search_apply_filters))
            }
        }
    }
}

@Composable
private fun FilterCheck() {
    Text(stringResource(R.string.action_selected_symbol), style = MaterialTheme.typography.labelMedium)
}

@PreviewLightDark
@Composable
private fun RecipeFilterFormPreview() {
    RecipeBoxTheme {
        RecipeFilterForm(RecipeFilters(mealType = MealType.MAIN_COURSE, maxCookingTime = 30), emptyList(), {}, {}, {})
    }
}
