package com.example.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskLabel::class,
            parentColumns = ["id"],
            childColumns = ["labelId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["labelId"]), Index(value = ["dueDate"]), Index(value = ["isCompleted"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val priority: Priority = Priority.NONE,
    val labelId: Long? = null,
    val dueDate: Long? = null,
    val reminderTime: Long? = null,
    val hasNotificationReminder: Boolean = false,
    val hasEmailReminder: Boolean = false,
    val emailRecipient: String = "",
    val emailLeadMinutes: Int = 0,
    val isEmailDispatched: Boolean = false,
    val subtasksRaw: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncVersion: Long = 1L,
    val syncStatus: String = "LOCAL_ONLY" // "LOCAL_ONLY", "PENDING_SYNC", "SYNCED"
) {
    fun parseSubtasks(): List<SubTask> {
        if (subtasksRaw.isBlank() || subtasksRaw == "[]") return emptyList()
        return try {
            val list = mutableListOf<SubTask>()
            val array = JSONArray(subtasksRaw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    SubTask(
                        id = obj.optString("id", i.toString()),
                        title = obj.optString("title", ""),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        order = obj.optInt("order", i)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        fun serializeSubtasks(subtasks: List<SubTask>): String {
            val array = JSONArray()
            subtasks.forEach { sub ->
                val obj = JSONObject().apply {
                    put("id", sub.id)
                    put("title", sub.title)
                    put("isCompleted", sub.isCompleted)
                    put("order", sub.order)
                }
                array.put(obj)
            }
            return array.toString()
        }
    }
}

data class TaskWithLabel(
    val task: TaskEntity,
    val label: TaskLabel? = null
)
