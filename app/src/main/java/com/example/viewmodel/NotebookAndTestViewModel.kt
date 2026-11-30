package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiTeacherRepository
import com.example.data.StudyRepository
import com.example.model.GeneratedQuiz
import com.example.model.StudyNote
import com.example.model.TestResult
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "StudyVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface TestSessionState {
    data object Setup : TestSessionState
    data class Generating(val subject: String, val topic: String) : TestSessionState
    data class InProgress(
        val quiz: GeneratedQuiz,
        val selectedAnswers: Map<Int, Int>,
        val currentQuestionIndex: Int,
    ) : TestSessionState
    data class Submitted(
        val quiz: GeneratedQuiz,
        val selectedAnswers: Map<Int, Int>,
        val score: Int,
        val percentage: Int,
        val savedSuccessfully: Boolean,
    ) : TestSessionState
    data class Error(val message: String) : TestSessionState
}

class NotebookAndTestViewModel(
    private val studyRepo: StudyRepository,
    private val aiRepo: AiTeacherRepository,
    private val currentUserId: String,
) : ViewModel() {

    val notesState: StateFlow<UiState<List<StudyNote>>> = studyRepo.observeNotes(currentUserId)
        .map<List<StudyNote>, UiState<List<StudyNote>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing notes", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load study notes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val testResultsState: StateFlow<UiState<List<TestResult>>> = studyRepo.observeTestResults(currentUserId)
        .map<List<TestResult>, UiState<List<TestResult>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing test results", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load test history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSavingNote = MutableStateFlow(false)
    val isSavingNote: StateFlow<Boolean> = _isSavingNote.asStateFlow()

    private val _isEnhancingNote = MutableStateFlow(false)
    val isEnhancingNote: StateFlow<Boolean> = _isEnhancingNote.asStateFlow()

    private val _testSession = MutableStateFlow<TestSessionState>(TestSessionState.Setup)
    val testSession: StateFlow<TestSessionState> = _testSession.asStateFlow()

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun saveNote(
        existingNoteId: String?,
        title: String,
        subject: String,
        chapter: String,
        formula: String,
        content: String,
        aiGenerated: Boolean,
        onComplete: () -> Unit = {},
    ) {
        if (title.isBlank() || content.isBlank()) {
            _actionMessage.value = "Please enter both a note title and content."
            return
        }
        if (_isSavingNote.value) return
        _isSavingNote.value = true
        viewModelScope.launch {
            val result = if (existingNoteId.isNullOrBlank()) {
                studyRepo.addNote(title, subject, chapter, formula, content, aiGenerated)
            } else {
                studyRepo.updateNote(existingNoteId, title, subject, chapter, formula, content, aiGenerated)
            }
            _isSavingNote.value = false
            result.onSuccess {
                _actionMessage.value = if (existingNoteId.isNullOrBlank()) {
                    "Saved to My Notes"
                } else {
                    "Note updated"
                }
                onComplete()
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Failed to save note."
            }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            val result = studyRepo.deleteNote(noteId)
            result.onSuccess {
                _actionMessage.value = "Note deleted"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not delete note."
            }
        }
    }

    fun enhanceNoteDraft(
        subject: String,
        chapter: String,
        draftTitle: String,
        draftFormula: String,
        draftContent: String,
        onEnhanced: (title: String, formula: String, content: String) -> Unit,
    ) {
        if (_isEnhancingNote.value) return
        _isEnhancingNote.value = true
        viewModelScope.launch {
            try {
                val (newTitle, newFormula, newBody) = aiRepo.enhanceNoteWithAi(
                    subject = subject,
                    chapter = chapter,
                    draftTitle = draftTitle.ifBlank { chapter.ifBlank { subject } },
                    draftFormula = draftFormula,
                    draftContent = draftContent.ifBlank { "Create clear beginner-friendly Class 10 CBSE notes with formulas." }
                )
                onEnhanced(newTitle, newFormula, newBody)
                _actionMessage.value = "AI enhanced your notes!"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI note enhance failed", e)
                _actionMessage.value = e.localizedMessage ?: "AI could not enhance the note."
            } finally {
                _isEnhancingNote.value = false
            }
        }
    }

    fun startQuiz(
        subject: String,
        topic: String,
        difficulty: String,
        questionCount: Int,
    ) {
        val cleanTopic = topic.trim().ifEmpty { "$subject Mixed Revision" }
        _testSession.value = TestSessionState.Generating(subject, cleanTopic)
        viewModelScope.launch {
            try {
                val quiz = aiRepo.generateQuiz(subject, cleanTopic, difficulty, questionCount)
                _testSession.value = TestSessionState.InProgress(
                    quiz = quiz,
                    selectedAnswers = emptyMap(),
                    currentQuestionIndex = 0,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Start quiz failed", e)
                _testSession.value = TestSessionState.Error(
                    e.localizedMessage ?: "Could not generate practice test."
                )
            }
        }
    }

    fun selectAnswer(questionIndex: Int, optionIndex: Int) {
        _testSession.update { state ->
            if (state is TestSessionState.InProgress) {
                state.copy(selectedAnswers = state.selectedAnswers + (questionIndex to optionIndex))
            } else state
        }
    }

    fun goToQuestion(index: Int) {
        _testSession.update { state ->
            if (state is TestSessionState.InProgress) {
                val bounded = index.coerceIn(0, (state.quiz.questions.size - 1).coerceAtLeast(0))
                state.copy(currentQuestionIndex = bounded)
            } else state
        }
    }

    fun submitQuiz(
        onQuizCompleted: (subject: String, topic: String, percentage: Int) -> Unit = { _, _, _ -> },
    ) {
        val state = _testSession.value as? TestSessionState.InProgress ?: return
        val questions = state.quiz.questions
        val correctCount = questions.count { q ->
            state.selectedAnswers[q.index] == q.correctOptionIndex
        }
        val total = questions.size.coerceAtLeast(1)
        val percentage = ((correctCount * 100.0) / total).toInt().coerceIn(0, 100)

        viewModelScope.launch {
            val saveRes = studyRepo.saveTestResult(
                subject = state.quiz.subject,
                topic = state.quiz.topic,
                difficulty = state.quiz.difficulty,
                score = correctCount,
                totalQuestions = total,
            )
            _testSession.value = TestSessionState.Submitted(
                quiz = state.quiz,
                selectedAnswers = state.selectedAnswers,
                score = correctCount,
                percentage = percentage,
                savedSuccessfully = saveRes.isSuccess,
            )
            onQuizCompleted(state.quiz.subject, state.quiz.topic, percentage)
            if (saveRes.isFailure) {
                _actionMessage.value = saveRes.exceptionOrNull()?.localizedMessage
                    ?: "Score calculated, but could not sync to cloud history."
            }
        }
    }

    fun resetTestToSetup() {
        _testSession.value = TestSessionState.Setup
    }

    fun deleteTestResult(resultId: String) {
        viewModelScope.launch {
            studyRepo.deleteTestResult(resultId).onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not delete score record."
            }
        }
    }
}
