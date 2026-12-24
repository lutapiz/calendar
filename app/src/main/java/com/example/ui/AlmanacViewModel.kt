package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalendarDate
import com.example.data.CalendarMarkerSummary
import com.example.data.CalendarViewMode
import com.example.data.DiaryAttachment
import com.example.data.DiaryEntry
import com.example.data.DiaryMood
import com.example.data.KeralaCalendarRepository
import com.example.data.KeralaDayDetails
import com.example.data.ReminderItem
import com.example.data.ReminderPriority
import com.example.data.UserDataRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    CALENDAR("Calendar"),
    DIARY("Diary"),
    REMINDERS("Reminders")
}

sealed interface DataState<out T> {
    data object Loading : DataState<Nothing>
    data class Success<T>(val data: T) : DataState<T>
    data class Error(val message: String) : DataState<Nothing>
}

sealed interface ReminderSyncEvent {
    data class Schedule(val reminder: ReminderItem) : ReminderSyncEvent
    data class Cancel(val reminderId: String) : ReminderSyncEvent
    data class SyncAll(val reminders: List<ReminderItem>) : ReminderSyncEvent
}

data class CalendarBoundaryAlert(
    val title: String,
    val message: String
)

class AlmanacViewModel(
    private val userDataRepository: UserDataRepository,
    val calendarRepository: KeralaCalendarRepository
) : ViewModel() {

    private val initialToday = CalendarDate.today().let {
        if (it.year in KeralaCalendarRepository.MIN_YEAR..KeralaCalendarRepository.MAX_YEAR) it
        else CalendarDate(2026, 12, 21)
    }

    private val _activeTab = MutableStateFlow(AppTab.CALENDAR)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _calendarMode = MutableStateFlow(CalendarViewMode.MONTH)
    val calendarMode: StateFlow<CalendarViewMode> = _calendarMode.asStateFlow()

    private val _selectedDate = MutableStateFlow(initialToday)
    val selectedDate: StateFlow<CalendarDate> = _selectedDate.asStateFlow()

    private val _visibleYear = MutableStateFlow(
        initialToday.year.coerceIn(KeralaCalendarRepository.MIN_YEAR, KeralaCalendarRepository.MAX_YEAR)
    )
    val visibleYear: StateFlow<Int> = _visibleYear.asStateFlow()

    private val _visibleMonth = MutableStateFlow(initialToday.month)
    val visibleMonth: StateFlow<Int> = _visibleMonth.asStateFlow()

    private val _diarySearchQuery = MutableStateFlow("")
    val diarySearchQuery: StateFlow<String> = _diarySearchQuery.asStateFlow()

    private val _diaryMoodFilter = MutableStateFlow<DiaryMood?>(null)
    val diaryMoodFilter: StateFlow<DiaryMood?> = _diaryMoodFilter.asStateFlow()

    private val _highlightDiaryActive = MutableStateFlow(false)
    val highlightDiaryActive: StateFlow<Boolean> = _highlightDiaryActive.asStateFlow()

    private val _highlightReminderActive = MutableStateFlow(false)
    val highlightReminderActive: StateFlow<Boolean> = _highlightReminderActive.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _reminderSyncEvents = MutableSharedFlow<ReminderSyncEvent>(extraBufferCapacity = 8)
    val reminderSyncEvents: SharedFlow<ReminderSyncEvent> = _reminderSyncEvents.asSharedFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _boundaryAlert = MutableStateFlow<CalendarBoundaryAlert?>(null)
    val boundaryAlert: StateFlow<CalendarBoundaryAlert?> = _boundaryAlert.asStateFlow()

    fun dismissBoundaryAlert() {
        _boundaryAlert.value = null
    }

    val diaryState: StateFlow<DataState<List<DiaryEntry>>> =
        userDataRepository.observeDiaryEntries()
            .map<List<DiaryEntry>, DataState<List<DiaryEntry>>> { DataState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing diary entries", error)
                emit(DataState.Error(error.message ?: "Failed to load diary entries."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Loading
            )

    val attachmentsByDate: StateFlow<Map<String, List<DiaryAttachment>>> =
        userDataRepository.observeAllAttachments()
            .map { list -> list.groupBy { it.dateIso } }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing diary attachments", error)
                emit(emptyMap())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyMap()
            )

    val remindersState: StateFlow<DataState<List<ReminderItem>>> =
        userDataRepository.observeReminders()
            .map<List<ReminderItem>, DataState<List<ReminderItem>>> { items ->
                _reminderSyncEvents.tryEmit(ReminderSyncEvent.SyncAll(items))
                DataState.Success(items)
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing reminders", error)
                emit(DataState.Error(error.message ?: "Failed to load reminders."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataState.Loading
            )

    val markersByDate: StateFlow<Map<String, CalendarMarkerSummary>> =
        combine(diaryState, remindersState) { diaryRes, remRes ->
            val diaries = (diaryRes as? DataState.Success)?.data.orEmpty()
            val reminders = (remRes as? DataState.Success)?.data.orEmpty()
            val map = mutableMapOf<String, CalendarMarkerSummary>()
            diaries.forEach { entry ->
                val existing = map[entry.dateIso] ?: CalendarMarkerSummary()
                map[entry.dateIso] = existing.copy(hasDiary = true)
            }
            reminders.forEach { rem ->
                val existing = map[rem.dateIso] ?: CalendarMarkerSummary()
                map[rem.dateIso] = existing.copy(
                    reminderCount = existing.reminderCount + 1,
                    activeReminderCount = existing.activeReminderCount + if (!rem.completed) 1 else 0
                )
            }
            map
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyMap()
        )

    fun getToday(): CalendarDate = CalendarDate.today()

    fun getDayDetails(date: CalendarDate): KeralaDayDetails = calendarRepository.getDayDetails(date)

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectViewMode(mode: CalendarViewMode) {
        _calendarMode.value = mode
        if (mode == CalendarViewMode.MONTH || mode == CalendarViewMode.YEAR) {
            _visibleYear.value = _selectedDate.value.year.coerceIn(
                KeralaCalendarRepository.MIN_YEAR,
                KeralaCalendarRepository.MAX_YEAR
            )
            _visibleMonth.value = _selectedDate.value.month
        }
    }

    fun selectDate(date: CalendarDate, switchToDayView: Boolean = false) {
        _selectedDate.value = date
        _visibleYear.value = date.year.coerceIn(
            KeralaCalendarRepository.MIN_YEAR,
            KeralaCalendarRepository.MAX_YEAR
        )
        _visibleMonth.value = date.month
        if (switchToDayView) {
            _activeTab.value = AppTab.CALENDAR
            _calendarMode.value = CalendarViewMode.DAY
        }
    }

    fun openMonth(year: Int, month: Int) {
        val safeYear = year.coerceIn(KeralaCalendarRepository.MIN_YEAR, KeralaCalendarRepository.MAX_YEAR)
        val safeMonth = month.coerceIn(1, 12)
        _visibleYear.value = safeYear
        _visibleMonth.value = safeMonth
        if (_selectedDate.value.year != safeYear || _selectedDate.value.month != safeMonth) {
            val clampedDay = _selectedDate.value.day.coerceAtMost(
                CalendarDate.lengthOfMonth(safeYear, safeMonth)
            )
            _selectedDate.value = CalendarDate(safeYear, safeMonth, clampedDay)
        }
        _activeTab.value = AppTab.CALENDAR
        _calendarMode.value = CalendarViewMode.MONTH
    }

    fun shiftDay(delta: Int) {
        val next = _selectedDate.value.plusDays(delta)
        val minDate = CalendarDate(KeralaCalendarRepository.MIN_YEAR, 1, 1)
        val maxDate = CalendarDate(KeralaCalendarRepository.MAX_YEAR, 12, 31)
        when {
            next > maxDate -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "End of Year Reached",
                message = "31 December ${KeralaCalendarRepository.MAX_YEAR} is the last available date in this Kerala Calendar."
            )
            next < minDate -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "Start of Calendar Reached",
                message = "1 January ${KeralaCalendarRepository.MIN_YEAR} is the earliest available date in this Kerala Calendar."
            )
            else -> selectDate(next, switchToDayView = false)
        }
    }

    fun shiftMonth(delta: Int) {
        val candidate = CalendarDate(_visibleYear.value, _visibleMonth.value, 1).plusMonths(delta)
        when {
            candidate.year > KeralaCalendarRepository.MAX_YEAR -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "End of Year Reached",
                message = "December ${KeralaCalendarRepository.MAX_YEAR} is the last available month in this Kerala Calendar."
            )
            candidate.year < KeralaCalendarRepository.MIN_YEAR -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "Start of Calendar Reached",
                message = "January ${KeralaCalendarRepository.MIN_YEAR} is the earliest available month in this Kerala Calendar."
            )
            else -> {
                _visibleYear.value = candidate.year
                _visibleMonth.value = candidate.month
            }
        }
    }

    fun shiftYear(delta: Int) {
        val candidate = _visibleYear.value + delta
        when {
            candidate > KeralaCalendarRepository.MAX_YEAR -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "End of Year Reached",
                message = "${KeralaCalendarRepository.MAX_YEAR} is the last available year in this Kerala Calendar."
            )
            candidate < KeralaCalendarRepository.MIN_YEAR -> _boundaryAlert.value = CalendarBoundaryAlert(
                title = "Start of Calendar Reached",
                message = "${KeralaCalendarRepository.MIN_YEAR} is the earliest available year in this Kerala Calendar."
            )
            else -> _visibleYear.value = candidate
        }
    }

    fun selectYear(year: Int) {
        _visibleYear.value = year.coerceIn(KeralaCalendarRepository.MIN_YEAR, KeralaCalendarRepository.MAX_YEAR)
    }

    fun jumpToToday() {
        selectDate(CalendarDate.today(), switchToDayView = false)
    }

    fun updateDiarySearch(query: String) {
        _diarySearchQuery.value = query
    }

    fun updateDiaryMoodFilter(mood: DiaryMood?) {
        _diaryMoodFilter.value = mood
    }

    fun toggleDiaryHighlight() {
        _highlightDiaryActive.value = !_highlightDiaryActive.value
    }

    fun toggleReminderHighlight() {
        _highlightReminderActive.value = !_highlightReminderActive.value
    }

    fun saveDiary(
        dateIso: String,
        title: String,
        content: String,
        importantInfo: String,
        mood: DiaryMood,
        locationName: String = "",
        locationLat: Double? = null,
        locationLng: Double? = null,
        addedAttachments: List<DiaryAttachment> = emptyList(),
        removedAttachmentIds: List<String> = emptyList(),
        hasRemainingExistingAttachments: Boolean = false,
        isExisting: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        val hasAnyContent = content.trim().isNotEmpty() ||
            locationName.trim().isNotEmpty() ||
            addedAttachments.isNotEmpty() ||
            hasRemainingExistingAttachments
        if (!hasAnyContent) {
            _snackbarEvents.tryEmit("Please write a note, add a location, or attach a photo/file.")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = userDataRepository.saveDiaryEntry(
                dateIso = dateIso,
                title = title,
                content = content,
                importantInfo = importantInfo,
                mood = mood,
                locationName = locationName,
                locationLat = locationLat,
                locationLng = locationLng,
                addedAttachments = addedAttachments,
                removedAttachmentIds = removedAttachmentIds
            )
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit(if (isExisting) "Diary updated locally" else "Diary saved locally for $dateIso")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't save diary entry.")
            }
        }
    }

    fun showMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun deleteDiary(dateIso: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = userDataRepository.deleteDiaryEntry(dateIso)
            _isSaving.value = false
            result.onSuccess {
                _snackbarEvents.tryEmit("Diary entry deleted")
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't delete diary entry.")
            }
        }
    }

    fun saveReminder(
        existingId: String?,
        dateIso: String,
        title: String,
        note: String,
        hour: Int,
        minute: Int,
        priority: ReminderPriority,
        completed: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (title.trim().isEmpty()) {
            _snackbarEvents.tryEmit("Please enter a reminder title.")
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            val result = userDataRepository.saveReminder(
                existingId = existingId,
                dateIso = dateIso,
                title = title,
                note = note,
                hour = hour,
                minute = minute,
                priority = priority,
                completed = completed
            )
            _isSaving.value = false
            result.onSuccess { item ->
                _reminderSyncEvents.tryEmit(ReminderSyncEvent.Schedule(item))
                _snackbarEvents.tryEmit(
                    if (existingId.isNullOrBlank()) "Reminder set for $dateIso" else "Reminder updated"
                )
                onSuccess()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't save reminder.")
            }
        }
    }

    fun toggleReminder(reminder: ReminderItem) {
        viewModelScope.launch {
            val nextCompleted = !reminder.completed
            val result = userDataRepository.toggleReminderCompleted(
                reminderId = reminder.id,
                completed = nextCompleted
            )
            result.onSuccess {
                if (nextCompleted) {
                    _reminderSyncEvents.tryEmit(ReminderSyncEvent.Cancel(reminder.id))
                } else {
                    _reminderSyncEvents.tryEmit(
                        ReminderSyncEvent.Schedule(reminder.copy(completed = false))
                    )
                }
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't update reminder.")
            }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            val result = userDataRepository.deleteReminder(reminderId)
            result.onSuccess {
                _reminderSyncEvents.tryEmit(ReminderSyncEvent.Cancel(reminderId))
                _snackbarEvents.tryEmit("Reminder deleted")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Couldn't delete reminder.")
            }
        }
    }

    suspend fun getSnapshotForBackup(): Pair<List<DiaryEntry>, List<ReminderItem>> =
        userDataRepository.getSnapshotForBackup()

    suspend fun mergeRestoredData(
        diaries: List<DiaryEntry>,
        reminders: List<ReminderItem>
    ): Result<Int> {
        val result = userDataRepository.mergeRestoredData(diaries, reminders)
        return result.map { activeReminders ->
            _reminderSyncEvents.tryEmit(ReminderSyncEvent.SyncAll(activeReminders))
            diaries.size + reminders.size
        }
    }

    private companion object {
        const val TAG = "AlmanacVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
