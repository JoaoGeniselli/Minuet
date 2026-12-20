package com.dosei.music.repertoire.data.remote

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

private const val HOST = "10.0.2.2"
private const val TIMEOUT_MILLIS = 30_000L

private class TestUser(name: String) {
    private val app = FirebaseApp.initializeApp(
        InstrumentationRegistry.getInstrumentation().targetContext,
        FirebaseOptions.Builder()
            .setProjectId("demo-minuet")
            .setApplicationId("1:1:android:1")
            .setApiKey("fake-api-key")
            .build(),
        name,
    )
    val auth = FirebaseAuth.getInstance(app).apply { useEmulator(HOST, 9099) }
    val firestore = FirebaseFirestore.getInstance(app).apply { useEmulator(HOST, 8080) }
}

// One instance per process: an emulator can only be set before first use.
private val owner by lazy { TestUser("owner") }
private val stranger by lazy { TestUser("stranger") }

/** Runs against the Firebase emulators, with the rules of `firestore.rules`. */
@RunWith(AndroidJUnit4::class)
class FirestoreDataSourceTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var songs: FirestoreSongDataSource
    private lateinit var setLists: FirestoreSetListDataSource

    private val song = Song(UUID.randomUUID().toString(), 100L, "Por Que Ele Vive", "", "C", 2, "C G")
    private val setList = SetList(
        id = UUID.randomUUID().toString(),
        title = "Missa",
        tags = listOf("domingo"),
        createdAt = 100L,
        orderedSongIds = listOf(song.id),
        songLabels = mapOf(song.id to "Entrada"),
    )

    @Before
    fun setUp() = run {
        listOf(owner, stranger).forEach {
            it.auth.createUserWithEmailAndPassword("${UUID.randomUUID()}@example.com", "secret123").await()
        }
        songs = FirestoreSongDataSource(owner.firestore, owner.auth, scope)
        setLists = FirestoreSetListDataSource(owner.firestore, owner.auth, scope)
    }

    @After
    fun tearDown() {
        scope.cancel()
    }

    @Test
    fun songIsStoredWithItsOwnerAndTheUsersTonalAdjustment() = run {
        songs.save(song)
        owner.firestore.waitForPendingWrites().await()

        val stored = server("songs/${song.id}")
        assertEquals(listOf(owner.auth.uid), stored.get("memberIds"))
        assertFalse(stored.contains("tonalAdjustment"))
        assertEquals(listOf(song.copy(tonalAdjustment = 0)), songs.songs().first { it.isNotEmpty() })
        assertEquals(2, songs.tonalAdjustments().first { it.isNotEmpty() }[song.id])

        songs.delete(song.id)
        assertTrue(songs.songs().first { it.isEmpty() }.isEmpty())
    }

    @Test
    fun updateReallyRemovesALabel() = run {
        setLists.save(setList)
        setLists.save(setList.copy(songLabels = emptyMap()))
        owner.firestore.waitForPendingWrites().await()

        val stored = server("setlists/${setList.id}")
        assertEquals(emptyMap<String, String>(), stored.get("songLabels"))
        assertEquals(listOf(owner.auth.uid), stored.get("memberIds"))
    }

    @Test
    fun anotherUserCannotReadOrChangeTheData() = run {
        songs.save(song)
        setLists.save(setList)
        songs.setTonalAdjustment(song.id, 1)
        owner.firestore.waitForPendingWrites().await()
        val paths = listOf(
            "songs/${song.id}",
            "setlists/${setList.id}",
            "users/${owner.auth.uid}/songPrefs/${song.id}",
        )

        paths.forEach { path ->
            val document = stranger.firestore.document(path)
            assertDenied { document.get(Source.SERVER).await() }
            assertDenied { document.update("title", "changed").await() }
            assertDenied { document.delete().await() }
        }
    }

    @Test
    fun ownerCannotShareYet() = run {
        songs.save(song)
        owner.firestore.waitForPendingWrites().await()

        assertDenied {
            owner.firestore.document("songs/${song.id}")
                .update("memberIds", listOf(owner.auth.uid, stranger.auth.uid))
                .await()
        }
    }

    private fun run(block: suspend () -> Unit) = runBlocking { withTimeout(TIMEOUT_MILLIS) { block() } }

    private suspend fun server(path: String) = owner.firestore.document(path).get(Source.SERVER).await()

    private suspend fun assertDenied(block: suspend () -> Unit) {
        val error = runCatching { block() }.exceptionOrNull()
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            (error as? FirebaseFirestoreException)?.code,
        )
    }
}
