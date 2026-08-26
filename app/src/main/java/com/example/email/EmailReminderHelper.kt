package com.example.email

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EmailReminderHelper {

    fun generateEmailSubject(task: TaskEntity): String {
        return "⏰ [TaskFlow Reminder] ${task.title} (Priority: ${task.priority.title})"
    }

    fun generateEmailBody(task: TaskEntity, label: TaskLabel?): String {
        val dateFormat = SimpleDateFormat("EEE, MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
        val dueStr = task.dueDate?.let { dateFormat.format(Date(it)) } ?: "No specific deadline"
        val reminderStr = task.reminderTime?.let { dateFormat.format(Date(it)) } ?: "At scheduled time"
        val subtasks = task.parseSubtasks()

        val subtasksText = if (subtasks.isEmpty()) {
            "• None"
        } else {
            subtasks.joinToString("\n") { sub ->
                val box = if (sub.isCompleted) "[✓]" else "[  ]"
                "  $box ${sub.title}"
            }
        }

        return buildString {
            append("=========================================\n")
            append("📋 TASKFLOW PRODUCTIVITY REMINDER\n")
            append("=========================================\n\n")
            append("Task: ${task.title}\n")
            append("Priority: ${task.priority.title}\n")
            if (label != null) {
                append("Label: ${label.name}\n")
            }
            append("Due Date: $dueStr\n")
            append("Reminder Scheduled: $reminderStr\n")
            if (task.notes.isNotBlank()) {
                append("\nNotes & Details:\n${task.notes}\n")
            }
            append("\nSubtasks Progress (${subtasks.count { it.isCompleted }}/${subtasks.size}):\n")
            append(subtasksText)
            append("\n\n-----------------------------------------\n")
            append("Synced via TaskFlow Cloud Engine\n")
            append("Cross-Platform Task Manager (Android / Web / iOS)\n")
            append("=========================================\n")
        }
    }

    fun sendEmailViaApp(
        context: Context,
        task: TaskEntity,
        label: TaskLabel?,
        recipientEmail: String = task.emailRecipient
    ) {
        val subject = generateEmailSubject(task)
        val body = generateEmailBody(task, label)
        val email = recipientEmail.ifBlank { "akshit.saini.dev@gmail.com" }

        val uri = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Send Task Reminder Email"))
            } catch (_: Exception) {
                Toast.makeText(context, "No email client found to send reminder", Toast.LENGTH_SHORT).show()
            }
        }
    }

    suspend fun simulateCloudEmailDispatch(
        task: TaskEntity,
        label: TaskLabel?,
        recipientEmail: String
    ): Result<String> {
        delay(600) // Realistic cloud API dispatch delay
        val email = recipientEmail.ifBlank { "akshit.saini.dev@gmail.com" }
        return if (email.contains("@") && email.contains(".")) {
            Result.success("Email reminder successfully queued and dispatched to $email for '${task.title}'")
        } else {
            Result.failure(IllegalArgumentException("Invalid email recipient address"))
        }
    }
}
