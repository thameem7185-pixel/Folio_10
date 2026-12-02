package com.example.auth

import android.util.Log
import android.util.Patterns
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val TAG = "Auth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun signInWithEmail(
    email: String,
    password: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.isEmpty()) {
        onAuthError("Please enter your password.")
        return
    }

    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email sign-in failed", e)
            onAuthError(mapAuthErrorMessage(e))
        }
    }
}

fun registerWithEmail(
    studentName: String,
    email: String,
    password: String,
    confirmPassword: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanName = studentName.trim()
    val cleanEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onAuthError("Please enter a valid email address.")
        return
    }
    if (password.length < 6) {
        onAuthError("Password must be at least 6 characters long.")
        return
    }
    if (password != confirmPassword) {
        onAuthError("Passwords do not match.")
        return
    }

    scope.launch {
        try {
            val result = Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
            if (user != null && cleanName.isNotEmpty()) {
                val profileUpdates = userProfileChangeRequest {
                    displayName = cleanName.take(60)
                }
                user.updateProfile(profileUpdates).await()
                user.reload().await()
            }
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Email registration failed", e)
            onAuthError(mapAuthErrorMessage(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    onSuccess: (String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val cleanEmail = email.trim()
    if (!Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
        onError("Enter your email address first so we can send a reset link.")
        return
    }

    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess("Password reset email sent to $cleanEmail. Check your inbox or spam folder.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Password reset failed", e)
            onError(mapAuthErrorMessage(e))
        }
    }
}

fun signOut(
    onSignOutComplete: () -> Unit = {},
) {
    Firebase.auth.signOut()
    onSignOutComplete()
}

private fun mapAuthErrorMessage(error: Exception): String = when (error) {
    is FirebaseAuthWeakPasswordException ->
        "Password is too weak. Please choose at least 6 characters."
    is FirebaseAuthInvalidCredentialsException ->
        "Invalid email or password. Please check your credentials and try again."
    is FirebaseAuthInvalidUserException ->
        "No account found with that email. Switch to Create Account to sign up."
    is FirebaseAuthUserCollisionException ->
        "An account already exists with this email. Switch to Sign In instead."
    is FirebaseNetworkException ->
        "Network error. Please check your internet connection and try again."
    is FirebaseAuthException -> when (error.errorCode) {
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "Email/Password sign-in is disabled for the Firebase project in google-services.json. Enable Authentication → Email/Password in Firebase Console (or switch GOOGLE_SERVICES_JSON to your own Firebase project)."
        "ERROR_TOO_MANY_REQUESTS" ->
            "Too many attempts. Please wait a moment before trying again."
        else -> error.localizedMessage ?: "Authentication failed. Please try again."
    }
    else -> error.localizedMessage ?: "Authentication failed. Please try again."
}
