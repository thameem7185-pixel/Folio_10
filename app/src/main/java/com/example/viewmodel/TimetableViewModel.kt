package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalStudyStorage
import com.example.model.TimetableSlot
import com.example.notifications.StudyNotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TimetableViewModel(
    private val storage: LocalStudyStorage,
    private val currentUserId: String,
    appContext: Context,
) : ViewModel() {

    private val context = appContext.applicationContext

    private val _slots = MutableStateFlow<List<TimetableSlot>>(emptyList())
    val slots: StateFlow<List<TimetableSlot>> = _slots.asStateFlow()

    init {
        viewModelScope.launch {
            _slots.value = storage.loadTimetable(currentUserId)
        }
    }

    fun addSlot(
        dayOfWeek: String,
        timeRange: String,
        subject: String,
        topic: String,
        reminderHour: Int?,
        reminderMinute: Int?,
        notificationsEnabled: Boolean,
    ) {
        val cleanTime = timeRange.trim()
        if (cleanTime.isEmpty()) return

        val newSlot = TimetableSlot(
            id = "tt_${System.currentTimeMillis()}",
            dayOfWeek = dayOfWeek.ifBlank { "Daily" },
            timeRange = cleanTime,
            subject = subject,
            topic = topic.trim(),
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            completedToday = false,
        )

        val updated = _slots.value + newSlot
        _slots.value = updated
        viewModelScope.launch {
            storage.saveTimetable(currentUserId, updated)
        }

        if (notificationsEnabled && reminderHour != null && reminderMinute != null) {
            StudyNotificationHelper.scheduleTimetableReminder(context, newSlot)
        }
    }

    fun updateSlot(
        slotId: String,
        dayOfWeek: String,
        timeRange: String,
        subject: String,
        topic: String,
        reminderHour: Int?,
        reminderMinute: Int?,
        notificationsEnabled: Boolean,
    ) {
        val updatedSlot = _slots.value.firstOrNull { it.id == slotId }?.copy(
            dayOfWeek = dayOfWeek,
            timeRange = timeRange.trim(),
            subject = subject,
            topic = topic.trim(),
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
        ) ?: return
        val updated = _slots.value.map { if (it.id == slotId) updatedSlot else it }
        _slots.value = updated
        viewModelScope.launch { storage.saveTimetable(currentUserId, updated) }
        StudyNotificationHelper.cancelTimetableReminder(context, slotId)
        if (notificationsEnabled && reminderHour != null && reminderMinute != null) {
            StudyNotificationHelper.scheduleTimetableReminder(context, updatedSlot)
        }
    }

    fun toggleCompleted(
        slotId: String,
        notificationsEnabled: Boolean,
        onCompleted: (TimetableSlot) -> Unit = {},
    ) {
        var toggledSlot: TimetableSlot? = null
        val updated = _slots.value.map { slot ->
            if (slot.id == slotId) {
                val next = slot.copy(completedToday = !slot.completedToday)
                toggledSlot = next
                next
            } else {
                slot
            }
        }
        _slots.value = updated
        viewModelScope.launch {
            storage.saveTimetable(currentUserId, updated)
        }
        val completed = toggledSlot
        if (completed != null && completed.completedToday && notificationsEnabled) {
            StudyNotificationHelper.sendStudyNotification(
                context = context,
                title = "Study Block Completed!",
                message = "Nice work finishing ${completed.subject} (${completed.timeRange}). Keep your Class 10 streak going!",
            )
            onCompleted(completed)
        }
    }

    fun deleteSlot(slotId: String) {
        StudyNotificationHelper.cancelTimetableReminder(context, slotId)
        val updated = _slots.value.filterNot { it.id == slotId }
        _slots.value = updated
        viewModelScope.launch {
            storage.saveTimetable(currentUserId, updated)
        }
    }

    fun sendReminderNow(slot: TimetableSlot): Boolean {
        val topicPart = if (slot.topic.isNotBlank()) " — ${slot.topic}" else ""
        return StudyNotificationHelper.sendStudyNotification(
            context = context,
            title = "Study Reminder: ${slot.subject}",
            message = "Scheduled for ${slot.dayOfWeek} (${slot.timeRange})$topicPart.",
        )
    }
}
