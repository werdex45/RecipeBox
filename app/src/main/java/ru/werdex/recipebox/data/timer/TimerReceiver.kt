package ru.werdex.recipebox.data.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ru.werdex.recipebox.RecipeBoxApp

class TimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val recipeId = intent.getIntExtra(EXTRA_RECIPE_ID, -1)
        val stepNumber = intent.getIntExtra(EXTRA_STEP_NUMBER, -1)
        if (recipeId == -1 || stepNumber == -1) return

        val endTime = intent.getLongExtra(EXTRA_END_TIME, 0L)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                (context.applicationContext as RecipeBoxApp).container.notifyFinishedTimer(recipeId, stepNumber, endTime)
            } catch (error: java.io.IOException) {
                android.util.Log.w("RecipeBoxTimer", "Could not load the finished timer", error)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val EXTRA_RECIPE_ID = "recipe_id"
        const val EXTRA_STEP_NUMBER = "step_number"
        const val EXTRA_RECIPE_TITLE = "recipe_title"
        const val EXTRA_END_TIME = "end_time"
    }
}
