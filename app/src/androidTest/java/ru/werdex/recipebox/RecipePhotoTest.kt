package ru.werdex.recipebox

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import coil3.asImage
import coil3.intercept.Interceptor
import coil3.request.ErrorResult
import coil3.request.ImageResult
import coil3.request.SuccessResult
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.werdex.recipebox.domain.model.RecipeListItem
import ru.werdex.recipebox.ui.components.RecipeCard
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import java.net.SocketTimeoutException
import java.util.concurrent.atomic.AtomicInteger

@OptIn(DelicateCoilApi::class)
class RecipePhotoTest {
    @get:Rule val compose = createComposeRule()

    @After
    fun resetImageLoader() {
        SingletonImageLoader.reset()
    }

    @Test
    fun aTemporaryFailureKeepsThePhotoSlotAndCanBeRetried() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val firstResponse = CompletableDeferred<Unit>()
        val retryResponse = CompletableDeferred<Unit>()
        val attempts = AtomicInteger()
        val imageLoader = ImageLoader.Builder(context).components {
            add(object : Interceptor {
                override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
                    if (attempts.incrementAndGet() == 1) {
                        firstResponse.await()
                        return ErrorResult(null, chain.request, SocketTimeoutException())
                    }
                    retryResponse.await()
                    val photo = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888).asImage(shareable = true)
                    return SuccessResult(photo, chain.request)
                }
            })
        }.build()
        SingletonImageLoader.setUnsafe(imageLoader)
        val title = "Photo retry fixture"
        val loading = context.getString(R.string.recipe_photo_loading)
        val retry = context.getString(R.string.action_retry)

        compose.setContent {
            RecipeBoxTheme {
                RecipeCard(RecipeListItem(1, title, "https://example.invalid/recipe.jpg", 30, 2, emptyList()))
            }
        }
        compose.onNodeWithContentDescription(loading).assertExists()
        val titleTop = compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot.top

        firstResponse.complete(Unit)
        compose.waitUntil(5_000) { compose.onAllNodesWithText(retry).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(titleTop, compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot.top, 0f)

        compose.onNodeWithText(retry).performClick()
        compose.onNodeWithContentDescription(loading).assertExists()
        retryResponse.complete(Unit)
        compose.waitUntil(5_000) {
            attempts.get() == 2 && compose.onAllNodesWithContentDescription(loading).fetchSemanticsNodes().isEmpty()
        }
        assertEquals(titleTop, compose.onNodeWithText(title).fetchSemanticsNode().boundsInRoot.top, 0f)
    }
}
