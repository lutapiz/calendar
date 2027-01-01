package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.cloud.CloudBackupInfo
import com.example.cloud.CloudBackupPrefs
import com.example.cloud.CloudBackupRepository
import com.example.cloud.CloudBackupScheduler
import com.example.data.CalendarDate
import com.example.data.CalendarViewMode
import com.example.data.ReminderItem
import com.example.reminders.PublicHolidayNotificationPrefs
import com.example.reminders.PublicHolidayNotificationScheduler
import com.example.reminders.ReminderScheduler
import com.example.security.AppLockAuthHelper
import com.example.security.AppLockSession
import com.example.security.LockAvailability
import com.example.security.rememberAppLockAuthenticator
import com.example.ui.AlmanacViewModel
import com.example.ui.AppTab
import com.example.ui.DataState
import com.example.ui.ReminderSyncEvent
import com.example.ui.components.AppMenuDrawerContent
import com.example.ui.components.CalendarQuickActionDock
import com.example.ui.components.CalendarViewModeSwitcher
import com.example.ui.components.CloudBackupSheet
import com.example.ui.components.DiaryEditorSheet
import com.example.ui.components.DueTodayReminderBanner
import com.example.ui.components.ReminderEditorSheet
import com.example.ui.theme.AlmanacTheme
import com.example.cloud.LocalBackupJson
import com.example.cloud.getFirebaseAuthOrNull
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeralaCalendarApp(
    viewModel: AlmanacViewModel,
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {},
    isAppLockEnabled: Boolean = false,
    onAppLockChanged: (Boolean) -> Unit = {},
    initialOpenReminders: Boolean = false,
    initialDateIso: String? = null
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val calendarMode by viewModel.calendarMode.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val visibleYear by viewModel.visibleYear.collectAsStateWithLifecycle()
    val visibleMonth by viewModel.visibleMonth.collectAsStateWithLifecycle()
    val diaryState by viewModel.diaryState.collectAsStateWithLifecycle()
    val attachmentsByDate by viewModel.attachmentsByDate.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val markersByDate by viewModel.markersByDate.collectAsStateWithLifecycle()
    val diarySearchQuery by viewModel.diarySearchQuery.collectAsStateWithLifecycle()
    val diaryMoodFilter by viewModel.diaryMoodFilter.collectAsStateWithLifecycle()
    val highlightDiaryActive by viewModel.highlightDiaryActive.collectAsStateWithLifecycle()
    val highlightReminderActive by viewModel.highlightReminderActive.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val boundaryAlert by viewModel.boundaryAlert.collectAsStateWithLifecycle()

    val today = remember { viewModel.getToday() }
    val almanac = AlmanacTheme.colors

    var showDiaryEditor by remember { mutableStateOf(false) }
    var showReminderEditor by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var dismissTodayBanner by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showCloudBackupSheet by remember { mutableStateOf(false) }
    var showScreenLockSetupDialog by remember { mutableStateOf(false) }
    val appLockAuthenticator = rememberAppLockAuthenticator()
    val enableLockTitle = stringResource(R.string.app_lock_enable_prompt_title)
    val enableLockSubtitle = stringResource(R.string.app_lock_enable_prompt_subtitle)
    val disableLockTitle = stringResource(R.string.app_lock_disable_prompt_title)
    val disableLockSubtitle = stringResource(R.string.app_lock_disable_prompt_subtitle)
    val lockUnavailableMessage = stringResource(R.string.app_lock_unavailable_message)

    val coroutineScope = rememberCoroutineScope()
    val cloudBackupPrefs = remember(context) { CloudBackupPrefs(context) }
    val cloudBackupRepo = remember(context) { CloudBackupRepository.createOrNull(context) }
    val firebaseAuth = remember(context) { getFirebaseAuthOrNull(context) }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var localBackupState by remember { mutableStateOf(cloudBackupPrefs.read()) }
    var cloudBackupInfo by remember { mutableStateOf<CloudBackupInfo?>(null) }
    var isCloudBusy by remember { mutableStateOf(false) }
    var cloudStatusMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) return@DisposableEffect onDispose {}
        val authListener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(authListener)
        onDispose { firebaseAuth.removeAuthStateListener(authListener) }
    }

    // Check cloud backup metadata & run due automatic Daily/Weekly backup when signed in
    LaunchedEffect(currentUser?.uid, cloudBackupRepo) {
        val user = currentUser
        if (user == null || cloudBackupRepo == null) {
            cloudBackupInfo = null
            CloudBackupScheduler.cancel(context)
            return@LaunchedEffect
        }
        val state = cloudBackupPrefs.read()
        localBackupState = state
        CloudBackupScheduler.applySchedule(context, state.schedule)
        cloudBackupRepo.fetchBackupInfo().onSuccess { info ->
            cloudBackupInfo = info
        }
        if (cloudBackupPrefs.isBackupDue()) {
            val (diaries, reminders) = viewModel.getSnapshotForBackup()
            if (diaries.isNotEmpty() || reminders.isNotEmpty()) {
                cloudBackupRepo.backupNow(diaries, reminders, state.schedule)
                    .onSuccess { info ->
                        cloudBackupPrefs.recordBackup(info.diaryCount, info.reminderCount, info.lastBackupAtMillis)
                        localBackupState = cloudBackupPrefs.read()
                        cloudBackupInfo = info
                        cloudStatusMessage = "Auto backup completed"
                    }
            }
        }
    }

    var notificationsEnabled by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    var exactAlarmsAllowed by remember {
        mutableStateOf(ReminderScheduler.canScheduleExactAlarms(context))
    }

    var publicHolidayAlertsEnabled by remember {
        mutableStateOf(PublicHolidayNotificationPrefs.isEnabled(context))
    }

    val nextHolidayShortLabel = remember(publicHolidayAlertsEnabled, viewModel) {
        PublicHolidayNotificationScheduler.getNextHolidayShortLabel(viewModel.calendarRepository)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAlarmsAllowed = ReminderScheduler.canScheduleExactAlarms(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationsEnabled = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = granted
    }

    LaunchedEffect(initialDateIso, initialOpenReminders) {
        initialDateIso?.let { iso ->
            CalendarDate.parseIso(iso)?.let { d ->
                viewModel.selectDate(d, switchToDayView = !initialOpenReminders)
            }
        }
        if (initialOpenReminders) {
            viewModel.selectTab(AppTab.REMINDERS)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.reminderSyncEvents.collect { event ->
            when (event) {
                is ReminderSyncEvent.Schedule -> ReminderScheduler.schedule(context, event.reminder)
                is ReminderSyncEvent.Cancel -> ReminderScheduler.cancel(context, event.reminderId)
                is ReminderSyncEvent.SyncAll -> ReminderScheduler.syncAll(context, event.reminders)
            }
        }
    }

    // Automatically schedule next public holiday alert (and notify today if it is a named public holiday).
    LaunchedEffect(publicHolidayAlertsEnabled, notificationsEnabled, viewModel) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            if (publicHolidayAlertsEnabled) {
                PublicHolidayNotificationScheduler.syncSchedule(context, viewModel.calendarRepository)
                if (notificationsEnabled) {
                    PublicHolidayNotificationScheduler.checkAndNotifyTodayIfNeeded(
                        context,
                        viewModel.calendarRepository
                    )
                }
            } else {
                PublicHolidayNotificationScheduler.cancel(context)
            }
        }
    }

    // Back navigation closes the menu drawer first, then returns to Month Calendar
    BackHandler(
        enabled = drawerState.isOpen || activeTab != AppTab.CALENDAR || calendarMode != CalendarViewMode.MONTH
    ) {
        when {
            drawerState.isOpen -> coroutineScope.launch { drawerState.close() }
            activeTab != AppTab.CALENDAR -> viewModel.selectTab(AppTab.CALENDAR)
            else -> viewModel.selectViewMode(CalendarViewMode.MONTH)
        }
    }

    val allDiaries = (diaryState as? DataState.Success)?.data.orEmpty()
    val allReminders = (remindersState as? DataState.Success)?.data.orEmpty()
    val selectedDayDiary = remember(allDiaries, selectedDate) {
        allDiaries.firstOrNull { it.dateIso == selectedDate.toIso() }
    }
    val selectedDayAttachments = remember(attachmentsByDate, selectedDate) {
        attachmentsByDate[selectedDate.toIso()].orEmpty()
    }
    val selectedDayReminders = remember(allReminders, selectedDate) {
        allReminders.filter { it.dateIso == selectedDate.toIso() }
    }
    val dueTodayReminders = remember(allReminders, today) {
        val iso = today.toIso()
        allReminders.filter { !it.completed && it.dateIso == iso }
    }
    val selectedDayDetails = remember(selectedDate) {
        viewModel.getDayDetails(selectedDate)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 700.dp
        val drawerMaxWidth = maxWidth * 0.5f

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet(
                    drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.width(drawerMaxWidth)
                ) {
                    AppMenuDrawerContent(
                        isDarkTheme = isDarkTheme,
                        isAppLockEnabled = isAppLockEnabled,
                        isHolidayAlertsEnabled = publicHolidayAlertsEnabled,
                        holidayAlertsSubtitle = when {
                            !publicHolidayAlertsEnabled -> "Off"
                            !notificationsEnabled -> "Allow notifications"
                            nextHolidayShortLabel != null -> nextHolidayShortLabel
                            else -> "Public holidays"
                        },
                        isCloudSignedIn = currentUser != null,
                        cloudEmail = currentUser?.email,
                        onToggleTheme = onToggleDarkTheme,
                        onToggleHolidayAlerts = { wantEnabled ->
                            publicHolidayAlertsEnabled = wantEnabled
                            PublicHolidayNotificationPrefs.setEnabled(context, wantEnabled)
                            if (wantEnabled) {
                                if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                val msg = if (nextHolidayShortLabel != null) {
                                    "Holiday alerts on (next: $nextHolidayShortLabel)"
                                } else {
                                    "Public holiday alerts enabled"
                                }
                                viewModel.showMessage(msg)
                            } else {
                                PublicHolidayNotificationScheduler.cancel(context)
                                viewModel.showMessage("Public holiday alerts turned off")
                            }
                        },
                        onToggleAppLock = { wantEnabled ->
                            val availability = AppLockAuthHelper.checkAvailability(context)
                            if (wantEnabled) {
                                when (availability) {
                                    LockAvailability.AVAILABLE -> {
                                        appLockAuthenticator.prompt(
                                            title = enableLockTitle,
                                            subtitle = enableLockSubtitle,
                                            onSuccess = {
                                                onAppLockChanged(true)
                                                viewModel.showMessage("App Lock enabled")
                                            },
                                            onError = { err -> viewModel.showMessage(err) }
                                        )
                                    }
                                    LockAvailability.NONE_ENROLLED -> {
                                        coroutineScope.launch { drawerState.close() }
                                        showScreenLockSetupDialog = true
                                    }
                                    LockAvailability.UNAVAILABLE -> {
                                        coroutineScope.launch { drawerState.close() }
                                        viewModel.showMessage(lockUnavailableMessage)
                                    }
                                }
                            } else {
                                if (availability == LockAvailability.AVAILABLE) {
                                    appLockAuthenticator.prompt(
                                        title = disableLockTitle,
                                        subtitle = disableLockSubtitle,
                                        onSuccess = {
                                            onAppLockChanged(false)
                                            viewModel.showMessage("App Lock disabled")
                                        },
                                        onError = { err -> viewModel.showMessage(err) }
                                    )
                                } else {
                                    onAppLockChanged(false)
                                    viewModel.showMessage("App Lock disabled")
                                }
                            }
                        },
                        onOpenBackup = {
                            coroutineScope.launch { drawerState.close() }
                            cloudStatusMessage = null
                            showCloudBackupSheet = true
                        },
                        onOpenAbout = {
                            coroutineScope.launch { drawerState.close() }
                            showAboutDialog = true
                        }
                    )
                }
            }
        ) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { coroutineScope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open menu",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_kerala_app_icon),
                                    contentDescription = stringResource(R.string.app_name),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${today.formatMedium()} • ${viewModel.getDayDetails(today).malayalamDateLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = { viewModel.jumpToToday() },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("today_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Today,
                                    contentDescription = null,
                                    tint = almanac.kasavuGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = stringResource(R.string.action_today),
                                    color = almanac.kasavuGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    )
                },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                when (activeTab) {
                    AppTab.CALENDAR -> {
                        CalendarQuickActionDock(
                            hasDiary = selectedDayDiary != null,
                            reminderCount = selectedDayReminders.size,
                            onOpenDiary = { showDiaryEditor = true },
                            onOpenReminder = {
                                editingReminder = null
                                showReminderEditor = true
                            }
                        )
                    }
                    AppTab.DIARY -> {
                        FloatingActionButton(
                            onClick = { showDiaryEditor = true },
                            containerColor = almanac.diaryAccent,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("fab_write_diary")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Write diary")
                        }
                    }
                    AppTab.REMINDERS -> {
                        FloatingActionButton(
                            onClick = {
                                editingReminder = null
                                showReminderEditor = true
                            },
                            containerColor = almanac.reminderAccent,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.testTag("fab_add_reminder")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (activeTab == AppTab.CALENDAR) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = if (isExpanded) 860.dp else 620.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            CalendarViewModeSwitcher(
                                selectedMode = calendarMode,
                                onSelectMode = { viewModel.selectViewMode(it) }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = if (isExpanded) 860.dp else 620.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (activeTab == AppTab.CALENDAR && dueTodayReminders.isNotEmpty() && !dismissTodayBanner) {
                            DueTodayReminderBanner(
                                reminders = dueTodayReminders,
                                onOpenReminders = { viewModel.selectTab(AppTab.REMINDERS) },
                                onDismiss = { dismissTodayBanner = true }
                            )
                        }

                        AnimatedContent(
                            targetState = activeTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "tab_content"
                        ) { tab ->
                            when (tab) {
                                AppTab.CALENDAR -> {
                                    AnimatedContent(
                                        targetState = calendarMode,
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "calendar_mode_content"
                                    ) { mode ->
                                        when (mode) {
                                            CalendarViewMode.DAY -> DayViewScreen(
                                                dayDetails = selectedDayDetails,
                                                today = today,
                                                diaryEntry = selectedDayDiary,
                                                diaryAttachments = selectedDayAttachments,
                                                reminders = selectedDayReminders,
                                                onPrevDay = { viewModel.shiftDay(-1) },
                                                onNextDay = { viewModel.shiftDay(1) },
                                                onOpenDiaryEditor = { showDiaryEditor = true },
                                                onOpenNewReminder = {
                                                    editingReminder = null
                                                    showReminderEditor = true
                                                },
                                                onEditReminder = { rem ->
                                                    editingReminder = rem
                                                    showReminderEditor = true
                                                },
                                                onToggleReminder = { viewModel.toggleReminder(it) },
                                                onDeleteReminder = { viewModel.deleteReminder(it) },
                                                onMessage = { viewModel.showMessage(it) }
                                            )

                                            CalendarViewMode.MONTH -> MonthViewScreen(
                                                visibleYear = visibleYear,
                                                visibleMonth = visibleMonth,
                                                selectedDate = selectedDate,
                                                today = today,
                                                calendarRepository = viewModel.calendarRepository,
                                                markersByDate = markersByDate,
                                                selectedDayDiary = selectedDayDiary,
                                                selectedDayReminders = selectedDayReminders,
                                                highlightDiaryActive = highlightDiaryActive,
                                                highlightReminderActive = highlightReminderActive,
                                                onToggleDiaryHighlight = { viewModel.toggleDiaryHighlight() },
                                                onToggleReminderHighlight = { viewModel.toggleReminderHighlight() },
                                                onPrevMonth = { viewModel.shiftMonth(-1) },
                                                onNextMonth = { viewModel.shiftMonth(1) },
                                                onSelectDate = { viewModel.selectDate(it, switchToDayView = false) },
                                                onOpenDayView = { viewModel.selectDate(it, switchToDayView = true) },
                                                onOpenDiaryEditor = { showDiaryEditor = true },
                                                onOpenNewReminder = {
                                                    editingReminder = null
                                                    showReminderEditor = true
                                                }
                                            )

                                            CalendarViewMode.YEAR -> YearViewScreen(
                                                visibleYear = visibleYear,
                                                today = today,
                                                calendarRepository = viewModel.calendarRepository,
                                                markersByDate = markersByDate,
                                                highlightDiaryActive = highlightDiaryActive,
                                                highlightReminderActive = highlightReminderActive,
                                                onToggleDiaryHighlight = { viewModel.toggleDiaryHighlight() },
                                                onToggleReminderHighlight = { viewModel.toggleReminderHighlight() },
                                                columns = if (isExpanded) 3 else 2,
                                                onSelectYear = { viewModel.selectYear(it) },
                                                onPrevYear = { viewModel.shiftYear(-1) },
                                                onNextYear = { viewModel.shiftYear(1) },
                                                onSelectMonth = { yr, m -> viewModel.openMonth(yr, m) },
                                                onOpenHolidayDay = { viewModel.selectDate(it, switchToDayView = true) }
                                            )
                                        }
                                    }
                                }

                                AppTab.DIARY -> DiaryListScreen(
                                    diaryState = diaryState,
                                    attachmentsByDate = attachmentsByDate,
                                    searchQuery = diarySearchQuery,
                                    moodFilter = diaryMoodFilter,
                                    calendarRepository = viewModel.calendarRepository,
                                    onSearchChange = { viewModel.updateDiarySearch(it) },
                                    onMoodFilterChange = { viewModel.updateDiaryMoodFilter(it) },
                                    onWriteToday = {
                                        viewModel.selectDate(today, switchToDayView = false)
                                        showDiaryEditor = true
                                    },
                                    onOpenEntry = { date ->
                                        viewModel.selectDate(date, switchToDayView = false)
                                        showDiaryEditor = true
                                    },
                                    onDeleteEntry = { iso -> viewModel.deleteDiary(iso) }
                                )

                                AppTab.REMINDERS -> RemindersScreen(
                                    remindersState = remindersState,
                                    today = today,
                                    notificationsEnabled = notificationsEnabled,
                                    exactAlarmsAllowed = exactAlarmsAllowed,
                                    calendarRepository = viewModel.calendarRepository,
                                    onRequestNotificationPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            AppLockSession.suppressNextRelock()
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    },
                                    onRequestExactAlarmPermission = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            AppLockSession.suppressNextRelock()
                                            val settingsIntent = Intent(
                                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                Uri.parse("package:${context.packageName}")
                                            )
                                            runCatching { context.startActivity(settingsIntent) }
                                        }
                                    },
                                    onNewReminder = {
                                        editingReminder = null
                                        showReminderEditor = true
                                    },
                                    onEditReminder = { rem ->
                                        editingReminder = rem
                                        showReminderEditor = true
                                    },
                                    onToggleReminder = { viewModel.toggleReminder(it) },
                                    onDeleteReminder = { viewModel.deleteReminder(it) },
                                    onOpenDate = { date ->
                                        viewModel.selectDate(date, switchToDayView = true)
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(88.dp))
                    }
                }
            }
        }
        }
    }

    if (showDiaryEditor) {
        DiaryEditorSheet(
            dayDetails = selectedDayDetails,
            existingEntry = selectedDayDiary,
            existingAttachments = selectedDayAttachments,
            isSaving = isSaving,
            onDismiss = { showDiaryEditor = false },
            onSave = { title, content, importantInfo, mood, locName, locLat, locLng, added, removedIds, hasRemaining ->
                viewModel.saveDiary(
                    dateIso = selectedDate.toIso(),
                    title = title,
                    content = content,
                    importantInfo = importantInfo,
                    mood = mood,
                    locationName = locName,
                    locationLat = locLat,
                    locationLng = locLng,
                    addedAttachments = added,
                    removedAttachmentIds = removedIds,
                    hasRemainingExistingAttachments = hasRemaining,
                    isExisting = selectedDayDiary != null,
                    onSuccess = { showDiaryEditor = false }
                )
            },
            onMessage = { viewModel.showMessage(it) },
            onDelete = if (selectedDayDiary != null) {
                {
                    viewModel.deleteDiary(
                        dateIso = selectedDate.toIso(),
                        onSuccess = { showDiaryEditor = false }
                    )
                }
            } else null
        )
    }

    if (showReminderEditor) {
        val currentEdit = editingReminder
        ReminderEditorSheet(
            initialDate = selectedDate,
            existingReminder = currentEdit,
            isSaving = isSaving,
            onDismiss = {
                showReminderEditor = false
                editingReminder = null
            },
            onSave = { date, title, note, hour, minute, priority ->
                if (!notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    AppLockSession.suppressNextRelock()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.saveReminder(
                    existingId = currentEdit?.id,
                    dateIso = date.toIso(),
                    title = title,
                    note = note,
                    hour = hour,
                    minute = minute,
                    priority = priority,
                    completed = currentEdit?.completed ?: false,
                    onSuccess = {
                        showReminderEditor = false
                        editingReminder = null
                    }
                )
            },
            onDelete = if (currentEdit != null) {
                {
                    viewModel.deleteReminder(currentEdit.id)
                    showReminderEditor = false
                    editingReminder = null
                }
            } else null
        )
    }

    boundaryAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissBoundaryAlert() },
            icon = {
                Image(
                    painter = painterResource(id = R.drawable.img_kerala_app_icon),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            },
            title = {
                Text(
                    text = alert.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissBoundaryAlert() },
                    modifier = Modifier.testTag("boundary_alert_ok_button")
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissBoundaryAlert()
                        viewModel.jumpToToday()
                    },
                    modifier = Modifier.testTag("boundary_alert_today_button")
                ) {
                    Text("Go to Today")
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Image(
                    painter = painterResource(id = R.drawable.img_kerala_app_icon),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.about_developer_credit),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("about_version_text")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.testTag("about_close_button")
                ) {
                    Text("OK")
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    }

    if (showScreenLockSetupDialog) {
        AlertDialog(
            onDismissRequest = { showScreenLockSetupDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.app_lock_not_set_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.app_lock_not_set_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showScreenLockSetupDialog = false
                        AppLockAuthHelper.openDeviceSecuritySettings(context)
                    },
                    modifier = Modifier.testTag("app_lock_open_settings_button")
                ) {
                    Text(stringResource(R.string.app_lock_open_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showScreenLockSetupDialog = false },
                    modifier = Modifier.testTag("app_lock_setup_cancel_button")
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    }

    if (showCloudBackupSheet) {
        CloudBackupSheet(
            currentUser = currentUser,
            isFirebaseConfigured = firebaseAuth != null,
            localBackupState = localBackupState,
            cloudBackupInfo = cloudBackupInfo,
            isBusy = isCloudBusy,
            statusMessage = cloudStatusMessage,
            onDismiss = { showCloudBackupSheet = false },
            onSignedIn = {
                val user = firebaseAuth?.currentUser
                currentUser = user
                val state = cloudBackupPrefs.read()
                localBackupState = state
                CloudBackupScheduler.applySchedule(context, state.schedule)
                val label = user?.email?.takeIf { it.isNotBlank() } ?: "Google"
                cloudStatusMessage = "Signed in as $label"
                viewModel.showMessage("Signed in as $label")
                val repo = cloudBackupRepo ?: return@CloudBackupSheet
                coroutineScope.launch {
                    repo.fetchBackupInfo()
                        .onSuccess { info ->
                            cloudBackupInfo = info
                        }
                        .onFailure { err ->
                            cloudStatusMessage = "Signed in as $label, but cloud check failed: ${err.localizedMessage ?: "check Firestore setup"}"
                        }
                }
            },
            onSignedOut = {
                CloudBackupScheduler.cancel(context)
                currentUser = null
                cloudBackupInfo = null
                cloudStatusMessage = null
                viewModel.showMessage("Signed out. App continues offline.")
            },
            onScheduleChange = { newSchedule ->
                cloudBackupPrefs.setSchedule(newSchedule)
                localBackupState = cloudBackupPrefs.read()
                if (currentUser != null && cloudBackupRepo != null) {
                    CloudBackupScheduler.applySchedule(context, newSchedule)
                } else {
                    CloudBackupScheduler.cancel(context)
                }
                cloudStatusMessage = "Backup interval set to ${newSchedule.label}"
            },
            onBackupNow = {
                val repo = cloudBackupRepo
                if (repo == null) {
                    cloudStatusMessage = "Cloud backup is not configured in this build. Your data is saved offline."
                    return@CloudBackupSheet
                }
                coroutineScope.launch {
                    isCloudBusy = true
                    cloudStatusMessage = null
                    val (diaries, reminders) = viewModel.getSnapshotForBackup()
                    repo.backupNow(diaries, reminders, localBackupState.schedule)
                        .onSuccess { info ->
                            cloudBackupPrefs.recordBackup(info.diaryCount, info.reminderCount, info.lastBackupAtMillis)
                            localBackupState = cloudBackupPrefs.read()
                            cloudBackupInfo = info
                            cloudStatusMessage = "Backed up ${info.diaryCount} diary entries & ${info.reminderCount} reminders"
                            viewModel.showMessage("Cloud backup complete")
                        }
                        .onFailure { err ->
                            cloudStatusMessage = err.localizedMessage ?: "Backup failed. Check internet connection."
                        }
                    isCloudBusy = false
                }
            },
            onRestoreNow = {
                val repo = cloudBackupRepo
                if (repo == null) {
                    cloudStatusMessage = "Cloud backup is not configured in this build. Your data is saved offline."
                    return@CloudBackupSheet
                }
                coroutineScope.launch {
                    isCloudBusy = true
                    cloudStatusMessage = null
                    repo.restoreFromCloud()
                        .onSuccess { snapshot ->
                            viewModel.mergeRestoredData(snapshot.diaries, snapshot.reminders)
                                .onSuccess {
                                    cloudBackupPrefs.recordRestore(snapshot.diaries.size, snapshot.reminders.size)
                                    localBackupState = cloudBackupPrefs.read()
                                    if (snapshot.info != null) cloudBackupInfo = snapshot.info
                                    cloudStatusMessage = "Restored ${snapshot.diaries.size} diary entries & ${snapshot.reminders.size} reminders"
                                    viewModel.showMessage("Cloud backup restored")
                                }
                                .onFailure { err ->
                                    cloudStatusMessage = err.localizedMessage ?: "Failed to apply restored data."
                                }
                        }
                        .onFailure { err ->
                            cloudStatusMessage = err.localizedMessage ?: "Restore failed. Check internet connection."
                        }
                    isCloudBusy = false
                }
            },
            onLocalExportBackup = { uri ->
                coroutineScope.launch {
                    isCloudBusy = true
                    cloudStatusMessage = null
                    val (diaries, reminders) = viewModel.getSnapshotForBackup()
                    LocalBackupJson.writeToUri(
                        context = context,
                        uri = uri,
                        diaries = diaries,
                        reminders = reminders,
                        schedule = localBackupState.schedule
                    ).onSuccess { (diaryCount, reminderCount) ->
                        cloudBackupPrefs.recordLocalBackup(diaryCount, reminderCount)
                        localBackupState = cloudBackupPrefs.read()
                        cloudStatusMessage = "Saved backup file ($diaryCount diary entries & $reminderCount reminders)"
                        viewModel.showMessage("Backup file saved")
                    }.onFailure { err ->
                        cloudStatusMessage = err.localizedMessage ?: "Could not save backup file."
                    }
                    isCloudBusy = false
                }
            },
            onLocalImportBackup = { uri ->
                coroutineScope.launch {
                    isCloudBusy = true
                    cloudStatusMessage = null
                    LocalBackupJson.readFromUri(context, uri)
                        .onSuccess { payload ->
                            viewModel.mergeRestoredData(payload.diaries, payload.reminders)
                                .onSuccess {
                                    payload.schedule?.let { restoredSchedule ->
                                        cloudBackupPrefs.setSchedule(restoredSchedule)
                                        if (currentUser != null && cloudBackupRepo != null) {
                                            CloudBackupScheduler.applySchedule(context, restoredSchedule)
                                        }
                                    }
                                    cloudBackupPrefs.recordRestore(payload.diaries.size, payload.reminders.size)
                                    localBackupState = cloudBackupPrefs.read()
                                    cloudStatusMessage = "Restored ${payload.diaries.size} diary entries & ${payload.reminders.size} reminders from file"
                                    viewModel.showMessage("Backup file restored")
                                }
                                .onFailure { err ->
                                    cloudStatusMessage = err.localizedMessage ?: "Failed to apply restored backup."
                                }
                        }
                        .onFailure { err ->
                            cloudStatusMessage = err.localizedMessage ?: "Could not read backup file."
                        }
                    isCloudBusy = false
                }
            }
        )
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.DIARY -> if (selected) Icons.Filled.AutoStories else Icons.Outlined.AutoStories
    AppTab.REMINDERS -> if (selected) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsActive
}
