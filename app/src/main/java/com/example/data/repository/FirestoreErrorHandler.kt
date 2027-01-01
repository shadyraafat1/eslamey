package com.example.data.repository

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

/**
 * Logs anonymized Firestore diagnostics strictly in debug builds without exposing any user PII
 * (no emails, provider identities, or UIDs in system logs).
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val code = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError.javaClass.simpleName
    val summary = "op=${operationType.value}, code=$code, path=${path?.substringBefore("/") ?: "unknown"}"
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error ($summary): ${rootError.message}")
    }
    return summary
}
