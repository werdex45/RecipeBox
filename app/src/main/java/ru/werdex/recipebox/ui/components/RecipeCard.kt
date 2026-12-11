package ru.werdex.recipebox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.DishType
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.presentation.labelRes
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun RecipeCard(
    recipe: RecipeListItem,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    favoriteAction: (@Composable () -> Unit)? = null,
    highlighted: Boolean = false
) {
    val imageUrl = recipe.imageUrl?.trim()?.takeIf { it.isNotEmpty() }
    var missingUrl by rememberSaveable(recipe.id) { mutableStateOf<String?>(null) }
    val showImage = imageUrl != null && imageUrl != missingUrl
    val cardModifier = if (onClick == null) modifier else modifier.clickable(onClick = onClick)
    Card(
        modifier = cardModifier.fillMaxWidth(),
        shape = if (showImage) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (highlighted) 1f else 0.86f)
        ),
        border = BorderStroke(1.dp, browseRim()),
        elevation = CardDefaults.cardElevation(defaultElevation = if (highlighted) 4.dp else 0.dp)
    ) {
        if (showImage) {
            Box {
                RecipeImage(imageUrl, onMissing = { missingUrl = imageUrl })
                if (favoriteAction != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.medium),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, browseRim())
                    ) { favoriteAction() }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.large),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                Text(
                    recipe.title,
                    style = if (showImage) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val time = recipeTimeLabel(recipe.cookingTime, recipe.cookingTimeEstimated)
                val metadata = if (recipe.servings > 0) {
                    val portions = pluralStringResource(R.plurals.recipe_portion_count, recipe.servings, recipe.servings)
                    val portionLabel = if (recipe.servingsEstimated) {
                        stringResource(R.string.recipe_servings_estimated, portions)
                    } else portions
                    stringResource(R.string.recipe_time_and_servings, time, portionLabel)
                } else time
                Text(
                    metadata,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val types = remember(recipe.title, recipe.mealTypes) {
                    DishType.matchingTitle(recipe.title).map { it.labelRes() } +
                        recipe.mealTypes.distinct().map { it.labelRes() }
                }
                if (types.isNotEmpty()) {
                    Text(
                        types.map { stringResource(it) }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!showImage && favoriteAction != null) {
                favoriteAction()
            } else if (onClick != null) {
                Surface(shape = androidx.compose.foundation.shape.CircleShape, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_forward), contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
internal fun recipeTimeLabel(minutes: Int, estimated: Boolean): String = when {
    minutes <= 0 -> stringResource(R.string.recipe_time_unknown)
    estimated -> stringResource(R.string.recipe_time_estimated, minutes)
    else -> stringResource(R.string.recipe_time_minutes, minutes)
}

@PreviewLightDark
@Composable
private fun RecipeCardPreview() {
    RecipeBoxTheme {
        RecipeCard(
            recipe = RecipeListItem(0, stringResource(R.string.recipe_preview_title), null, 25, 2, emptyList()),
            onClick = {}
        )
    }
}
