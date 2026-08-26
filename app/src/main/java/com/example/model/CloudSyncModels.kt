package com.example.model

data class CloudSyncPayload(
    val appVersion: String = "1.0",
    val platform: String = "Android",
    val exportedAt: Long = System.currentTimeMillis(),
    val deviceId: String,
    val tasks: List<TaskEntity>,
    val labels: List<TaskLabel>
)

data class SyncLogItem(
    val timestamp: Long = System.currentTimeMillis(),
    val type: String, // "PUSH", "PULL", "BACKUP_EXPORT", "BACKUP_IMPORT", "EMAIL_DISPATCH"
    val message: String,
    val isSuccess: Boolean = true
)

enum class CloudSyncState {
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR
}
