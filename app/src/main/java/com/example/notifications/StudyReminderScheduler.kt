package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object StudyReminderScheduler {
    private const val DAILY_REQUEST_CODE = 4201

    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        title: String = "Today's Study Mission Awaits",
        body: String = "Open My Study Mission to review today's timetable, revisions, and daily targets."
    ) {
        StudyReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(StudyReminderReceiver.EXTRA_TITLE, title)
            putExtra(StudyReminderReceiver.EXTRA_BODY, body)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun sendImmediatePreviewNotification(context: Context, pendingTasksCount: Int, dueRevisionsCount: Int) {
        val summary = buildString {
            append("You have $pendingTasksCount pending task(s)")
            if (dueRevisionsCount > 0) {
                append(" and $dueRevisionsCount revision(s) due today.")
            } else {
                append(" scheduled today. Keep your streak alive!")
            }
        }
        StudyReminderReceiver.showStudyNotification(
            context = context,
            title = "My Study Mission – Reminder Active",
            body = summary
        )
    }
}
