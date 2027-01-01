package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KeralaCalendarRepository
import com.example.data.UserDataRepository
import com.example.data.local.AlmanacDatabase
import com.example.reminders.PublicHolidayNotificationReceiver
import com.example.reminders.ReminderReceiver
import com.example.security.AppLockPrefs
import com.example.security.AppLockSession
import com.example.ui.AlmanacViewModel
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.KeralaCalendarApp
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePrefs

class MainActivity : FragmentActivity() {

    private var isAppLockEnabledState by mutableStateOf(false)
    private var isUnlockedState by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderReceiver.ensureChannel(this)
        PublicHolidayNotificationReceiver.ensureChannel(this)
        enableEdgeToEdge()

        isAppLockEnabledState = AppLockPrefs.isEnabled(this)
        isUnlockedState = if (isAppLockEnabledState) {
            savedInstanceState?.getBoolean(KEY_IS_UNLOCKED, false) ?: false
        } else {
            true
        }

        val initialOpenReminders = intent?.getBooleanExtra(ReminderReceiver.EXTRA_OPEN_REMINDERS, false) ?: false
        val initialDateIso = intent?.getStringExtra(ReminderReceiver.EXTRA_DATE_ISO)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by remember { mutableStateOf(ThemePrefs.readDarkThemeOverride(this)) }
            val isDarkTheme = darkThemeOverride ?: systemDark

            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDarkTheme
                controller.isAppearanceLightNavigationBars = !isDarkTheme
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                if (isAppLockEnabledState && !isUnlockedState) {
                    AppLockScreen(
                        onUnlocked = { isUnlockedState = true },
                        onDisableLockIfUnavailable = {
                            AppLockPrefs.setEnabled(this, false)
                            isAppLockEnabledState = false
                            isUnlockedState = true
                        }
                    )
                } else {
                    val viewModel: AlmanacViewModel = viewModel(
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY]) {
                                    "APPLICATION_KEY missing from CreationExtras"
                                }
                                val db = AlmanacDatabase.getInstance(app)
                                val storage = com.example.data.local.LocalAttachmentStorage(app)
                                AlmanacViewModel(
                                    userDataRepository = UserDataRepository(
                                        diaryDao = db.diaryDao(),
                                        attachmentDao = db.diaryAttachmentDao(),
                                        reminderDao = db.reminderDao(),
                                        attachmentStorage = storage
                                    ),
                                    calendarRepository = KeralaCalendarRepository(app)
                                )
                            }
                        }
                    )
                    KeralaCalendarApp(
                        viewModel = viewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = { enabled ->
                            darkThemeOverride = enabled
                            ThemePrefs.setDarkTheme(this, enabled)
                        },
                        isAppLockEnabled = isAppLockEnabledState,
                        onAppLockChanged = { enabled ->
                            AppLockPrefs.setEnabled(this, enabled)
                            isAppLockEnabledState = enabled
                            isUnlockedState = true
                        },
                        initialOpenReminders = initialOpenReminders,
                        initialDateIso = initialDateIso
                    )
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_IS_UNLOCKED, isUnlockedState)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && isAppLockEnabledState) {
            if (!AppLockSession.consumeSuppressNextRelock()) {
                isUnlockedState = false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppLockSession.clearSuppress()
    }

    companion object {
        private const val KEY_IS_UNLOCKED = "state_app_lock_unlocked"
    }
}
