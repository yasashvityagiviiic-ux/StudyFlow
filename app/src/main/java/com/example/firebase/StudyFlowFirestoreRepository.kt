package com.example.firebase

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val major: String = "",
    val dailyGoalMinutes: Long = 120L,
    val pomodoroMinutes: Long = 25L,
    val breakMinutes: Long = 5L,
    val strictModeDefault: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudNotebook(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val accentIndex: Long = 0L,
    val summary: String = "",
    val studyGuide: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val targetPomos: Long = 2L,
    val completedPomos: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudFocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskTitle: String = "",
    val mode: String = "POMODORO",
    val durationMinutes: Long = 25L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudCommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorMajor: String = "",
    val tag: String = "Milestone",
    val body: String = "",
    val cheerCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudRoomCheckin(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomKey: String = "",
    val displayName: String = "",
    val major: String = "",
    val statusText: String = "",
    val focusMinutes: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

class StudyFlowFirestoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google to sync with Firestore.")

    private fun <T> Flow<T>.handleListenerErrors(uid: String, path: String, op: OperationType): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: (error as? Exception)
            if (root != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(root, op, path)
            }
            throw error
        }

    // --- Profile ---
    suspend fun upsertUserProfile(
        displayName: String,
        major: String,
        dailyGoalMinutes: Int,
        pomodoroMinutes: Int,
        breakMinutes: Int,
        strictModeDefault: Boolean,
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            val cleanName = displayName.trim().take(60).ifBlank { "Student" }
            val cleanMajor = major.trim().take(80).ifBlank { "General Studies" }
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to cleanName,
                        "major" to cleanMajor,
                        "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 720).toLong(),
                        "pomodoroMinutes" to pomodoroMinutes.coerceIn(5, 120).toLong(),
                        "breakMinutes" to breakMinutes.coerceIn(1, 30).toLong(),
                        "strictModeDefault" to strictModeDefault,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to cleanName,
                        "major" to cleanMajor,
                        "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(15, 720).toLong(),
                        "pomodoroMinutes" to pomodoroMinutes.coerceIn(5, 120).toLong(),
                        "breakMinutes" to breakMinutes.coerceIn(1, 30).toLong(),
                        "strictModeDefault" to strictModeDefault,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Notebooks ---
    suspend fun syncNotebook(
        localId: Long,
        title: String,
        subject: String,
        accentIndex: Int,
        summary: String,
        studyGuide: String,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/notebooks"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notebooks").document("nb_$localId")
            docPath = ref.path
            val snap = ref.get().await()
            val cleanTitle = title.trim().take(120).ifBlank { "Untitled Notebook" }
            val cleanSubject = subject.trim().take(60).ifBlank { "Study" }
            val cleanSummary = summary.trim().take(1000)
            val cleanGuide = studyGuide.trim().take(12000)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "accentIndex" to accentIndex.coerceIn(0, 4).toLong(),
                        "summary" to cleanSummary,
                        "studyGuide" to cleanGuide,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "subject" to cleanSubject,
                        "accentIndex" to accentIndex.coerceIn(0, 4).toLong(),
                        "summary" to cleanSummary,
                        "studyGuide" to cleanGuide,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSyncedNotebook(localId: Long): Result<Unit> {
        var docPath = "users/unauthenticated/notebooks/nb_$localId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notebooks").document("nb_$localId")
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Focus Tasks & Sessions ---
    suspend fun syncTask(
        localId: Long,
        title: String,
        subject: String,
        targetPomos: Int,
        completedPomos: Int,
        completed: Boolean,
    ): Result<Unit> {
        var docPath = "users/unauthenticated/tasks/task_$localId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document("task_$localId")
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "title" to title.trim().take(160).ifBlank { "Study task" },
                        "subject" to subject.trim().take(60).ifBlank { "General" },
                        "targetPomos" to targetPomos.coerceIn(1, 20).toLong(),
                        "completedPomos" to completedPomos.coerceIn(0, 100).toLong(),
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(160).ifBlank { "Study task" },
                        "subject" to subject.trim().take(60).ifBlank { "General" },
                        "targetPomos" to targetPomos.coerceIn(1, 20).toLong(),
                        "completedPomos" to completedPomos.coerceIn(0, 100).toLong(),
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordFocusSession(taskTitle: String, mode: String, durationMinutes: Int): Result<Unit> {
        var docPath = "users/unauthenticated/focus_sessions"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("focus_sessions").document()
            docPath = ref.path
            val safeMode = if (mode in setOf("POMODORO", "TIMER", "STOPWATCH")) mode else "POMODORO"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "taskTitle" to taskTitle.trim().take(160).ifBlank { "Focused study" },
                    "mode" to safeMode,
                    "durationMinutes" to durationMinutes.coerceIn(1, 480).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Shared Community Feed ---
    fun observeCommunityPosts(): Flow<List<CloudCommunityPost>> = flow {
        val uid = requireUserId()
        val path = "community_posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudCommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun createCommunityPost(
        authorName: String,
        authorMajor: String,
        tag: String,
        body: String,
    ): Result<Unit> {
        var docPath = "community_posts"
        return try {
            val uid = requireUserId()
            val safeTag = if (tag in setOf("Streak", "Study Tip", "Milestone", "Room Invite")) tag else "Milestone"
            val ref = db.collection("community_posts").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "authorName" to authorName.trim().take(60).ifBlank { "Student" },
                    "authorMajor" to authorMajor.trim().take(80).ifBlank { "General Studies" },
                    "tag" to safeTag,
                    "body" to body.trim().take(1000),
                    "cheerCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adjustCheerCount(postId: String, delta: Long): Result<Unit> {
        var docPath = "community_posts/$postId"
        return try {
            requireUserId()
            require(delta == 1L || delta == -1L) { "Cheer delta must be +1 or -1" }
            val ref = db.collection("community_posts").document(postId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "cheerCount" to FieldValue.increment(delta),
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

    // --- Live Study Room Check-Ins ---
    fun observeRoomCheckins(roomKey: String): Flow<List<CloudRoomCheckin>> = flow {
        val uid = requireUserId()
        val path = "study_rooms/$roomKey/checkins"
        emitAll(
            db.collection("study_rooms").document(roomKey).collection("checkins")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudRoomCheckin::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .handleListenerErrors(uid, path, OperationType.LIST)
        )
    }

    suspend fun upsertRoomCheckin(
        roomKey: String,
        displayName: String,
        major: String,
        statusText: String,
        focusMinutes: Int,
    ): Result<Unit> {
        var docPath = "study_rooms/$roomKey/checkins"
        return try {
            val uid = requireUserId()
            val ref = db.collection("study_rooms").document(roomKey).collection("checkins").document(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to displayName.trim().take(60).ifBlank { "Student" },
                        "major" to major.trim().take(80).ifBlank { "General Studies" },
                        "statusText" to statusText.trim().take(200),
                        "focusMinutes" to focusMinutes.coerceIn(0, 2000).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "roomKey" to roomKey.take(64),
                        "displayName" to displayName.trim().take(60).ifBlank { "Student" },
                        "major" to major.trim().take(80).ifBlank { "General Studies" },
                        "statusText" to statusText.trim().take(200),
                        "focusMinutes" to focusMinutes.coerceIn(0, 2000).toLong(),
                        "visibility" to "public",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
