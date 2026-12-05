package ru.werdex.recipebox.di

import android.content.Context
import ru.werdex.recipebox.data.local.AppDatabase
import ru.werdex.recipebox.data.local.RecipeImporter
import ru.werdex.recipebox.data.repository.DataStoreSettingsRepository
import ru.werdex.recipebox.data.repository.RecipeRepositoryImpl
import ru.werdex.recipebox.data.repository.TimerRepositoryImpl
import ru.werdex.recipebox.domain.repository.RecipeRepository
import ru.werdex.recipebox.domain.repository.SettingsRepository
import ru.werdex.recipebox.domain.repository.TimerRepository
import ru.werdex.recipebox.domain.usecase.GetRecipeByIdUseCase
import ru.werdex.recipebox.domain.usecase.ScaleRecipeUseCase
import ru.werdex.recipebox.domain.usecase.SearchRecipesUseCase
import ru.werdex.recipebox.data.repository.FavoritesRepositoryImpl
import ru.werdex.recipebox.domain.repository.FavoritesRepository
import ru.werdex.recipebox.data.repository.PantryRepositoryImpl
import ru.werdex.recipebox.domain.repository.PantryRepository
import ru.werdex.recipebox.domain.usecase.FindRecipesByPantryUseCase
class AppContainer(private val context: Context) {

    private val database: AppDatabase = AppDatabase.create(context)
    private val recipeImporter = RecipeImporter(context, database.recipeDao())

    private val recipeRepository: RecipeRepository = RecipeRepositoryImpl(database.recipeDao())

    val settingsRepository: SettingsRepository = DataStoreSettingsRepository(context)
    val timerRepository: TimerRepository = TimerRepositoryImpl(context)
    val favoritesRepository: FavoritesRepository = FavoritesRepositoryImpl(database.favoriteDao())
    val pantryRepository: PantryRepository = PantryRepositoryImpl(database.pantryDao())

    val searchRecipes = SearchRecipesUseCase(recipeRepository, settingsRepository)
    val findByPantry = FindRecipesByPantryUseCase(recipeRepository, pantryRepository, settingsRepository)
    val getRecipeById = GetRecipeByIdUseCase(recipeRepository)
    val scaleRecipe = ScaleRecipeUseCase()

    suspend fun prepareData(onProgress: (Int) -> Unit = {}) {
        recipeImporter.importIfNeeded(onProgress)
    }
}