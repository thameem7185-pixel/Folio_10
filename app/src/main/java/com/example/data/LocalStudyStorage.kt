package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CbseSubject
import com.example.model.ChatSession
import com.example.model.InAppNotification
import com.example.model.NotificationCategory
import com.example.model.StudentLearningMemory
import com.example.model.TeacherMessage
import com.example.model.TimetableSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val TAG = "LocalStudyStorage"
private val Context.studyDataStore: DataStore<Preferences> by preferencesDataStore(name = "cbse_tutor_prefs")

class LocalStudyStorage(context: Context) {

    private val appContext = context.applicationContext

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val AI_CUSTOM_STYLE = stringPreferencesKey("ai_custom_style")
    }

    val isDarkModeFlow: Flow<Boolean> = appContext.studyDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val notificationsEnabledFlow: Flow<Boolean> = appContext.studyDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: false
    }

    val customAiStyleFlow: Flow<String> = appContext.studyDataStore.data.map { prefs ->
        prefs[Keys.AI_CUSTOM_STYLE].orEmpty()
    }

    suspend fun setDarkMode(enabled: Boolean) {
        appContext.studyDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        appContext.studyDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setCustomAiStyle(style: String) {
        appContext.studyDataStore.edit { prefs ->
            prefs[Keys.AI_CUSTOM_STYLE] = style.trim()
        }
    }

    private fun safeUserSegment(uid: String): String =
        uid.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }

    private fun memoryDir(): File {
        val dir = File(appContext.filesDir, "study_memory")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun sessionsFile(uid: String): File =
        File(memoryDir(), "ai_teacher_memory_${safeUserSegment(uid)}.json")

    private fun timetableFile(uid: String): File =
        File(memoryDir(), "study_timetable_${safeUserSegment(uid)}.json")

    private fun learningMemoryFile(uid: String): File =
        File(memoryDir(), "learning_profile_${safeUserSegment(uid)}.json")

    private fun notificationsFile(uid: String): File =
        File(memoryDir(), "in_app_notifications_${safeUserSegment(uid)}.json")

    suspend fun loadChatSessions(uid: String): List<ChatSession> = withContext(Dispatchers.IO) {
        val file = sessionsFile(uid)
        if (!file.exists()) return@withContext emptyList()
        try {
            val raw = file.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                val msgs = (0 until msgsArr.length()).mapNotNull { j ->
                    val m = msgsArr.optJSONObject(j) ?: return@mapNotNull null
                    TeacherMessage(
                        id = m.optString("id", "msg_${j}"),
                        isFromTeacher = m.optBoolean("isFromTeacher", false),
                        text = m.optString("text", ""),
                        subject = m.optString("subject", CbseSubject.SCIENCE.label),
                        chapter = m.optString("chapter", ""),
                        isStreaming = false,
                        attachmentName = m.optString("attachmentName", ""),
                    )
                }
                ChatSession(
                    id = obj.optString("id", "session_$i"),
                    title = obj.optString("title", "Study Conversation"),
                    subject = obj.optString("subject", CbseSubject.SCIENCE.label),
                    chapter = obj.optString("chapter", ""),
                    updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                    messages = msgs,
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read persisted chat memory from storage", e)
            emptyList()
        }
    }

    suspend fun saveChatSessions(uid: String, sessions: List<ChatSession>) = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            sessions.take(40).forEach { session ->
                val obj = JSONObject().apply {
                    put("id", session.id)
                    put("title", session.title)
                    put("subject", session.subject)
                    put("chapter", session.chapter)
                    put("updatedAtMillis", session.updatedAtMillis)
                    val msgsArr = JSONArray()
                    session.messages.filterNot { it.isStreaming }.forEach { msg ->
                        msgsArr.put(
                            JSONObject().apply {
                                put("id", msg.id)
                                put("isFromTeacher", msg.isFromTeacher)
                                put("text", msg.text)
                                put("subject", msg.subject)
                                put("chapter", msg.chapter)
                                put("attachmentName", msg.attachmentName)
                            }
                        )
                    }
                    put("messages", msgsArr)
                }
                arr.put(obj)
            }
            sessionsFile(uid).writeText(arr.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist chat memory to phone storage", e)
        }
    }

    suspend fun clearChatSessions(uid: String) = withContext(Dispatchers.IO) {
        try {
            val file = sessionsFile(uid)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear chat memory file", e)
        }
    }

    suspend fun loadLearningMemory(uid: String): StudentLearningMemory = withContext(Dispatchers.IO) {
        val file = learningMemoryFile(uid)
        if (!file.exists()) return@withContext StudentLearningMemory()
        try {
            val raw = file.readText()
            if (raw.isBlank()) return@withContext StudentLearningMemory()
            val obj = JSONObject(raw)
            StudentLearningMemory(
                completedChapters = obj.optJSONArray("completedChapters")?.toStringList().orEmpty(),
                recentTopicsStudied = obj.optJSONArray("recentTopicsStudied")?.toStringList().orEmpty(),
                weakAreas = obj.optJSONArray("weakAreas")?.toStringList().orEmpty(),
                studyGoal = obj.optString("studyGoal", ""),
                lastActiveSubject = obj.optString("lastActiveSubject", CbseSubject.SCIENCE.label),
                lastActiveChapter = obj.optString("lastActiveChapter", ""),
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load learning memory", e)
            StudentLearningMemory()
        }
    }

    suspend fun saveLearningMemory(uid: String, memory: StudentLearningMemory) = withContext(Dispatchers.IO) {
        try {
            val obj = JSONObject().apply {
                put("completedChapters", JSONArray(memory.completedChapters.distinct().take(60)))
                put("recentTopicsStudied", JSONArray(memory.recentTopicsStudied.distinct().take(20)))
                put("weakAreas", JSONArray(memory.weakAreas.distinct().take(15)))
                put("studyGoal", memory.studyGoal.trim())
                put("lastActiveSubject", memory.lastActiveSubject)
                put("lastActiveChapter", memory.lastActiveChapter)
            }
            learningMemoryFile(uid).writeText(obj.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save learning memory", e)
        }
    }

    suspend fun clearLearningMemory(uid: String) = withContext(Dispatchers.IO) {
        try {
            val file = learningMemoryFile(uid)
            if (file.exists()) {
                file.delete()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear learning memory", e)
        }
    }

    suspend fun loadNotifications(uid: String): List<InAppNotification> = withContext(Dispatchers.IO) {
        val file = notificationsFile(uid)
        if (!file.exists()) return@withContext emptyList()
        try {
            val raw = file.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val catName = obj.optString("category", NotificationCategory.SYSTEM.name)
                val cat = NotificationCategory.entries.firstOrNull { it.name == catName }
                    ?: NotificationCategory.SYSTEM
                InAppNotification(
                    id = obj.optString("id", "notif_$i"),
                    title = obj.optString("title", ""),
                    message = obj.optString("message", ""),
                    category = cat,
                    timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                    isRead = obj.optBoolean("isRead", false),
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load notifications", e)
            emptyList()
        }
    }

    suspend fun saveNotifications(uid: String, items: List<InAppNotification>) = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            items.take(40).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("message", item.message)
                        put("category", item.category.name)
                        put("timestampMillis", item.timestampMillis)
                        put("isRead", item.isRead)
                    }
                )
            }
            notificationsFile(uid).writeText(arr.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save notifications", e)
        }
    }

    suspend fun storageBytesUsed(uid: String): Long = withContext(Dispatchers.IO) {
        listOf(
            sessionsFile(uid),
            timetableFile(uid),
            learningMemoryFile(uid),
            notificationsFile(uid),
        ).sumOf { file -> file.takeIf { it.exists() }?.length() ?: 0L }
    }

    suspend fun loadTimetable(uid: String): List<TimetableSlot> = withContext(Dispatchers.IO) {
        val file = timetableFile(uid)
        if (!file.exists()) return@withContext emptyList()
        try {
            val raw = file.readText()
            if (raw.isBlank()) return@withContext emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val hasReminder = obj.has("reminderHour") && !obj.isNull("reminderHour")
                TimetableSlot(
                    id = obj.optString("id", "slot_$i"),
                    dayOfWeek = obj.optString("dayOfWeek", "Daily"),
                    timeRange = obj.optString("timeRange", ""),
                    subject = obj.optString("subject", CbseSubject.SCIENCE.label),
                    topic = obj.optString("topic", ""),
                    reminderHour = if (hasReminder) obj.optInt("reminderHour") else null,
                    reminderMinute = if (hasReminder) obj.optInt("reminderMinute") else null,
                    completedToday = obj.optBoolean("completedToday", false),
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load timetable from phone storage", e)
            emptyList()
        }
    }

    suspend fun saveTimetable(uid: String, slots: List<TimetableSlot>) = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            slots.forEach { slot ->
                arr.put(
                    JSONObject().apply {
                        put("id", slot.id)
                        put("dayOfWeek", slot.dayOfWeek)
                        put("timeRange", slot.timeRange)
                        put("subject", slot.subject)
                        put("topic", slot.topic)
                        if (slot.reminderHour != null && slot.reminderMinute != null) {
                            put("reminderHour", slot.reminderHour)
                            put("reminderMinute", slot.reminderMinute)
                        }
                        put("completedToday", slot.completedToday)
                    }
                )
            }
            timetableFile(uid).writeText(arr.toString())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save timetable to phone storage", e)
        }
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { idx -> optString(idx).takeIf { it.isNotBlank() } }
}
