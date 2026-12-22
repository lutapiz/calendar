package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.KeralaCalendarRepository
import com.example.data.UserDataRepository
import com.example.data.local.AlmanacDatabase
import com.example.reminders.ReminderReceiver
import com.example.ui.AlmanacViewModel
import com.example.ui.screens.KeralaCalendarApp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderReceiver.ensureChannel(this)
        enableEdgeToEdge()

        val initialOpenReminders = intent?.getBooleanExtra(ReminderReceiver.EXTRA_OPEN_REMINDERS, false) ?: false
        val initialDateIso = intent?.getStringExtra(ReminderReceiver.EXTRA_DATE_ISO)

        setContent {
            MyApplicationTheme {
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
                    initialOpenReminders = initialOpenReminders,
                    initialDateIso = initialDateIso
                )
            }
        }
    }
}
