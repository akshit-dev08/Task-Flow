package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.TaskFilter
import com.example.model.TaskSort
import com.example.ui.components.CloudSyncDialog
import com.example.ui.components.EmailReminderDialog
import com.example.ui.components.LabelManagementDialog
import com.example.ui.components.StatSummaryCard
import com.example.ui.components.TaskEditBottomSheet
import com.example.ui.components.TaskItemCard
import com.example.ui.theme.CoralTertiary
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.TealSecondary
import com.example.viewmodel.TaskViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TaskViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isCreateOrEditOpen by viewModel.isCreateOrEditOpen.collectAsStateWithLifecycle()
    val taskBeingEdited by viewModel.taskBeingEdited.collectAsStateWithLifecycle()
    val isSyncDialogOpen by viewModel.isSyncDialogOpen.collectAsStateWithLifecycle()
    val isLabelManagerOpen by viewModel.isLabelManagerOpen.collectAsStateWithLifecycle()
    val isEmailPreviewOpen by viewModel.isEmailPreviewOpen.collectAsStateWithLifecycle()
    val emailPreviewTask by viewModel.emailPreviewTask.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    var isMoreMenuExpanded by remember { mutableStateOf(false) }

    // Request POST_NOTIFICATIONS permission on Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* granted */ }
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Handle snackbar messages
    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(IndigoPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TaskAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "TaskFlow",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                actions = {
                    // Search Action Button
                    IconButton(
                        onClick = {
                            isSearchExpanded = !isSearchExpanded
                            if (!isSearchExpanded) viewModel.setSearchQuery("")
                        },
                        modifier = Modifier.testTag("search_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isSearchExpanded) Icons.Default.Clear else Icons.Default.Search,
                            contentDescription = "Search"
                        )
                    }

                    // Cloud Sync Button
                    IconButton(
                        onClick = { viewModel.openSyncDialog() },
                        modifier = Modifier.testTag("open_cloud_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudSync,
                            contentDescription = "Cloud Sync & Backup",
                            tint = TealSecondary
                        )
                    }

                    // Labels Management Button
                    IconButton(
                        onClick = { viewModel.openLabelManager() },
                        modifier = Modifier.testTag("open_label_manager_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Label,
                            contentDescription = "Labels"
                        )
                    }

                    // Sort menu anchor
                    Box {
                        IconButton(onClick = { isSortMenuExpanded = true }) {
                            Icon(imageVector = Icons.Default.Sort, contentDescription = "Sort Tasks")
                        }
                        DropdownMenu(
                            expanded = isSortMenuExpanded,
                            onDismissRequest = { isSortMenuExpanded = false }
                        ) {
                            TaskSort.entries.forEach { sortOption ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = sortOption.title,
                                            fontWeight = if (sortOption == uiState.activeSort) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSort(sortOption)
                                        isSortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // More options menu
                    Box {
                        IconButton(onClick = { isMoreMenuExpanded = true }) {
                            Icon(imageVector = Icons.Default.MoreVert, contentDescription = "More Options")
                        }
                        DropdownMenu(
                            expanded = isMoreMenuExpanded,
                            onDismissRequest = { isMoreMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Clear Completed Tasks") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = null, tint = CoralTertiary)
                                },
                                onClick = {
                                    viewModel.deleteCompletedTasks()
                                    isMoreMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Manual Cloud Sync") },
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.CloudSync, contentDescription = null, tint = IndigoPrimary)
                                },
                                onClick = {
                                    viewModel.performCloudSync()
                                    isMoreMenuExpanded = false
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openCreateTask() },
                icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Task", fontWeight = FontWeight.Bold) },
                containerColor = IndigoPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("add_task_fab")
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search Input Row (collapsible)
            if (isSearchExpanded) {
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search by title, notes, subtask, or tag...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_text_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IndigoPrimary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        )
                    )
                }
            }

            // Stat Summary & Productivity Overview Card
            item {
                StatSummaryCard(
                    stats = uiState.stats,
                    syncState = uiState.cloudSyncState,
                    lastSyncTime = uiState.lastSyncTime,
                    onSyncClick = { viewModel.openSyncDialog() }
                )
            }

            // Filter Tabs (All, Today, Upcoming, High Priority, Overdue, Completed)
            item {
                Column {
                    Text(
                        text = "Views & Filters",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(TaskFilter.entries) { filter ->
                            val isSelected = filter == uiState.activeFilter
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.setFilter(filter) },
                                label = {
                                    Text(
                                        text = filter.title,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndigoPrimary,
                                    selectedLabelColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("filter_chip_${filter.name}")
                            )
                        }
                    }
                }
            }

            // Category Label Filter Chips
            if (uiState.labels.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(
                                text = "Labels:",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        items(uiState.labels, key = { it.id }) { label ->
                            val isSelected = uiState.selectedLabelId == label.id
                            val labelColor = try {
                                Color(android.graphics.Color.parseColor(label.colorHex))
                            } catch (_: Exception) {
                                IndigoPrimary
                            }

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { viewModel.setSelectedLabel(label.id) }
                                    .testTag("filter_label_${label.id}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) labelColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(labelColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = label.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) labelColor else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Task List Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.activeFilter.title} (${uiState.tasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sort: ${uiState.activeSort.title}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Empty State
            if (uiState.tasks.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(IndigoPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = IndigoPrimary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) "No matching tasks found" else "All caught up!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) "Try a different search query or clear the filter." else "No pending items in this view. Tap below to create your next task.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                // Task Items List
                items(uiState.tasks, key = { it.task.id }) { item ->
                    TaskItemCard(
                        item = item,
                        onToggleComplete = { viewModel.toggleTaskCompletion(item.task) },
                        onToggleSubtask = { subtaskId -> viewModel.toggleSubtask(item.task.id, subtaskId) },
                        onAddSubtask = { subtaskTitle -> viewModel.addSubtask(item.task.id, subtaskTitle) },
                        onDeleteSubtask = { subtaskId -> viewModel.deleteSubtask(item.task.id, subtaskId) },
                        onEditClick = { viewModel.openEditTask(item.task) },
                        onDeleteClick = { viewModel.deleteTask(item.task) },
                        onTriggerNotification = { viewModel.triggerTestNotification(item.task) },
                        onOpenEmailReminder = { viewModel.openEmailPreview(item) }
                    )
                }
            }
        }
    }

    // Bottom Sheet for Create / Edit Task
    if (isCreateOrEditOpen) {
        TaskEditBottomSheet(
            taskToEdit = taskBeingEdited,
            labels = uiState.labels,
            defaultEmail = uiState.userEmail,
            onDismiss = { viewModel.closeCreateOrEdit() },
            onSave = { id, title, notes, priority, labelId, dueDate, reminderTime, hasNotif, hasEmail, recipient, leadMins, subtasks ->
                viewModel.saveTask(
                    id = id,
                    title = title,
                    notes = notes,
                    priority = priority,
                    labelId = labelId,
                    dueDate = dueDate,
                    reminderTime = reminderTime,
                    hasNotificationReminder = hasNotif,
                    hasEmailReminder = hasEmail,
                    emailRecipient = recipient,
                    emailLeadMinutes = leadMins,
                    subtasks = subtasks
                )
            },
            onManageLabels = {
                viewModel.closeCreateOrEdit()
                viewModel.openLabelManager()
            }
        )
    }

    // Cloud Sync Dialog
    if (isSyncDialogOpen) {
        CloudSyncDialog(
            syncState = uiState.cloudSyncState,
            lastSyncTime = uiState.lastSyncTime,
            deviceId = viewModel.syncManager.getDeviceId(),
            serverUrl = viewModel.syncManager.getCloudServerUrl(),
            syncLogs = uiState.syncLogs,
            onSyncNow = { viewModel.performCloudSync() },
            onExportBackup = { viewModel.exportBackupJson() },
            onImportBackup = { json -> viewModel.importBackupJson(json) },
            onDismiss = { viewModel.closeSyncDialog() }
        )
    }

    // Label Management Dialog
    if (isLabelManagerOpen) {
        LabelManagementDialog(
            labels = uiState.labels,
            onCreateLabel = { name, colorHex -> viewModel.createLabel(name, colorHex) },
            onDeleteLabel = { id -> viewModel.deleteLabel(id) },
            onDismiss = { viewModel.closeLabelManager() }
        )
    }

    // Email Reminder Preview Dialog
    if (isEmailPreviewOpen && emailPreviewTask != null) {
        EmailReminderDialog(
            item = emailPreviewTask!!,
            defaultRecipient = uiState.userEmail,
            onSendNow = { recipient ->
                viewModel.sendEmailReminderNow(emailPreviewTask!!.task, emailPreviewTask!!.label, recipient)
            },
            onDismiss = { viewModel.closeEmailPreview() }
        )
    }
}
