package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.AppDatabase
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val database = AppDatabase.getInstance(context)

        when (action) {
            NotificationHelper.ACTION_REMINDER -> {
                val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
                val title = intent.getStringExtra(NotificationHelper.EXTRA_TASK_TITLE) ?: "Task Reminder"
                val notes = intent.getStringExtra(NotificationHelper.EXTRA_TASK_NOTES) ?: ""
                val priority = intent.getStringExtra(NotificationHelper.EXTRA_TASK_PRIORITY) ?: "Normal"
                val email = intent.getStringExtra(NotificationHelper.EXTRA_TASK_EMAIL) ?: ""

                if (taskId != -1L) {
                    NotificationHelper.showTaskNotification(
                        context = context,
                        taskId = taskId,
                        title = title,
                        notes = notes,
                        priorityName = priority,
                        emailRecipient = email
                    )

                    // Update email reminder dispatched flag if set
                    if (email.isNotBlank()) {
                        CoroutineScope(Dispatchers.IO).launch {
                            database.taskDao().updateEmailDispatched(taskId, true)
                        }
                    }
                }
            }

            NotificationHelper.ACTION_TASK_COMPLETE -> {
                val taskId = intent.getLongExtra(NotificationHelper.EXTRA_TASK_ID, -1L)
                if (taskId != -1L) {
                    NotificationHelper.dismissNotification(context, taskId)
                    CoroutineScope(Dispatchers.IO).launch {
                        database.taskDao().updateCompletionStatus(
                            id = taskId,
                            isCompleted = true,
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            }

            Intent.ACTION_BOOT_COMPLETED -> {
                // Reschedule active reminders after reboot
                CoroutineScope(Dispatchers.IO).launch {
                    val now = System.currentTimeMillis()
                    val upcoming = database.taskDao().getUpcomingReminders(now)
                    upcoming.forEach { task ->
                        NotificationHelper.scheduleTaskReminder(context, task)
                    }
                }
            }
        }
    }
}
