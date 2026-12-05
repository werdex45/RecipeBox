package ru.werdex.recipebox.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.werdex.recipebox.domain.model.CookingTimer

interface TimerRepository {

    fun observeTimers(): Flow<List<CookingTimer>>

    suspend fun start(recipeId: Int, recipeTitle: String, stepNumber: Int, seconds: Int)

    suspend fun cancel(recipeId: Int, stepNumber: Int)
}