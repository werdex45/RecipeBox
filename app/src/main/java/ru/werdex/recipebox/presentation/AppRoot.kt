package ru.werdex.recipebox.presentation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme

@Composable
fun AppRoot() {
    Surface(modifier = Modifier.fillMaxSize()) {}
}

@PreviewLightDark
@Composable
private fun AppRootPreview() {
    RecipeBoxTheme {
        AppRoot()
    }
}
