package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalendarDate
import com.example.data.CalendarMarkerSummary
import com.example.data.DiaryEntry
import com.example.data.KeralaCalendarRepository
import com.example.data.KeralaDayDetails
import com.example.data.MoonPhase
import com.example.data.ReminderItem
import com.example.ui.components.DateMarkerRow
import com.example.ui.components.DiaryStatusChip
import com.example.ui.components.MarkingsLegendCard
import com.example.ui.components.MoonPhaseSymbol
import com.example.ui.components.ReminderStatusChip
import com.example.ui.components.calendarSwipeNavigation
import com.example.ui.theme.AlmanacTheme
import com.example.ui.theme.FestivalArtworkImage
import com.example.ui.theme.getMonthlyFestivalArtwork
import java.util.Locale

@Composable
fun MonthViewScreen(
    visibleYear: Int,
    visibleMonth: Int,
    selectedDate: CalendarDate,
    today: CalendarDate,
    calendarRepository: KeralaCalendarRepository,
    markersByDate: Map<String, CalendarMarkerSummary>,
    selectedDayDiary: DiaryEntry?,
    selectedDayReminders: List<ReminderItem>,
    highlightDiaryActive: Boolean,
    highlightReminderActive: Boolean,
    onToggleDiaryHighlight: () -> Unit,
    onToggleReminderHighlight: () -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (CalendarDate) -> Unit,
    onOpenDayView: (CalendarDate) -> Unit,
    onOpenDiaryEditor: () -> Unit,
    onOpenNewReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val firstDay = CalendarDate.firstDayOfMonth(visibleYear, visibleMonth)
    val startOffset = firstDay.dayOfWeekIndex() // 0 = Sun
    val daysInMonth = CalendarDate.lengthOfMonth(visibleYear, visibleMonth)
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val malHeader = calendarRepository.getMonthMalayalamHeader(visibleYear, visibleMonth)
    val eraSubtitle = calendarRepository.getMonthEraSubtitle(visibleYear, visibleMonth)
    val monthHolidays = calendarRepository.getHolidaysForMonth(visibleYear, visibleMonth)
    val monthLocalHolidays = calendarRepository.getLocalHolidaysForMonth(visibleYear, visibleMonth)
    val monthNotableEvents = calendarRepository.getNotableEventsForMonth(visibleYear, visibleMonth)
    val selectedDetails = calendarRepository.getDayDetails(selectedDate)

    val monthPrefix = String.format(Locale.US, "%04d-%02d-", visibleYear, visibleMonth)
    val monthDiaryCount = markersByDate.count { (k, v) -> k.startsWith(monthPrefix) && v.hasDiary }
    val monthReminderCount = markersByDate.entries
        .filter { it.key.startsWith(monthPrefix) }
        .sumOf { it.value.reminderCount }

    val canGoPrev = !(visibleYear == KeralaCalendarRepository.MIN_YEAR && visibleMonth == 1)
    val canGoNext = !(visibleYear == KeralaCalendarRepository.MAX_YEAR && visibleMonth == 12)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Wall-Calendar Month Grid Card (Swipe Left = Next Month, Swipe Right = Prev Month)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .calendarSwipeNavigation(
                    swipeKey = "$visibleYear-$visibleMonth",
                    onSwipeLeftNext = onNextMonth,
                    onSwipeRightPrevious = onPrevMonth
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Kerala Monthly Special Occasion Portrait Banner (adapts dynamically per year & month)
                val monthArtwork = remember(visibleYear, visibleMonth, monthHolidays) {
                    getMonthlyFestivalArtwork(
                        year = visibleYear,
                        month = visibleMonth,
                        monthDays = monthHolidays
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                ) {
                    FestivalArtworkImage(
                        resId = monthArtwork.imageRes,
                        contentDescription = "${monthArtwork.titleEn} — ${monthArtwork.landscapeTag} ($visibleYear)",
                        contentScale = ContentScale.Crop,
                        variant = monthArtwork.variant,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(monthArtwork.variant.tintWash)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x28000000),
                                        Color.Transparent,
                                        monthArtwork.scrimBottomColor
                                    )
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = Color(0xBA0D1D16),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, monthArtwork.accentColor.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = "${monthArtwork.badgeText}  •  ${monthArtwork.landscapeTag}",
                                style = MaterialTheme.typography.labelSmall,
                                color = monthArtwork.accentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = Color(0x9A0D1D16),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${monthArtwork.variant.moodLabel} • $visibleYear",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${monthArtwork.titleMl}  •  ${monthArtwork.titleEn}",
                                style = MaterialTheme.typography.titleSmall,
                                color = monthArtwork.accentColor,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = monthArtwork.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.94f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Image(
                            painter = painterResource(id = R.drawable.img_kerala_app_icon),
                            contentDescription = null,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }

                // Header banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onPrevMonth,
                        modifier = Modifier.testTag("month_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_month),
                            tint = if (canGoPrev) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${CalendarDate.MONTH_FULL[visibleMonth - 1].uppercase()} $visibleYear",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = malHeader,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                        if (eraSubtitle != null) {
                            Text(
                                text = eraSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                            )
                        }
                    }
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("month_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_month),
                            tint = if (canGoNext) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.45f)
                        )
                    }
                }

                // Weekday strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    CalendarDate.WEEKDAY_SHORT.forEachIndexed { idx, dayName ->
                        Text(
                            text = dayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (idx == 0) almanac.holidayAccent
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Month cells
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val rows = totalCells / 7
                    for (row in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (col in 0 until 7) {
                                val index = row * 7 + col
                                val dayNumber = index - startOffset + 1
                                if (dayNumber in 1..daysInMonth) {
                                    val cellDate = CalendarDate(visibleYear, visibleMonth, dayNumber)
                                    val details = calendarRepository.getDayDetails(cellDate)
                                    val marker = markersByDate[cellDate.toIso()] ?: CalendarMarkerSummary()
                                    val anyFilterOn = highlightDiaryActive || highlightReminderActive
                                    val matchesFilter = !anyFilterOn ||
                                        (highlightDiaryActive && marker.hasDiary) ||
                                        (highlightReminderActive && marker.hasReminder)

                                    MonthDateCell(
                                        details = details,
                                        isSelected = cellDate == selectedDate,
                                        isToday = cellDate == today,
                                        marker = marker,
                                        emphasizeDiary = highlightDiaryActive && marker.hasDiary,
                                        emphasizeReminder = highlightReminderActive && marker.hasReminder,
                                        dimmed = anyFilterOn && !matchesFilter && cellDate != selectedDate,
                                        onClick = { onSelectDate(cellDate) },
                                        onDoubleClick = { onOpenDayView(cellDate) },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Box(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    Text(
                        text = "Swipe left: Next month  •  Swipe right: Prev  •  Double-tap date to open",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp)
                    )
                }
            }
        }

        // Interactive Diary / Reminder Active Filter & Legend Card
        MarkingsLegendCard(
            diaryCount = monthDiaryCount,
            reminderCount = monthReminderCount,
            isDiaryActive = highlightDiaryActive,
            isReminderActive = highlightReminderActive,
            onToggleDiaryFilter = onToggleDiaryHighlight,
            onToggleReminderFilter = onToggleReminderHighlight
        )

        // Selected Day Summary Sheet Preview
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = selectedDetails.date.formatReadable(),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (selectedDetails.isRedDay) almanac.holidayAccent
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${selectedDetails.malayalamDateLabel}  •  ${selectedDetails.starMalayalam}  •  ${selectedDetails.tithiMalayalam}",
                            style = MaterialTheme.typography.bodySmall,
                            color = almanac.kasavuGold,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenDayView(selectedDate) }
                            .testTag("open_day_sheet_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Open full day view",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Day Wise",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (selectedDetails.hasHoliday || selectedDetails.weeklyOffLabel != null) {
                    Surface(
                        color = almanac.holidayWash,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Celebration,
                                contentDescription = null,
                                tint = almanac.holidayAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val labelParts = buildList {
                                if (selectedDetails.hasHoliday) add(selectedDetails.holidays.joinToString(" • "))
                                selectedDetails.weeklyOffLabel?.let { add(it) }
                            }
                            Text(
                                text = labelParts.joinToString("  •  "),
                                style = MaterialTheme.typography.labelLarge,
                                color = almanac.holidayAccent
                            )
                        }
                    }
                }

                if (selectedDayDiary != null || selectedDayReminders.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedDayDiary != null) DiaryStatusChip()
                        if (selectedDayReminders.isNotEmpty()) {
                            ReminderStatusChip(count = selectedDayReminders.size)
                        }
                    }
                }

                if (selectedDayDiary != null) {
                    Surface(
                        color = almanac.diaryContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = selectedDayDiary.title.ifBlank { "Diary Entry" },
                                style = MaterialTheme.typography.titleSmall,
                                color = almanac.onDiaryContainer
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = selectedDayDiary.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (selectedDayReminders.isNotEmpty()) {
                    Surface(
                        color = almanac.reminderContainer.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            selectedDayReminders.take(2).forEach { rem ->
                                Text(
                                    text = "${rem.formattedTime}  •  ${rem.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = almanac.onReminderContainer,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Quick action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDiaryEditor,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, almanac.diaryAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("month_diary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = almanac.diaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedDayDiary != null) "Edit Diary" else "Add Diary",
                            color = almanac.diaryAccent,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onOpenNewReminder,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = almanac.reminderAccent,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("month_reminder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reminder", maxLines = 1)
                    }
                }
            }
        }

        // Holidays & Observances in this Month
        if (monthHolidays.isNotEmpty() || monthLocalHolidays.isNotEmpty() || monthNotableEvents.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Public Holidays & Observances",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "All Sundays & Second Saturday are Closed Public Holidays.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    monthHolidays.forEach { holiday ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(almanac.holidayWash)
                                .clickable { onOpenDayView(holiday.date) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = holiday.date.day.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = holiday.holidays.joinToString(" • "),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = almanac.holidayAccent
                                )
                                if (holiday.holidayMalayalamTitles.isNotEmpty()) {
                                    Text(
                                        text = holiday.holidayMalayalamTitles.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = almanac.holidayAccent.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    text = "${holiday.date.weekdayShort}  •  ${holiday.malayalamDateLabel}  •  ${holiday.starMalayalam}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (monthLocalHolidays.isNotEmpty()) {
                        Text(
                            text = "Local Holidays",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        monthLocalHolidays.forEach { lh ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(almanac.kasavuContainer.copy(alpha = 0.5f))
                                    .clickable { onOpenDayView(lh.date) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${lh.date.day}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = almanac.onKasavuContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(28.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lh.titleMl.isNotBlank()) "${lh.titleEn} (${lh.titleMl})" else lh.titleEn,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = almanac.onKasavuContainer
                                    )
                                    if (lh.districts.isNotEmpty()) {
                                        Text(
                                            text = lh.districts.joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (monthNotableEvents.isNotEmpty()) {
                        Text(
                            text = "Notable Observances",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        monthNotableEvents.forEach { (evDate, events) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { onOpenDayView(evDate) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${evDate.day}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(28.dp)
                                )
                                Text(
                                    text = events.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthDateCell(
    details: KeralaDayDetails,
    isSelected: Boolean,
    isToday: Boolean,
    marker: CalendarMarkerSummary,
    emphasizeDiary: Boolean,
    emphasizeReminder: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
    onDoubleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val backgroundColor = when {
        emphasizeDiary && !emphasizeReminder -> almanac.diaryContainer
        emphasizeReminder && !emphasizeDiary -> almanac.reminderContainer
        emphasizeDiary && emphasizeReminder -> almanac.diaryContainer.copy(alpha = 0.85f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        details.hasHoliday || details.isSecondSaturday -> almanac.holidayWash
        details.isSunday -> almanac.holidayWash.copy(alpha = 0.48f)
        else -> Color.Transparent
    }
    val borderColor = when {
        emphasizeDiary && !emphasizeReminder -> almanac.diaryAccent
        emphasizeReminder && !emphasizeDiary -> almanac.reminderAccent
        isSelected -> MaterialTheme.colorScheme.primary
        isToday -> almanac.kasavuGold
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected || isToday || emphasizeDiary || emphasizeReminder) 1.6.dp else 0.dp

    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .aspectRatio(0.86f)
            .alpha(if (dimmed) 0.35f else 1f)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, RoundedCornerShape(10.dp))
                else Modifier
            )
            .combinedClickable(
                onClick = onClick,
                onDoubleClick = onDoubleClick
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top row: Left corner = Kollavarsham Malayalam date | Right corner = Moon phase symbol
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (details.malayalamDay == 1) details.malayalamMonthScript else details.malayalamDay.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                    fontSize = if (details.malayalamDay == 1) MaterialTheme.typography.labelSmall.fontSize * 0.66f
                    else MaterialTheme.typography.labelSmall.fontSize * 0.88f,
                    lineHeight = MaterialTheme.typography.labelSmall.lineHeight * 0.85f
                ),
                color = if (details.malayalamDay == 1) almanac.kasavuGold
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                fontWeight = if (details.malayalamDay == 1) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (details.moonPhase != MoonPhase.NONE) {
                MoonPhaseSymbol(
                    phase = details.moonPhase,
                    size = 9.dp
                )
            }
        }
        Text(
            text = details.date.day.toString(),
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (isSelected || isToday || details.isRedDay || emphasizeDiary || emphasizeReminder) FontWeight.Bold else FontWeight.Medium,
            color = when {
                emphasizeDiary && !emphasizeReminder -> almanac.onDiaryContainer
                emphasizeReminder && !emphasizeDiary -> almanac.onReminderContainer
                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                details.isRedDay -> almanac.holidayAccent
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
        Box(
            modifier = Modifier.height(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (marker.hasDiary || marker.hasReminder || details.hasHoliday || details.isSecondSaturday) {
                DateMarkerRow(
                    hasDiary = marker.hasDiary,
                    hasReminder = marker.hasReminder,
                    hasHoliday = details.hasHoliday || details.isSecondSaturday,
                    dotSize = 6.dp
                )
            }
        }
    }
}

