package ru.werdex.recipebox.data.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class TimerScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun canScheduleExact(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    fun schedule(recipeId: Int, recipeTitle: String, stepNumber: Int, endTimeMillis: Long) {
        val pendingIntent = createPendingIntent(recipeId, stepNumber, recipeTitle, endTimeMillis)
        if (canScheduleExact()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    endTimeMillis,
                    pendingIntent
                )
                return
            } catch (e: SecurityException) {
                // разрешение отозвали между проверкой и вызовом: ставим неточный
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMillis, pendingIntent)
    }

    fun cancel(recipeId: Int, stepNumber: Int) {
        alarmManager.cancel(createPendingIntent(recipeId, stepNumber, ""))
        TimerNotifier.cancel(context, recipeId, stepNumber)
    }

    private fun createPendingIntent(
        recipeId: Int,
        stepNumber: Int,
        recipeTitle: String,
        endTimeMillis: Long = 0L
    ): PendingIntent {
        val intent = Intent(context, TimerReceiver::class.java).apply {
            putExtra(TimerReceiver.EXTRA_RECIPE_ID, recipeId)
            putExtra(TimerReceiver.EXTRA_STEP_NUMBER, stepNumber)
            putExtra(TimerReceiver.EXTRA_RECIPE_TITLE, recipeTitle)
            putExtra(TimerReceiver.EXTRA_END_TIME, endTimeMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            TimerNotifier.notificationId(recipeId, stepNumber),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
