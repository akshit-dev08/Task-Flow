package com.example.data

import com.example.model.SubTask
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import com.example.model.TaskWithLabel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class TaskRepository(
    private val taskDao: TaskDao,
    private val labelDao: LabelDao
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasksFlow()
    val allLabels: Flow<List<TaskLabel>> = labelDao.getAllLabelsFlow()

    val tasksWithLabels: Flow<List<TaskWithLabel>> = combine(allTasks, allLabels) { tasks, labels ->
        val labelMap = labels.associateBy { it.id }
        tasks.map { task ->
            TaskWithLabel(
                task = task,
                label = task.labelId?.let { labelMap[it] }
            )
        }
    }

    suspend fun getTaskById(id: Long): TaskEntity? = taskDao.getTaskById(id)

    suspend fun insertTask(task: TaskEntity): Long {
        val updated = task.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = "PENDING_SYNC"
        )
        return taskDao.insertTask(updated)
    }

    suspend fun updateTask(task: TaskEntity) {
        val updated = task.copy(
            updatedAt = System.currentTimeMillis(),
            syncStatus = "PENDING_SYNC"
        )
        taskDao.updateTask(updated)
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }

    suspend fun deleteTaskById(id: Long) {
        taskDao.deleteTaskById(id)
    }

    suspend fun toggleTaskCompletion(task: TaskEntity) {
        val newStatus = !task.isCompleted
        taskDao.updateCompletionStatus(
            id = task.id,
            isCompleted = newStatus,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun toggleSubtask(taskId: Long, subtaskId: String) {
        val task = taskDao.getTaskById(taskId) ?: return
        val currentSubtasks = task.parseSubtasks()
        val updatedSubtasks = currentSubtasks.map { sub ->
            if (sub.id == subtaskId) sub.copy(isCompleted = !sub.isCompleted) else sub
        }
        val newRaw = TaskEntity.serializeSubtasks(updatedSubtasks)
        // If all subtasks are complete and not empty, can optionally check if parent completed or keep independent
        taskDao.updateTask(
            task.copy(
                subtasksRaw = newRaw,
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING_SYNC"
            )
        )
    }

    suspend fun addSubtask(taskId: Long, title: String) {
        if (title.isBlank()) return
        val task = taskDao.getTaskById(taskId) ?: return
        val currentSubtasks = task.parseSubtasks().toMutableList()
        currentSubtasks.add(
            SubTask(
                title = title.trim(),
                isCompleted = false,
                order = currentSubtasks.size
            )
        )
        taskDao.updateTask(
            task.copy(
                subtasksRaw = TaskEntity.serializeSubtasks(currentSubtasks),
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING_SYNC"
            )
        )
    }

    suspend fun deleteSubtask(taskId: Long, subtaskId: String) {
        val task = taskDao.getTaskById(taskId) ?: return
        val currentSubtasks = task.parseSubtasks().filter { it.id != subtaskId }
        taskDao.updateTask(
            task.copy(
                subtasksRaw = TaskEntity.serializeSubtasks(currentSubtasks),
                updatedAt = System.currentTimeMillis(),
                syncStatus = "PENDING_SYNC"
            )
        )
    }

    suspend fun deleteCompletedTasks() {
        taskDao.deleteCompletedTasks()
    }

    suspend fun insertLabel(label: TaskLabel): Long = labelDao.insertLabel(label)

    suspend fun deleteLabel(id: Long) = labelDao.deleteLabelById(id)

    suspend fun getAllLabelsList(): List<TaskLabel> = labelDao.getAllLabelsList()

    suspend fun updateEmailDispatched(id: Long, dispatched: Boolean) {
        taskDao.updateEmailDispatched(id, dispatched)
    }

    suspend fun getUpcomingReminders(currentTime: Long): List<TaskEntity> =
        taskDao.getUpcomingReminders(currentTime)

    suspend fun replaceAllData(tasks: List<TaskEntity>, labels: List<TaskLabel>) {
        taskDao.clearAll()
        labelDao.clearAll()
        labelDao.insertAll(labels)
        taskDao.insertAll(tasks)
    }
}
