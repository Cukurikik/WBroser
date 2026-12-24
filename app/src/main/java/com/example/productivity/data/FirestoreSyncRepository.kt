package com.example.productivity.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.productivity.domain.CloudClipboardItem
import com.example.productivity.domain.CloudSyncProfile
import com.example.productivity.domain.KanbanColumn
import com.example.productivity.domain.ProductivityTask
import com.example.productivity.domain.SharedTeamWorkspace
import com.example.productivity.domain.SidebarNote
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = Firebase.auth
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class FirestoreNoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val linkedUrl: String? = null,
    val clipQuote: String? = null,
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTaskDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val details: String = "",
    val columnStatus: String = "TODO",
    val completed: Boolean = false,
    val priority: Long = 2L,
    val dueDateMs: Long = 0L,
    val linkedUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun attemptSilentGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onResult: (FirebaseUser?) -> Unit
) {
    val existing = Firebase.auth.currentUser
    if (existing != null) {
        onResult(existing)
        return
    }
    val activity = context.findActivity() ?: run { onResult(null); return }
    val clientId = try { context.getString(R.string.default_web_client_id) } catch (_: Exception) { onResult(null); return }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onResult(res.user)
            } else onResult(null)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onResult(null)
        }
    }
}

fun launchInteractiveGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: (FirebaseUser?) -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Aktivitas Android tidak tersedia untuk Google Sign-In")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Konfigurasi default_web_client_id tidak ditemukan")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess(res.user)
            } else {
                onError("Tipe kredensial Google tidak valid")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onError(e.localizedMessage ?: "Gagal masuk dengan Google")
        }
    }
}

fun signOutGoogleAccount(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

/**
 * Authenticated Firestore repository bound strictly to R.string.firestore_database_id.
 */
class FirestoreSyncRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Cloud Sync.")

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_default" }

    fun observeCloudClipboard(userId: String): Flow<List<CloudClipboardItem>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/cloud_clipboard"
        emitAll(
            db.collection("users").document(userId).collection("cloud_clipboard")
                .snapshots()
                .map { snap -> snap.toObjects(CloudClipboardItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSharedWorkspaces(userId: String): Flow<List<SharedTeamWorkspace>> = flow {
        require(userId.isNotBlank())
        val path = "shared_workspaces"
        emitAll(
            db.collection("shared_workspaces")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(SharedTeamWorkspace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudNotes(userId: String): Flow<List<SidebarNote>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreNoteDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { d ->
                        SidebarNote(
                            id = d.id,
                            title = d.title,
                            bodyMarkdown = d.body,
                            linkedUrl = d.linkedUrl,
                            clipQuote = d.clipQuote,
                            pinned = d.pinned,
                            createdAt = (d.createdAt?.seconds ?: 0L) * 1000L,
                            updatedAt = (d.updatedAt?.seconds ?: 0L) * 1000L
                        )
                    }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudTasks(userId: String): Flow<List<ProductivityTask>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/tasks"
        emitAll(
            db.collection("users").document(userId).collection("tasks")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FirestoreTaskDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).map { d ->
                        ProductivityTask(
                            id = d.id,
                            title = d.title,
                            details = d.details,
                            column = KanbanColumn.fromCode(d.columnStatus),
                            completed = d.completed,
                            priority = d.priority.toInt().coerceIn(1, 3),
                            dueDateMs = d.dueDateMs,
                            linkedUrl = d.linkedUrl,
                            createdAt = (d.createdAt?.seconds ?: 0L) * 1000L,
                            updatedAt = (d.updatedAt?.seconds ?: 0L) * 1000L
                        )
                    }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertSyncSnapshot(
        deviceLabel: String,
        bookmarksCount: Long,
        tabsCount: Long,
        selectiveFlags: String,
        payloadSummary: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/sync_profiles/default"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sync_profiles").document("default")
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "deviceLabel" to deviceLabel.take(100).ifBlank { "WBroser" },
                        "bookmarksCount" to bookmarksCount.coerceIn(0L, 100000L),
                        "tabsCount" to tabsCount.coerceIn(0L, 10000L),
                        "selectiveFlags" to selectiveFlags.take(500),
                        "payloadSummary" to payloadSummary.take(50000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "deviceLabel" to deviceLabel.take(100).ifBlank { "WBroser" },
                        "bookmarksCount" to bookmarksCount.coerceIn(0L, 100000L),
                        "tabsCount" to tabsCount.coerceIn(0L, 10000L),
                        "selectiveFlags" to selectiveFlags.take(500),
                        "payloadSummary" to payloadSummary.take(50000),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun fetchSyncSnapshot(): Result<CloudSyncProfile?> {
        var docPath = "users/unauthenticated/sync_profiles/default"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("sync_profiles").document("default")
            docPath = ref.path
            val snap = ref.get().await()
            val profile = if (snap.exists()) {
                snap.toObject(CloudSyncProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else null
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushClipboardOrDrop(content: String, kind: String, deviceName: String, title: String?): Result<Unit> {
        var docPath = "users/unauthenticated/cloud_clipboard"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("cloud_clipboard").document()
            docPath = ref.path
            val safeKind = if (kind in setOf("CLIPBOARD", "DROP_LINK", "DROP_NOTE")) kind else "CLIPBOARD"
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "content" to content.trim().take(20000).ifBlank { "-" },
                "kind" to safeKind,
                "deviceName" to deviceName.take(100).ifBlank { "WBroser" },
                "title" to title?.take(300)?.takeIf { it.isNotBlank() },
                "pinned" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClipboardItem(clipId: String): Result<Unit> {
        var docPath = "users/unauthenticated/cloud_clipboard/$clipId"
        return try {
            val uid = requireUserId()
            val safeId = sanitizeDocId(clipId)
            val ref = db.collection("users").document(uid).collection("cloud_clipboard").document(safeId)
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

    suspend fun saveNoteCloud(note: SidebarNote): Result<Unit> {
        val docId = sanitizeDocId(note.id)
        var docPath = "users/unauthenticated/notes/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(docId)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mapOf<String, Any?>(
                    "title" to note.title.take(300).ifBlank { "Catatan" },
                    "body" to note.bodyMarkdown.take(30000),
                    "linkedUrl" to note.linkedUrl?.take(2000)?.takeIf { it.isNotBlank() },
                    "clipQuote" to note.clipQuote?.take(5000)?.takeIf { it.isNotBlank() },
                    "pinned" to note.pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to note.title.take(300).ifBlank { "Catatan" },
                    "body" to note.bodyMarkdown.take(30000),
                    "linkedUrl" to note.linkedUrl?.take(2000)?.takeIf { it.isNotBlank() },
                    "clipQuote" to note.clipQuote?.take(5000)?.takeIf { it.isNotBlank() },
                    "pinned" to note.pinned,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNoteCloud(noteId: String): Result<Unit> {
        val docId = sanitizeDocId(noteId)
        var docPath = "users/unauthenticated/notes/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(docId)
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

    suspend fun saveTaskCloud(task: ProductivityTask): Result<Unit> {
        val docId = sanitizeDocId(task.id)
        var docPath = "users/unauthenticated/tasks/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document(docId)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mapOf<String, Any?>(
                    "title" to task.title.take(300).ifBlank { "Tugas" },
                    "details" to task.details.take(5000),
                    "columnStatus" to task.column.code,
                    "completed" to task.completed,
                    "priority" to task.priority.coerceIn(1, 3).toLong(),
                    "dueDateMs" to task.dueDateMs.coerceAtLeast(0L),
                    "linkedUrl" to task.linkedUrl?.take(2000)?.takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "title" to task.title.take(300).ifBlank { "Tugas" },
                    "details" to task.details.take(5000),
                    "columnStatus" to task.column.code,
                    "completed" to task.completed,
                    "priority" to task.priority.coerceIn(1, 3).toLong(),
                    "dueDateMs" to task.dueDateMs.coerceAtLeast(0L),
                    "linkedUrl" to task.linkedUrl?.take(2000)?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTaskCloud(taskId: String): Result<Unit> {
        val docId = sanitizeDocId(taskId)
        var docPath = "users/unauthenticated/tasks/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document(docId)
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

    suspend fun createSharedWorkspace(name: String, description: String, tabsSummary: String, bookmarksSummary: String): Result<Unit> {
        var docPath = "shared_workspaces"
        return try {
            val uid = requireUserId()
            val ref = db.collection("shared_workspaces").document()
            docPath = ref.path
            val payload = mapOf(
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "name" to name.take(120).ifBlank { "Ruang Kerja Tim" },
                "description" to description.take(1000),
                "tabsSummary" to tabsSummary.take(30000),
                "bookmarksSummary" to bookmarksSummary.take(30000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun inviteMemberToWorkspace(workspace: SharedTeamWorkspace, memberUid: String): Result<Unit> {
        val safeUid = memberUid.trim()
        if (safeUid.isBlank()) return Result.failure(IllegalArgumentException("UID anggota kosong"))
        val docPath = "shared_workspaces/${workspace.id}"
        return try {
            val uid = requireUserId()
            check(workspace.ownerId == uid) { "Hanya pemilik yang dapat mengundang anggota" }
            val updatedMembers = (workspace.memberUids + safeUid).distinct().take(20)
            db.collection("shared_workspaces").document(workspace.id)
                .update(mapOf("memberUids" to updatedMembers, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSharedWorkspace(workspaceId: String): Result<Unit> {
        val safeId = sanitizeDocId(workspaceId)
        val docPath = "shared_workspaces/$safeId"
        return try {
            requireUserId()
            db.collection("shared_workspaces").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
