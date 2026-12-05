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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
class MainActivity : ComponentActivity() {
    private val notificationPermission = { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch {
            try {
                val container = (application as RecipeBoxApp).container
                container.prepareData { Log.d("RecipeTest", "Загружено: $it") }
                val pantry = container.pantryRepository

                pantry.clear()
                listOf("картошка", "помидор", "говядина", "лук репчатый", "сметана")
                    .forEach { pantry.add(it) }

                val first = System.currentTimeMillis()
                container.findByPantry()
                Log.d("RecipeTest", "Первый вызов: ${System.currentTimeMillis() - first} мс")

                val start = System.currentTimeMillis()
                val result = container.findByPantry()
                Log.d(
                    "RecipeTest",
                    "Второй вызов: ${System.currentTimeMillis() - start} мс, найдено ${result.size}"
                )

                result.take(5).forEach {
                    Log.d(
                        "RecipeTest",
                        "${it.recipe.title}: совпало ${it.matchedCount}, не хватает ${it.missing}"
                    )
                }

                pantry.clear()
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