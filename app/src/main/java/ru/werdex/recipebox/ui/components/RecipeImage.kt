package ru.werdex.recipebox.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import coil3.network.HttpException
import ru.werdex.recipebox.R
import ru.werdex.recipebox.ui.theme.Spacing
import java.net.HttpURLConnection.HTTP_GONE
import java.net.HttpURLConnection.HTTP_NOT_FOUND

private enum class PhotoState { Loading, Loaded, Missing, Failed }

@Composable
internal fun RecipeImage(imageUrl: String?, modifier: Modifier = Modifier, onMissing: (() -> Unit)? = null) {
    val url = imageUrl?.trim()?.takeIf { it.isNotEmpty() }
    var attempt by remember(url) { mutableIntStateOf(0) }
    var photoState by remember(url, attempt) {
        mutableStateOf(if (url == null) PhotoState.Missing else PhotoState.Loading)
    }
    Box(
        modifier = modifier.fillMaxWidth().aspectRatio(16f / 9f)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            key(url, attempt) {
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                    onLoading = { photoState = PhotoState.Loading },
                    onSuccess = { photoState = PhotoState.Loaded },
                    onError = { error ->
                        val code = (error.result.throwable as? HttpException)?.response?.code
                        if (code == HTTP_NOT_FOUND || code == HTTP_GONE) {
                            photoState = PhotoState.Missing
                            onMissing?.invoke()
                        } else {
                            photoState = PhotoState.Failed
                        }
                    }
                )
            }
        }
        when (photoState) {
            PhotoState.Loading -> PhotoPlaceholder(Modifier.matchParentSize())
            PhotoState.Failed, PhotoState.Missing -> {
                Column(
                    Modifier.padding(Spacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)
                ) {
                    val colors = MaterialTheme.colorScheme
                    Icon(painterResource(R.drawable.ic_photo), contentDescription = null, tint = colors.onSurfaceVariant)
                    Text(
                        stringResource(
                            if (photoState == PhotoState.Missing) R.string.recipe_photo_missing
                            else R.string.recipe_photo_failed
                        ),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                        textAlign = TextAlign.Center
                    )
                    if (photoState == PhotoState.Failed) {
                        TextButton(onClick = { attempt++ }) { Text(stringResource(R.string.action_retry)) }
                    }
                }
            }
            PhotoState.Loaded -> Unit
        }
    }
}

@Composable
private fun PhotoPlaceholder(modifier: Modifier) {
    val transition = rememberInfiniteTransition(label = "Photo loading")
    val progress by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1_550, easing = LinearEasing)),
        label = "Photo highlight"
    )
    val colors = MaterialTheme.colorScheme
    val loading = stringResource(R.string.recipe_photo_loading)
    Canvas(modifier.semantics {
        contentDescription = loading
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }) {
        drawRect(colors.surfaceVariant)
        if (size.width > 0f) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(colors.onSurface.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * progress, size.height * 0.48f),
                    radius = size.width * 0.55f
                )
            )
        }
    }
}
