package ru.werdex.recipebox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.ui.theme.BrowseDarkButton
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing

private val lightActionTop = Color(0xD4F7FCEF)
private val lightActionBase = Color(0xC5A9C299)

@Composable
internal fun GlassActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    if (colors.background.luminance() < 0.5f) {
        BrowseButton(onClick, modifier, enabled, content)
        return
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RecipeBoxPill,
        color = Color.Transparent,
        contentColor = colors.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .glassFinish(lightActionTop, lightActionBase, dark = false, enabled = enabled)
                .padding(horizontal = Spacing.large, vertical = Spacing.small),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(MaterialTheme.typography.labelLarge) { content() }
        }
    }
}

@Composable
internal fun RecipeFlowButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val opacity = if (enabled) 1f else 0.55f
    val fill = if (dark) {
        Brush.verticalGradient(BrowseDarkButton.map { it.copy(alpha = 0.86f * opacity) })
    } else {
        glassFill(lightActionTop, lightActionBase, opacity)
    }
    val rim = if (dark) browseRim() else Color.White.copy(alpha = 0.42f)
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).background(fill, RecipeBoxPill),
        enabled = enabled,
        shape = RecipeBoxPill,
        border = BorderStroke(1.dp, rim.copy(alpha = rim.alpha * opacity)),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = colors.onSurface,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = colors.onSurface.copy(alpha = 0.38f)
        ),
        contentPadding = PaddingValues(horizontal = Spacing.large, vertical = Spacing.small),
        content = content
    )
}

@Composable
internal fun GlassFilterChip(
    selected: Boolean,
    enabled: Boolean = true,
    lightSelection: Boolean = false,
    onClick: () -> Unit,
    leadingIcon: @Composable () -> Unit,
    label: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val (top, base) = when {
        selected && dark -> Color(0xF0BCD3A9) to Color(0xF892AD82)
        selected && lightSelection -> Color(0xF0E6F1D9) to Color(0xF5AFCB96)
        selected -> Color(0xF0527049) to Color(0xFF344F30)
        dark -> Color(0xA34E6550) to Color(0xD82C4131)
        else -> Color(0xD4FFFFF6) to Color(0xD0CFDDC0)
    }
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        shape = RecipeBoxPill,
        color = Color.Transparent,
        contentColor = (when {
            !selected -> colors.onSurface
            dark || lightSelection -> Color(0xFF152319)
            else -> Color.White
        }).copy(alpha = if (enabled) 1f else 0.38f)
    ) {
        Row(
            Modifier.heightIn(min = 34.dp)
                .glassFinish(top, base, dark, enabled)
                .padding(horizontal = Spacing.medium, vertical = Spacing.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leadingIcon()
            ProvideTextStyle(MaterialTheme.typography.labelLarge, content = label)
        }
    }
}

private fun Modifier.glassFinish(
    top: Color, base: Color, dark: Boolean, enabled: Boolean
): Modifier = drawWithCache {
    val opacity = if (enabled) 1f else 0.55f
    val fill = glassFill(top, base, opacity)
    val edge = Brush.verticalGradient(
        0f to Color.White.copy(alpha = (if (dark) 0.40f else 0.88f) * opacity),
        0.6f to Color.White.copy(alpha = (if (dark) 0.16f else 0.38f) * opacity),
        1f to Color(0xFF648058).copy(alpha = 0.44f * opacity)
    )
    val strokeWidth = 1.dp.toPx()
    onDrawBehind {
        drawRoundRect(fill, cornerRadius = CornerRadius(size.height / 2f))
        drawRoundRect(
            edge,
            topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius((size.height - strokeWidth) / 2),
            style = Stroke(strokeWidth)
        )
    }
}

private fun glassFill(top: Color, base: Color, opacity: Float): Brush {
    val mid = lerp(top, base, 0.67f)
    return Brush.verticalGradient(
        0f to top.copy(alpha = top.alpha * opacity),
        0.56f to mid.copy(alpha = mid.alpha * opacity),
        1f to base.copy(alpha = base.alpha * opacity)
    )
}
