package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CalendarDate
import com.example.data.CalendarMarkerSummary
import com.example.data.KeralaCalendarRepository
import com.example.ui.components.MarkingsLegendCard
import com.example.ui.components.calendarSwipeNavigation
import com.example.ui.theme.AlmanacTheme
import com.example.ui.theme.FestivalArtworkImage
import com.example.ui.theme.MonthlyFestivalArtwork
import com.example.ui.theme.YearFestivalTheme
import com.example.ui.theme.getCombinedYearFestivalHighlights
import com.example.ui.theme.getMonthlyFestivalArtwork
import com.example.ui.theme.getYearFestivalTheme
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun YearViewScreen(
    visibleYear: Int,
    today: CalendarDate,
    calendarRepository: KeralaCalendarRepository,
    markersByDate: Map<String, CalendarMarkerSummary>,
    highlightDiaryActive: Boolean,
    highlightReminderActive: Boolean,
    onToggleDiaryHighlight: () -> Unit,
    onToggleReminderHighlight: () -> Unit,
    columns: Int = 2,
    onSelectYear: (Int) -> Unit,
    onPrevYear: () -> Unit = { onSelectYear(visibleYear - 1) },
    onNextYear: () -> Unit = { onSelectYear(visibleYear + 1) },
    onSelectMonth: (Int, Int) -> Unit,
    onOpenHolidayDay: (CalendarDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val yearHolidays = calendarRepository.getHolidaysForYear(visibleYear)
    val yearPrefix = "$visibleYear-"
    val diaryCount = markersByDate.count { (k, v) -> k.startsWith(yearPrefix) && v.hasDiary }
    val reminderCount = markersByDate.entries
        .filter { it.key.startsWith(yearPrefix) }
        .sumOf { it.value.reminderCount }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .calendarSwipeNavigation(
                swipeKey = visibleYear,
                onSwipeLeftNext = onNextYear,
                onSwipeRightPrevious = onPrevYear
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Dynamic All-Festivals-Combined Hero Portrait & Theme (changes automatically every year)
        val yearTheme = remember(visibleYear) { getYearFestivalTheme(visibleYear) }
        val combinedHighlights = remember(visibleYear, calendarRepository) {
            getCombinedYearFestivalHighlights(visibleYear, calendarRepository)
        }
        val monthlyArtworks = remember(visibleYear, yearHolidays) {
            val holidaysByMonth = yearHolidays.groupBy { it.date.month }
            (1..12).associateWith { m ->
                getMonthlyFestivalArtwork(
                    year = visibleYear,
                    month = m,
                    monthDays = holidaysByMonth[m].orEmpty()
                )
            }
        }
        val kollamSpan = remember(visibleYear, calendarRepository) {
            calendarRepository.getYearKollavarshamSpan(visibleYear)
        }
        Card(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, yearTheme.borderColor.copy(alpha = 0.75f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("year_combined_portrait_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(204.dp)
            ) {
                FestivalArtworkImage(
                    resId = yearTheme.imageRes,
                    contentDescription = "Combined Kerala festivals portrait for $visibleYear — ${yearTheme.themeNameEn}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    yearTheme.scrimTopColor,
                                    Color.Transparent,
                                    yearTheme.scrimBottomColor
                                )
                            )
                        )
                )
                Surface(
                    color = yearTheme.badgeContainerColor,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, yearTheme.accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "$visibleYear  •  ${yearTheme.themeNameEn}",
                        style = MaterialTheme.typography.labelSmall,
                        color = yearTheme.badgeTextColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_app_icon),
                        contentDescription = null,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "കേരള കലണ്ടർ $visibleYear",
                            style = MaterialTheme.typography.titleLarge,
                            color = yearTheme.accentColor,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "കൊല്ലവർഷം $kollamSpan  •  ${yearTheme.themeNameMl}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.94f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Combined Year Festivals quick-jump strip (tap any festival to open its month)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(combinedHighlights, key = { idx, item -> "${visibleYear}_${idx}_${item.label}" }) { _, item ->
                Surface(
                    color = yearTheme.cardTintColor,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, yearTheme.borderColor.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMonth(visibleYear, item.month) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = CalendarDate.MONTH_SHORT[item.month - 1],
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Year Selector Header with centered active year carousel (auto-includes any future year)
        val years = remember(visibleYear) {
            (minOf(KeralaCalendarRepository.MIN_YEAR, visibleYear)..maxOf(KeralaCalendarRepository.MAX_YEAR, visibleYear)).toList()
        }
        val selectedYearIndex = remember(visibleYear, years) {
            years.indexOf(visibleYear).coerceAtLeast(0)
        }
        val yearListState = rememberLazyListState(initialFirstVisibleItemIndex = selectedYearIndex)
        val coroutineScope = rememberCoroutineScope()
        var lastCenteredYear by remember { mutableIntStateOf(visibleYear) }
        LaunchedEffect(visibleYear) {
            if (visibleYear != lastCenteredYear) {
                yearListState.animateScrollToItem(index = selectedYearIndex, scrollOffset = 0)
                lastCenteredYear = visibleYear
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onPrevYear,
                modifier = Modifier.testTag("year_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous year",
                    tint = if (visibleYear > KeralaCalendarRepository.MIN_YEAR) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
            BoxWithConstraints(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val pillWidth = 70.dp
                val sidePadding = ((maxWidth - pillWidth) / 2).coerceAtLeast(0.dp)
                LazyRow(
                    state = yearListState,
                    contentPadding = PaddingValues(horizontal = sidePadding),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(years, key = { _, yr -> yr }) { idx, yr ->
                        val active = yr == visibleYear
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (active) 2.dp else 1.dp,
                                color = if (active) yearTheme.borderColor
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = if (active) 2.dp else 0.dp,
                            modifier = Modifier
                                .width(pillWidth)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onSelectYear(yr)
                                    coroutineScope.launch {
                                        yearListState.animateScrollToItem(index = idx, scrollOffset = 0)
                                    }
                                }
                                .testTag("year_select_$yr")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = yr.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
            IconButton(
                onClick = onNextYear,
                modifier = Modifier.testTag("year_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next year",
                    tint = if (visibleYear < KeralaCalendarRepository.MAX_YEAR) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
        Text(
            text = "Swipe left: Next year  •  Swipe right: Prev  •  Double-tap any date to open",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        // Year Summary Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            YearStatTile(
                label = "Diary Days",
                value = diaryCount.toString(),
                accent = almanac.diaryAccent,
                container = almanac.diaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f)
            )
            YearStatTile(
                label = "Reminders",
                value = reminderCount.toString(),
                accent = almanac.reminderAccent,
                container = almanac.reminderContainer.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f)
            )
            YearStatTile(
                label = "Holidays",
                value = yearHolidays.size.toString(),
                accent = almanac.holidayAccent,
                container = almanac.holidayWash,
                modifier = Modifier.weight(1f)
            )
        }

        MarkingsLegendCard(
            diaryCount = diaryCount,
            reminderCount = reminderCount,
            isDiaryActive = highlightDiaryActive,
            isReminderActive = highlightReminderActive,
            onToggleDiaryFilter = onToggleDiaryHighlight,
            onToggleReminderFilter = onToggleReminderHighlight
        )

        // Mini-Month Grid
        val chunkedMonths = (1..12).chunked(columns.coerceAtLeast(2))
        chunkedMonths.forEach { monthRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                monthRow.forEach { month ->
                    MiniMonthCard(
                        year = visibleYear,
                        month = month,
                        today = today,
                        artwork = monthlyArtworks[month] ?: getMonthlyFestivalArtwork(visibleYear, month),
                        yearTheme = yearTheme,
                        calendarRepository = calendarRepository,
                        markersByDate = markersByDate,
                        highlightDiaryActive = highlightDiaryActive,
                        highlightReminderActive = highlightReminderActive,
                        onClick = { onSelectMonth(visibleYear, month) },
                        onDoubleClickDate = onOpenHolidayDay,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (monthRow.size < columns) {
                    repeat(columns - monthRow.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // All 12 Monthly Specials Gallery for the selected year
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Monthly Specials  •  $visibleYear",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed((1..12).toList(), key = { _, m -> "${visibleYear}_special_$m" }) { _, month ->
                    val art = monthlyArtworks[month] ?: getMonthlyFestivalArtwork(visibleYear, month)
                    KeralaCultureMiniCard(
                        imageRes = art.imageRes,
                        variant = art.variant,
                        title = art.titleMl,
                        subtitle = "${CalendarDate.MONTH_SHORT[month - 1]} • ${art.landscapeTag}",
                        borderColor = yearTheme.borderColor.copy(alpha = 0.55f),
                        accentColor = art.accentColor,
                        scrimBottom = art.scrimBottomColor,
                        onClick = { onSelectMonth(visibleYear, month) },
                        modifier = Modifier.width(172.dp)
                    )
                }
            }
        }

        // Annual Holidays Directory (strictly per Kerala Gazette PDFs)
        if (yearHolidays.isNotEmpty()) {
            val publicHolidays = remember(yearHolidays) {
                yearHolidays.filterNot { it.isSunday || it.isSecondSaturday }
            }
            val weeklyOffFestivals = remember(yearHolidays) {
                yearHolidays.filter { it.isSunday || it.isSecondSaturday }
            }
            val restrictedHolidays = remember(visibleYear, calendarRepository) {
                calendarRepository.getRestrictedHolidaysForYear(visibleYear)
            }
            val bankHolidays = remember(visibleYear, calendarRepository) {
                calendarRepository.getBankHolidaysForYear(visibleYear)
            }
            val localHolidays = remember(visibleYear, calendarRepository) {
                calendarRepository.getLocalHolidaysForYear(visibleYear)
            }
            val yearNote = remember(visibleYear, calendarRepository) {
                calendarRepository.getYearNote(visibleYear)
            }
            val delhiHoliNote = remember(visibleYear, calendarRepository) {
                calendarRepository.getDelhiHoliNoteForYear(visibleYear)
            }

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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$visibleYear Kerala Public Holidays",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "All Sundays & Second Saturdays of each month are Closed Public Holidays.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    publicHolidays.forEachIndexed { idx, h ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(almanac.holidayWash)
                                .clickable { onOpenHolidayDay(h.date) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${idx + 1}. ${h.holidays.joinToString(" / ")}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = almanac.holidayAccent
                                )
                                Text(
                                    text = buildString {
                                        append(h.date.weekdayFull)
                                        append("  •  ")
                                        append(h.malayalamDateLabel)
                                        if (h.sakaDateLabel.isNotBlank()) {
                                            append("  •  Saka ")
                                            append(h.sakaDateLabel)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${h.date.day} ${h.date.monthShort}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (yearHolidays.any { h -> h.holidays.any { it.contains("*") } }) {
                        Text(
                            text = "* Subject to change depending on the appearance of the Moon.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    if (weeklyOffFestivals.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Festivals falling on Second Saturdays / Sundays",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        weeklyOffFestivals.forEachIndexed { idx, h ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(almanac.holidayWash.copy(alpha = 0.65f))
                                    .clickable { onOpenHolidayDay(h.date) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${h.holidays.joinToString(" / ")}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = almanac.holidayAccent
                                    )
                                    Text(
                                        text = buildString {
                                            append(if (h.isSecondSaturday) "Second Saturday" else "Sunday")
                                            append("  •  ")
                                            append(h.malayalamDateLabel)
                                            if (h.sakaDateLabel.isNotBlank()) {
                                                append("  •  Saka ")
                                                append(h.sakaDateLabel)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${h.date.day} ${h.date.monthShort}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (restrictedHolidays.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Restricted Holidays",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        restrictedHolidays.forEachIndexed { idx, rh ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(almanac.kasavuContainer.copy(alpha = 0.45f))
                                    .clickable { onOpenHolidayDay(rh.date) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${rh.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = almanac.onKasavuContainer
                                    )
                                    Text(
                                        text = "${rh.date.weekdayFull}  •  ${rh.eligibility}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${rh.date.day} ${rh.date.monthShort}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (bankHolidays.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Bank-only Holiday (NI Act)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        bankHolidays.forEach { (date, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                    .clickable { onOpenHolidayDay(date) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = "${date.day} ${date.monthShort}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (localHolidays.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Local District Holidays",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        localHolidays.forEachIndexed { idx, lh ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(almanac.kasavuContainer.copy(alpha = 0.45f))
                                    .clickable { onOpenHolidayDay(lh.date) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lh.titleMl.isNotBlank()) {
                                            "${idx + 1}. ${lh.titleEn} (${lh.titleMl})"
                                        } else {
                                            "${idx + 1}. ${lh.titleEn}"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = almanac.onKasavuContainer
                                    )
                                    if (lh.districts.isNotEmpty()) {
                                        Text(
                                            text = lh.districts.joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${lh.date.day} ${lh.date.monthShort}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (delhiHoliNote != null) {
                        Text(
                            text = delhiHoliNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (yearNote != null) {
                        Text(
                            text = "Note: $yearNote",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        } else {
            val yearNote = remember(visibleYear, calendarRepository) {
                calendarRepository.getYearNote(visibleYear)
            }
            if (yearNote != null) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = yearNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun YearStatTile(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MiniMonthCard(
    year: Int,
    month: Int,
    today: CalendarDate,
    artwork: MonthlyFestivalArtwork,
    yearTheme: YearFestivalTheme,
    calendarRepository: KeralaCalendarRepository,
    markersByDate: Map<String, CalendarMarkerSummary>,
    highlightDiaryActive: Boolean,
    highlightReminderActive: Boolean,
    onClick: () -> Unit,
    onDoubleClickDate: (CalendarDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors
    val firstDay = CalendarDate.firstDayOfMonth(year, month)
    val startOffset = firstDay.dayOfWeekIndex()
    val daysInMonth = CalendarDate.lengthOfMonth(year, month)
    val rows = (startOffset + daysInMonth + 6) / 7
    val monthPrefix = String.format(Locale.US, "%04d-%02d-", year, month)
    val diaryHits = markersByDate.count { (k, v) -> k.startsWith(monthPrefix) && v.hasDiary }
    val reminderHits = markersByDate.entries
        .filter { it.key.startsWith(monthPrefix) }
        .sumOf { it.value.reminderCount }

    val anyFilter = highlightDiaryActive || highlightReminderActive
    val monthMatches = !anyFilter ||
        (highlightDiaryActive && diaryHits > 0) ||
        (highlightReminderActive && reminderHits > 0)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = if (anyFilter && monthMatches) 1.5.dp else 1.dp,
            color = when {
                highlightDiaryActive && diaryHits > 0 -> almanac.diaryAccent
                highlightReminderActive && reminderHits > 0 -> almanac.reminderAccent
                else -> yearTheme.borderColor.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier
            .alpha(if (monthMatches) 1f else 0.42f)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("mini_month_${year}_$month")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact monthly-special portrait header inside every mini-month card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                FestivalArtworkImage(
                    resId = artwork.imageRes,
                    contentDescription = "${artwork.titleEn} — ${artwork.landscapeTag} ($year)",
                    contentScale = ContentScale.Crop,
                    variant = artwork.variant,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(artwork.variant.tintWash)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x20000000), artwork.scrimBottomColor)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = CalendarDate.MONTH_SHORT[month - 1].uppercase(),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = calendarRepository.getMonthMalayalamCompactSpan(year, month),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp
                            ),
                            color = artwork.accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (diaryHits > 0) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(almanac.diaryAccent)
                            )
                        }
                        if (reminderHits > 0) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .rotate(45f)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(almanac.reminderAccent)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp)
            ) {

            Row(modifier = Modifier.fillMaxWidth()) {
                CalendarDate.WEEKDAY_INITIAL.forEachIndexed { idx, letter ->
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (idx == 0) almanac.holidayAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            for (row in 0 until rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0 until 7) {
                        val d = row * 7 + col - startOffset + 1
                        if (d in 1..daysInMonth) {
                            val date = CalendarDate(year, month, d)
                            val details = calendarRepository.getDayDetails(date)
                            val marker = markersByDate[date.toIso()] ?: CalendarMarkerSummary()
                            val isToday = date == today

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .combinedClickable(
                                        onClick = onClick,
                                        onDoubleClick = { onDoubleClickDate(date) }
                                    )
                                    .padding(vertical = 1.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                highlightDiaryActive && marker.hasDiary -> almanac.diaryAccent
                                                highlightReminderActive && marker.hasReminder -> almanac.reminderAccent
                                                isToday -> almanac.kasavuContainer
                                                marker.hasDiary -> almanac.diaryContainer
                                                details.hasHoliday || details.isSecondSaturday -> almanac.holidayWash
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = d.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = if (isToday || details.isRedDay || marker.hasDiary || marker.hasReminder) FontWeight.Bold
                                        else FontWeight.Normal,
                                        color = when {
                                            (highlightDiaryActive && marker.hasDiary) ||
                                                (highlightReminderActive && marker.hasReminder) -> Color.White
                                            details.isRedDay -> almanac.holidayAccent
                                            marker.hasDiary -> almanac.onDiaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                if (marker.hasReminder) {
                                    Box(
                                        modifier = Modifier
                                            .size(3.5.dp)
                                            .rotate(45f)
                                            .background(almanac.reminderAccent)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.height(3.5.dp))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun KeralaCultureMiniCard(
    imageRes: Int,
    variant: com.example.ui.theme.NaturalPhotoVariant,
    title: String,
    subtitle: String,
    borderColor: Color,
    accentColor: Color,
    scrimBottom: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
        ) {
            FestivalArtworkImage(
                resId = imageRes,
                contentDescription = "$title — $subtitle",
                contentScale = ContentScale.Crop,
                variant = variant,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(variant.tintWash)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, scrimBottom)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
