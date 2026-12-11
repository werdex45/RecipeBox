package ru.werdex.recipebox.presentation.recipe

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.werdex.recipebox.R
import ru.werdex.recipebox.domain.model.CookingTimer
import ru.werdex.recipebox.domain.model.CookingNavigationMode
import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.ui.components.BrowseBackground
import ru.werdex.recipebox.ui.components.BrowsePanel
import ru.werdex.recipebox.ui.components.BrowseSecondaryButton
import ru.werdex.recipebox.ui.components.EmptyContent
import ru.werdex.recipebox.ui.components.ErrorContent
import ru.werdex.recipebox.ui.components.LoadingContent
import ru.werdex.recipebox.ui.components.RecipeFlowButton
import ru.werdex.recipebox.ui.theme.Spacing
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun CookingRoute(
    model: RecipeDetailsViewModel,
    initialStepNumber: Int?,
    navigationMode: CookingNavigationMode,
    onFinish: () -> Unit
) {
    val state by model.uiState.collectAsStateWithLifecycle()
    BrowseBackground {
        when (val current = state) {
            RecipeDetailsUiState.Loading -> LoadingContent(stringResource(R.string.recipe_details_loading))
            RecipeDetailsUiState.Failed -> ErrorContent(stringResource(R.string.recipe_details_error), model::reload)
            RecipeDetailsUiState.Missing -> EmptyContent(
                stringResource(R.string.recipe_details_missing),
                stringResource(R.string.recipe_details_missing_message),
                stringResource(R.string.action_back),
                onFinish
            )
            is RecipeDetailsUiState.Ready -> if (current.recipe.steps.isEmpty()) {
                EmptyContent(
                    stringResource(R.string.cooking_no_steps),
                    current.recipe.title,
                    stringResource(R.string.action_back),
                    onFinish
                )
            } else {
                val timers by model.timers.collectAsStateWithLifecycle(initialValue = emptyList())
                val updating by model.updatingTimer.collectAsStateWithLifecycle()
                val timerError by model.timerError.collectAsStateWithLifecycle()
                CookingSteps(current.recipe, initialStepNumber, navigationMode, timers, updating, timerError, model::updateTimer, onFinish)
            }
        }
    }
}

@Composable
private fun CookingSteps(
    recipe: Recipe,
    initialStepNumber: Int?,
    navigationMode: CookingNavigationMode,
    timers: List<CookingTimer>,
    updating: Boolean,
    timerError: Boolean,
    onUpdateTimer: (Int, Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val pager = key(recipe.id, initialStepNumber) {
        rememberPagerState(
            initialPage = recipe.steps.indexOfFirst { it.number == initialStepNumber }.coerceAtLeast(0),
            pageCount = { recipe.steps.size }
        )
    }
    val index = pager.settledPage
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val moveStep by rememberUpdatedState<(Int) -> Unit> { direction ->
        val next = (pager.settledPage + direction).coerceIn(recipe.steps.indices)
        if (next != pager.settledPage) {
            scope.launch { pager.scrollToPage(next) }
        }
    }
    val stepGestures = when (navigationMode) {
        CookingNavigationMode.BUTTONS_ONLY, CookingNavigationMode.SWIPE -> Modifier
        CookingNavigationMode.EDGE_TAPS -> Modifier.pointerInput(navigationMode) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val edgeWidth = minOf(72.dp.toPx(), size.width * 0.20f)
                val direction = when {
                    down.position.x < edgeWidth -> -1
                    down.position.x >= size.width - edgeWidth -> 1
                    else -> return@awaitEachGesture
                }
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.singleOrNull() ?: break
                    if (change.isConsumed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                        break
                    }
                    if (!change.pressed) {
                        change.consume()
                        moveStep(direction)
                        break
                    }
                }
            }
        }
    }

    Column(
        Modifier.fillMaxSize().then(stepGestures).padding(horizontal = Spacing.extraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.small)
    ) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth().weight(1f),
            userScrollEnabled = navigationMode == CookingNavigationMode.SWIPE
        ) { displayedIndex ->
            val step = recipe.steps[displayedIndex]
            val timer = timers.firstOrNull { it.recipeId == recipe.id && it.stepNumber == step.number }
            val scroll = rememberScrollState()
            val current = displayedIndex == index
            LaunchedEffect(current) { if (!current) scroll.scrollTo(0) }
            Column(
                Modifier.fillMaxSize().verticalScroll(scroll, enabled = current).padding(vertical = Spacing.large),
                verticalArrangement = Arrangement.spacedBy(Spacing.extraLarge)
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
                    val colors = MaterialTheme.colorScheme
                    repeat(recipe.steps.size) { segment ->
                        val color = when {
                            segment < displayedIndex -> colors.primary.copy(alpha = 0.58f)
                            segment == displayedIndex -> colors.primary
                            else -> colors.surfaceContainerHigh
                        }
                        Box(Modifier.weight(1f).height(5.dp).clip(RecipeBoxPill).background(color))
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    Text(
                        stringResource(R.string.cooking_progress, displayedIndex + 1, recipe.steps.size),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(recipe.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BrowsePanel(Modifier.fillMaxWidth()) {
                    Text(step.description, Modifier.padding(Spacing.extraLarge), style = MaterialTheme.typography.bodyLarge)
                }
                val duration = step.timerSeconds
                if (duration != null && duration > 0) {
                    key(step.number) {
                        StepTimer(duration, timer, updating || !current, timerError) { cancel ->
                            onUpdateTimer(step.number, cancel)
                            if (!cancel && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                                PackageManager.PERMISSION_GRANTED
                            ) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(bottom = Spacing.small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.End)
        ) {
            if (index > 0) {
                BrowseSecondaryButton(onClick = { moveStep(-1) }) { Text(stringResource(R.string.action_back)) }
            }
            val lastStep = index == recipe.steps.lastIndex
            RecipeFlowButton(
                onClick = { if (lastStep) onFinish() else moveStep(1) },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(if (lastStep) R.string.cooking_finish else R.string.cooking_next))
            }
        }
    }
}

@Composable
private fun StepTimer(
    duration: Int,
    timer: CookingTimer?,
    updating: Boolean,
    error: Boolean,
    onUpdate: (Boolean) -> Unit
) {
    val remaining by produceState(timer?.remainingMillis(System.currentTimeMillis()), timer) {
        while (timer != null) {
            val millis = timer.remainingMillis(System.currentTimeMillis())
            value = millis
            if (millis == 0L) break
            delay(((millis % 1_000L).takeIf { it > 0L } ?: 1_000L).milliseconds)
        }
        if (timer == null) value = null
    }
    val millis = if (timer == null) null else remaining
    val running = millis != null && millis > 0
    val seconds = millis?.let { (it + 999) / 1_000 } ?: duration.toLong()
    BrowsePanel(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.extraSmall)
            ) {
                Icon(painterResource(R.drawable.ic_clock), contentDescription = null)
                Text(stringResource(R.string.cooking_timer), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                cookingTimerLabel(seconds),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold
            )
            if (millis == 0L) Text(stringResource(R.string.cooking_timer_done))
            if (error) Text(stringResource(R.string.cooking_timer_error), color = MaterialTheme.colorScheme.error)
            RecipeFlowButton(onClick = { onUpdate(running) }, modifier = Modifier.fillMaxWidth(), enabled = !updating) {
                Text(stringResource(if (running) R.string.cooking_timer_cancel else R.string.cooking_timer_start))
            }
        }
    }
}

@Composable
internal fun cookingTimerLabel(seconds: Long): String =
    if (seconds >= 3_600) {
        stringResource(R.string.cooking_timer_display_hours, seconds / 3_600, seconds / 60 % 60, seconds % 60)
    } else {
        stringResource(R.string.cooking_timer_display, seconds / 60, seconds % 60)
    }
