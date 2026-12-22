package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalendarDate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import com.example.data.DiaryAttachment
import com.example.data.DiaryEntry
import com.example.data.DiaryMood
import com.example.data.KeralaCalendarRepository
import com.example.ui.DataState
import com.example.ui.components.MoodBadge
import com.example.ui.theme.AlmanacTheme

@Composable
fun DiaryListScreen(
    diaryState: DataState<List<DiaryEntry>>,
    attachmentsByDate: Map<String, List<DiaryAttachment>> = emptyMap(),
    searchQuery: String,
    moodFilter: DiaryMood?,
    calendarRepository: KeralaCalendarRepository,
    onSearchChange: (String) -> Unit,
    onMoodFilterChange: (DiaryMood?) -> Unit,
    onWriteToday: () -> Unit,
    onOpenEntry: (CalendarDate) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val almanac = AlmanacTheme.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header summary card
        Surface(
            color = almanac.diaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, almanac.diaryAccent.copy(alpha = 0.3f)),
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
                        text = "Personal Daily Diary",
                        style = MaterialTheme.typography.headlineSmall,
                        color = almanac.onDiaryContainer
                    )
                    val total = (diaryState as? DataState.Success)?.data?.size ?: 0
                    Text(
                        text = if (total == 1) "1 date saved locally • Indigo circle marker"
                        else "$total dates saved locally • Indigo circle marker",
                        style = MaterialTheme.typography.bodySmall,
                        color = almanac.diaryAccent
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = almanac.diaryAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        // Search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search diary notes, location, or info...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("diary_search_input")
        )

        // Mood filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = moodFilter == null,
                onClick = { onMoodFilterChange(null) },
                label = { Text("All") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = almanac.diaryContainer,
                    selectedLabelColor = almanac.onDiaryContainer
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            )
            DiaryMood.entries.forEach { mood ->
                FilterChip(
                    selected = moodFilter == mood,
                    onClick = { onMoodFilterChange(if (moodFilter == mood) null else mood) },
                    label = { Text(mood.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = almanac.diaryContainer,
                        selectedLabelColor = almanac.onDiaryContainer
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        when (diaryState) {
            is DataState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = almanac.diaryAccent)
                }
            }

            is DataState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = diaryState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            is DataState.Success -> {
                val filtered = diaryState.data.filter { entry ->
                    val matchesMood = moodFilter == null || entry.moodEnum == moodFilter
                    val q = searchQuery.trim().lowercase()
                    val matchesQuery = q.isEmpty() ||
                        entry.title.lowercase().contains(q) ||
                        entry.content.lowercase().contains(q) ||
                        entry.importantInfo.lowercase().contains(q) ||
                        entry.locationName.lowercase().contains(q) ||
                        entry.dateIso.contains(q)
                    matchesMood && matchesQuery
                }

                if (filtered.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_diary_1797869991535),
                                contentDescription = stringResource(R.string.cd_empty_diary),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (diaryState.data.isEmpty()) "Your Diary Awaits"
                                else "No matching entries",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (diaryState.data.isEmpty()) {
                                    "Write notes, memories, or important daily info. Every diary date gets a distinct indigo circle on the calendar."
                                } else {
                                    "Try clearing your search or switching mood filters."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (diaryState.data.isEmpty()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onWriteToday,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = almanac.diaryAccent,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Write Today's Diary")
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filtered.forEach { entry ->
                            val date = CalendarDate.parseIso(entry.dateIso)
                            val malDate = date?.let { calendarRepository.getDayDetails(it).malayalamDateLabel }.orEmpty()
                            val entryAttachments = attachmentsByDate[entry.dateIso].orEmpty()
                            DiaryEntryCard(
                                entry = entry,
                                date = date,
                                malayalamDate = malDate,
                                photoCount = entryAttachments.count { it.isImage },
                                fileCount = entryAttachments.count { !it.isImage },
                                onOpen = { if (date != null) onOpenEntry(date) },
                                onDelete = { onDeleteEntry(entry.dateIso) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryEntryCard(
    entry: DiaryEntry,
    date: CalendarDate?,
    malayalamDate: String,
    photoCount: Int,
    fileCount: Int,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val almanac = AlmanacTheme.colors
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, almanac.diaryAccent.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(almanac.diaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = date?.day?.toString() ?: "--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = almanac.onDiaryContainer
                            )
                            Text(
                                text = date?.monthShort?.uppercase() ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = almanac.diaryAccent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.title.ifBlank { date?.formatReadable() ?: entry.dateIso },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = almanac.kasavuGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (malayalamDate.isNotBlank()) "${entry.dateIso}  •  $malayalamDate"
                                else entry.dateIso,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (entry.content.isNotBlank()) {
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MoodBadge(mood = entry.moodEnum)
                if (entry.hasLocation) {
                    Surface(
                        color = almanac.auspiciousContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = almanac.auspiciousGreen,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = entry.locationName.ifBlank { "Location" },
                                style = MaterialTheme.typography.labelSmall,
                                color = almanac.auspiciousGreen,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (photoCount > 0) {
                    Surface(
                        color = almanac.diaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = almanac.diaryAccent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$photoCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = almanac.onDiaryContainer
                            )
                        }
                    }
                }
                if (fileCount > 0) {
                    Surface(
                        color = almanac.kasavuContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = null,
                                tint = almanac.onKasavuContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$fileCount",
                                style = MaterialTheme.typography.labelSmall,
                                color = almanac.onKasavuContainer
                            )
                        }
                    }
                }
                if (entry.importantInfo.isNotBlank()) {
                    Surface(
                        color = almanac.kasavuContainer,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "Key Info",
                            style = MaterialTheme.typography.labelSmall,
                            color = almanac.onKasavuContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
