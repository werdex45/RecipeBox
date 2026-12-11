package ru.werdex.recipebox.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.ThemeMode

interface SettingsRepository {
    fun observeThemeMode(): Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    fun observeAllergens(): Flow<Set<Allergen>>

    suspend fun setAllergens(allergens: Set<Allergen>)

    fun observeOnboardingDone(): Flow<Boolean>

    suspend fun setOnboardingDone()
}
