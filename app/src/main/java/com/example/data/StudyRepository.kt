package com.example.data

import android.content.Context
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.firebase.resolveFirestoreDatabaseId
import com.example.model.CbseSubject
import com.example.model.StudyNote
import com.example.model.TestDifficulty
import com.example.model.TestResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            resolveFirestoreDatabaseId(context.applicationContext)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in to access your Class 10 notebook.")
    }

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTestResults(userId: String): Flow<List<TestResult>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Authenticated user mismatch." }
        val path = "users/$uid/testResults"
        emitAll(
            db.collection("users").document(uid).collection("testResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TestResult::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addNote(
        title: String,
        subject: String,
        chapter: String,
        formula: String,
        content: String,
        aiGenerated: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(150)
            val cleanSubject = CbseSubject.fromLabel(subject).label
            val cleanChapter = chapter.trim().take(150)
            val cleanFormula = formula.trim().take(1500)
            val cleanContent = content.trim().take(10000)

            require(cleanTitle.isNotEmpty()) { "Note title cannot be empty." }
            require(cleanContent.isNotEmpty()) { "Note content cannot be empty." }

            val docRef = db.collection("users").document(uid).collection("notes").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "subject" to cleanSubject,
                "chapter" to cleanChapter,
                "formula" to cleanFormula,
                "content" to cleanContent,
                "aiGenerated" to aiGenerated,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        noteId: String,
        title: String,
        subject: String,
        chapter: String,
        formula: String,
        content: String,
        aiGenerated: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val cleanTitle = title.trim().take(150)
            val cleanSubject = CbseSubject.fromLabel(subject).label
            val cleanChapter = chapter.trim().take(150)
            val cleanFormula = formula.trim().take(1500)
            val cleanContent = content.trim().take(10000)

            require(cleanTitle.isNotEmpty()) { "Note title cannot be empty." }
            require(cleanContent.isNotEmpty()) { "Note content cannot be empty." }

            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "chapter" to cleanChapter,
                    "formula" to cleanFormula,
                    "content" to cleanContent,
                    "aiGenerated" to aiGenerated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$noteId"
        return try {
            val uid = requireUserId()
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTestResult(
        subject: String,
        topic: String,
        difficulty: String,
        score: Int,
        totalQuestions: Int,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/testResults"
        return try {
            val uid = requireUserId()
            val cleanSubject = CbseSubject.fromLabel(subject).label
            val cleanTopic = topic.trim().ifEmpty { "$cleanSubject Revision" }.take(150)
            val cleanDifficulty = TestDifficulty.fromLabel(difficulty).label
            val safeTotal = totalQuestions.coerceIn(1, 50)
            val safeScore = score.coerceIn(0, safeTotal)
            val percentage = ((safeScore * 100.0) / safeTotal).toInt().coerceIn(0, 100)

            val docRef = db.collection("users").document(uid).collection("testResults").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "subject" to cleanSubject,
                "topic" to cleanTopic,
                "difficulty" to cleanDifficulty,
                "score" to safeScore.toLong(),
                "totalQuestions" to safeTotal.toLong(),
                "percentage" to percentage.toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTestResult(resultId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/testResults/$resultId"
        return try {
            val uid = requireUserId()
            require(resultId.isNotBlank()) { "Result ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("testResults").document(resultId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
