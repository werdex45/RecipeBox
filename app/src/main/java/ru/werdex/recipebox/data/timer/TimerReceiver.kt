package ru.werdex.recipebox.data.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val recipeId = intent.getIntExtra(EXTRA_RECIPE_ID, -1)
        val stepNumber = intent.getIntExtra(EXTRA_STEP_NUMBER, -1)
        val title = intent.getStringExtra(EXTRA_RECIPE_TITLE).orEmpty()
        if (recipeId == -1 || stepNumber == -1) return

        TimerNotifier.show(context, recipeId, stepNumber, title)
    }

    companion object {
        const val EXTRA_RECIPE_ID = "recipe_id"
        const val EXTRA_STEP_NUMBER = "step_number"
        const val EXTRA_RECIPE_TITLE = "recipe_title"
    }
}