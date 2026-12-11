package ru.werdex.recipebox.domain.usecase

import kotlinx.coroutines.flow.first
import ru.werdex.recipebox.domain.model.PantryMatch
import ru.werdex.recipebox.domain.model.RecipeFilters
import ru.werdex.recipebox.domain.repository.PantryRepository
import ru.werdex.recipebox.domain.repository.RecipeRepository
import ru.werdex.recipebox.domain.repository.SettingsRepository

class FindRecipesByPantryUseCase(
    private val recipeRepository: RecipeRepository,
    private val pantryRepository: PantryRepository,
    private val settings: SettingsRepository
) {

    suspend operator fun invoke(filters: RecipeFilters): List<PantryMatch> {
        val names = pantryRepository.observeItems().first().map { it.name }
        if (names.isEmpty()) return emptyList()
        val allergens = settings.observeAllergens().first()
        return recipeRepository.searchByPantry(names, filters.copy(allergens = filters.allergens + allergens))
    }
}
