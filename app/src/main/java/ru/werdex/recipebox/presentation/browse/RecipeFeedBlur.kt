package ru.werdex.recipebox.presentation.browse

import android.graphics.BlendMode as AndroidBlendMode
import android.graphics.LinearGradient
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
internal fun Modifier.progressiveRecipeBlur(height: Dp): Modifier {
    val feed = rememberGraphicsLayer()
    val transition = rememberGraphicsLayer()
    return drawWithCache {
        val bandHeight = height.toPx().coerceAtMost(size.height)
        if (bandHeight <= 0f || size.width <= 0f) return@drawWithCache onDrawWithContent { drawContent() }

        val radius = 18.dp.toPx()
        // Include pixels below the band so the filter can sample across its lower edge.
        val sampleSize = IntSize(ceil(size.width).toInt(), ceil(bandHeight + radius * 3f).toInt())
        val bandSize = Size(size.width, bandHeight)
        val nativeBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        if (nativeBlur) {
            transition.renderEffect = recipeBlurEffect(bandHeight, radius)
        } else {
            transition.compositingStrategy = CompositingStrategy.Offscreen
        }
        val reveal = Brush.verticalGradient(
            0f to Color.Transparent,
            0.5f to Color.Black.copy(alpha = 0.46f),
            1f to Color.Black,
            endY = bandHeight
        )
        onDrawWithContent {
            feed.record { this@onDrawWithContent.drawContent() }
            transition.record(size = sampleSize) {
                drawLayer(feed)
                if (!nativeBlur) {
                    drawRect(reveal, size = bandSize, blendMode = BlendMode.DstIn)
                }
            }
            clipRect(top = bandHeight) { drawLayer(feed) }
            clipRect(bottom = bandHeight) { drawLayer(transition) }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun recipeBlurEffect(height: Float, radius: Float): androidx.compose.ui.graphics.RenderEffect {
    val softStrength = 0.38f
    val stops = FloatArray(21) { it / 20f }
    val sharp = IntArray(stops.size)
    val soft = IntArray(stops.size)
    val strong = IntArray(stops.size)
    for (index in stops.indices) {
        val progress = stops[index]
        val visibility = progress * progress * (3f - 2f * progress)
        val strength = 1f - progress
        val sharpWeight = (1f - strength / softStrength).coerceIn(0f, 1f)
        val strongWeight = ((strength - softStrength) / (1f - softStrength)).coerceIn(0f, 1f)
        val totalAlpha = (255f * visibility).roundToInt()
        val sharpAlpha = (totalAlpha * sharpWeight).roundToInt()
        val strongAlpha = (totalAlpha * strongWeight).roundToInt()
        sharp[index] = sharpAlpha shl 24
        soft[index] = (totalAlpha - sharpAlpha - strongAlpha) shl 24
        strong[index] = strongAlpha shl 24
    }

    fun masked(effect: RenderEffect, colors: IntArray): RenderEffect {
        val gradient = LinearGradient(0f, 0f, 0f, height, colors, stops, Shader.TileMode.CLAMP)
        val mask = RenderEffect.createShaderEffect(gradient)
        return RenderEffect.createBlendModeEffect(effect, mask, AndroidBlendMode.DST_IN)
    }

    val detail = masked(RenderEffect.createOffsetEffect(0f, 0f), sharp)
    val gentle = masked(
        RenderEffect.createBlurEffect(radius * softStrength, radius * softStrength, Shader.TileMode.CLAMP),
        soft
    )
    val diffuse = masked(RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP), strong)
    // Add the weighted Gaussian levels so their combined opacity follows the same fade as the feed.
    return RenderEffect.createBlendModeEffect(
        RenderEffect.createBlendModeEffect(detail, gentle, AndroidBlendMode.PLUS),
        diffuse,
        AndroidBlendMode.PLUS
    ).asComposeRenderEffect()
}
