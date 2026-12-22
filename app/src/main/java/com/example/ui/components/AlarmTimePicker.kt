package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CalendarDate
import com.example.ui.theme.AlmanacTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

private val HOUR_12_VALUES = (1..12).toList()
private val MINUTE_VALUES = (0..59).toList()
private val PERIOD_VALUES = listOf("AM", "PM")

/**
 * Combined time-entry + single-value scrollable wheel / dropdown selector supporting every minute (00..59).
 * Typing a valid hour/minute updates the scroll wheel, and scrolling up/down inside a column
 * changes only the single displayed value while keeping the text columns in sync.
 */
@Composable
fun AlarmTimePickerCard(
    hour24: Int,
    minute: Int,
    onTimeChange: (hour24: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val safeHour24 = hour24.coerceIn(0, 23)
    val safeMinute = minute.coerceIn(0, 59)

    val isPm = safeHour24 >= 12
    val hour12 = when {
        safeHour24 == 0 -> 12
        safeHour24 > 12 -> safeHour24 - 12
        else -> safeHour24
    }

    var hourText by remember { mutableStateOf(String.format(Locale.US, "%02d", hour12)) }
    var minuteText by remember { mutableStateOf(String.format(Locale.US, "%02d", safeMinute)) }
    var hourFocused by remember { mutableStateOf(false) }
    var minuteFocused by remember { mutableStateOf(false) }

    fun toHour24(h12: Int, pm: Boolean): Int = when {
        pm && h12 == 12 -> 12
        pm -> h12 + 12
        !pm && h12 == 12 -> 0
        else -> h12
    }

    // Keep manual entry text synchronized with wheel / dropdown changes when not actively editing
    LaunchedEffect(hour12, hourFocused) {
        if (!hourFocused) {
            hourText = String.format(Locale.US, "%02d", hour12)
        }
    }
    LaunchedEffect(safeMinute, minuteFocused) {
        if (!minuteFocused) {
            minuteText = String.format(Locale.US, "%02d", safeMinute)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row with live formatted alarm preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Alarm,
                        contentDescription = null,
                        tint = almanac.reminderAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Alert Time",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = almanac.reminderContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = CalendarDate.formatTime12Hour(safeHour24, safeMinute),
                        style = MaterialTheme.typography.labelLarge,
                        color = almanac.onReminderContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 1. Direct manual entry columns (HH : MM  AM/PM)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Enter time manually",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            hourText = digits
                            val parsed = digits.toIntOrNull()
                            if (parsed != null && parsed in 1..12) {
                                onTimeChange(toHour24(parsed, isPm), safeMinute)
                            }
                        },
                        singleLine = true,
                        label = { Text("Hour") },
                        placeholder = { Text("09") },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = almanac.reminderAccent,
                            focusedLabelColor = almanac.reminderAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focusState ->
                                hourFocused = focusState.isFocused
                                if (!focusState.isFocused) {
                                    val parsed = hourText.toIntOrNull()?.coerceIn(1, 12) ?: hour12
                                    hourText = String.format(Locale.US, "%02d", parsed)
                                    onTimeChange(toHour24(parsed, isPm), safeMinute)
                                }
                            }
                            .testTag("reminder_hour_input")
                    )

                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = almanac.reminderAccent,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(2)
                            minuteText = digits
                            val parsed = digits.toIntOrNull()
                            if (parsed != null && parsed in 0..59) {
                                onTimeChange(safeHour24, parsed)
                            }
                        },
                        singleLine = true,
                        label = { Text("Minute") },
                        placeholder = { Text("00") },
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Bold
                        ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = almanac.reminderAccent,
                            focusedLabelColor = almanac.reminderAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focusState ->
                                minuteFocused = focusState.isFocused
                                if (!focusState.isFocused) {
                                    val parsed = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: safeMinute
                                    minuteText = String.format(Locale.US, "%02d", parsed)
                                    onTimeChange(safeHour24, parsed)
                                }
                            }
                            .testTag("reminder_minute_input")
                    )

                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodChipButton(
                        label = "AM",
                        selected = !isPm,
                        onClick = { onTimeChange(toHour24(hour12, false), safeMinute) },
                        testTag = "reminder_am_button",
                        modifier = Modifier.weight(1f)
                    )
                    PeriodChipButton(
                        label = "PM",
                        selected = isPm,
                        onClick = { onTimeChange(toHour24(hour12, true), safeMinute) },
                        testTag = "reminder_pm_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Single-value scrollable wheel / dropdown columns (shows only the selected value)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Scroll up/down or tap to pick (every minute 00–59)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SingleValueScrollDropdown(
                        label = "Hour",
                        items = HOUR_12_VALUES.map { String.format(Locale.US, "%02d", it) },
                        selectedIndex = (hour12 - 1).coerceIn(0, 11),
                        onSelectedIndexChange = { idx ->
                            val newH12 = HOUR_12_VALUES[idx]
                            onTimeChange(toHour24(newH12, isPm), safeMinute)
                        },
                        testTag = "reminder_hour_wheel",
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = almanac.reminderAccent,
                        modifier = Modifier.padding(top = 18.dp)
                    )
                    SingleValueScrollDropdown(
                        label = "Minute",
                        items = MINUTE_VALUES.map { String.format(Locale.US, "%02d", it) },
                        selectedIndex = safeMinute.coerceIn(0, 59),
                        onSelectedIndexChange = { idx ->
                            onTimeChange(safeHour24, MINUTE_VALUES[idx])
                        },
                        testTag = "reminder_minute_wheel",
                        modifier = Modifier.weight(1f)
                    )
                    SingleValueScrollDropdown(
                        label = "AM/PM",
                        items = PERIOD_VALUES,
                        selectedIndex = if (isPm) 1 else 0,
                        onSelectedIndexChange = { idx ->
                            onTimeChange(toHour24(hour12, idx == 1), safeMinute)
                        },
                        testTag = "reminder_ampm_wheel",
                        modifier = Modifier.weight(0.95f)
                    )
                }
            }

            Text(
                text = "Plays your default alarm tone, wakes the screen, and fires even when the app is closed.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeriodChipButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = if (selected) almanac.reminderAccent else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (selected) almanac.reminderAccent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Displays ONLY the single currently selected value inside a bounded 56.dp window.
 * Scrolling vertically inside the window smoothly changes the displayed value and snaps cleanly.
 * Tapping opens a dropdown selection list for rapid jumping.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SingleValueScrollDropdown(
    label: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val safeIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val currentOnChange by rememberUpdatedState(onSelectedIndexChange)
    var dropdownExpanded by remember { mutableStateOf(false) }

    // Sync wheel position whenever value changes externally (manual entry or dropdown pick)
    LaunchedEffect(safeIndex) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != safeIndex) {
            listState.scrollToItem(safeIndex)
        }
    }

    // Update selected value as user scrolls upwards/downwards inside the single-number window
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                if (listState.isScrollInProgress && index in items.indices) {
                    currentOnChange(index)
                }
            }
    }

    // Ensure final snapped index is emitted when scroll settles
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling) {
                    val idx = listState.firstVisibleItemIndex
                    if (idx in items.indices) {
                        currentOnChange(idx)
                    }
                }
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.4.dp, almanac.reminderAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clipToBounds()
                ) {
                    LazyColumn(
                        state = listState,
                        flingBehavior = flingBehavior,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        itemsIndexed(items) { index, value ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clickable { dropdownExpanded = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = almanac.reminderAccent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Subtle scroll direction hints (top & bottom chevrons)
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = almanac.reminderAccent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 1.dp)
                            .size(14.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = almanac.reminderAccent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 1.dp)
                            .size(14.dp)
                    )
                    // Small dropdown cue on the right side
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = "Open $label list",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                modifier = Modifier
                    .heightIn(max = 260.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            ) {
                items.forEachIndexed { index, value ->
                    val isSelected = index == safeIndex
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) almanac.reminderAccent else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        onClick = {
                            dropdownExpanded = false
                            onSelectedIndexChange(index)
                        },
                        modifier = Modifier.background(
                            if (isSelected) almanac.reminderContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(0.dp))
    }
}
