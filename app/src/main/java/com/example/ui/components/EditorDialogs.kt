package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AttachmentType
import com.example.data.CalendarDate
import com.example.data.DiaryAttachment
import com.example.data.DiaryEntry
import com.example.data.DiaryMood
import com.example.data.KeralaDayDetails
import com.example.data.ReminderItem
import com.example.data.ReminderPriority
import com.example.data.local.LocalAttachmentStorage
import com.example.data.local.LocationHelper
import com.example.ui.theme.AlmanacTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryEditorSheet(
    dayDetails: KeralaDayDetails,
    existingEntry: DiaryEntry?,
    existingAttachments: List<DiaryAttachment>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        content: String,
        importantInfo: String,
        mood: DiaryMood,
        locationName: String,
        locationLat: Double?,
        locationLng: Double?,
        addedAttachments: List<DiaryAttachment>,
        removedAttachmentIds: List<String>,
        hasRemainingExistingAttachments: Boolean
    ) -> Unit,
    onMessage: (String) -> Unit = {},
    onDelete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storage = remember(context) { LocalAttachmentStorage(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val almanac = AlmanacTheme.colors

    val dateIso = dayDetails.date.toIso()
    var title by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.title.orEmpty())
    }
    var content by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.content.orEmpty())
    }
    var importantInfo by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.importantInfo.orEmpty())
    }
    var mood by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.moodEnum ?: DiaryMood.PEACEFUL)
    }
    var locationName by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.locationName.orEmpty())
    }
    var locationLat by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.locationLat)
    }
    var locationLng by remember(dateIso, existingEntry?.id) {
        mutableStateOf(existingEntry?.locationLng)
    }
    var isFetchingLocation by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val addedAttachments = remember(dateIso, existingEntry?.id) { mutableStateListOf<DiaryAttachment>() }
    val removedIds = remember(dateIso, existingEntry?.id) { mutableStateListOf<String>() }
    var previewImage by remember { mutableStateOf<DiaryAttachment?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val displayedAttachments = existingAttachments.filter { it.id !in removedIds } + addedAttachments
    val displayedImages = displayedAttachments.filter { it.isImage }
    val displayedFiles = displayedAttachments.filter { !it.isImage }

    fun discardAndDismiss() {
        addedAttachments.forEach { storage.deleteLocalFile(it.localPath) }
        addedAttachments.clear()
        onDismiss()
    }

    fun fetchDeviceLocation() {
        isFetchingLocation = true
        localError = null
        scope.launch {
            val result = LocationHelper.fetchCurrentPlace(context)
            isFetchingLocation = false
            result.onSuccess { place ->
                locationName = place.displayName
                locationLat = place.latitude
                locationLng = place.longitude
            }.onFailure { err ->
                localError = err.message ?: "Unable to fetch location. Type it manually instead."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            fetchDeviceLocation()
        } else {
            localError = "Location permission denied. You can still type a place name manually."
        }
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isImportingMedia = true
        localError = null
        scope.launch {
            var failureMessage: String? = null
            uris.forEach { uri ->
                val result = storage.importUri(uri, dateIso, AttachmentType.IMAGE)
                result.onSuccess { addedAttachments.add(it) }
                    .onFailure { failureMessage = it.message ?: "Could not import photo." }
            }
            isImportingMedia = false
            if (failureMessage != null) localError = failureMessage
        }
    }

    // Zero-permission Storage Access Framework document picker
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isImportingMedia = true
        localError = null
        scope.launch {
            var failureMessage: String? = null
            uris.forEach { uri ->
                val result = storage.importUri(uri, dateIso, AttachmentType.FILE)
                result.onSuccess { addedAttachments.add(it) }
                    .onFailure { failureMessage = it.message ?: "Could not import file." }
            }
            isImportingMedia = false
            if (failureMessage != null) localError = failureMessage
        }
    }

    val canSave = (content.trim().isNotEmpty() ||
        locationName.trim().isNotEmpty() ||
        displayedAttachments.isNotEmpty()) && !isSaving && !isImportingMedia

    ModalBottomSheet(
        onDismissRequest = { discardAndDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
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
                    Surface(
                        color = almanac.diaryContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = almanac.diaryAccent,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (existingEntry != null) "Edit Daily Diary" else "New Daily Diary",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${dayDetails.date.formatReadable()}  •  ${dayDetails.malayalamDateLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (existingEntry != null && onDelete != null) {
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("delete_diary_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Mood for the Day",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DiaryMood.entries.forEach { item ->
                    val selected = mood == item
                    FilterChip(
                        selected = selected,
                        onClick = { mood = item },
                        label = { Text(item.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = almanac.diaryContainer,
                            selectedLabelColor = almanac.onDiaryContainer
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Headline (optional)") },
                placeholder = { Text("e.g., Family visit & temple morning") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = content,
                onValueChange = { if (it.length <= 5000) content = it },
                label = { Text("Daily Notes") },
                placeholder = { Text("Write about your day, thoughts, events, and memories...") },
                minLines = 4,
                maxLines = 9,
                shape = RoundedCornerShape(14.dp),
                supportingText = { Text("${content.length} / 5000") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_content_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = importantInfo,
                onValueChange = { if (it.length <= 1000) importantInfo = it },
                label = { Text("Important Info & Highlights (optional)") },
                placeholder = { Text("Key dates, receipts, contact info, or takeaways...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_important_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(14.dp))

            // Location Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Location",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            fetchDeviceLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isFetchingLocation,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("diary_use_location_button")
                ) {
                    if (isFetchingLocation) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = almanac.auspiciousGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                            tint = almanac.auspiciousGreen,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFetchingLocation) "Locating..." else "Use Current Location",
                        color = almanac.auspiciousGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedTextField(
                value = locationName,
                onValueChange = {
                    if (it.length <= 180) {
                        locationName = it
                        if (it.isBlank()) {
                            locationLat = null
                            locationLng = null
                        }
                    }
                },
                label = { Text("Place or Address (optional)") },
                placeholder = { Text("e.g., Kochi, Kerala or Home") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = almanac.auspiciousGreen
                    )
                },
                trailingIcon = {
                    if (locationName.isNotEmpty() || locationLat != null) {
                        IconButton(onClick = {
                            locationName = ""
                            locationLat = null
                            locationLng = null
                        }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear location")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                supportingText = if (locationLat != null && locationLng != null) {
                    {
                        Text(
                            "GPS saved locally: ${LocationHelper.formatCoordinates(locationLat!!, locationLng!!)}"
                        )
                    }
                } else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("diary_location_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Local Images & Files Section
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Images & Files",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Copied privately onto this device",
                        style = MaterialTheme.typography.labelSmall,
                        color = almanac.diaryAccent
                    )
                }
                if (isImportingMedia) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = almanac.diaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isImportingMedia,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, almanac.diaryAccent.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("diary_add_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        tint = almanac.diaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Photo", color = almanac.diaryAccent)
                }

                OutlinedButton(
                    onClick = { filePickerLauncher.launch(arrayOf("*/*")) },
                    enabled = !isImportingMedia,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, almanac.kasavuGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("diary_add_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AttachFile,
                        contentDescription = null,
                        tint = almanac.kasavuGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add File", color = almanac.kasavuGold)
                }
            }

            if (localError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (displayedImages.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    displayedImages.forEach { img ->
                        LocalImageThumbnail(
                            attachment = img,
                            size = 84.dp,
                            onClick = { previewImage = img },
                            onRemove = {
                                if (addedAttachments.remove(img)) {
                                    storage.deleteLocalFile(img.localPath)
                                } else {
                                    removedIds.add(img.id)
                                }
                            }
                        )
                    }
                }
            }

            if (displayedFiles.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedFiles.forEach { file ->
                        AttachmentFileRow(
                            attachment = file,
                            onOpen = { openAttachmentExternally(context, file, onMessage) },
                            onRemove = {
                                if (addedAttachments.remove(file)) {
                                    storage.deleteLocalFile(file.localPath)
                                } else {
                                    removedIds.add(file.id)
                                }
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { discardAndDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = {
                        val remainingExisting = existingAttachments.any { it.id !in removedIds }
                        onSave(
                            title,
                            content,
                            importantInfo,
                            mood,
                            locationName,
                            locationLat,
                            locationLng,
                            addedAttachments.toList(),
                            removedIds.toList(),
                            remainingExisting
                        )
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = almanac.diaryAccent,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp)
                        .testTag("save_diary_button")
                ) {
                    Text(if (isSaving) "Saving..." else stringResource(R.string.action_save_diary))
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

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Diary Entry?") },
            text = { Text("This will remove your diary note, location, and locally attached photos/files for ${dayDetails.date.formatReadable()}.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        addedAttachments.forEach { storage.deleteLocalFile(it.localPath) }
                        addedAttachments.clear()
                        onDelete()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    initialDate: CalendarDate,
    existingReminder: ReminderItem?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        date: CalendarDate,
        title: String,
        note: String,
        hour: Int,
        minute: Int,
        priority: ReminderPriority
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val almanac = AlmanacTheme.colors

    var targetDate by remember(existingReminder?.id, initialDate) {
        mutableStateOf(
            existingReminder?.dateIso?.let { CalendarDate.parseIso(it) } ?: initialDate
        )
    }
    var title by remember(existingReminder?.id) {
        mutableStateOf(existingReminder?.title.orEmpty())
    }
    var note by remember(existingReminder?.id) {
        mutableStateOf(existingReminder?.note.orEmpty())
    }
    var hour by remember(existingReminder?.id) {
        mutableIntStateOf(existingReminder?.hourInt ?: 9)
    }
    var minute by remember(existingReminder?.id) {
        mutableIntStateOf(existingReminder?.minuteInt ?: 0)
    }
    var priority by remember(existingReminder?.id) {
        mutableStateOf(existingReminder?.priorityEnum ?: ReminderPriority.NORMAL)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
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
                    Surface(
                        color = almanac.reminderContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = almanac.reminderAccent,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (existingReminder != null) "Edit Reminder" else "Set Reminder",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Amber diamond marking • Saved locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = almanac.reminderAccent
                        )
                    }
                }
                if (existingReminder != null && onDelete != null) {
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.testTag("delete_reminder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date selector card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { targetDate = targetDate.minusDays(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_day)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Date",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = targetDate.formatReadable(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { targetDate = targetDate.plusDays(1) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_day)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time selector card
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Alert Time",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CalendarDate.formatTime12Hour(hour, minute),
                            style = MaterialTheme.typography.titleLarge,
                            color = almanac.reminderAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { hour = (hour + 23) % 24 }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Previous hour")
                        }
                        Text("Hr", style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { hour = (hour + 1) % 24 }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Next hour")
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = { minute = (minute + 55) % 60 }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Subtract 5 minutes")
                        }
                        Text("Min", style = MaterialTheme.typography.labelMedium)
                        IconButton(onClick = { minute = (minute + 5) % 60 }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add 5 minutes")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 120) title = it },
                label = { Text("Reminder Title *") },
                placeholder = { Text("e.g., Pay electricity bill, Birthday wish...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_title_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = note,
                onValueChange = { if (it.length <= 500) note = it },
                label = { Text("Note (optional)") },
                placeholder = { Text("Extra details to show in the notification...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_note_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Priority",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ReminderPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = almanac.reminderContainer,
                            selectedLabelColor = almanac.onReminderContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = { onSave(targetDate, title, note, hour, minute, priority) },
                    enabled = title.trim().isNotEmpty() && !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = almanac.reminderAccent,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 50.dp)
                        .testTag("save_reminder_button")
                ) {
                    Text(if (isSaving) "Saving..." else stringResource(R.string.action_save_reminder))
                }
            }
        }
    }

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Reminder?") },
            text = { Text("This reminder and its scheduled alert will be removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
