package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Priority
import com.example.model.SubTask
import com.example.model.TaskEntity
import com.example.model.TaskLabel
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.TealSecondary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditBottomSheet(
    taskToEdit: TaskEntity?,
    labels: List<TaskLabel>,
    defaultEmail: String,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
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
    ) -> Unit,
    onManageLabels: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(taskToEdit?.title ?: "") }
    var notes by remember { mutableStateOf(taskToEdit?.notes ?: "") }
    var priority by remember { mutableStateOf(taskToEdit?.priority ?: Priority.NONE) }
    var selectedLabelId by remember { mutableStateOf(taskToEdit?.labelId) }
    var dueDate by remember { mutableStateOf(taskToEdit?.dueDate) }
    var reminderTime by remember { mutableStateOf(taskToEdit?.reminderTime) }
    var hasNotificationReminder by remember { mutableStateOf(taskToEdit?.hasNotificationReminder ?: false) }
    var hasEmailReminder by remember { mutableStateOf(taskToEdit?.hasEmailReminder ?: false) }
    var emailRecipient by remember {
        mutableStateOf(
            if (taskToEdit != null && taskToEdit.emailRecipient.isNotBlank()) taskToEdit.emailRecipient else defaultEmail
        )
    }
    var emailLeadMinutes by remember { mutableIntStateOf(taskToEdit?.emailLeadMinutes ?: 15) }
    var subtasks by remember { mutableStateOf(taskToEdit?.parseSubtasks() ?: emptyList()) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showLeadDropdown by remember { mutableStateOf(false) }

    val leadTimeOptions = listOf(
        Pair(0, "At time of event"),
        Pair(15, "15 minutes before"),
        Pair(30, "30 minutes before"),
        Pair(60, "1 hour before"),
        Pair(1440, "1 day before")
    )

    val dateFormat = remember { SimpleDateFormat("EEE, MMM dd, yyyy", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (taskToEdit == null) "New Task" else "Edit Task",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Task Title input
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Title *") },
                placeholder = { Text("e.g., Finalize project specifications") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Task Notes / Description
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Description & Notes (Optional)") },
                placeholder = { Text("Add any extra context, URLs, or notes...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_notes_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Priority Section
            Text(
                text = "Priority Level",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            PrioritySelector(
                selectedPriority = priority,
                onPrioritySelected = { priority = it }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Labels Section
            Text(
                text = "Category Label",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            LabelSelector(
                labels = labels,
                selectedLabelId = selectedLabelId,
                onLabelSelected = { selectedLabelId = it },
                onManageLabelsClick = onManageLabels
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Due Date & Time
            Text(
                text = "Due Date & Time",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Quick Date selection chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickDateChip(label = "Today", onClick = {
                    val cal = Calendar.getInstance()
                    cal.set(Calendar.HOUR_OF_DAY, 18)
                    cal.set(Calendar.MINUTE, 0)
                    dueDate = cal.timeInMillis
                })
                QuickDateChip(label = "Tomorrow", onClick = {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 10)
                    cal.set(Calendar.MINUTE, 0)
                    dueDate = cal.timeInMillis
                })
                QuickDateChip(label = "Next Week", onClick = {
                    val cal = Calendar.getInstance()
                    cal.add(Calendar.DAY_OF_YEAR, 7)
                    cal.set(Calendar.HOUR_OF_DAY, 9)
                    cal.set(Calendar.MINUTE, 0)
                    dueDate = cal.timeInMillis
                })
                if (dueDate != null) {
                    QuickDateChip(label = "Clear Date", color = Color(0xFFEF4444), onClick = {
                        dueDate = null
                        reminderTime = null
                    })
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Date Button
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .testTag("pick_date_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dueDate?.let { dateFormat.format(Date(it)) } ?: "Set Date",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (dueDate != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (dueDate != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Time Button
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showTimePicker = true }
                        .testTag("pick_time_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = dueDate?.let { timeFormat.format(Date(it)) } ?: "Set Time",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (dueDate != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (dueDate != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(16.dp))

            // Reminders Section (Local Notification & Email Reminders)
            Text(
                text = "Reminders & Alerts",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Notification Reminder Toggle
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                                tint = IndigoPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Device Push Notification",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Alerts with sound and quick mark complete action",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hasNotificationReminder,
                            onCheckedChange = {
                                hasNotificationReminder = it
                                if (it && reminderTime == null) {
                                    reminderTime = dueDate ?: (System.currentTimeMillis() + 60 * 60 * 1000)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IndigoPrimary
                            ),
                            modifier = Modifier.testTag("notification_reminder_switch")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Email Reminder Toggle & Config
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Mail,
                                contentDescription = null,
                                tint = TealSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Email Reminder",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Send structured task breakdown to email",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hasEmailReminder,
                            onCheckedChange = { hasEmailReminder = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = TealSecondary
                            ),
                            modifier = Modifier.testTag("email_reminder_switch")
                        )
                    }

                    if (hasEmailReminder) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = emailRecipient,
                            onValueChange = { emailRecipient = it },
                            label = { Text("Recipient Email Address") },
                            placeholder = { Text("akshit.saini.dev@gmail.com") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("email_recipient_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TealSecondary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Lead Time Dropdown
                        ExposedDropdownMenuBox(
                            expanded = showLeadDropdown,
                            onExpandedChange = { showLeadDropdown = !showLeadDropdown }
                        ) {
                            OutlinedTextField(
                                value = leadTimeOptions.firstOrNull { it.first == emailLeadMinutes }?.second ?: "15 minutes before",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Send Time") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showLeadDropdown) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = TealSecondary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = showLeadDropdown,
                                onDismissRequest = { showLeadDropdown = false }
                            ) {
                                leadTimeOptions.forEach { (mins, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label) },
                                        onClick = {
                                            emailLeadMinutes = mins
                                            showLeadDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            Spacer(modifier = Modifier.height(16.dp))

            // Sub-tasks Editor Section
            SubTaskEditor(
                subtasks = subtasks,
                onSubtasksChanged = { subtasks = it }
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Save Task Button
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        // Calculate final reminder time if not set
                        val finalReminderTime = if (hasNotificationReminder) {
                            reminderTime ?: dueDate ?: System.currentTimeMillis()
                        } else null

                        onSave(
                            taskToEdit?.id ?: 0L,
                            title,
                            notes,
                            priority,
                            selectedLabelId,
                            dueDate,
                            finalReminderTime,
                            hasNotificationReminder,
                            hasEmailReminder,
                            emailRecipient,
                            emailLeadMinutes,
                            subtasks
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_task_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IndigoPrimary
                )
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (taskToEdit == null) "Create Task" else "Save Changes",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        AppDatePickerDialog(
            initialEpochMillis = dueDate,
            onDateSelected = { selectedEpoch ->
                val currentCal = Calendar.getInstance().apply {
                    if (dueDate != null) timeInMillis = dueDate!!
                }
                val newCal = Calendar.getInstance().apply {
                    timeInMillis = selectedEpoch
                    set(Calendar.HOUR_OF_DAY, currentCal.get(Calendar.HOUR_OF_DAY))
                    set(Calendar.MINUTE, currentCal.get(Calendar.MINUTE))
                }
                dueDate = newCal.timeInMillis
                if (hasNotificationReminder && reminderTime == null) {
                    reminderTime = dueDate
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        AppTimePickerDialog(
            initialEpochMillis = dueDate,
            onTimeSelected = { hour, minute ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = dueDate ?: System.currentTimeMillis()
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                }
                dueDate = cal.timeInMillis
                if (hasNotificationReminder && reminderTime == null) {
                    reminderTime = dueDate
                }
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    color: Color = IndigoPrimary,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}
