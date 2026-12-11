package ru.werdex.recipebox.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import ru.werdex.recipebox.domain.model.Allergen
import ru.werdex.recipebox.domain.model.CookingNavigationMode
import ru.werdex.recipebox.domain.model.ThemeMode
import ru.werdex.recipebox.domain.repository.SettingsRepository
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class DataStoreSettingsRepository(
    context: Context
) : SettingsRepository {

    private val dataStore = context.applicationContext.settingsDataStore

    private val allergensKey = stringSetPreferencesKey("allergens")
    private val onboardingKey = booleanPreferencesKey("onboarding_done")
    private val themeKey = stringPreferencesKey("theme_mode")

    override fun observeThemeMode(): Flow<ThemeMode> =
        dataStore.data.catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }.map { prefs ->
            ThemeMode.entries.firstOrNull { it.name == prefs[themeKey] } ?: ThemeMode.SYSTEM
        }.distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[themeKey] = mode.name }
    }

    private val cookingNavigationKey = stringPreferencesKey("cooking_navigation_mode")

    override fun observeCookingNavigationMode(): Flow<CookingNavigationMode> =
        dataStore.data.catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }.map { prefs ->
            CookingNavigationMode.entries.firstOrNull { it.name == prefs[cookingNavigationKey] }
                ?: CookingNavigationMode.BUTTONS_ONLY
        }.distinctUntilChanged()

    override suspend fun setCookingNavigationMode(mode: CookingNavigationMode) {
        dataStore.edit { it[cookingNavigationKey] = mode.name }
    }

    override fun observeAllergens(): Flow<Set<Allergen>> {
        return dataStore.data.map { prefs ->
            prefs[allergensKey].orEmpty()
                .mapNotNull { name -> Allergen.entries.firstOrNull { it.name == name } }
                .toSet()
        }.distinctUntilChanged()
    }

    override suspend fun setAllergens(allergens: Set<Allergen>) {
        dataStore.edit { prefs ->
            prefs[allergensKey] = allergens.map { it.name }.toSet()
        }
    }

    override fun observeOnboardingDone(): Flow<Boolean> {
        return dataStore.data.map { prefs -> prefs[onboardingKey] ?: false }
    }

    override suspend fun setOnboardingDone() {
        dataStore.edit { prefs -> prefs[onboardingKey] = true }
    }
}
