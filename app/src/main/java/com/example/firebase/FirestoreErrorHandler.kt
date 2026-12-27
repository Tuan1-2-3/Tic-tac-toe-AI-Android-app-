package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  LIST,
  GET,
  WRITE,
  TRANSACTION,
}

private const val TAG = "FirestoreError"

/**
 * Logs structured JSON diagnostics for Firestore errors without leaking sensitive tokens.
 */
fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String,
): FirebaseFirestoreException? {
  val firestoreEx =
    generateSequence(exception) { it.cause }
      .filterIsInstance<FirebaseFirestoreException>()
      .firstOrNull()

  val user = runCatching { Firebase.auth.currentUser }.getOrNull()
  val providers = JSONArray()
  user?.providerData?.forEach { info ->
    providers.put(
      JSONObject().apply {
        put("providerId", info.providerId)
        put("email", info.email ?: JSONObject.NULL)
      }
    )
  }

  val payload =
    JSONObject().apply {
      put("error", firestoreEx?.message ?: exception.message ?: exception.javaClass.simpleName)
      put("code", firestoreEx?.code?.name ?: "UNKNOWN")
      put("operationType", operationType.name)
      put("path", path)
      put(
        "authInfo",
        JSONObject().apply {
          put("userId", user?.uid ?: JSONObject.NULL)
          put("providerInfo", providers)
        },
      )
    }

  Log.e(TAG, payload.toString())
  return firestoreEx
}
