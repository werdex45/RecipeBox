package ru.werdex.recipebox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.werdex.recipebox.domain.model.CookingNavigationMode
import ru.werdex.recipebox.domain.model.ThemeMode
import ru.werdex.recipebox.data.timer.TimerNotifier
import ru.werdex.recipebox.data.timer.TimerReceiver
import ru.werdex.recipebox.navigation.Cooking
import ru.werdex.recipebox.presentation.AppRoot
import ru.werdex.recipebox.ui.theme.RecipeBoxTheme

class MainActivity : ComponentActivity() {
    private var pendingTimerStep by mutableStateOf<Cooking?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingTimerStep = if (savedInstanceState == null) {
            timerStepFrom(intent)
        } else {
            timerStep(
                savedInstanceState.getInt(TimerReceiver.EXTRA_RECIPE_ID, -1),
                savedInstanceState.getInt(TimerReceiver.EXTRA_STEP_NUMBER, -1)
            )
        }

        enableEdgeToEdge()
        val settings = (application as RecipeBoxApp).container.settingsRepository
        setContent {
            val mode by remember(settings) { settings.observeThemeMode() }
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val cookingNavigation by remember(settings) { settings.observeCookingNavigationMode() }
                .collectAsStateWithLifecycle(initialValue = CookingNavigationMode.BUTTONS_ONLY)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            RecipeBoxTheme(darkTheme = dark) {
                AppRoot(
                    mode, settings::setThemeMode, cookingNavigation, settings::setCookingNavigationMode, pendingTimerStep
                ) { opened ->
                    if (pendingTimerStep == opened) pendingTimerStep = null
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        timerStepFrom(intent)?.let { pendingTimerStep = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pendingTimerStep?.let { step ->
            outState.putInt(TimerReceiver.EXTRA_RECIPE_ID, step.id)
            outState.putInt(TimerReceiver.EXTRA_STEP_NUMBER, step.stepNumber ?: -1)
        }
    }

    private fun timerStepFrom(intent: Intent): Cooking? {
        if (intent.action != TimerNotifier.ACTION_OPEN_STEP) return null
        return timerStep(
            intent.getIntExtra(TimerReceiver.EXTRA_RECIPE_ID, -1),
            intent.getIntExtra(TimerReceiver.EXTRA_STEP_NUMBER, -1)
        )
    }

    private fun timerStep(recipeId: Int, stepNumber: Int): Cooking? =
        if (recipeId > 0 && stepNumber > 0) Cooking(recipeId, stepNumber) else null
}
