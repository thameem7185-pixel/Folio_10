package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CbseSubject(val label: String) {
    SCIENCE("Science"),
    MATHEMATICS("Mathematics"),
    SOCIAL_SCIENCE("Social Science"),
    ENGLISH("English"),
    OTHER("Other");

    companion object {
        fun fromLabel(raw: String?): CbseSubject =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: SCIENCE
    }
}

enum class TestDifficulty(val label: String) {
    BASICS("Basics"),
    BOARD_STANDARD("Board Standard"),
    HOTS("HOTS");

    companion object {
        fun fromLabel(raw: String?): TestDifficulty =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: BOARD_STANDARD
    }
}

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = CbseSubject.SCIENCE.label,
    val chapter: String = "",
    val formula: String = "",
    val content: String = "",
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = CbseSubject.SCIENCE.label,
    val topic: String = "",
    val difficulty: String = TestDifficulty.BOARD_STANDARD.label,
    val score: Long = 0L,
    val totalQuestions: Long = 0L,
    val percentage: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class FormulaItem(
    val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val expression: String,
    val summary: String,
    val variableKey: String,
)

data class ChatAttachment(
    val fileName: String,
    val mimeType: String,
    val extractedText: String,
    val byteSize: Long,
    val summaryHint: String = "",
)

data class TeacherMessage(
    val id: String,
    val isFromTeacher: Boolean,
    val text: String,
    val subject: String = CbseSubject.SCIENCE.label,
    val chapter: String = "",
    val isStreaming: Boolean = false,
    val attachmentName: String = "",
)

data class ChatSession(
    val id: String,
    val title: String,
    val subject: String,
    val chapter: String,
    val updatedAtMillis: Long,
    val messages: List<TeacherMessage>,
)

data class StudentLearningMemory(
    val completedChapters: List<String> = emptyList(),
    val recentTopicsStudied: List<String> = emptyList(),
    val weakAreas: List<String> = emptyList(),
    val studyGoal: String = "",
    val lastActiveSubject: String = CbseSubject.SCIENCE.label,
    val lastActiveChapter: String = "",
)

enum class NotificationCategory { TIMETABLE, TEST_SCORE, PROGRESS, SYSTEM }

data class InAppNotification(
    val id: String,
    val title: String,
    val message: String,
    val category: NotificationCategory,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
)

data class TimetableSlot(
    val id: String,
    val dayOfWeek: String,
    val timeRange: String,
    val subject: String,
    val topic: String,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val completedToday: Boolean = false,
)

data class QuizQuestion(
    val index: Int,
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val formulaUsed: String,
    val explanation: String,
)

data class GeneratedQuiz(
    val subject: String,
    val topic: String,
    val difficulty: String,
    val questions: List<QuizQuestion>,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
