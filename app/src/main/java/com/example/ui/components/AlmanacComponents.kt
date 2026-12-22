package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarViewDay
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalendarViewMode
import com.example.data.DiaryMood
import com.example.data.MoonPhase
import com.example.data.ReminderItem
import com.example.data.ReminderPriority
import com.example.ui.theme.AlmanacTheme

@Composable
fun CalendarViewModeSwitcher(
    selectedMode: CalendarViewMode,
    onSelectMode: (CalendarViewMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CalendarViewMode.entries.forEach { mode ->
                val isSelected = mode == selectedMode
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = spring(),
                    label = "mode_bg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(),
                    label = "mode_fg"
                )
                val icon: ImageVector = when (mode) {
                    CalendarViewMode.DAY -> Icons.Outlined.CalendarViewDay
                    CalendarViewMode.MONTH -> Icons.Outlined.CalendarViewMonth
                    CalendarViewMode.YEAR -> Icons.Outlined.DateRange
                }

                Surface(
                    color = bgColor,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("view_mode_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unmistakable side-by-side geometric markings:
 * - Indigo CIRCLE = Diary Written
 * - Amber DIAMOND = Reminder Set
 * - Crimson SMALL DOT = Official Holiday
 */
@Composable
fun DateMarkerRow(
    hasDiary: Boolean,
    hasReminder: Boolean,
    hasHoliday: Boolean = false,
    dotSize: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (hasDiary) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(almanac.diaryAccent)
            )
        }
        if (hasReminder) {
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .rotate(45f)
                    .clip(RoundedCornerShape(1.dp))
                    .background(almanac.reminderAccent)
            )
        }
        if (hasHoliday && !(hasDiary && hasReminder)) {
            Box(
                modifier = Modifier
                    .size((dotSize - 1.dp).coerceAtLeast(3.dp))
                    .clip(CircleShape)
                    .background(almanac.holidayAccent)
            )
        }
    }
}

/**
 * Interactive Markings & Active Highlight Filter Bar.
 * Tapping Diary or Reminder highlights those dates distinctly on the calendar grid.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkingsLegendCard(
    diaryCount: Int = 0,
    reminderCount: Int = 0,
    isDiaryActive: Boolean = false,
    isReminderActive: Boolean = false,
    onToggleDiaryFilter: (() -> Unit)? = null,
    onToggleReminderFilter: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onToggleDiaryFilter != null && onToggleReminderFilter != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActiveMarkerFilterButton(
                        label = if (diaryCount > 0) "Diary ($diaryCount)" else "Diary",
                        isActive = isDiaryActive,
                        activeColor = almanac.diaryAccent,
                        activeContainer = almanac.diaryContainer,
                        activeContent = almanac.onDiaryContainer,
                        marker = {
                            if (isDiaryActive) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(almanac.diaryAccent)
                                )
                            }
                        },
                        onClick = onToggleDiaryFilter,
                        testTag = "filter_diary_active_button",
                        modifier = Modifier.weight(1f)
                    )
                    ActiveMarkerFilterButton(
                        label = if (reminderCount > 0) "Reminders ($reminderCount)" else "Reminders",
                        isActive = isReminderActive,
                        activeColor = almanac.reminderAccent,
                        activeContainer = almanac.reminderContainer,
                        activeContent = almanac.onReminderContainer,
                        marker = {
                            if (isReminderActive) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .rotate(45f)
                                        .clip(RoundedCornerShape(1.dp))
                                        .background(almanac.reminderAccent)
                                )
                            }
                        },
                        onClick = onToggleReminderFilter,
                        testTag = "filter_reminder_active_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LegendItem(
                    marker = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(almanac.diaryAccent)
                        )
                    },
                    label = stringResource(R.string.legend_diary)
                )
                LegendItem(
                    marker = {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .rotate(45f)
                                .clip(RoundedCornerShape(1.dp))
                                .background(almanac.reminderAccent)
                        )
                    },
                    label = stringResource(R.string.legend_reminder)
                )
                LegendItem(
                    marker = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(almanac.holidayAccent)
                        )
                    },
                    label = stringResource(R.string.legend_holiday)
                )
                LegendItem(
                    marker = {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .border(1.6.dp, almanac.kasavuGold, CircleShape)
                        )
                    },
                    label = stringResource(R.string.legend_today)
                )
                LegendItem(
                    marker = { MoonPhaseSymbol(phase = MoonPhase.FULL, size = 10.dp) },
                    label = "Full Moon"
                )
                LegendItem(
                    marker = { MoonPhaseSymbol(phase = MoonPhase.FIRST_QUARTER, size = 10.dp) },
                    label = "Half Moon"
                )
                LegendItem(
                    marker = { MoonPhaseSymbol(phase = MoonPhase.NEW, size = 10.dp) },
                    label = "New Moon"
                )
            }
        }
    }
}

@Composable
private fun ActiveMarkerFilterButton(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    activeContainer: Color,
    activeContent: Color,
    marker: @Composable () -> Unit,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (isActive) activeColor else activeContainer.copy(alpha = 0.55f),
        animationSpec = spring(),
        label = "filter_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (isActive) Color.White else activeContent,
        animationSpec = spring(),
        label = "filter_fg"
    )
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) activeColor else activeColor.copy(alpha = 0.35f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            marker()
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isActive) "$label • Active" else label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dual persistent active action buttons for creating/editing Diary & Reminder on the selected date.
 */
@Composable
fun CalendarQuickActionDock(
    hasDiary: Boolean,
    reminderCount: Int,
    onOpenDiary: () -> Unit,
    onOpenReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = almanac.diaryAccent,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .shadow(4.dp, RoundedCornerShape(16.dp))
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenDiary() }
                .testTag("quick_action_diary_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (hasDiary) "Edit Diary" else "Diary",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (hasDiary) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }

        Surface(
            color = almanac.reminderAccent,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .shadow(4.dp, RoundedCornerShape(16.dp))
                .heightIn(min = 50.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenReminder() }
                .testTag("quick_action_reminder_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = if (reminderCount > 0) "Reminder ($reminderCount)" else "Reminder",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Tactile Active / Done toggle pill for individual reminders.
 */
@Composable
fun ReminderActiveToggleButton(
    isActive: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val bg by animateColorAsState(
        targetValue = if (isActive) almanac.reminderAccent else almanac.auspiciousContainer,
        animationSpec = spring(),
        label = "rem_toggle_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (isActive) Color.White else almanac.auspiciousGreen,
        animationSpec = spring(),
        label = "rem_toggle_fg"
    )
    Surface(
        color = bg,
        shape = RoundedCornerShape(50.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(50.dp))
            .clickable { onToggle() }
            .testTag("reminder_active_toggle_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.NotificationsActive
                else Icons.Rounded.NotificationsPaused,
                contentDescription = if (isActive) "Reminder active, tap to mark done"
                else "Reminder done, tap to reactivate",
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isActive) "Active" else "Done",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg
            )
        }
    }
}

@Composable
private fun LegendItem(
    marker: @Composable () -> Unit,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        marker()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun DiaryStatusChip(
    label: String = "Diary Note",
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = almanac.diaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.EditNote,
                contentDescription = null,
                tint = almanac.onDiaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = almanac.onDiaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ReminderStatusChip(
    count: Int,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = almanac.reminderContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = almanac.onReminderContainer,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (count == 1) "1 Reminder" else "$count Reminders",
                style = MaterialTheme.typography.labelSmall,
                color = almanac.onReminderContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun MoodBadge(
    mood: DiaryMood,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = almanac.diaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(50.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = almanac.diaryAccent,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = mood.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = almanac.onDiaryContainer
            )
        }
    }
}

@Composable
fun PriorityBadge(
    priority: ReminderPriority,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val (bg, fg) = when (priority) {
        ReminderPriority.HIGH -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ReminderPriority.NORMAL -> almanac.reminderContainer to almanac.onReminderContainer
        ReminderPriority.LOW -> MaterialTheme.colorScheme.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier
    ) {
        Text(
            text = priority.displayName.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun DueTodayReminderBanner(
    reminders: List<ReminderItem>,
    onOpenReminders: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = almanac.reminderContainer),
        border = BorderStroke(1.dp, almanac.reminderAccent.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenReminders() }
            .testTag("due_today_reminder_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(almanac.reminderAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = almanac.reminderAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (reminders.size == 1) "1 Reminder Due Today"
                    else "${reminders.size} Reminders Due Today",
                    style = MaterialTheme.typography.titleSmall,
                    color = almanac.onReminderContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = reminders.first().let { "${it.formattedTime} • ${it.title}" },
                    style = MaterialTheme.typography.bodySmall,
                    color = almanac.onReminderContainer.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss banner",
                    tint = almanac.onReminderContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Crisp geometric moon-phase glyph drawn with Compose Canvas for exact clarity at any size:
 * - FULL: bright golden-ivory disc with subtle gold outline
 * - NEW: dark slate disc
 * - FIRST_QUARTER: right half lit, left half dark
 * - LAST_QUARTER: left half lit, right half dark
 */
@Composable
fun MoonPhaseSymbol(
    phase: MoonPhase,
    size: Dp = 10.dp,
    modifier: Modifier = Modifier
) {
    if (phase == MoonPhase.NONE) return
    val litColor = Color(0xFFF6D97C)
    val darkColor = Color(0xFF2E3338)
    val rimColor = Color(0xFF9C7214)

    Canvas(modifier = modifier.size(size)) {
        val diameter = minOf(this.size.width, this.size.height)
        val strokeW = (diameter * 0.1f).coerceAtLeast(0.8f)
        val inset = strokeW / 2f
        val innerDiameter = diameter - strokeW
        val topLeft = Offset(inset, inset)
        val arcSize = Size(innerDiameter, innerDiameter)
        val radius = innerDiameter / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        when (phase) {
            MoonPhase.FULL -> {
                drawCircle(color = litColor, radius = radius, center = center)
                drawCircle(
                    color = rimColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
            }
            MoonPhase.NEW -> {
                drawCircle(color = darkColor, radius = radius, center = center)
                drawCircle(
                    color = darkColor.copy(alpha = 0.65f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
            }
            MoonPhase.FIRST_QUARTER -> {
                drawCircle(color = darkColor, radius = radius, center = center)
                drawArc(
                    color = litColor,
                    startAngle = -90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawCircle(
                    color = rimColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
            }
            MoonPhase.LAST_QUARTER -> {
                drawCircle(color = darkColor, radius = radius, center = center)
                drawArc(
                    color = litColor,
                    startAngle = 90f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = arcSize
                )
                drawCircle(
                    color = rimColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = strokeW)
                )
            }
            MoonPhase.NONE -> Unit
        }
    }
}

/**
 * Horizontal swipe navigation:
 * - Swipe LEFT -> Next date / month / year
 * - Swipe RIGHT -> Previous date / month / year
 */
fun Modifier.calendarSwipeNavigation(
    swipeKey: Any?,
    onSwipeLeftNext: () -> Unit,
    onSwipeRightPrevious: () -> Unit
): Modifier = composed {
    val thresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val currentOnNext by rememberUpdatedState(onSwipeLeftNext)
    val currentOnPrev by rememberUpdatedState(onSwipeRightPrevious)
    var totalDrag by remember(swipeKey) { mutableFloatStateOf(0f) }

    this.pointerInput(swipeKey) {
        detectHorizontalDragGestures(
            onDragStart = { totalDrag = 0f },
            onDragCancel = { totalDrag = 0f },
            onDragEnd = {
                if (totalDrag <= -thresholdPx) {
                    currentOnNext()
                } else if (totalDrag >= thresholdPx) {
                    currentOnPrev()
                }
                totalDrag = 0f
            },
            onHorizontalDrag = { _, dragAmount ->
                totalDrag += dragAmount
            }
        )
    }
}
