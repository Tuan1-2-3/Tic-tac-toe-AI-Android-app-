package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "GoogleAuthHelper"

enum class DeleteAuthOutcome {
  DELETED,
  CANCELLED,
}

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

fun isFirebaseAvailable(context: Context): Boolean =
  runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

fun FirebaseUser.toOnlineUser(): OnlineUser =
  OnlineUser(
    uid = uid,
    displayName = displayName?.takeIf { it.isNotBlank() } ?: "Player",
    photoUrl = photoUrl?.toString(),
  )

object GoogleAuthHelper {

  fun currentUser(context: Context): OnlineUser? {
    if (!isFirebaseAvailable(context)) return null
    return runCatching { Firebase.auth.currentUser?.toOnlineUser() }.getOrNull()
  }

  fun authStateFlow(context: Context): Flow<OnlineUser?> = callbackFlow {
    if (!isFirebaseAvailable(context)) {
      trySend(null)
      close()
      return@callbackFlow
    }
    val auth = Firebase.auth
    val listener =
      FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser?.toOnlineUser())
      }
    trySend(auth.currentUser?.toOnlineUser())
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  /**
   * Attempts silent sign-in for previously authorized Google accounts only.
   * Uses a single GetGoogleIdOption per GetCredentialRequest.
   */
  suspend fun attemptAutoSignIn(context: Context): OnlineUser? {
    if (!isFirebaseAvailable(context)) return null
    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existing != null) return existing.toOnlineUser()

    val activity = context.findActivity() ?: return null
    val webClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    if (webClientId.isNullOrBlank()) return null

    return try {
      val option =
        GetGoogleIdOption.Builder()
          .setFilterByAuthorizedAccounts(true)
          .setServerClientId(webClientId)
          .setAutoSelectEnabled(true)
          .build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = CredentialManager.create(activity).getCredential(activity, request)
      exchangeCredentialWithFirebase(response.credential)
    } catch (_: NoCredentialException) {
      null
    } catch (_: GetCredentialCancellationException) {
      null
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialException) {
      Log.w(AUTH_TAG, "Silent sign-in unavailable: ${e.message}")
      null
    } catch (e: Exception) {
      Log.w(AUTH_TAG, "Silent sign-in failed: ${e.message}")
      null
    }
  }

  /**
   * Explicit interactive Google Sign-In flow via Jetpack Credential Manager.
   * Returns Result.success(null) if the user cancelled the dialog.
   */
  suspend fun signInWithGoogle(context: Context): Result<OnlineUser?> {
    if (!isFirebaseAvailable(context)) {
      return Result.failure(IllegalStateException("Firebase is not initialized."))
    }
    val activity =
      context.findActivity()
        ?: return Result.failure(IllegalStateException("Activity context required for sign-in."))
    val webClientId =
      runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    if (webClientId.isNullOrBlank()) {
      return Result.failure(IllegalStateException("Missing default_web_client_id resource."))
    }

    return try {
      val option = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = CredentialManager.create(activity).getCredential(activity, request)
      val user = exchangeCredentialWithFirebase(response.credential)
      Result.success(user)
    } catch (_: GetCredentialCancellationException) {
      Result.success(null)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialException) {
      Log.e(AUTH_TAG, "Credential Manager sign-in error: ${e.type} - ${e.message}")
      Result.failure(e)
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Firebase Google sign-in error: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Re-authenticates the currently signed-in Firebase user using Google Sign-In.
   * Returns Result.success(false) if the user cancelled the prompt.
   */
  suspend fun reauthenticateWithGoogle(context: Context): Result<Boolean> {
    if (!isFirebaseAvailable(context)) {
      return Result.failure(IllegalStateException("Firebase is not initialized."))
    }
    val user =
      Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("No signed-in user to re-authenticate."))
    val activity =
      context.findActivity()
        ?: return Result.failure(
          IllegalStateException("Activity context required for re-authentication.")
        )
    val webClientId =
      runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    if (webClientId.isNullOrBlank()) {
      return Result.failure(IllegalStateException("Missing default_web_client_id resource."))
    }

    return try {
      val option = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = CredentialManager.create(activity).getCredential(activity, request)
      val credential = response.credential
      if (
        credential is CustomCredential &&
          credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
      ) {
        val googleId = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleId.idToken, null)
        user.reauthenticate(firebaseCredential).await()
        Result.success(true)
      } else {
        Result.failure(IllegalStateException("Unsupported credential type: ${credential.type}"))
      }
    } catch (_: GetCredentialCancellationException) {
      Result.success(false)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialException) {
      Log.e(AUTH_TAG, "Credential Manager re-auth error: ${e.type} - ${e.message}")
      Result.failure(e)
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Firebase re-auth error: ${e.message}")
      Result.failure(e)
    }
  }

  /**
   * Deletes the currently signed-in Firebase Auth account.
   * Automatically triggers interactive Google re-authentication if required by Firebase.
   */
  suspend fun deleteCurrentUser(context: Context): Result<DeleteAuthOutcome> {
    if (!isFirebaseAvailable(context)) {
      return Result.failure(IllegalStateException("Firebase is not initialized."))
    }
    val user = Firebase.auth.currentUser
    if (user == null) {
      clearCredentialState(context)
      return Result.success(DeleteAuthOutcome.DELETED)
    }

    return try {
      user.delete().await()
      signOut(context)
      Result.success(DeleteAuthOutcome.DELETED)
    } catch (_: FirebaseAuthRecentLoginRequiredException) {
      val reauthResult = reauthenticateWithGoogle(context)
      if (reauthResult.isFailure) {
        return Result.failure(
          reauthResult.exceptionOrNull()
            ?: IllegalStateException("Google re-authentication failed.")
        )
      }
      if (reauthResult.getOrNull() != true) {
        return Result.success(DeleteAuthOutcome.CANCELLED)
      }
      try {
        val refreshedUser = Firebase.auth.currentUser
        if (refreshedUser != null) {
          refreshedUser.delete().await()
        }
        signOut(context)
        Result.success(DeleteAuthOutcome.DELETED)
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(AUTH_TAG, "Firebase delete after re-auth error: ${e.message}")
        Result.failure(e)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(AUTH_TAG, "Firebase delete user error: ${e.message}")
      Result.failure(e)
    }
  }

  private suspend fun exchangeCredentialWithFirebase(
    credential: androidx.credentials.Credential
  ): OnlineUser {
    if (
      credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      val googleId = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential = GoogleAuthProvider.getCredential(googleId.idToken, null)
      val result = Firebase.auth.signInWithCredential(firebaseCredential).await()
      val user =
        result.user ?: throw IllegalStateException("Firebase returned null user after sign-in.")
      return user.toOnlineUser()
    }
    throw IllegalStateException("Unsupported credential type: ${credential.type}")
  }

  private suspend fun clearCredentialState(context: Context) {
    withContext(NonCancellable) {
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      if (isFirebaseAvailable(context)) {
        runCatching { Firebase.auth.signOut() }
      }
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }
}
