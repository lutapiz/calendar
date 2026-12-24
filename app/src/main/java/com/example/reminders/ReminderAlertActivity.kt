package com.example.reminders

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import com.example.MainActivity
import com.example.R
import com.example.data.CalendarDate
import com.example.ui.theme.AlmanacTheme
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.ThemePrefs

/**
 * Full-screen wake-up alarm screen displayed when a scheduled reminder fires
 * while the screen is off or locked. Dismissing cancels the insistent alarm notification.
 */
class ReminderAlertActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableWakeOverLockScreen()
        enableEdgeToEdge()

        val reminderId = intent.getStringExtra(ReminderReceiver.EXTRA_REMINDER_ID).orEmpty()
        val title = intent.getStringExtra(ReminderReceiver.EXTRA_TITLE)
            .orEmpty()
            .ifBlank { "Kerala Calendar Reminder" }
        val note = intent.getStringExtra(ReminderReceiver.EXTRA_NOTE).orEmpty()
        val dateIso = intent.getStringExtra(ReminderReceiver.EXTRA_DATE_ISO).orEmpty()
        val hour = intent.getIntExtra(ReminderReceiver.EXTRA_HOUR, 9)
        val minute = intent.getIntExtra(ReminderReceiver.EXTRA_MINUTE, 0)
        val formattedDate = CalendarDate.parseIso(dateIso)?.formatReadable() ?: dateIso
        val formattedTime = CalendarDate.formatTime12Hour(hour, minute)

        setContent {
            val isDarkTheme = ThemePrefs.readDarkThemeOverride(this) ?: isSystemInDarkTheme()
            MyApplicationTheme(darkTheme = isDarkTheme) {
                ReminderAlertScreen(
                    title = title,
                    note = note,
                    formattedDate = formattedDate,
                    formattedTime = formattedTime,
                    onDismiss = {
                        ReminderReceiver.cancelNotification(this, reminderId)
                        finish()
                    },
                    onSnooze = {
                        ReminderReceiver.cancelNotification(this, reminderId)
                        ReminderScheduler.scheduleSnooze(
                            context = this,
                            reminderId = reminderId,
                            title = title,
                            note = note,
                            dateIso = dateIso,
                            snoozeMinutes = 5
                        )
                        finish()
                    },
                    onOpenCalendar = {
                        ReminderReceiver.cancelNotification(this, reminderId)
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(ReminderReceiver.EXTRA_DATE_ISO, dateIso)
                            putExtra(ReminderReceiver.EXTRA_OPEN_REMINDERS, true)
                        }
                        startActivity(openIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun enableWakeOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
private fun ReminderAlertScreen(
    title: String,
    note: String,
    formattedDate: String,
    formattedTime: String,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val almanac = AlmanacTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.5.dp, almanac.reminderAccent.copy(alpha = 0.45f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_kerala_app_icon),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    color = almanac.reminderContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(76.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Alarm,
                            contentDescription = "Reminder alarm",
                            tint = almanac.reminderAccent,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = almanac.reminderAccent
                )
                if (formattedDate.isNotBlank()) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (note.isNotBlank()) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = almanac.reminderAccent,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("alarm_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Dismiss Alarm", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onSnooze,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("alarm_snooze_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Snooze,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Snooze 5 minutes")
                }

                TextButton(
                    onClick = onOpenCalendar,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("alarm_open_calendar_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Open Calendar")
                }
            }
        }
    }
}
