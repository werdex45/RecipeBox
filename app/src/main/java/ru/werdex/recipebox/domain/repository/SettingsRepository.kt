package ru.werdex.recipebox.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.werdex.recipebox.domain.model.Allergen

interface SettingsRepository {

    fun observeAllergens(): Flow<Set<Allergen>>

    suspend fun setAllergens(allergens: Set<Allergen>)

    fun observeOnboardingDone(): Flow<Boolean>

    suspend fun setOnboardingDone()
}