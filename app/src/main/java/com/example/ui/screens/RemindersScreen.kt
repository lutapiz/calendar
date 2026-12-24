package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalendarDate
import com.example.data.KeralaCalendarRepository
import com.example.data.ReminderItem
import com.example.ui.DataState
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ReminderActiveToggleButton
import com.example.ui.theme.AlmanacTheme

@Composable
fun RemindersScreen(
    remindersState: DataState<List<ReminderItem>>,
    today: CalendarDate,
    notificationsEnabled: Boolean,
    exactAlarmsAllowed: Boolean = true,
    calendarRepository: KeralaCalendarRepository,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit = {},
    onNewReminder: () -> Unit,
    onEditReminder: (ReminderItem) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onOpenDate: (CalendarDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val todayIso = today.toIso()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Summary Header
        Surface(
            color = almanac.reminderContainer.copy(alpha = 0.6f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, almanac.reminderAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Date Reminders",
                        style = MaterialTheme.typography.headlineSmall,
                        color = almanac.onReminderContainer
                    )
                    val activeCount = (remindersState as? DataState.Success)?.data?.count { !it.completed } ?: 0
                    Text(
                        text = if (activeCount == 1) "1 active • Amber diamond marker"
                        else "$activeCount active • Amber diamond marker",
                        style = MaterialTheme.typography.bodySmall,
                        color = almanac.reminderAccent
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = almanac.reminderAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Permission callout on Android 13+ when denied
        if (!notificationsEnabled) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, almanac.reminderAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        tint = almanac.reminderAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Reminder Alerts",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Allow notifications so date reminders alert you right on time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onRequestNotificationPermission,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Allow")
                    }
                }
            }
        }

        // Exact alarm callout on Android 12+ so reminders fire on the exact minute with alarm tone
        if (!exactAlarmsAllowed) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, almanac.reminderAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = almanac.reminderAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Allow Exact Alarms",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Lets reminders wake the screen and ring at the exact minute even when closed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = onRequestExactAlarmPermission,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Enable")
                    }
                }
            }
        }

        when (remindersState) {
            is DataState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = almanac.reminderAccent)
                }
            }

            is DataState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = remindersState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is DataState.Success -> {
                val all = remindersState.data
                if (all.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = almanac.reminderAccent,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Reminders Scheduled",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Set a reminder for any date from 2019 to 2027. Reminder dates are clearly marked with an amber diamond on the calendar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onNewReminder,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = almanac.reminderAccent,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("empty_add_reminder_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add First Reminder")
                            }
                        }
                    }
                } else {
                    val dueToday = all.filter { !it.completed && it.dateIso == todayIso }
                    val upcoming = all.filter { !it.completed && it.dateIso > todayIso }
                    val pastPending = all.filter { !it.completed && it.dateIso < todayIso }
                    val completed = all.filter { it.completed }

                    if (dueToday.isNotEmpty()) {
                        ReminderGroupSection(
                            title = "Due Today (${dueToday.size})",
                            accent = MaterialTheme.colorScheme.primary,
                            items = dueToday,
                            calendarRepository = calendarRepository,
                            onEdit = onEditReminder,
                            onToggle = onToggleReminder,
                            onDelete = onDeleteReminder,
                            onOpenDate = onOpenDate
                        )
                    }
                    if (pastPending.isNotEmpty()) {
                        ReminderGroupSection(
                            title = "Earlier Pending (${pastPending.size})",
                            accent = almanac.holidayAccent,
                            items = pastPending,
                            calendarRepository = calendarRepository,
                            onEdit = onEditReminder,
                            onToggle = onToggleReminder,
                            onDelete = onDeleteReminder,
                            onOpenDate = onOpenDate
                        )
                    }
                    if (upcoming.isNotEmpty()) {
                        ReminderGroupSection(
                            title = "Upcoming (${upcoming.size})",
                            accent = almanac.reminderAccent,
                            items = upcoming,
                            calendarRepository = calendarRepository,
                            onEdit = onEditReminder,
                            onToggle = onToggleReminder,
                            onDelete = onDeleteReminder,
                            onOpenDate = onOpenDate
                        )
                    }
                    if (completed.isNotEmpty()) {
                        ReminderGroupSection(
                            title = "Completed (${completed.size})",
                            accent = almanac.auspiciousGreen,
                            items = completed,
                            calendarRepository = calendarRepository,
                            onEdit = onEditReminder,
                            onToggle = onToggleReminder,
                            onDelete = onDeleteReminder,
                            onOpenDate = onOpenDate
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderGroupSection(
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    items: List<ReminderItem>,
    calendarRepository: KeralaCalendarRepository,
    onEdit: (ReminderItem) -> Unit,
    onToggle: (ReminderItem) -> Unit,
    onDelete: (String) -> Unit,
    onOpenDate: (CalendarDate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accent,
            fontWeight = FontWeight.Bold
        )
        items.forEach { reminder ->
            val date = CalendarDate.parseIso(reminder.dateIso)
            val malDate = date?.let { calendarRepository.getDayDetails(it).malayalamDateLabel }.orEmpty()
            ReminderCard(
                reminder = reminder,
                date = date,
                malayalamDate = malDate,
                onEdit = { onEdit(reminder) },
                onToggle = { onToggle(reminder) },
                onDelete = { onDelete(reminder.id) },
                onOpenDate = { if (date != null) onOpenDate(date) }
            )
        }
    }
}

@Composable
private fun ReminderCard(
    reminder: ReminderItem,
    date: CalendarDate?,
    malayalamDate: String,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onOpenDate: () -> Unit
) {
    val almanac = AlmanacTheme.colors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.completed) MaterialTheme.colorScheme.surfaceContainerLow
            else MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            1.dp,
            if (reminder.completed) MaterialTheme.colorScheme.outlineVariant
            else almanac.reminderAccent.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (reminder.completed) Icons.Outlined.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (reminder.completed) "Mark incomplete" else "Mark done",
                    tint = if (reminder.completed) almanac.auspiciousGreen else almanac.reminderAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (reminder.completed) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reminder.formattedTime,
                        style = MaterialTheme.typography.labelLarge,
                        color = almanac.reminderAccent
                    )
                    PriorityBadge(priority = reminder.priorityEnum)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (malayalamDate.isNotBlank()) "${reminder.dateIso}  •  $malayalamDate"
                    else reminder.dateIso,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenDate() }
                )
                if (reminder.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reminder.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            ReminderActiveToggleButton(
                isActive = !reminder.completed,
                onToggle = onToggle
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
