package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.TaskRepository
import com.example.email.EmailReminderHelper
import com.example.model.CloudSyncState
import com.example.model.Priority
import com.example.model.SubTask
import com.example.model.SyncLogItem
import com.example.model.TaskEntity
import com.example.model.TaskFilter
import com.example.model.TaskLabel
import com.example.model.TaskSort
import com.example.model.TaskWithLabel
import com.example.notification.NotificationHelper
import com.example.sync.CloudSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

data class TaskStats(
    val total: Int = 0,
    val completed: Int = 0,
    val pending: Int = 0,
    val highPriority: Int = 0,
    val upcoming: Int = 0,
    val overdue: Int = 0
) {
    val completionPercentage: Float
        get() = if (total > 0) (completed.toFloat() / total) else 0f
}

data class TaskUiState(
    val tasks: List<TaskWithLabel> = emptyList(),
    val labels: List<TaskLabel> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: TaskFilter = TaskFilter.ALL,
    val activeSort: TaskSort = TaskSort.DUE_DATE,
    val selectedLabelId: Long? = null,
    val stats: TaskStats = TaskStats(),
    val cloudSyncState: CloudSyncState = CloudSyncState.IDLE,
    val lastSyncTime: String = "Never",
    val syncLogs: List<SyncLogItem> = emptyList(),
    val isAutoSync: Boolean = true,
    val userEmail: String = "akshit.saini.dev@gmail.com"
)

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val repository = TaskRepository(database.taskDao(), database.labelDao())
    val syncManager = CloudSyncManager(application)

    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(TaskFilter.ALL)
    private val _activeSort = MutableStateFlow(TaskSort.DUE_DATE)
    private val _selectedLabelId = MutableStateFlow<Long?>(null)
    private val _cloudSyncState = MutableStateFlow(CloudSyncState.IDLE)
    private val _syncLogs = MutableStateFlow<List<SyncLogItem>>(
        listOf(
            SyncLogItem(type = "INIT", message = "TaskFlow engine initialized with local SQLite Room database.")
        )
    )
    private val _lastSyncTime = MutableStateFlow(syncManager.getLastSyncTimeString())
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage = _snackbarMessage.asStateFlow()

    private val _isCreateOrEditOpen = MutableStateFlow(false)
    val isCreateOrEditOpen = _isCreateOrEditOpen.asStateFlow()

    private val _taskBeingEdited = MutableStateFlow<TaskEntity?>(null)
    val taskBeingEdited = _taskBeingEdited.asStateFlow()

    private val _isSyncDialogOpen = MutableStateFlow(false)
    val isSyncDialogOpen = _isSyncDialogOpen.asStateFlow()

    private val _isLabelManagerOpen = MutableStateFlow(false)
    val isLabelManagerOpen = _isLabelManagerOpen.asStateFlow()

    private val _isEmailPreviewOpen = MutableStateFlow(false)
    val isEmailPreviewOpen = _isEmailPreviewOpen.asStateFlow()

    private val _emailPreviewTask = MutableStateFlow<TaskWithLabel?>(null)
    val emailPreviewTask = _emailPreviewTask.asStateFlow()

    init {
        NotificationHelper.createNotificationChannels(application)
    }

    private data class FilterParams(
        val query: String = "",
        val filter: TaskFilter = TaskFilter.ALL,
        val sort: TaskSort = TaskSort.DUE_DATE,
        val labelId: Long? = null
    )

    private data class SyncStatusInfo(
        val state: CloudSyncState = CloudSyncState.IDLE,
        val lastSyncTime: String = "Never",
        val logs: List<SyncLogItem> = emptyList()
    )

    private val filterParamsFlow = combine(
        _searchQuery,
        _activeFilter,
        _activeSort,
        _selectedLabelId
    ) { query, filter, sort, labelId ->
        FilterParams(query, filter, sort, labelId)
    }

    private val syncStatusFlow = combine(
        _cloudSyncState,
        _lastSyncTime,
        _syncLogs
    ) { syncState, lastSync, logs ->
        SyncStatusInfo(syncState, lastSync, logs)
    }

    val uiState: StateFlow<TaskUiState> = combine(
        repository.tasksWithLabels,
        repository.allLabels,
        filterParamsFlow,
        syncStatusFlow
    ) { rawTasks, rawLabels, filterParams, syncInfo ->

        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfToday = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        val startOfToday = calendar.timeInMillis

        // Compute global statistics
        val totalCount = rawTasks.size
        val completedCount = rawTasks.count { it.task.isCompleted }
        val pendingCount = totalCount - completedCount
        val highPriorityCount = rawTasks.count { !it.task.isCompleted && it.task.priority == Priority.HIGH }
        val upcomingCount = rawTasks.count {
            !it.task.isCompleted && it.task.dueDate != null && it.task.dueDate!! > endOfToday
        }
        val overdueCount = rawTasks.count {
            !it.task.isCompleted && it.task.dueDate != null && it.task.dueDate!! < startOfToday
        }

        val calculatedStats = TaskStats(
            total = totalCount,
            completed = completedCount,
            pending = pendingCount,
            highPriority = highPriorityCount,
            upcoming = upcomingCount,
            overdue = overdueCount
        )

        // Filter tasks
        var filtered = rawTasks

        // Label filter
        if (filterParams.labelId != null) {
            filtered = filtered.filter { it.task.labelId == filterParams.labelId }
        }

        // Search query filter
        if (filterParams.query.isNotBlank()) {
            val q = filterParams.query.trim().lowercase()
            filtered = filtered.filter { item ->
                item.task.title.lowercase().contains(q) ||
                        item.task.notes.lowercase().contains(q) ||
                        (item.label?.name?.lowercase()?.contains(q) == true) ||
                        item.task.parseSubtasks().any { it.title.lowercase().contains(q) }
            }
        }

        // Category filter tab
        filtered = when (filterParams.filter) {
            TaskFilter.ALL -> filtered
            TaskFilter.TODAY -> filtered.filter { item ->
                val due = item.task.dueDate
                due != null && due >= startOfToday && due <= endOfToday
            }
            TaskFilter.UPCOMING -> filtered.filter { item ->
                val due = item.task.dueDate
                due != null && due > endOfToday
            }
            TaskFilter.HIGH_PRIORITY -> filtered.filter { it.task.priority == Priority.HIGH }
            TaskFilter.OVERDUE -> filtered.filter { item ->
                !item.task.isCompleted && item.task.dueDate != null && item.task.dueDate!! < startOfToday
            }
            TaskFilter.COMPLETED -> filtered.filter { it.task.isCompleted }
        }

        // Sort tasks
        val sorted = when (filterParams.sort) {
            TaskSort.DUE_DATE -> filtered.sortedWith(
                compareBy<TaskWithLabel> { it.task.isCompleted }
                    .thenBy { it.task.dueDate ?: Long.MAX_VALUE }
                    .thenByDescending { it.task.priority.sortWeight }
            )
            TaskSort.PRIORITY -> filtered.sortedWith(
                compareBy<TaskWithLabel> { it.task.isCompleted }
                    .thenByDescending { it.task.priority.sortWeight }
                    .thenBy { it.task.dueDate ?: Long.MAX_VALUE }
            )
            TaskSort.CREATED_DATE -> filtered.sortedWith(
                compareBy<TaskWithLabel> { it.task.isCompleted }
                    .thenByDescending { it.task.createdAt }
            )
            TaskSort.TITLE -> filtered.sortedWith(
                compareBy<TaskWithLabel> { it.task.isCompleted }
                    .thenBy { it.task.title.lowercase() }
            )
        }

        TaskUiState(
            tasks = sorted,
            labels = rawLabels,
            searchQuery = filterParams.query,
            activeFilter = filterParams.filter,
            activeSort = filterParams.sort,
            selectedLabelId = filterParams.labelId,
            stats = calculatedStats,
            cloudSyncState = syncInfo.state,
            lastSyncTime = syncInfo.lastSyncTime,
            syncLogs = syncInfo.logs,
            isAutoSync = syncManager.isAutoSyncEnabled()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskUiState()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: TaskFilter) {
        _activeFilter.value = filter
    }

    fun setSort(sort: TaskSort) {
        _activeSort.value = sort
    }

    fun setSelectedLabel(labelId: Long?) {
        _selectedLabelId.value = if (_selectedLabelId.value == labelId) null else labelId
    }

    fun openCreateTask() {
        _taskBeingEdited.value = null
        _isCreateOrEditOpen.value = true
    }

    fun openEditTask(task: TaskEntity) {
        _taskBeingEdited.value = task
        _isCreateOrEditOpen.value = true
    }

    fun closeCreateOrEdit() {
        _isCreateOrEditOpen.value = false
        _taskBeingEdited.value = null
    }

    fun openSyncDialog() {
        _isSyncDialogOpen.value = true
    }

    fun closeSyncDialog() {
        _isSyncDialogOpen.value = false
    }

    fun openLabelManager() {
        _isLabelManagerOpen.value = true
    }

    fun closeLabelManager() {
        _isLabelManagerOpen.value = false
    }

    fun openEmailPreview(item: TaskWithLabel) {
        _emailPreviewTask.value = item
        _isEmailPreviewOpen.value = true
    }

    fun closeEmailPreview() {
        _isEmailPreviewOpen.value = false
        _emailPreviewTask.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun saveTask(
        id: Long = 0L,
        title: String,
        notes: String,
        priority: Priority,
        labelId: Long?,
        dueDate: Long?,
        reminderTime: Long?,
        hasNotificationReminder: Boolean,
        hasEmailReminder: Boolean,
        emailRecipient: String,
        emailLeadMinutes: Int,
        subtasks: List<SubTask>
    ) {
        viewModelScope.launch {
            val subtasksRaw = TaskEntity.serializeSubtasks(subtasks)
            val taskToSave = if (id == 0L) {
                TaskEntity(
                    title = title.trim(),
                    notes = notes.trim(),
                    priority = priority,
                    labelId = labelId,
                    dueDate = dueDate,
                    reminderTime = reminderTime,
                    hasNotificationReminder = hasNotificationReminder,
                    hasEmailReminder = hasEmailReminder,
                    emailRecipient = emailRecipient.trim(),
                    emailLeadMinutes = emailLeadMinutes,
                    subtasksRaw = subtasksRaw,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                val existing = repository.getTaskById(id)
                (existing ?: TaskEntity(title = title)).copy(
                    title = title.trim(),
                    notes = notes.trim(),
                    priority = priority,
                    labelId = labelId,
                    dueDate = dueDate,
                    reminderTime = reminderTime,
                    hasNotificationReminder = hasNotificationReminder,
                    hasEmailReminder = hasEmailReminder,
                    emailRecipient = emailRecipient.trim(),
                    emailLeadMinutes = emailLeadMinutes,
                    subtasksRaw = subtasksRaw,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = "PENDING_SYNC"
                )
            }

            val savedId = if (id == 0L) {
                repository.insertTask(taskToSave)
            } else {
                repository.updateTask(taskToSave)
                id
            }

            val finalTask = taskToSave.copy(id = savedId)

            // Handle Notification Scheduling
            if (hasNotificationReminder && reminderTime != null && reminderTime > System.currentTimeMillis()) {
                NotificationHelper.scheduleTaskReminder(getApplication(), finalTask)
            } else {
                NotificationHelper.cancelTaskReminder(getApplication(), finalTask.id)
            }

            // If email reminder is enabled, log email queue event
            if (hasEmailReminder && emailRecipient.isNotBlank()) {
                addSyncLog("EMAIL_QUEUE", "Scheduled email reminder to $emailRecipient for '${finalTask.title}'")
            }

            _snackbarMessage.value = if (id == 0L) "Task '${finalTask.title}' created" else "Task updated"
            closeCreateOrEdit()
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleTaskCompletion(task)
            val updatedStatus = !task.isCompleted
            if (updatedStatus) {
                NotificationHelper.dismissNotification(getApplication(), task.id)
                NotificationHelper.cancelTaskReminder(getApplication(), task.id)
                _snackbarMessage.value = "✓ '${task.title}' marked as completed"
            } else {
                _snackbarMessage.value = "'${task.title}' marked as active"
            }
        }
    }

    fun toggleSubtask(taskId: Long, subtaskId: String) {
        viewModelScope.launch {
            repository.toggleSubtask(taskId, subtaskId)
        }
    }

    fun addSubtask(taskId: Long, title: String) {
        viewModelScope.launch {
            repository.addSubtask(taskId, title)
        }
    }

    fun deleteSubtask(taskId: Long, subtaskId: String) {
        viewModelScope.launch {
            repository.deleteSubtask(taskId, subtaskId)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            NotificationHelper.cancelTaskReminder(getApplication(), task.id)
            NotificationHelper.dismissNotification(getApplication(), task.id)
            repository.deleteTask(task)
            _snackbarMessage.value = "Task deleted"
        }
    }

    fun deleteCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
            _snackbarMessage.value = "Completed tasks cleared"
        }
    }

    fun createLabel(name: String, colorHex: String, iconName: String = "Label") {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = repository.insertLabel(TaskLabel(name = name.trim(), colorHex = colorHex, iconName = iconName))
            addSyncLog("LABEL_CREATE", "Created label '$name' (ID: $id)")
            _snackbarMessage.value = "Label '$name' created"
        }
    }

    fun deleteLabel(id: Long) {
        viewModelScope.launch {
            repository.deleteLabel(id)
            if (_selectedLabelId.value == id) {
                _selectedLabelId.value = null
            }
            _snackbarMessage.value = "Label removed"
        }
    }

    fun triggerTestNotification(task: TaskEntity) {
        NotificationHelper.showTaskNotification(
            context = getApplication(),
            taskId = task.id,
            title = task.title,
            notes = task.notes,
            priorityName = task.priority.title,
            emailRecipient = if (task.hasEmailReminder) task.emailRecipient else ""
        )
        _snackbarMessage.value = "Reminder notification triggered for '${task.title}'"
    }

    fun sendEmailReminderNow(task: TaskEntity, label: TaskLabel?, recipient: String) {
        viewModelScope.launch {
            EmailReminderHelper.sendEmailViaApp(getApplication(), task, label, recipient)
            val result = EmailReminderHelper.simulateCloudEmailDispatch(task, label, recipient)
            result.onSuccess { msg ->
                addSyncLog("EMAIL_DISPATCH", msg)
                repository.updateEmailDispatched(task.id, true)
                _snackbarMessage.value = "Reminder email prepared & dispatched to $recipient"
            }.onFailure { err ->
                addSyncLog("EMAIL_ERROR", "Failed to dispatch email: ${err.message}", isSuccess = false)
            }
        }
    }

    fun performCloudSync() {
        viewModelScope.launch {
            _cloudSyncState.value = CloudSyncState.SYNCING
            addSyncLog("SYNC_START", "Connecting to ${syncManager.getCloudServerUrl()}...")

            val currentTasks = database.taskDao().getAllTasksFlow()
            val labels = repository.getAllLabelsList()

            // Fetch current tasks snapshot
            val tasksSnapshot = database.taskDao().getUpcomingReminders(0) +
                    database.taskDao().getPendingEmailReminders(0)
            // Or get all tasks from DAO
            val allTasks = repository.tasksWithLabels.stateIn(viewModelScope).value.map { it.task }

            val syncResult = syncManager.performCloudSync(allTasks, labels)
            syncResult.onSuccess { result ->
                _cloudSyncState.value = CloudSyncState.SUCCESS
                _lastSyncTime.value = syncManager.getLastSyncTimeString()
                addSyncLog("SYNC_SUCCESS", result.message)
                _snackbarMessage.value = "☁️ Cloud sync complete (${result.syncedTasksCount} items synced)"
            }.onFailure { err ->
                _cloudSyncState.value = CloudSyncState.ERROR
                addSyncLog("SYNC_ERROR", "Sync failed: ${err.message}", isSuccess = false)
                _snackbarMessage.value = "Cloud sync error: ${err.message}"
            }
        }
    }

    fun exportBackupJson(): String {
        val currentTasks = uiState.value.tasks.map { it.task }
        val currentLabels = uiState.value.labels
        val json = syncManager.exportToJson(currentTasks, currentLabels)
        addSyncLog("BACKUP_EXPORT", "Exported cross-platform backup with ${currentTasks.size} tasks")
        return json
    }

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            val result = syncManager.importFromJson(jsonString)
            result.onSuccess { (importedTasks, importedLabels) ->
                repository.replaceAllData(importedTasks, importedLabels)
                addSyncLog("BACKUP_IMPORT", "Imported ${importedTasks.size} tasks and ${importedLabels.size} labels from cloud backup.")
                _snackbarMessage.value = "Cloud backup imported successfully! (${importedTasks.size} tasks loaded)"
            }.onFailure { err ->
                addSyncLog("IMPORT_ERROR", "Failed to import JSON: ${err.message}", isSuccess = false)
                _snackbarMessage.value = "Failed to import JSON: ${err.message}"
            }
        }
    }

    private fun addSyncLog(type: String, message: String, isSuccess: Boolean = true) {
        val newLogs = _syncLogs.value.toMutableList()
        newLogs.add(0, SyncLogItem(type = type, message = message, isSuccess = isSuccess))
        _syncLogs.value = newLogs.take(50) // keep last 50 logs
    }
}
