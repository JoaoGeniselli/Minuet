package com.dosei.music.repertoire.data.remote

import com.dosei.music.repertoire.di.ApplicationScope
import com.dosei.music.repertoire.domain.model.Song
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreSongDataSource @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val auth: FirebaseAuth,
    @ApplicationScope scope: CoroutineScope,
) : SongRemoteDataSource {

    private val songs = auth.sharedPerUser(scope) { userId ->
        firestore.memberDocuments(Collections.SONGS, userId)
            .documents { songFromFields(it.id, it.data.orEmpty()) }
    }

    private val tonalAdjustments = auth.sharedPerUser(scope) { userId ->
        preferences(userId)
            .documents { it.id to (it.getLong(Fields.TONAL_ADJUSTMENT)?.toInt() ?: 0) }
            .map { it.toMap() }
    }

    override fun songs(): Flow<List<Song>> = songs

    override fun tonalAdjustments(): Flow<Map<String, Int>> = tonalAdjustments

    override fun save(song: Song) {
        val userId = auth.requireUserId()
        val (data, options) = ownedDocumentWrite(userId, song.toFields())
        firestore.batch()
            .set(document(song.id), data, options)
            .set(preferences(userId).document(song.id), preference(song.tonalAdjustment))
            .commit()
            .logFailure()
    }

    override fun setTonalAdjustment(songId: String, tonalAdjustment: Int) {
        preferences(auth.requireUserId()).document(songId).set(preference(tonalAdjustment)).logFailure()
    }

    override fun delete(songId: String) {
        firestore.batch()
            .delete(document(songId))
            .delete(preferences(auth.requireUserId()).document(songId))
            .commit()
            .logFailure()
    }

    private fun document(songId: String) = firestore.collection(Collections.SONGS).document(songId)

    private fun preferences(userId: String) =
        firestore.collection(Collections.USERS).document(userId).collection(Collections.SONG_PREFS)

    private fun preference(tonalAdjustment: Int) = mapOf(Fields.TONAL_ADJUSTMENT to tonalAdjustment)
}
