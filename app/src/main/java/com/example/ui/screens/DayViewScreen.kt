package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.data.CalendarDate
import com.example.data.DiaryAttachment
import com.example.data.DiaryEntry
import com.example.data.KeralaDayDetails
import com.example.data.MoonPhase
import com.example.data.ReminderItem
import com.example.ui.components.AttachmentFileRow
import com.example.ui.components.DiaryStatusChip
import com.example.ui.components.FullScreenImagePreviewDialog
import com.example.ui.components.LocalImageThumbnail
import com.example.ui.components.LocationPill
import com.example.ui.components.MoodBadge
import com.example.ui.components.MoonPhaseSymbol
import com.example.ui.components.PriorityBadge
import com.example.ui.components.ReminderActiveToggleButton
import com.example.ui.components.ReminderStatusChip
import com.example.ui.components.calendarSwipeNavigation
import com.example.ui.components.openAttachmentExternally
import com.example.ui.theme.AlmanacTheme

@Composable
fun DayViewScreen(
    dayDetails: KeralaDayDetails,
    today: CalendarDate,
    diaryEntry: DiaryEntry?,
    diaryAttachments: List<DiaryAttachment> = emptyList(),
    reminders: List<ReminderItem>,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDiaryEditor: () -> Unit,
    onOpenNewReminder: () -> Unit,
    onEditReminder: (ReminderItem) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val almanac = AlmanacTheme.colors
    val isToday = dayDetails.date == today
    var previewImage by remember { mutableStateOf<DiaryAttachment?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Signature Mathrubhumi-inspired Tear-Off Day Sheet Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(
                width = if (isToday) 1.6.dp else 1.dp,
                color = if (isToday) almanac.kasavuGold else MaterialTheme.colorScheme.outlineVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .calendarSwipeNavigation(
                    swipeKey = dayDetails.date.toIso(),
                    onSwipeLeftNext = onNextDay,
                    onSwipeRightPrevious = onPrevDay
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Vermilion top tear-off strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onPrevDay,
                        modifier = Modifier.testTag("day_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_day),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${dayDetails.date.monthFull.uppercase()} ${dayDetails.date.year}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${dayDetails.date.weekdayFull}  •  ${dayDetails.date.weekdayMalayalam}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                    IconButton(
                        onClick = onNextDay,
                        modifier = Modifier.testTag("day_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_day),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                // Giant Editorial Date & Malayalam Almanac Core
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Left corner: Kollavarsham date | Right corner: Moon phase symbol
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = almanac.kasavuContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "${dayDetails.malayalamDay} ${dayDetails.malayalamMonthScript}",
                                style = MaterialTheme.typography.labelMedium,
                                color = almanac.onKasavuContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (dayDetails.moonPhase != MoonPhase.NONE) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.dp, almanac.kasavuGold.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = dayDetails.moonPhase.malayalamLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    MoonPhaseSymbol(
                                        phase = dayDetails.moonPhase,
                                        size = 14.dp
                                    )
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isToday) {
                            Surface(
                                color = almanac.kasavuContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "TODAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = almanac.onKasavuContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (dayDetails.isSecondSaturday) {
                            Surface(
                                color = almanac.holidayWash,
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.dp, almanac.holidayAccent.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "2ND SAT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = almanac.holidayAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        } else if (dayDetails.isSunday) {
                            Surface(
                                color = almanac.holidayWash,
                                shape = RoundedCornerShape(50.dp),
                                border = BorderStroke(1.dp, almanac.holidayAccent.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = "SUNDAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = almanac.holidayAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }
                        if (diaryEntry != null) DiaryStatusChip()
                        if (reminders.isNotEmpty()) ReminderStatusChip(count = reminders.size)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = dayDetails.date.day.toString(),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 84.sp,
                            lineHeight = 86.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (dayDetails.isRedDay) almanac.holidayAccent
                        else MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = dayDetails.malayalamDateLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = almanac.kasavuGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            append("കൊല്ലവർഷം • ")
                            append(dayDetails.malayalamDateEnglish)
                            if (dayDetails.sakaDateLabel.isNotBlank()) {
                                append("  •  Saka ")
                                append(dayDetails.sakaDateLabel)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (dayDetails.hijriEraLabel.isNotBlank() || dayDetails.sakaMonthsLabel.isNotBlank()) {
                        Text(
                            text = buildString {
                                if (dayDetails.sakaMonthsLabel.isNotBlank()) {
                                    append("Saka: ")
                                    append(dayDetails.sakaMonthsLabel)
                                }
                                if (dayDetails.hijriEraLabel.isNotBlank()) {
                                    if (isNotEmpty()) append("  •  ")
                                    append("Hijri ")
                                    append(dayDetails.hijriEraLabel)
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                    if (dayDetails.moonPhaseNote.isNotBlank()) {
                        Text(
                            text = dayDetails.moonPhaseNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = almanac.kasavuGold,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    if (dayDetails.hasHoliday) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            color = almanac.holidayWash,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, almanac.holidayAccent.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Celebration,
                                    contentDescription = null,
                                    tint = almanac.holidayAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayDetails.holidays.joinToString("  •  "),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = almanac.holidayAccent,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (dayDetails.holidayMalayalamTitles.isNotEmpty()) {
                                        Text(
                                            text = dayDetails.holidayMalayalamTitles.joinToString("  •  "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = almanac.holidayAccent.copy(alpha = 0.88f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dayDetails.hasLocalHoliday) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = almanac.kasavuContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, almanac.kasavuGold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                dayDetails.localHolidays.forEach { lh ->
                                    Text(
                                        text = if (lh.titleMl.isNotBlank()) {
                                            "Local Holiday: ${lh.titleEn} (${lh.titleMl})"
                                        } else {
                                            "Local Holiday: ${lh.titleEn}"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = almanac.onKasavuContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (lh.districts.isNotEmpty()) {
                                        Text(
                                            text = lh.districts.joinToString(", "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (dayDetails.hasRestrictedHoliday) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = almanac.kasavuContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, almanac.kasavuGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                dayDetails.restrictedHolidays.forEach { rh ->
                                    Text(
                                        text = "Restricted Holiday: ${rh.name}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = almanac.onKasavuContainer,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = rh.eligibility,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (dayDetails.bankHolidayNote != null || dayDetails.isBankHolidayFlag) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = dayDetails.bankHolidayNote?.let { "Bank Holiday: $it" }
                                    ?: "Bank Holiday (Kerala Calendar)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    if (dayDetails.hasNotableEvents) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Observances & Events",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                dayDetails.notableEvents.forEach { ev ->
                                    Text(
                                        text = ev,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Panchanga row: Star (Nakshatra), Tithi, Paksham in Malayalam script
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlmanacInfoTile(
                            label = "നക്ഷത്രം / STAR",
                            value = dayDetails.starMalayalam,
                            subtitle = dayDetails.star,
                            modifier = Modifier.weight(1f)
                        )
                        AlmanacInfoTile(
                            label = "തിഥി / TITHI",
                            value = dayDetails.tithiMalayalam,
                            subtitle = dayDetails.tithi,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AlmanacInfoTile(
                            label = "പക്ഷം / PAKSHAM",
                            value = dayDetails.pakshamMalayalam,
                            subtitle = dayDetails.paksham,
                            modifier = Modifier.weight(1f)
                        )
                        AlmanacInfoTile(
                            label = "രാഹുകാലം / RAHU",
                            value = dayDetails.rahuKalam,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    // Sun times & secondary muhurtham strip
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SunTimeItem(
                                icon = Icons.Outlined.WbSunny,
                                label = "Sunrise",
                                time = dayDetails.sunrise
                            )
                            SunTimeItem(
                                icon = Icons.Outlined.WbTwilight,
                                label = "Sunset",
                                time = dayDetails.sunset
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Gulika Kalam",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dayDetails.gulikaKalam,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Diary Section (Indigo Identity)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(
                width = if (diaryEntry != null) 1.4.dp else 1.dp,
                color = if (diaryEntry != null) almanac.diaryAccent.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(almanac.diaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoStories,
                                contentDescription = null,
                                tint = almanac.diaryAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Daily Diary",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (diaryEntry != null) "Marked with indigo circle"
                                else "Add notes & important info",
                                style = MaterialTheme.typography.bodySmall,
                                color = almanac.diaryAccent
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenDiaryEditor,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, almanac.diaryAccent.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("day_diary_action_button")
                    ) {
                        Icon(
                            imageVector = if (diaryEntry != null) Icons.Outlined.Edit else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = almanac.diaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (diaryEntry != null) "Edit" else "Write",
                            color = almanac.diaryAccent
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (diaryEntry != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MoodBadge(mood = diaryEntry.moodEnum)
                        if (diaryEntry.title.isNotBlank()) {
                            Text(
                                text = diaryEntry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (diaryEntry.hasLocation) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LocationPill(
                            locationName = diaryEntry.locationName,
                            latitude = diaryEntry.locationLat,
                            longitude = diaryEntry.locationLng
                        )
                    }
                    if (diaryEntry.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = diaryEntry.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (diaryEntry.importantInfo.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = almanac.diaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "IMPORTANT INFO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = almanac.diaryAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = diaryEntry.importantInfo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = almanac.onDiaryContainer
                                )
                            }
                        }
                    }
                    val imageAttachments = diaryAttachments.filter { it.isImage }
                    val fileAttachments = diaryAttachments.filter { !it.isImage }
                    if (imageAttachments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "PHOTOS (${imageAttachments.size}) • Saved locally",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            imageAttachments.forEach { img ->
                                LocalImageThumbnail(
                                    attachment = img,
                                    size = 92.dp,
                                    onClick = { previewImage = img }
                                )
                            }
                        }
                    }
                    if (fileAttachments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "FILES (${fileAttachments.size}) • Saved locally",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            fileAttachments.forEach { file ->
                                AttachmentFileRow(
                                    attachment = file,
                                    onOpen = { openAttachmentExternally(context, file, onMessage) }
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .clickable { onOpenDiaryEditor() }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_diary_1797869991535),
                            contentDescription = stringResource(R.string.cd_empty_diary),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "No diary written yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tap here to capture important moments, notes, or reflections for ${dayDetails.date.formatMedium()}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Date Reminders Section (Amber Identity)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            border = BorderStroke(
                width = if (reminders.isNotEmpty()) 1.4.dp else 1.dp,
                color = if (reminders.isNotEmpty()) almanac.reminderAccent.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(almanac.reminderContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = almanac.reminderAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Date Reminders",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (reminders.isNotEmpty()) "Marked with amber diamond"
                                else "Get notified on this date",
                                style = MaterialTheme.typography.bodySmall,
                                color = almanac.reminderAccent
                            )
                        }
                    }
                    Button(
                        onClick = onOpenNewReminder,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = almanac.reminderAccent,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("day_add_reminder_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (reminders.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No reminders scheduled for ${dayDetails.date.formatMedium()}. Tap Add to set an alert.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        reminders.forEach { reminder ->
                            DayReminderRow(
                                reminder = reminder,
                                onToggle = { onToggleReminder(reminder) },
                                onEdit = { onEditReminder(reminder) },
                                onDelete = { onDeleteReminder(reminder.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    previewImage?.let { img ->
        FullScreenImagePreviewDialog(
            attachment = img,
            onDismiss = { previewImage = null }
        )
    }
}

@Composable
private fun AlmanacInfoTile(
    label: String,
    value: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SunTimeItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    time: String
) {
    val almanac = AlmanacTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = almanac.kasavuGold,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = time,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DayReminderRow(
    reminder: ReminderItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val almanac = AlmanacTheme.colors
    Surface(
        color = if (reminder.completed) MaterialTheme.colorScheme.surfaceContainerLow
        else almanac.reminderContainer.copy(alpha = 0.35f),
        shape = RoundedCornerShape(14.dp),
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
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (reminder.completed) Icons.Outlined.CheckCircle
                    else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (reminder.completed) "Mark incomplete" else "Mark done",
                    tint = if (reminder.completed) almanac.auspiciousGreen else almanac.reminderAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (reminder.completed) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = reminder.formattedTime,
                        style = MaterialTheme.typography.bodySmall,
                        color = almanac.reminderAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    PriorityBadge(priority = reminder.priorityEnum)
                }
                if (reminder.note.isNotBlank()) {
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
