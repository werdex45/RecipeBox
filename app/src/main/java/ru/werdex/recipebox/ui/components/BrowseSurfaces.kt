package ru.werdex.recipebox.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.R
import ru.werdex.recipebox.ui.theme.BrowseButtonRim
import ru.werdex.recipebox.ui.theme.BrowseButtonText
import ru.werdex.recipebox.ui.theme.BrowseDarkButton
import ru.werdex.recipebox.ui.theme.BrowseLightButton
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import ru.werdex.recipebox.ui.theme.RecipeBoxPill
import ru.werdex.recipebox.ui.theme.Spacing

private val LocalBrowseBackground = staticCompositionLocalOf { false }

@Composable
internal fun BrowseBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    if (LocalBrowseBackground.current) {
        content()
        return
    }
    val image = if (MaterialTheme.colorScheme.isDark) R.drawable.olive_background_dark
    else R.drawable.olive_background_light
    Box(modifier) {
        Image(
            painter = painterResource(image),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds
        )
        CompositionLocalProvider(LocalBrowseBackground provides true, content = content)
    }
}

@Composable
internal fun BrowseNavigationBar(
    backdrop: DockBackdrop?,
    indicator: @Composable BoxScope.() -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    val dark = MaterialTheme.colorScheme.isDark
    Box(
        modifier = Modifier.navigationBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = Spacing.large, vertical = Spacing.small)
            .shadow(3.dp, RecipeBoxPill, clip = false)
            .frostedDock(backdrop, dark)
            .padding(5.dp)
    ) {
        indicator()
        Row(Modifier.fillMaxWidth().selectableGroup(), content = content)
    }
}

@Composable
internal fun BrowsePanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surfaceContainerLow.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, browseRim())
    ) { content() }
}

@Composable
internal fun browseRim(): Color {
    val colors = MaterialTheme.colorScheme
    return if (colors.isDark) BrowseButtonRim.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.68f)
}

@Composable
internal fun BrowseSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        border = BorderStroke(1.dp, browseRim()),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.surfaceContainerLow.copy(alpha = 0.72f),
            contentColor = colors.onSurface
        ),
        content = content
    )
}

@Composable
internal fun BrowseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val stops = if (colors.isDark) BrowseDarkButton else BrowseLightButton
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp).background(
            if (enabled) Brush.verticalGradient(stops) else Brush.verticalGradient(listOf(colors.surfaceVariant, colors.surfaceVariant)),
            RecipeBoxPill
        ),
        enabled = enabled,
        shape = RecipeBoxPill,
        border = BorderStroke(ButtonDefaults.outlinedButtonBorder(enabled).width, if (enabled) BrowseButtonRim else colors.outlineVariant),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = BrowseButtonText,
            disabledContainerColor = Color.Transparent
        ),
        content = content
    )
}

@Composable
internal fun browseFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.84f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.56f),
    unfocusedBorderColor = if (MaterialTheme.colorScheme.isDark) BrowseButtonRim else Color.White
)

@Composable
internal fun browseChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.64f),
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.84f)
)

private val ColorScheme.isDark: Boolean
    get() = background.luminance() < 0.5f

@PreviewLightDark
@Composable
private fun BrowseSurfacesPreview() {
    RecipeBoxTheme {
        BrowseBackground { BrowseButton(onClick = {}) { Text(stringResource(R.string.pantry_find_recipes)) } }
    }
}
