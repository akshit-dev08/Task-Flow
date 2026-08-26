package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.Priority
import com.example.model.SubTask
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

@Database(
    entities = [TaskEntity::class, TaskLabel::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun labelDao(): LabelDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "taskflow_database"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(DatabaseCallback(context.applicationContext))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback(
        private val context: Context
    ) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            CoroutineScope(Dispatchers.IO).launch {
                populateInitialData(getInstance(context))
            }
        }

        private suspend fun populateInitialData(database: AppDatabase) {
            val labelDao = database.labelDao()
            val taskDao = database.taskDao()

            // Prepopulate starter labels
            val workId = labelDao.insertLabel(TaskLabel(name = "Work", colorHex = "#6366F1", iconName = "Work"))
            val personalId = labelDao.insertLabel(TaskLabel(name = "Personal", colorHex = "#10B981", iconName = "Person"))
            val urgentId = labelDao.insertLabel(TaskLabel(name = "Urgent", colorHex = "#EF4444", iconName = "Warning"))
            val shoppingId = labelDao.insertLabel(TaskLabel(name = "Shopping", colorHex = "#F59E0B", iconName = "ShoppingCart"))
            val healthId = labelDao.insertLabel(TaskLabel(name = "Health", colorHex = "#14B8A6", iconName = "Fitness"))
            val learningId = labelDao.insertLabel(TaskLabel(name = "Learning", colorHex = "#8B5CF6", iconName = "School"))

            val now = System.currentTimeMillis()
            val cal = Calendar.getInstance()

            // Task 1: Today high priority with subtasks
            cal.timeInMillis = now
            cal.set(Calendar.HOUR_OF_DAY, 17)
            cal.set(Calendar.MINUTE, 0)
            val todayDue = cal.timeInMillis

            val sampleSubtasks1 = listOf(
                SubTask(title = "Review quarterly OKRs with team", isCompleted = true, order = 0),
                SubTask(title = "Prepare slide deck summary", isCompleted = false, order = 1),
                SubTask(title = "Send follow-up email recap", isCompleted = false, order = 2)
            )

            taskDao.insertTask(
                TaskEntity(
                    title = "Complete Product Milestone Review",
                    notes = "Finalize the deliverables and send summary to stakeholders.",
                    priority = Priority.HIGH,
                    labelId = workId,
                    dueDate = todayDue,
                    reminderTime = todayDue - (30 * 60 * 1000),
                    hasNotificationReminder = true,
                    hasEmailReminder = true,
                    emailRecipient = "akshit.saini.dev@gmail.com",
                    emailLeadMinutes = 30,
                    subtasksRaw = TaskEntity.serializeSubtasks(sampleSubtasks1),
                    syncStatus = "SYNCED"
                )
            )

            // Task 2: Tomorrow upcoming task with urgent label
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 11)
            val tomorrowDue = cal.timeInMillis

            val sampleSubtasks2 = listOf(
                SubTask(title = "Renew domain certificates", isCompleted = false, order = 0),
                SubTask(title = "Verify cloud backup sync integrity", isCompleted = false, order = 1)
            )

            taskDao.insertTask(
                TaskEntity(
                    title = "Server Maintenance & Security Audit",
                    notes = "Check database health, sync logs, and certificate status.",
                    priority = Priority.HIGH,
                    labelId = urgentId,
                    dueDate = tomorrowDue,
                    reminderTime = tomorrowDue - (60 * 60 * 1000),
                    hasNotificationReminder = true,
                    hasEmailReminder = false,
                    subtasksRaw = TaskEntity.serializeSubtasks(sampleSubtasks2),
                    syncStatus = "SYNCED"
                )
            )

            // Task 3: Personal shopping checklist
            cal.add(Calendar.DAY_OF_YEAR, 2)
            val futureDue = cal.timeInMillis

            val sampleSubtasks3 = listOf(
                SubTask(title = "Whole wheat oats & almond milk", isCompleted = true, order = 0),
                SubTask(title = "Fresh avocados & spinach", isCompleted = true, order = 1),
                SubTask(title = "Greek yogurt & blueberries", isCompleted = false, order = 2)
            )

            taskDao.insertTask(
                TaskEntity(
                    title = "Weekly Grocery Restock",
                    notes = "Healthy meal prep ingredients for the week.",
                    priority = Priority.MEDIUM,
                    labelId = shoppingId,
                    dueDate = futureDue,
                    reminderTime = null,
                    hasNotificationReminder = false,
                    hasEmailReminder = false,
                    subtasksRaw = TaskEntity.serializeSubtasks(sampleSubtasks3),
                    syncStatus = "SYNCED"
                )
            )

            // Task 4: Already completed sample
            taskDao.insertTask(
                TaskEntity(
                    title = "Set up TaskFlow notification channels",
                    notes = "Configured exact alarms and local push alerts.",
                    priority = Priority.LOW,
                    labelId = learningId,
                    dueDate = now - (2 * 60 * 60 * 1000),
                    isCompleted = true,
                    hasNotificationReminder = false,
                    hasEmailReminder = false,
                    subtasksRaw = "[]",
                    syncStatus = "SYNCED"
                )
            )
        }
    }
}
