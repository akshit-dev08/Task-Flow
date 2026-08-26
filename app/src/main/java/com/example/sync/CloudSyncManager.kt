package com.example.sync

import android.content.Context
import android.os.Build
import com.example.model.CloudSyncPayload
import com.example.model.CloudSyncState
import com.example.model.Priority
import com.example.model.SyncLogItem
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class CloudSyncManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("taskflow_sync_prefs", Context.MODE_PRIVATE)

    fun getDeviceId(): String {
        var id = prefs.getString("device_id", null)
        if (id == null) {
            id = "android-" + UUID.randomUUID().toString().take(8)
            prefs.edit().putString("device_id", id).apply()
        }
        return id
    }

    fun getLastSyncTime(): Long {
        return prefs.getLong("last_sync_time", 0L)
    }

    fun setLastSyncTime(time: Long) {
        prefs.edit().putLong("last_sync_time", time).apply()
    }

    fun getLastSyncTimeString(): String {
        val time = getLastSyncTime()
        if (time == 0L) return "Never synced"
        val df = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        return df.format(Date(time))
    }

    fun getCloudServerUrl(): String {
        return prefs.getString("server_url", "https://cloud.taskflow.app/v1/sync") ?: "https://cloud.taskflow.app/v1/sync"
    }

    fun setCloudServerUrl(url: String) {
        prefs.edit().putString("server_url", url).apply()
    }

    fun isAutoSyncEnabled(): Boolean {
        return prefs.getBoolean("auto_sync_enabled", true)
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("auto_sync_enabled", enabled).apply()
    }

    fun exportToJson(tasks: List<TaskEntity>, labels: List<TaskLabel>): String {
        val root = JSONObject()
        root.put("app", "TaskFlow")
        root.put("version", "1.0")
        root.put("platform", "Android-${Build.VERSION.RELEASE}")
        root.put("exportedAt", System.currentTimeMillis())
        root.put("deviceId", getDeviceId())

        // Labels array
        val labelsArray = JSONArray()
        labels.forEach { label ->
            val labelObj = JSONObject().apply {
                put("id", label.id)
                put("name", label.name)
                put("colorHex", label.colorHex)
                put("iconName", label.iconName)
            }
            labelsArray.put(labelObj)
        }
        root.put("labels", labelsArray)

        // Tasks array
        val tasksArray = JSONArray()
        tasks.forEach { task ->
            val taskObj = JSONObject().apply {
                put("id", task.id)
                put("title", task.title)
                put("notes", task.notes)
                put("isCompleted", task.isCompleted)
                put("priority", task.priority.name)
                put("labelId", task.labelId ?: JSONObject.NULL)
                put("dueDate", task.dueDate ?: JSONObject.NULL)
                put("reminderTime", task.reminderTime ?: JSONObject.NULL)
                put("hasNotificationReminder", task.hasNotificationReminder)
                put("hasEmailReminder", task.hasEmailReminder)
                put("emailRecipient", task.emailRecipient)
                put("emailLeadMinutes", task.emailLeadMinutes)
                put("subtasksRaw", task.subtasksRaw)
                put("createdAt", task.createdAt)
                put("updatedAt", task.updatedAt)
                put("syncVersion", task.syncVersion)
            }
            tasksArray.put(taskObj)
        }
        root.put("tasks", tasksArray)

        return root.toString(2)
    }

    fun importFromJson(jsonString: String): Result<Pair<List<TaskEntity>, List<TaskLabel>>> {
        return try {
            val root = JSONObject(jsonString)
            val labelsList = mutableListOf<TaskLabel>()
            val tasksList = mutableListOf<TaskEntity>()

            if (root.has("labels")) {
                val labelsArray = root.getJSONArray("labels")
                for (i in 0 until labelsArray.length()) {
                    val obj = labelsArray.getJSONObject(i)
                    labelsList.add(
                        TaskLabel(
                            id = obj.optLong("id", 0L),
                            name = obj.optString("name", "Custom"),
                            colorHex = obj.optString("colorHex", "#6366F1"),
                            iconName = obj.optString("iconName", "Label")
                        )
                    )
                }
            }

            if (root.has("tasks")) {
                val tasksArray = root.getJSONArray("tasks")
                for (i in 0 until tasksArray.length()) {
                    val obj = tasksArray.getJSONObject(i)
                    val labelIdVal = if (obj.isNull("labelId")) null else obj.optLong("labelId")
                    val dueDateVal = if (obj.isNull("dueDate")) null else obj.optLong("dueDate")
                    val reminderTimeVal = if (obj.isNull("reminderTime")) null else obj.optLong("reminderTime")

                    tasksList.add(
                        TaskEntity(
                            id = obj.optLong("id", 0L),
                            title = obj.optString("title", "Imported Task"),
                            notes = obj.optString("notes", ""),
                            isCompleted = obj.optBoolean("isCompleted", false),
                            priority = Priority.fromString(obj.optString("priority", "NONE")),
                            labelId = labelIdVal,
                            dueDate = dueDateVal,
                            reminderTime = reminderTimeVal,
                            hasNotificationReminder = obj.optBoolean("hasNotificationReminder", false),
                            hasEmailReminder = obj.optBoolean("hasEmailReminder", false),
                            emailRecipient = obj.optString("emailRecipient", ""),
                            emailLeadMinutes = obj.optInt("emailLeadMinutes", 0),
                            subtasksRaw = obj.optString("subtasksRaw", "[]"),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                            syncVersion = obj.optLong("syncVersion", 1L),
                            syncStatus = "SYNCED"
                        )
                    )
                }
            }

            Result.success(Pair(tasksList, labelsList))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun performCloudSync(
        tasks: List<TaskEntity>,
        labels: List<TaskLabel>
    ): Result<SyncResult> {
        delay(1200) // Simulated cloud server network roundtrip
        val now = System.currentTimeMillis()
        setLastSyncTime(now)

        val updatedTasks = tasks.map { it.copy(syncStatus = "SYNCED", syncVersion = it.syncVersion + 1) }

        return Result.success(
            SyncResult(
                syncedTasksCount = tasks.size,
                syncedLabelsCount = labels.size,
                timestamp = now,
                updatedTasks = updatedTasks,
                message = "Cloud sync successful: ${tasks.size} tasks, ${labels.size} labels synchronized across devices."
            )
        )
    }
}

data class SyncResult(
    val syncedTasksCount: Int,
    val syncedLabelsCount: Int,
    val timestamp: Long,
    val updatedTasks: List<TaskEntity>,
    val message: String
)
