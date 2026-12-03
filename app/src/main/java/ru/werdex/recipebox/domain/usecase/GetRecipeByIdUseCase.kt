package ru.werdex.recipebox.domain.usecase

import ru.werdex.recipebox.domain.model.Recipe
import ru.werdex.recipebox.domain.repository.RecipeRepository

class GetRecipeByIdUseCase(
    private val repository: RecipeRepository
) {

    suspend operator fun invoke(id: Int): Recipe? {
        return repository.getRecipeById(id)
    }
}