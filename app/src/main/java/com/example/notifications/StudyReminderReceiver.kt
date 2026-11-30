package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Study Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Time for your Class 10 CBSE study session!"
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
        StudyNotificationHelper.sendStudyNotification(
            context = context,
            title = title,
            message = message,
            notificationId = notificationId,
        )
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
