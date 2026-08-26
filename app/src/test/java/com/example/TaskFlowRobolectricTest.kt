package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.TaskRepository
import com.example.email.EmailReminderHelper
import com.example.model.Priority
import com.example.model.SubTask
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import com.example.sync.CloudSyncManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TaskFlowRobolectricTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: TaskRepository
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = TaskRepository(database.taskDao(), database.labelDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testAppNameResource() {
        val appName = context.getString(R.string.app_name)
        assertEquals("TaskFlow", appName)
    }

    @Test
    fun testInsertAndQueryTaskWithLabel(): Unit = runBlocking {
        // Insert Label
        val label = TaskLabel(name = "Productivity", colorHex = "#6366F1")
        val labelId = repository.insertLabel(label)

        // Insert Task
        val subtasks = listOf(
            SubTask(title = "Subtask 1", isCompleted = false),
            SubTask(title = "Subtask 2", isCompleted = true)
        )
        val task = TaskEntity(
            title = "Test TaskFlow Feature",
            notes = "Verifying Room and Subtasks",
            priority = Priority.HIGH,
            labelId = labelId,
            subtasksRaw = TaskEntity.serializeSubtasks(subtasks)
        )
        val taskId = repository.insertTask(task)

        // Query with Flow
        val list = repository.tasksWithLabels.first()
        assertEquals(1, list.size)
        val item = list[0]
        assertEquals("Test TaskFlow Feature", item.task.title)
        assertEquals(Priority.HIGH, item.task.priority)
        assertNotNull(item.label)
        assertEquals("Productivity", item.label?.name)

        // Subtasks verification
        val parsedSubtasks = item.task.parseSubtasks()
        assertEquals(2, parsedSubtasks.size)
        assertEquals("Subtask 1", parsedSubtasks[0].title)
        assertFalse(parsedSubtasks[0].isCompleted)
        assertEquals("Subtask 2", parsedSubtasks[1].title)
        assertTrue(parsedSubtasks[1].isCompleted)
    }

    @Test
    fun testToggleTaskCompletion(): Unit = runBlocking {
        val task = TaskEntity(title = "Buy groceries", priority = Priority.MEDIUM)
        val id = repository.insertTask(task)

        val inserted = repository.getTaskById(id)
        assertNotNull(inserted)
        assertFalse(inserted!!.isCompleted)

        repository.toggleTaskCompletion(inserted)
        val completedTask = repository.getTaskById(id)
        assertNotNull(completedTask)
        assertTrue(completedTask!!.isCompleted)

        repository.toggleTaskCompletion(completedTask)
        val reactivatedTask = repository.getTaskById(id)
        assertNotNull(reactivatedTask)
        assertFalse(reactivatedTask!!.isCompleted)
    }

    @Test
    fun testSubTaskOperations(): Unit = runBlocking {
        val task = TaskEntity(title = "Build Rocket")
        val id = repository.insertTask(task)

        repository.addSubtask(id, "Design blueprint")
        repository.addSubtask(id, "Order fuel")

        val updated = repository.getTaskById(id)
        val subtasks = updated!!.parseSubtasks()
        assertEquals(2, subtasks.size)
        assertEquals("Design blueprint", subtasks[0].title)

        // Toggle first subtask
        repository.toggleSubtask(id, subtasks[0].id)
        val toggled = repository.getTaskById(id)!!.parseSubtasks()
        assertTrue(toggled[0].isCompleted)
        assertFalse(toggled[1].isCompleted)

        // Delete first subtask
        repository.deleteSubtask(id, subtasks[0].id)
        val afterDelete = repository.getTaskById(id)!!.parseSubtasks()
        assertEquals(1, afterDelete.size)
        assertEquals("Order fuel", afterDelete[0].title)
    }

    @Test
    fun testEmailReminderHelperFormatting() {
        val subtasks = listOf(
            SubTask(title = "Draft outline", isCompleted = true),
            SubTask(title = "Send review copy", isCompleted = false)
        )
        val task = TaskEntity(
            title = "Weekly Status Report",
            notes = "Include Q3 metrics",
            priority = Priority.HIGH,
            subtasksRaw = TaskEntity.serializeSubtasks(subtasks)
        )
        val label = TaskLabel(name = "Work", colorHex = "#10B981")

        val subject = EmailReminderHelper.generateEmailSubject(task)
        assertTrue(subject.contains("Weekly Status Report"))
        assertTrue(subject.contains("[HIGH]"))

        val body = EmailReminderHelper.generateEmailBody(task, label)
        assertTrue(body.contains("Weekly Status Report"))
        assertTrue(body.contains("Work"))
        assertTrue(body.contains("Include Q3 metrics"))
        assertTrue(body.contains("[X] Draft outline"))
        assertTrue(body.contains("[ ] Send review copy"))
    }

    @Test
    fun testCloudSyncExportAndImport(): Unit = runBlocking {
        val syncManager = CloudSyncManager(context)

        val labels = listOf(
            TaskLabel(id = 1L, name = "Urgent", colorHex = "#EF4444")
        )
        val tasks = listOf(
            TaskEntity(
                id = 10L,
                title = "Launch Website",
                notes = "Check DNS and SSL",
                priority = Priority.HIGH,
                labelId = 1L,
                subtasksRaw = TaskEntity.serializeSubtasks(listOf(SubTask(title = "DNS switch", isCompleted = true)))
            )
        )

        val json = syncManager.exportToJson(tasks, labels)
        assertTrue(json.contains("Launch Website"))
        assertTrue(json.contains("Urgent"))

        val result = syncManager.importFromJson(json)
        assertTrue(result.isSuccess)

        val (importedTasks, importedLabels) = result.getOrThrow()
        assertEquals(1, importedTasks.size)
        assertEquals(1, importedLabels.size)
        assertEquals("Launch Website", importedTasks[0].title)
        assertEquals("Urgent", importedLabels[0].name)
    }
}
