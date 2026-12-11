package ru.werdex.recipebox.ui.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ru.werdex.recipebox.ui.theme.BrowseDarkDock
import ru.werdex.recipebox.ui.theme.BrowseLightDock
import kotlin.math.ceil
import kotlin.math.roundToInt

internal class DockBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberDockBackdrop(): DockBackdrop? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { DockBackdrop(layer) }
}

internal fun Modifier.captureDockBackdrop(backdrop: DockBackdrop?): Modifier {
    if (backdrop == null) return this
    return onGloballyPositioned { backdrop.origin = it.positionInRoot() }.drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }
}

@Composable
internal fun Modifier.frostedDock(backdrop: DockBackdrop?, dark: Boolean): Modifier {
    val blurred = if (backdrop != null) rememberGraphicsLayer() else null
    var origin by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { origin = it.positionInRoot() }.drawWithCache {
        val blurRadius = 18.dp.toPx()
        // Sample beyond the visible outline so the glass does not blur against empty pixels.
        val overscan = ceil(blurRadius * 1.5f).toInt()
        val sampleSize = IntSize(
            size.width.roundToInt() + 2 * overscan,
            size.height.roundToInt() + 2 * overscan
        )
        blurred?.renderEffect = BlurEffect(blurRadius, blurRadius, TileMode.Clamp)
        val corners = CornerRadius(size.height / 2f)
        val mask = Path().apply {
            addRoundRect(RoundRect(0f, 0f, size.width, size.height, corners))
        }
        val tint = if (dark) BrowseDarkDock else BrowseLightDock
        val glass = Brush.verticalGradient(
            colors = if (blurred == null) tint.map { it.copy(alpha = 0.94f) } else tint
        )
        val sheen = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.13f else 0.33f),
            0.29f to Color.Transparent,
            0.78f to Color.Transparent,
            1f to Color.White.copy(alpha = if (dark) 0.08f else 0.14f)
        )
        val rim = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (dark) 0.40f else 0.80f),
            0.52f to Color.White.copy(alpha = if (dark) 0.11f else 0.27f),
            1f to Color.White.copy(alpha = if (dark) 0.22f else 0.56f)
        )
        onDrawBehind {
            if (backdrop != null && blurred != null && backdrop.layer.size != IntSize.Zero) {
                val offset = backdrop.origin - origin
                blurred.record(size = sampleSize) {
                    translate(offset.x + overscan, offset.y + overscan) { drawLayer(backdrop.layer) }
                }
                clipPath(mask) {
                    translate(-overscan.toFloat(), -overscan.toFloat()) { drawLayer(blurred) }
                }
            }
            drawRoundRect(glass, cornerRadius = corners)
            drawRoundRect(sheen, cornerRadius = corners)
            drawRoundRect(rim, cornerRadius = corners, style = Stroke(1.dp.toPx()))
        }
    }
}
