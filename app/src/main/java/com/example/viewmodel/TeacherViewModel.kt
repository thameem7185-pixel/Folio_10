package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTeacherRepository
import com.example.data.CbseCatalog
import com.example.data.LocalStudyStorage
import com.example.model.CbseSubject
import com.example.model.ChatAttachment
import com.example.model.ChatSession
import com.example.model.FormulaItem
import com.example.model.InAppNotification
import com.example.model.NotificationCategory
import com.example.model.StudentLearningMemory
import com.example.model.TeacherMessage
import com.example.model.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "TeacherVM"

class TeacherViewModel(
    private val storage: LocalStudyStorage,
    private val currentUserId: String,
    private val aiRepo: AiTeacherRepository = AiTeacherRepository(),
) : ViewModel() {

    private val _selectedSubject = MutableStateFlow(CbseSubject.SCIENCE.label)
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _selectedChapter = MutableStateFlow(
        CbseCatalog.chaptersBySubject[CbseSubject.SCIENCE.label]?.firstOrNull().orEmpty()
    )
    val selectedChapter: StateFlow<String> = _selectedChapter.asStateFlow()

    private val _sessions = MutableStateFlow<List<ChatSession>>(emptyList())
    val sessions: StateFlow<List<ChatSession>> = _sessions.asStateFlow()

    private val _activeSessionId = MutableStateFlow(newSessionId())
    val activeSessionId: StateFlow<String> = _activeSessionId.asStateFlow()

    private val _messages = MutableStateFlow(defaultWelcomeMessages(_selectedSubject.value))
    val messages: StateFlow<List<TeacherMessage>> = _messages.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<ChatAttachment?>(null)
    val pendingAttachment: StateFlow<ChatAttachment?> = _pendingAttachment.asStateFlow()

    private val _customAiStyle = MutableStateFlow("")
    val customAiStyle: StateFlow<String> = _customAiStyle.asStateFlow()

    private val _learningMemory = MutableStateFlow(StudentLearningMemory())
    val learningMemory: StateFlow<StudentLearningMemory> = _learningMemory.asStateFlow()

    private val _notifications = MutableStateFlow<List<InAppNotification>>(emptyList())
    val notifications: StateFlow<List<InAppNotification>> = _notifications.asStateFlow()

    private val _activeBannerNotification = MutableStateFlow<InAppNotification?>(null)
    val activeBannerNotification: StateFlow<InAppNotification?> = _activeBannerNotification.asStateFlow()

    private val _storageBytesUsed = MutableStateFlow(0L)
    val storageBytesUsed: StateFlow<Long> = _storageBytesUsed.asStateFlow()

    private val _isStreamingReply = MutableStateFlow(false)
    val isStreamingReply: StateFlow<Boolean> = _isStreamingReply.asStateFlow()

    private val _teacherError = MutableStateFlow<String?>(null)
    val teacherError: StateFlow<String?> = _teacherError.asStateFlow()

    private val _formulas = MutableStateFlow(CbseCatalog.coreFormulas)
    val formulas: StateFlow<List<FormulaItem>> = _formulas.asStateFlow()

    private val _activeFormula = MutableStateFlow<FormulaItem?>(null)
    val activeFormula: StateFlow<FormulaItem?> = _activeFormula.asStateFlow()

    private val _formulaExplanation = MutableStateFlow<UiState<String>?>(null)
    val formulaExplanation: StateFlow<UiState<String>?> = _formulaExplanation.asStateFlow()

    private val _isGeneratingFormulas = MutableStateFlow(false)
    val isGeneratingFormulas: StateFlow<Boolean> = _isGeneratingFormulas.asStateFlow()

    private val _formulaError = MutableStateFlow<String?>(null)
    val formulaError: StateFlow<String?> = _formulaError.asStateFlow()

    init {
        viewModelScope.launch {
            storage.customAiStyleFlow.collect { style ->
                _customAiStyle.value = style
            }
        }
        viewModelScope.launch {
            val loadedMemory = storage.loadLearningMemory(currentUserId)
            _learningMemory.value = loadedMemory
            _notifications.value = storage.loadNotifications(currentUserId)

            val loaded = storage.loadChatSessions(currentUserId)
                .sortedByDescending { it.updatedAtMillis }
            _sessions.value = loaded
            val latest = loaded.firstOrNull()
            if (latest != null && latest.messages.isNotEmpty()) {
                _activeSessionId.value = latest.id
                _messages.value = latest.messages
                if (latest.subject.isNotBlank()) {
                    _selectedSubject.value = latest.subject
                }
                if (latest.chapter.isNotBlank()) {
                    _selectedChapter.value = latest.chapter
                }
            } else if (loadedMemory.lastActiveSubject.isNotBlank()) {
                _selectedSubject.value = loadedMemory.lastActiveSubject
                val fallbackChapter = CbseCatalog.chaptersBySubject[loadedMemory.lastActiveSubject]?.firstOrNull().orEmpty()
                _selectedChapter.value = loadedMemory.lastActiveChapter.ifBlank { fallbackChapter }
            }
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
        }
    }

    fun selectSubject(subject: String) {
        _selectedSubject.value = subject
        val firstChapter = CbseCatalog.chaptersBySubject[subject]?.firstOrNull().orEmpty()
        _selectedChapter.value = firstChapter
        updateLearningMemory { current ->
            current.copy(lastActiveSubject = subject, lastActiveChapter = firstChapter)
        }
    }

    fun selectChapter(chapter: String) {
        _selectedChapter.value = chapter
        updateLearningMemory { current ->
            current.copy(lastActiveSubject = _selectedSubject.value, lastActiveChapter = chapter)
        }
    }

    fun toggleChapterCompleted(chapter: String, notificationsEnabled: Boolean) {
        val cleanChapter = chapter.trim()
        if (cleanChapter.isEmpty()) return
        var nowCompleted = false
        updateLearningMemory { current ->
            val exists = current.completedChapters.contains(cleanChapter)
            nowCompleted = !exists
            val nextCompleted = if (exists) {
                current.completedChapters - cleanChapter
            } else {
                (current.completedChapters + cleanChapter).distinct()
            }
            current.copy(
                completedChapters = nextCompleted,
                weakAreas = if (nowCompleted) current.weakAreas - cleanChapter else current.weakAreas,
            )
        }
        if (nowCompleted && notificationsEnabled) {
            recordInAppNotification(
                title = "Chapter Completed!",
                message = "Great progress! Marked '$cleanChapter' as completed in your learning memory.",
                category = NotificationCategory.PROGRESS,
            )
        }
    }

    fun updateStudyGoal(goal: String) {
        updateLearningMemory { current ->
            current.copy(studyGoal = goal.trim().take(180))
        }
    }

    fun removeWeakArea(topic: String) {
        updateLearningMemory { current ->
            current.copy(weakAreas = current.weakAreas - topic)
        }
    }

    fun recordQuizCompletion(subject: String, topic: String, percentage: Int, notificationsEnabled: Boolean) {
        updateLearningMemory { current ->
            val updatedTopics = (listOf(topic) + current.recentTopicsStudied).distinct().take(15)
            val updatedWeak = if (percentage < 70) {
                (listOf(topic) + current.weakAreas).distinct().take(10)
            } else {
                current.weakAreas - topic
            }
            current.copy(
                recentTopicsStudied = updatedTopics,
                weakAreas = updatedWeak,
            )
        }
        if (notificationsEnabled) {
            recordInAppNotification(
                title = "Test Completed: $percentage%",
                message = "Finished $subject practice test on $topic. ${if (percentage >= 75) "Strong score!" else "Ask AI Teacher to review missed concepts."}",
                category = NotificationCategory.TEST_SCORE,
            )
        }
    }

    fun recordInAppNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        showBanner: Boolean = true,
    ) {
        val entry = InAppNotification(
            id = "notif_${UUID.randomUUID()}",
            title = title,
            message = message,
            category = category,
            timestampMillis = System.currentTimeMillis(),
            isRead = false,
        )
        val updated = (listOf(entry) + _notifications.value).take(40)
        _notifications.value = updated
        if (showBanner) {
            _activeBannerNotification.value = entry
        }
        viewModelScope.launch {
            storage.saveNotifications(currentUserId, updated)
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
        }
    }

    fun dismissBannerNotification() {
        _activeBannerNotification.value = null
    }

    fun markAllNotificationsRead() {
        val updated = _notifications.value.map { it.copy(isRead = true) }
        _notifications.value = updated
        viewModelScope.launch {
            storage.saveNotifications(currentUserId, updated)
        }
    }

    fun clearNotifications() {
        _notifications.value = emptyList()
        _activeBannerNotification.value = null
        viewModelScope.launch {
            storage.saveNotifications(currentUserId, emptyList())
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
        }
    }

    fun dismissTeacherError() {
        _teacherError.value = null
    }

    fun dismissFormulaError() {
        _formulaError.value = null
    }

    fun setCustomAiStyle(style: String) {
        viewModelScope.launch { storage.setCustomAiStyle(style) }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch { _storageBytesUsed.value = storage.storageBytesUsed(currentUserId) }
    }

    fun setAttachment(attachment: ChatAttachment?) {
        _pendingAttachment.value = attachment
    }

    fun clearAttachment() {
        _pendingAttachment.value = null
    }

    fun startNewChat() {
        if (_isStreamingReply.value) return
        _activeSessionId.value = newSessionId()
        _messages.value = defaultWelcomeMessages(_selectedSubject.value)
        _pendingAttachment.value = null
        _teacherError.value = null
    }

    fun selectSession(sessionId: String) {
        if (_isStreamingReply.value) return
        val session = _sessions.value.firstOrNull { it.id == sessionId } ?: return
        _activeSessionId.value = session.id
        _messages.value = if (session.messages.isNotEmpty()) {
            session.messages
        } else {
            defaultWelcomeMessages(session.subject.ifBlank { _selectedSubject.value })
        }
        if (session.subject.isNotBlank()) {
            _selectedSubject.value = session.subject
        }
        if (session.chapter.isNotBlank()) {
            _selectedChapter.value = session.chapter
        }
        _pendingAttachment.value = null
        _teacherError.value = null
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            val remaining = _sessions.value.filterNot { it.id == sessionId }
            _sessions.value = remaining
            storage.saveChatSessions(currentUserId, remaining)
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)

            if (_activeSessionId.value == sessionId) {
                val next = remaining.firstOrNull()
                if (next != null) {
                    _activeSessionId.value = next.id
                    _messages.value = next.messages.ifEmpty {
                        defaultWelcomeMessages(_selectedSubject.value)
                    }
                } else {
                    startNewChat()
                }
            }
        }
    }

    fun clearAllMemory() {
        viewModelScope.launch {
            _sessions.value = emptyList()
            _learningMemory.value = StudentLearningMemory(
                lastActiveSubject = _selectedSubject.value,
                lastActiveChapter = _selectedChapter.value,
            )
            storage.clearChatSessions(currentUserId)
            storage.clearLearningMemory(currentUserId)
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
            startNewChat()
        }
    }

    fun askTeacher(prompt: String) {
        val attachment = _pendingAttachment.value
        val trimmed = prompt.trim().ifEmpty {
            if (attachment != null) "Please explain and summarize this attached file for Class 10 CBSE." else ""
        }
        if (trimmed.isEmpty() || _isStreamingReply.value) return

        val subject = _selectedSubject.value
        val chapter = _selectedChapter.value
        val isGreeting = attachment == null && AiTeacherRepository.isCasualGreeting(trimmed)

        if (!isGreeting && chapter.isNotBlank()) {
            updateLearningMemory { current ->
                current.copy(
                    recentTopicsStudied = (listOf(chapter) + current.recentTopicsStudied).distinct().take(15),
                    lastActiveSubject = subject,
                    lastActiveChapter = chapter,
                )
            }
        }

        // Reuse recent context from saved chats for academic questions, while keeping greetings light
        val priorHistory = if (isGreeting) {
            _messages.value.takeLast(4)
        } else {
            buildList {
                _sessions.value
                    .filterNot { it.id == _activeSessionId.value }
                    .sortedByDescending { it.updatedAtMillis }
                    .take(3)
                    .asReversed()
                    .forEach { session ->
                        addAll(session.messages.filterNot { it.id == "welcome" || it.isStreaming }.takeLast(2))
                    }
                addAll(_messages.value)
            }.takeLast(16)
        }

        val studentMsg = TeacherMessage(
            id = "u_${System.currentTimeMillis()}",
            isFromTeacher = false,
            subject = subject,
            chapter = chapter,
            text = trimmed,
            attachmentName = attachment?.fileName.orEmpty(),
        )
        val replyId = "t_${System.currentTimeMillis() + 1}"
        val placeholderReply = TeacherMessage(
            id = replyId,
            isFromTeacher = true,
            subject = subject,
            chapter = chapter,
            text = "",
            isStreaming = true,
        )

        _pendingAttachment.value = null
        _teacherError.value = null
        _isStreamingReply.value = true
        _messages.update { it + studentMsg + placeholderReply }

        viewModelScope.launch {
            persistCurrentSession()
            try {
                aiRepo.askTeacherStream(
                    subject = subject,
                    chapter = chapter,
                    studentPrompt = trimmed,
                    history = priorHistory,
                    attachment = attachment,
                    customStyle = _customAiStyle.value,
                    learningMemory = _learningMemory.value,
                ).collect { partial ->
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == replyId) msg.copy(text = partial, isStreaming = true) else msg
                        }
                    }
                }
                _messages.update { list ->
                    list.map { msg ->
                        if (msg.id == replyId) {
                            msg.copy(
                                text = AiTeacherRepository.cleanPlainText(msg.text),
                                isStreaming = false,
                            )
                        } else msg
                    }
                }
                persistCurrentSession()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Teacher stream timed out", e)
                _messages.update { list -> list.filterNot { it.id == replyId } }
                _teacherError.value = "The AI Teacher took too long to respond (60s timeout). Please try again."
                persistCurrentSession()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Teacher stream failed", e)
                _messages.update { list -> list.filterNot { it.id == replyId } }
                _teacherError.value = e.localizedMessage ?: "Failed to reach the AI Teacher."
                persistCurrentSession()
            } finally {
                _isStreamingReply.value = false
            }
        }
    }

    private fun updateLearningMemory(transform: (StudentLearningMemory) -> StudentLearningMemory) {
        val next = transform(_learningMemory.value)
        _learningMemory.value = next
        viewModelScope.launch {
            storage.saveLearningMemory(currentUserId, next)
            _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
        }
    }

    private suspend fun persistCurrentSession() {
        val currentMessages = _messages.value.filterNot { it.isStreaming }
        val hasUserTurn = currentMessages.any { !it.isFromTeacher }
        if (!hasUserTurn) return

        val firstUserMessage = currentMessages.firstOrNull { !it.isFromTeacher }
        val derivedTitle = buildSessionTitle(firstUserMessage)
        val sessionId = _activeSessionId.value

        val updatedSession = ChatSession(
            id = sessionId,
            title = derivedTitle,
            subject = _selectedSubject.value,
            chapter = _selectedChapter.value,
            updatedAtMillis = System.currentTimeMillis(),
            messages = currentMessages,
        )

        val nextSessions = (listOf(updatedSession) + _sessions.value.filterNot { it.id == sessionId })
            .sortedByDescending { it.updatedAtMillis }
            .take(40)
        _sessions.value = nextSessions
        storage.saveChatSessions(currentUserId, nextSessions)
        _storageBytesUsed.value = storage.storageBytesUsed(currentUserId)
    }

    private fun buildSessionTitle(firstUserMessage: TeacherMessage?): String {
        if (firstUserMessage == null) return "Study Chat"
        val base = firstUserMessage.text.trim()
            .replace("\n", " ")
            .ifBlank { firstUserMessage.attachmentName }
            .ifBlank { "Study Chat" }
        return if (base.length <= 44) base else base.take(41).trimEnd() + "..."
    }

    fun explainFormula(formula: FormulaItem) {
        _activeFormula.value = formula
        _formulaExplanation.value = UiState.Loading
        viewModelScope.launch {
            try {
                var latest = ""
                aiRepo.explainFormulaStream(formula).collect { partial ->
                    latest = partial
                    _formulaExplanation.value = UiState.Success(partial)
                }
                if (latest.isBlank()) {
                    _formulaExplanation.value = UiState.Error("No explanation returned.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Formula explanation timed out", e)
                _formulaExplanation.value = UiState.Error("Explanation timed out after 60 seconds.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Formula explanation failed", e)
                _formulaExplanation.value = UiState.Error(e.localizedMessage ?: "Failed to explain formula.")
            }
        }
    }

    fun closeFormulaExplanation() {
        _activeFormula.value = null
        _formulaExplanation.value = null
    }

    fun generateFormulasForTopic(subject: String, topic: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty() || _isGeneratingFormulas.value) return
        _isGeneratingFormulas.value = true
        _formulaError.value = null
        viewModelScope.launch {
            try {
                val generated = aiRepo.generateChapterFormulas(subject, cleanTopic)
                _formulas.update { current -> generated + current }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generate formulas failed", e)
                _formulaError.value = e.localizedMessage ?: "Could not generate formulas."
            } finally {
                _isGeneratingFormulas.value = false
            }
        }
    }

    private fun newSessionId(): String = "sess_${UUID.randomUUID()}"

    private fun defaultWelcomeMessages(subject: String): List<TeacherMessage> = listOf(
        TeacherMessage(
            id = "welcome",
            isFromTeacher = true,
            subject = subject,
            chapter = "Class 10 CBSE Mentor",
            text = "Hello! I'm your Class 10 CBSE AI Teacher. Say hi, ask any question, attach a file, use voice input, or pick a chapter above to study together."
        )
    )
}
