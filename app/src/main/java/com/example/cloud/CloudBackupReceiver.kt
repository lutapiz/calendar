package com.example.cloud

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AlmanacDatabase
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Runs scheduled daily/weekly cloud backup silently in the background when signed in with Google.
 */
class CloudBackupReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val prefs = CloudBackupPrefs(appContext)
        val state = prefs.read()
        if (state.schedule.intervalMillis == null) return
        if (Firebase.auth.currentUser == null) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AlmanacDatabase.getInstance(appContext)
                val diaries = db.diaryDao().getAllEntries()
                val reminders = db.reminderDao().getAllReminders()
                val cloudRepo = CloudBackupRepository(appContext)
                cloudRepo.backupNow(diaries, reminders, state.schedule)
                    .onSuccess { info ->
                        prefs.recordBackup(info.diaryCount, info.reminderCount, info.lastBackupAtMillis)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
