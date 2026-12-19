package com.jarvis.personalassistant.core.scheduler

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.jarvis.personalassistant.JarvisApplication
import com.jarvis.personalassistant.MainActivity
import com.jarvis.personalassistant.core.database.TaskEntity
import java.util.concurrent.TimeUnit

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: "JARVIS Reminder"
        val notes = inputData.getString(KEY_NOTES).orEmpty()

        ensureChannel(applicationContext)

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openIntent = Intent(applicationContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                taskId.hashCode(),
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText(notes.ifBlank { "Scheduled JARVIS reminder" })
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            try {
                NotificationManagerCompat.from(applicationContext).notify(taskId.hashCode(), notification)
            } catch (_: SecurityException) {
                // Permission revoked after scheduling; do not crash
            }
        }
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "jarvis_reminders"
        const val KEY_TASK_ID = "task_id"
        const val KEY_TITLE = "task_title"
        const val KEY_NOTES = "task_notes"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Reminders & Tasks",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
                val manager = context.getSystemService(NotificationManager::class.java)
                manager?.createNotificationChannel(channel)
            }
        }
    }
}

object ReminderScheduler {
    fun schedule(context: Context, task: TaskEntity) {
        val dueAt = task.dueAt ?: return
        val delayMs = dueAt - System.currentTimeMillis()
        if (delayMs <= 0L) return

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_TASK_ID to task.id,
                    ReminderWorker.KEY_TITLE to task.title,
                    ReminderWorker.KEY_NOTES to task.notes
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueName(task.id),
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context, taskId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(uniqueName(taskId))
    }

    fun scheduleDailyRevision(context: Context) {
        val request = androidx.work.PeriodicWorkRequestBuilder<ReminderWorker>(
            24,
            TimeUnit.HOURS
        )
            .setInitialDelay(2, TimeUnit.HOURS)
            .setInputData(
                workDataOf(
                    ReminderWorker.KEY_TASK_ID to "daily_revision",
                    ReminderWorker.KEY_TITLE to "Daily Study Revision",
                    ReminderWorker.KEY_NOTES to "Open JARVIS Exam Assistant to review syllabus, PYQs, and notes."
                )
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            DAILY_REVISION_WORK,
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelDailyRevision(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(DAILY_REVISION_WORK)
    }

    suspend fun rescheduleAllPending(context: Context) {
        val app = context.applicationContext as? JarvisApplication ?: return
        val pending = app.database.taskDao().getPendingScheduled(System.currentTimeMillis())
        pending.forEach { schedule(context, it) }
    }

    private const val DAILY_REVISION_WORK = "jarvis_daily_revision"
    private fun uniqueName(taskId: String): String = "jarvis_reminder_$taskId"
}
