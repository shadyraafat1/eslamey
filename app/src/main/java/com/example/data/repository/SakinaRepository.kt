package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.DailyPrayerLog
import com.example.data.model.DuaRequest
import com.example.data.model.HabitPlan
import com.example.data.model.MoodCheckIn
import com.example.data.model.MoodType
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.model.SupportMessage
import com.example.data.model.SupportRoom
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SakinaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    // --- 1. USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(error, OperationType.GET, "users/$userId", userId)
                throw error
            }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile creation." }
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val initial = mapOf(
                    "userId" to uid,
                    "persona" to UserPersona.YOUTH.name,
                    "darkMode" to false,
                    "onboardingCompleted" to false,
                    "quranMinutesPerDay" to 15L,
                    "quranPagesCompleted" to 0L,
                    "lastReadSurah" to 1L,
                    "goodDeedsPoints" to 0L,
                    "tasbihTotalCount" to 0L,
                    "remindersEnabled" to true,
                    "prayerCityId" to "cairo",
                    "adhanNotificationsEnabled" to false,
                    "selectedMuezzinId" to "alafasy",
                    "salawatEnabled" to true,
                    "salawatIntervalMinutes" to 30L,
                    "salawatVoiceEnabled" to true,
                    "salawatPhraseIndex" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(initial).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile update." }
            val safeUpdates = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically increments a numeric counter on the user's profile via Firestore transaction
     * so rapid taps (e.g. Tasbih) never drop counts or overwrite each other.
     */
    suspend fun incrementProfileCounter(
        userId: String,
        field: String,
        delta: Long,
        maxCap: Long
    ): Result<Unit> {
        if (delta <= 0L) return Result.success(Unit)
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user counter increment." }
            val ref = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val current = snap.getLong(field) ?: 0L
                val updated = (current + delta).coerceIn(0L, maxCap)
                tx.update(
                    ref,
                    mapOf(
                        field to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Permanently deletes all cloud data owned by the user (prayers, moods, habitPlans,
     * own community posts, profile document) and deletes their Firebase Auth account.
     */
    suspend fun deleteUserAccountAndData(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("No authenticated user to delete.")
            check(user.uid == userId) { "Refusing cross-user account deletion." }

            val userRef = db.collection("users").document(userId)

            // Delete subcollections in batches
            for (sub in listOf("prayers", "moods", "habitPlans")) {
                val docs = userRef.collection(sub).get().await().documents
                docs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            // Best-effort delete user's own support messages and dua requests
            runCatching {
                val ownMsgs = db.collection("supportMessages")
                    .whereEqualTo("authorUid", userId)
                    .get().await().documents
                ownMsgs.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            runCatching {
                val ownDuas = db.collection("duaRequests")
                    .whereEqualTo("authorUid", userId)
                    .get().await().documents
                ownDuas.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }

            // Delete root profile document
            userRef.delete().await()

            // Delete Firebase Authentication user account
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 2. DAILY PRAYER LOGS ---

    fun observePrayerLog(userId: String, dateKey: String): Flow<DailyPrayerLog> =
        db.collection("users").document(userId)
            .collection("prayers").document(dateKey)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        DailyPrayerLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: DailyPrayerLog(id = dateKey)
                } else {
                    DailyPrayerLog(id = dateKey)
                }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(error, OperationType.GET, "users/$userId/prayers/$dateKey", userId)
                throw error
            }

    fun observeRecentPrayerLogs(userId: String): Flow<List<DailyPrayerLog>> =
        db.collection("users").document(userId)
            .collection("prayers")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DailyPrayerLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.id }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(error, OperationType.LIST, "users/$userId/prayers", userId)
                throw error
            }

    suspend fun updatePrayerStatus(
        userId: String,
        dateKey: String,
        prayer: PrayerName,
        status: PrayerStatus
    ): Result<Unit> {
        val docPath = "users/$userId/prayers/$dateKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user prayer update." }
            val ref = db.collection("users").document(uid).collection("prayers").document(dateKey)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    tx.update(
                        ref,
                        mapOf(
                            prayer.fieldKey to status.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val initial = mutableMapOf<String, Any>(
                        "fajr" to PrayerStatus.NONE.name,
                        "dhuhr" to PrayerStatus.NONE.name,
                        "asr" to PrayerStatus.NONE.name,
                        "maghrib" to PrayerStatus.NONE.name,
                        "isha" to PrayerStatus.NONE.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    initial[prayer.fieldKey] = status.name
                    tx.set(ref, initial)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- 3. MOOD CHECK-INS ---

    fun observeMoodCheckIns(userId: String): Flow<List<MoodCheckIn>> =
        db.collection("users").document(userId)
            .collection("moods")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    MoodCheckIn::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(error, OperationType.LIST, "users/$userId/moods", userId)
                throw error
            }

    suspend fun recordMoodCheckIn(userId: String, dateKey: String, mood: MoodType): Result<Unit> {
        val colPath = "users/$userId/moods"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user mood write." }
            val docRef = db.collection("users").document(uid).collection("moods").document()
            val payload = mapOf(
                "dateKey" to dateKey,
                "moodType" to mood.name,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    // --- 4. 7-DAY HABIT PLANS ---

    fun observeHabitPlans(userId: String): Flow<List<HabitPlan>> =
        db.collection("users").document(userId)
            .collection("habitPlans")
            .limit(30)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    HabitPlan::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                logFlowErrorIfSignedIn(error, OperationType.LIST, "users/$userId/habitPlans", userId)
                throw error
            }

    suspend fun createHabitPlan(userId: String, habitName: String): Result<Unit> {
        val colPath = "users/$userId/habitPlans"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user habit plan creation." }
            val trimmed = habitName.trim()
            require(trimmed.length in 2..100) { "اسم العادة يجب أن يكون بين حرفين و100 حرف." }
            val docRef = db.collection("users").document(uid).collection("habitPlans").document()
            val payload = mapOf(
                "habitName" to trimmed,
                "completedDays" to emptyList<Long>(),
                "streakDays" to 0L,
                "rescueCount" to 0L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun toggleHabitDay(userId: String, plan: HabitPlan, day: Long): Result<Unit> {
        val docPath = "users/$userId/habitPlans/${plan.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user habit plan update." }
            require(plan.id.isNotBlank()) { "Plan ID must not be blank." }
            val updatedDays = if (plan.completedDays.contains(day)) {
                plan.completedDays.filter { it != day }
            } else {
                (plan.completedDays + day).distinct().sorted().take(7)
            }
            val newStreak = updatedDays.size.toLong()
            db.collection("users").document(uid)
                .collection("habitPlans").document(plan.id)
                .update(
                    mapOf(
                        "completedDays" to updatedDays,
                        "streakDays" to newStreak,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun incrementRescueCount(userId: String, plan: HabitPlan): Result<Unit> {
        val docPath = "users/$userId/habitPlans/${plan.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user rescue update." }
            require(plan.id.isNotBlank()) { "Plan ID must not be blank." }
            val ref = db.collection("users").document(uid).collection("habitPlans").document(plan.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                val cur = snap.getLong("rescueCount") ?: 0L
                tx.update(
                    ref,
                    mapOf(
                        "rescueCount" to (cur + 1L).coerceAtMost(10000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteHabitPlan(userId: String, planId: String): Result<Unit> {
        val docPath = "users/$userId/habitPlans/$planId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user habit plan deletion." }
            db.collection("users").document(uid)
                .collection("habitPlans").document(planId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 5. UNIFIED ANONYMOUS SUPPORT ROOM (BOUNDED QUERIES + TRANSACTIONS) ---

    fun observeSupportMessages(@Suppress("UNUSED_PARAMETER") room: SupportRoom = SupportRoom.UNIFIED): Flow<List<SupportMessage>> =
        db.collection("supportMessages")
            .whereIn("room", listOf(SupportRoom.UNIFIED.name, SupportRoom.YOUTH.name, SupportRoom.GIRL.name))
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    SupportMessage::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                    .filter { it.reportCount < 3L }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val uid = auth.currentUser?.uid
                if (uid != null) {
                    logFlowErrorIfSignedIn(error, OperationType.LIST, "supportMessages", uid)
                }
                throw error
            }

    suspend fun postSupportMessage(room: SupportRoom, content: String): Result<Unit> {
        val colPath = "supportMessages"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim()
            require(trimmed.length in 3..500) { "الرسالة يجب أن تكون بين 3 و500 حرف." }
            val docRef = db.collection(colPath).document()
            val payload = mapOf(
                "authorUid" to uid,
                "room" to room.name,
                "content" to trimmed,
                "reportCount" to 0L,
                "reportedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun reportSupportMessage(message: SupportMessage): Result<Unit> {
        val docPath = "supportMessages/${message.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("supportMessages").document(message.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                @Suppress("UNCHECKED_CAST")
                val existingReporters = (snap.get("reportedByUids") as? List<String>).orEmpty()
                if (uid in existingReporters) return@runTransaction
                val curCount = snap.getLong("reportCount") ?: existingReporters.size.toLong()
                tx.update(
                    ref,
                    mapOf(
                        "reportCount" to (curCount + 1L),
                        "reportedByUids" to (existingReporters + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSupportMessage(messageId: String): Result<Unit> {
        val docPath = "supportMessages/$messageId"
        return try {
            requireUserId()
            db.collection("supportMessages").document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 6. COMMUNITY DUA WALL (BOUNDED QUERIES + TRANSACTIONS) ---

    fun observeDuaRequests(): Flow<List<DuaRequest>> =
        db.collection("duaRequests")
            .whereEqualTo("visibility", "COMMUNITY")
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    DuaRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                    .filter { it.reportCount < 3L }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val uid = auth.currentUser?.uid
                if (uid != null) {
                    logFlowErrorIfSignedIn(error, OperationType.LIST, "duaRequests", uid)
                }
                throw error
            }

    suspend fun postDuaRequest(content: String): Result<Unit> {
        val colPath = "duaRequests"
        return try {
            val uid = requireUserId()
            val trimmed = content.trim()
            require(trimmed.length in 3..400) { "الدعاء يجب أن يكون بين 3 و400 حرف." }
            val docRef = db.collection(colPath).document()
            val payload = mapOf(
                "authorUid" to uid,
                "visibility" to "COMMUNITY",
                "content" to trimmed,
                "ameenCount" to 0L,
                "ameenByUids" to emptyList<String>(),
                "reportCount" to 0L,
                "reportedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun tapAmeen(dua: DuaRequest): Result<Unit> {
        val docPath = "duaRequests/${dua.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("duaRequests").document(dua.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                @Suppress("UNCHECKED_CAST")
                val existingUids = (snap.get("ameenByUids") as? List<String>).orEmpty()
                if (uid in existingUids) return@runTransaction
                val curCount = snap.getLong("ameenCount") ?: existingUids.size.toLong()
                tx.update(
                    ref,
                    mapOf(
                        "ameenCount" to (curCount + 1L),
                        "ameenByUids" to (existingUids + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reportDua(dua: DuaRequest): Result<Unit> {
        val docPath = "duaRequests/${dua.id}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("duaRequests").document(dua.id)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) return@runTransaction
                @Suppress("UNCHECKED_CAST")
                val existingReporters = (snap.get("reportedByUids") as? List<String>).orEmpty()
                if (uid in existingReporters) return@runTransaction
                val curCount = snap.getLong("reportCount") ?: existingReporters.size.toLong()
                tx.update(
                    ref,
                    mapOf(
                        "reportCount" to (curCount + 1L),
                        "reportedByUids" to (existingReporters + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDua(duaId: String): Result<Unit> {
        val docPath = "duaRequests/$duaId"
        return try {
            requireUserId()
            db.collection("duaRequests").document(duaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logFlowErrorIfSignedIn(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
