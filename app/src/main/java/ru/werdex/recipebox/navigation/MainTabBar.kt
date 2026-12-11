package ru.werdex.recipebox.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import ru.werdex.recipebox.ui.components.BrowseNavigationBar
import ru.werdex.recipebox.ui.components.DockBackdrop
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing

private const val TRANSITION_MS = 500
private const val GLASS_READY = 0.20f
private const val SLIDE_START = 0.11f
private const val SLIDE_END = 0.82f
private const val SWITCH_SCREEN = 0.50f

private data class Indicator(val position: Float, val glass: Float = 0f)

@Composable
internal fun MainTabBar(selected: MainTab, backdrop: DockBackdrop?, onSelect: (MainTab) -> MainTab?) {
    var requested by remember { mutableStateOf<MainTab?>(null) }
    var expectedSelection by remember { mutableStateOf(selected) }
    var indicator by remember { mutableStateOf(Indicator(selected.ordinal.toFloat())) }
    val currentSelection by rememberUpdatedState(selected)
    val selectTab by rememberUpdatedState(onSelect)

    LaunchedEffect(selected) {
        // Back and navigation from inside a screen also change the selected tab.
        if (selected != expectedSelection) {
            requested = null
            indicator = Indicator(selected.ordinal.toFloat())
            expectedSelection = selected
        }
    }
    LaunchedEffect(requested) {
        val target = requested ?: return@LaunchedEffect
        val start = indicator
        val destination = target.ordinal.toFloat()
        var navigated = false
        var confirmed = currentSelection
        animate(0f, 1f, animationSpec = tween(TRANSITION_MS, easing = LinearEasing)) { progress, _ ->
            if (requested != target) return@animate

            val slide = easedProgress(progress, SLIDE_START, SLIDE_END)
            val glass = if (progress < GLASS_READY) {
                lerp(start.glass, 1f, easedProgress(progress, 0f, GLASS_READY))
            } else {
                1f - easedProgress(progress, SLIDE_END, 1f)
            }
            indicator = Indicator(lerp(start.position, destination, slide), glass)
            if (progress >= SWITCH_SCREEN && !navigated) {
                navigated = true
                confirmed = selectTab(target) ?: currentSelection
                expectedSelection = confirmed
            }
        }
        if (requested == target) {
            indicator = Indicator(confirmed.ordinal.toFloat())
            requested = null
        }
    }

    val colors = MaterialTheme.colorScheme
    BrowseNavigationBar(backdrop, indicator = {
        GlassTabIndicator(Modifier.matchParentSize(), colors.onSurface, colors.background.luminance() < 0.5f) {
            indicator
        }
    }) {
        MainTab.entries.forEach { tab ->
            val active = tab == selected
            val tint by animateColorAsState(
                targetValue = if (active) colors.primary else colors.onSurface,
                animationSpec = tween(150),
                label = "Tab label"
            )
            Column(
                modifier = Modifier.weight(1f).heightIn(min = 54.dp)
                    .clip(RecipeBoxPill)
                    .selectable(
                        selected = active,
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                        onClick = { if (tab != selected || requested != null) requested = tab }
                    )
                    .padding(vertical = Spacing.extraSmall, horizontal = Spacing.extraSmall),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall, Alignment.CenterVertically)
            ) {
                Icon(painterResource(tab.icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(tab.title),
                    color = tint,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun easedProgress(progress: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((progress - start) / (end - start)).coerceIn(0f, 1f))

@Composable
private fun GlassTabIndicator(
    modifier: Modifier,
    tint: Color,
    dark: Boolean,
    frame: () -> Indicator
) {
    Canvas(modifier) {
        val (position, glass) = frame()
        val tabWidth = size.width / MainTab.entries.size
        val index = if (layoutDirection == LayoutDirection.Ltr) position
        else MainTab.entries.lastIndex - position
        val width = tabWidth * lerp(0.98f, 1.19f, glass)
        val height = size.height * lerp(1f, 1.14f, glass)
        val topLeft = Offset((index + 0.5f) * tabWidth - width / 2f, (size.height - height) / 2f)
        val bounds = Size(width, height)
        val corners = CornerRadius(height / 2f)
        val top = topLeft.y
        val bottom = top + height
        drawRoundRect(
            color = tint.copy(alpha = lerp(0.16f, 0.018f, glass)),
            topLeft = topLeft,
            size = bounds,
            cornerRadius = corners
        )
        if (glass > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = 0.24f * glass),
                    0.24f to Color.White.copy(alpha = 0.055f * glass),
                    0.72f to Color.Transparent,
                    1f to Color.White.copy(alpha = 0.13f * glass),
                    startY = top,
                    endY = bottom
                ),
                topLeft = topLeft,
                size = bounds,
                cornerRadius = corners
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0f to Color.White.copy(alpha = (if (dark) 0.66f else 0.94f) * glass),
                    0.48f to tint.copy(alpha = 0.22f * glass),
                    0.8f to tint.copy(alpha = 0.29f * glass),
                    1f to Color.White.copy(alpha = 0.58f * glass),
                    startY = top,
                    endY = bottom
                ),
                topLeft = topLeft,
                size = bounds,
                cornerRadius = corners,
                style = Stroke(1.25.dp.toPx())
            )
        }
    }
}
