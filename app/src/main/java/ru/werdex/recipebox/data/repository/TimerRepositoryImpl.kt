package ru.werdex.recipebox.data.repository

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.werdex.recipebox.data.timer.TimerNotifier
import ru.werdex.recipebox.data.timer.TimerScheduler
import ru.werdex.recipebox.domain.model.CookingTimer
import ru.werdex.recipebox.domain.repository.TimerRepository

private val Context.timersDataStore by preferencesDataStore(name = "timers")

class TimerRepositoryImpl(
    context: Context
) : TimerRepository {

    private val appContext = context.applicationContext
    private val dataStore = appContext.timersDataStore
    private val scheduler = TimerScheduler(appContext)
    private val writes = Mutex()
    private val gson = Gson()
    private val timersKey = stringPreferencesKey("active_timers")
    private val listType = object : TypeToken<List<CookingTimer>>() {}.type

    override fun observeTimers(): Flow<List<CookingTimer>> {
        return dataStore.data.map { prefs -> read(prefs) }
    }

    override suspend fun start(recipeId: Int, recipeTitle: String, stepNumber: Int, seconds: Int) {
        if (seconds <= 0) return

        writes.withLock {
            withContext(NonCancellable) {
                val now = System.currentTimeMillis()
                val timer = CookingTimer(recipeId, recipeTitle, stepNumber, now + seconds * 1000L)
                dataStore.edit { prefs ->
                    val updated = read(prefs).filterNot { old ->
                        val sameStep = old.recipeId == recipeId && old.stepNumber == stepNumber
                        val longFinished = old.endTimeMillis < now - FINISHED_KEEP_MILLIS
                        sameStep || longFinished
                    } + timer
                    scheduler.schedule(recipeId, recipeTitle, stepNumber, timer.endTimeMillis)
                    prefs[timersKey] = gson.toJson(updated)
                }
                TimerNotifier.cancel(appContext, recipeId, stepNumber)
            }
        }
    }

    override suspend fun cancel(recipeId: Int, stepNumber: Int) {
        writes.withLock {
            withContext(NonCancellable) {
                dataStore.edit { prefs ->
                    val updated = read(prefs).filterNot {
                        it.recipeId == recipeId && it.stepNumber == stepNumber
                    }
                    prefs[timersKey] = gson.toJson(updated)
                }
                scheduler.cancel(recipeId, stepNumber)
            }
        }
    }

    internal suspend fun notifyFinished(recipeId: Int, stepNumber: Int, scheduledEnd: Long) {
        writes.withLock {
            val now = System.currentTimeMillis()
            val timer = observeTimers().first().firstOrNull {
                it.recipeId == recipeId && it.stepNumber == stepNumber &&
                    (scheduledEnd == 0L || it.endTimeMillis == scheduledEnd) && it.endTimeMillis <= now
            } ?: return
            TimerNotifier.show(appContext, timer.recipeId, timer.stepNumber, timer.recipeTitle)
        }
    }

    private fun read(prefs: Preferences): List<CookingTimer> {
        val json = prefs[timersKey] ?: return emptyList()
        return try {
            gson.fromJson<List<CookingTimer>>(json, listType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val FINISHED_KEEP_MILLIS = 60 * 60 * 1000L
    }
}
