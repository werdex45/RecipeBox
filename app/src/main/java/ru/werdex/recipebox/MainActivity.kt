package ru.werdex.recipebox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme
import android.util.Log
import androidx.lifecycle.lifecycleScope
import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.launch
import ru.werdex.recipebox.data.local.AppDatabase
import ru.werdex.recipebox.data.local.RecipeImporter
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.RecipeFilters

class MainActivity : ComponentActivity() {
    private val notificationPermission = { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            try {
                Log.d("RecipeTest", "assets: ${assets.list("")?.toList()}")
                val container = (application as RecipeBoxApp).container
                container.prepareData { Log.d("RecipeTest", "Загружено: $it") }

                val items = container.searchRecipes(
                    RecipeFilters(query = "курица", allergens = setOf(Allergen.GLUTEN), maxCookingTime = 60)
                )
                Log.d("RecipeTest", "Найдено: ${items.size}")
                items.take(3).forEach { Log.d("RecipeTest", "Список: ${it.title}, ${it.cookingTime} мин") }
            } catch (e: Throwable) {
                Log.e("RecipeTest", "ОШИБКА: ${e::class.java.name}: ${e.message}", e)
            }
        }

        enableEdgeToEdge()
        setContent {
            RecipeBoxTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    RecipeBoxTheme {
        Greeting("Android")
    }
}