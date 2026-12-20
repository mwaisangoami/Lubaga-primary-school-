package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

object FirestoreErrorHandler {
    private const val TAG = "FirestoreError"

    fun handleFirestoreError(
        error: Throwable,
        operationType: OperationType,
        path: String
    ): String {
        val user = Firebase.auth.currentUser
        val providerArray = JSONArray().apply {
            user?.providerData?.forEach { info ->
                put(
                    JSONObject().apply {
                        put("providerId", info.providerId)
                        put("email", info.email ?: "")
                    }
                )
            }
        }
        val payload = JSONObject().apply {
            put("error", error.message ?: error.javaClass.simpleName)
            put("operationType", operationType.value)
            put("path", path)
            put(
                "authInfo",
                JSONObject().apply {
                    put("userId", user?.uid ?: "")
                    put("email", user?.email ?: "")
                    put("emailVerified", user?.isEmailVerified ?: false)
                    put("providerInfo", providerArray)
                }
            )
        }
        val json = payload.toString()
        Log.e(TAG, json, error)
        return when ((error as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied. Only the Head of School can change official records."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Cloud database temporarily unreachable. Check your internet connection."
            FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
                "Invalid details submitted. Please check your entries."
            else -> error.message ?: "Cloud sync error. Please try again."
        }
    }
}
