package com.dosei.music.repertoire.data.remote

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.shareIn

private const val TAG = "Firestore"
private const val RETRY_DELAY_MILLIS = 5_000L

private fun FirebaseAuth.userIds(): Flow<String?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}.distinctUntilChanged()

internal fun FirebaseAuth.requireUserId(): String = checkNotNull(currentUser?.uid) { "No signed-in user" }

/**
 * Keeps [listen] running for as long as the user is signed in, starting right away, so that the
 * data is in the local cache before any screen asks for it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T : Any> FirebaseAuth.sharedPerUser(scope: CoroutineScope, listen: (userId: String) -> Flow<T>): Flow<T> =
    userIds()
        .flatMapLatest { userId ->
            if (userId == null) {
                // Forgets the previous user's data.
                flowOf(null)
            } else {
                listen(userId)
                    .map<T, Result<T>?> { Result.success(it) }
                    .retryWhen { cause, _ ->
                        Log.w(TAG, "Listener failed", cause)
                        emit(Result.failure(cause))
                        delay(RETRY_DELAY_MILLIS)
                        true
                    }
            }
        }
        .shareIn(scope, SharingStarted.Eagerly, replay = 1)
        .filterNotNull()
        .map { it.getOrThrow() }

internal fun <T> Query.documents(map: (DocumentSnapshot) -> T): Flow<List<T>> =
    snapshots().map { snapshot -> snapshot.documents.map(map) }

internal fun FirebaseFirestore.memberDocuments(collection: String, userId: String): Query =
    collection(collection).whereArrayContains(Fields.MEMBER_IDS, userId)

/**
 * Creates or updates a document owned by [userId]. Only the given fields are replaced, so members
 * added by sharing are kept and entries removed from a map are really removed.
 */
internal fun ownedDocumentWrite(userId: String, fields: Map<String, Any?>): Pair<Map<String, Any?>, SetOptions> {
    val data = fields + mapOf(
        Fields.OWNER_ID to userId,
        Fields.MEMBER_IDS to FieldValue.arrayUnion(userId),
    )
    return data to SetOptions.mergeFields(data.keys.toList())
}

/** A rejected write is undone in the local cache by Firestore; here it is only reported. */
internal fun Task<Void>.logFailure() {
    addOnFailureListener { Log.e(TAG, "Write rejected", it) }
}
