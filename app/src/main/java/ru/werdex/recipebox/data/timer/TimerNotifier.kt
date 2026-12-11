package ru.werdex.recipebox.data.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ru.werdex.recipebox.MainActivity
import ru.werdex.recipebox.R

object TimerNotifier {

    private const val CHANNEL_ID = "cooking_timers"
    internal const val ACTION_OPEN_STEP = "ru.werdex.recipebox.OPEN_TIMER_STEP"

    fun notificationId(recipeId: Int, stepNumber: Int): Int {
        return "$recipeId:$stepNumber".hashCode()
    }

    fun show(context: Context, recipeId: Int, stepNumber: Int, recipeTitle: String) {
        createChannel(context)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        if (!canNotify) return

        val openStep = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_STEP
            data = Uri.Builder().scheme("recipebox").authority("timer")
                .appendPath(recipeId.toString()).appendPath(stepNumber.toString()).build()
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(TimerReceiver.EXTRA_RECIPE_ID, recipeId)
            putExtra(TimerReceiver.EXTRA_STEP_NUMBER, stepNumber)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            openStep,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.timer_notification_title))
            .setContentText(context.getString(R.string.timer_notification_message, recipeTitle, stepNumber))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context)
            .notify(notificationId(recipeId, stepNumber), notification)
    }

    fun cancel(context: Context, recipeId: Int, stepNumber: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId(recipeId, stepNumber))
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.timer_notification_channel),
            NotificationManager.IMPORTANCE_HIGH
        )
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}
