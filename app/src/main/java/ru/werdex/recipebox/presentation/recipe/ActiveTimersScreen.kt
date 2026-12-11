package ru.werdex.recipebox.presentation.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.CookingTimer
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.browseRim
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing

@Composable
internal fun ActiveTimersShortcut(count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp)
            .background(colors.surfaceContainerLow.copy(alpha = 0.74f), RecipeBoxPill)
            .border(1.dp, browseRim(), RecipeBoxPill)
    ) {
        BadgedBox(badge = {
            if (count > 0) {
                Badge(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                    Text(if (count > 99) stringResource(R.string.timers_count_limit) else count.toString())
                }
            }
        }) {
            Icon(painterResource(R.drawable.ic_clock), stringResource(R.string.timers_title))
        }
    }
}

@Composable
internal fun ActiveTimersRoute(model: ActiveTimersViewModel, onOpenStep: (CookingTimer) -> Unit) {
    val state by model.uiState.collectAsStateWithLifecycle()
    when {
        state.loading -> LoadingContent(stringResource(R.string.timers_loading))
        state.loadFailed -> ErrorContent(stringResource(R.string.timers_load_failed), model::reload)
        state.timers.isEmpty() -> Box(
            Modifier.fillMaxSize().navigationBarsPadding().padding(Spacing.extraLarge),
            contentAlignment = Alignment.Center
        ) {
            BrowsePanel(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(Spacing.extraLarge),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_clock), null,
                        Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary
                    )
                    Text(stringResource(R.string.timers_empty_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.timers_empty_message),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(Spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium)
        ) {
            if (state.cancelFailed) {
                item {
                    Text(stringResource(R.string.timers_cancel_failed), color = MaterialTheme.colorScheme.error)
                }
            }
            items(state.timers, key = { "${it.recipeId}:${it.stepNumber}" }) { timer ->
                TimerCard(timer, state.now, timer in state.cancelling, { onOpenStep(timer) }, { model.cancel(timer) })
            }
        }
    }
}

@Composable
private fun TimerCard(
    timer: CookingTimer,
    now: Long,
    cancelling: Boolean,
    onOpen: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val seconds = (timer.remainingMillis(now) + 999) / 1_000
    BrowsePanel(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().background(
                Brush.verticalGradient(listOf(colors.surfaceBright.copy(alpha = 0.38f), colors.surfaceBright.copy(alpha = 0f)))
            ).padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                    Text(
                        timer.recipeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(R.string.timers_step, timer.stepNumber),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(
                    Modifier.background(colors.primaryContainer.copy(alpha = 0.76f), RecipeBoxPill)
                        .border(1.dp, browseRim(), RecipeBoxPill)
                        .padding(horizontal = Spacing.medium, vertical = Spacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall)
                ) {
                    Icon(painterResource(R.drawable.ic_clock), null, Modifier.size(16.dp), tint = colors.onPrimaryContainer)
                    Text(
                        cookingTimerLabel(seconds),
                        color = colors.onPrimaryContainer,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onCancel, enabled = !cancelling, modifier = Modifier.weight(1f, fill = false)) {
                    Text(stringResource(R.string.timers_cancel))
                }
                TextButton(onClick = onOpen, modifier = Modifier.weight(1f, fill = false)) {
                    Text(stringResource(R.string.timers_open_step))
                    Icon(painterResource(R.drawable.ic_forward), null, Modifier.padding(start = Spacing.extraSmall))
                }
            }
        }
    }
}
