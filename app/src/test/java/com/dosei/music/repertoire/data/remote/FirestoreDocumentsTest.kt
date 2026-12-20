package com.dosei.music.repertoire.data.remote

import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class FirestoreDocumentsTest {

    @Test
    fun `song round-trips without the tonal adjustment`() {
        val song = Song("1", 100L, "Por Que Ele Vive", "Harpa", null, 3, "C  G")

        val fields = song.toFields()

        assertFalse(Fields.TONAL_ADJUSTMENT in fields)
        assertEquals(song.copy(tonalAdjustment = 0), songFromFields("1", fields))
    }

    @Test
    fun `set-list round-trips keeping the song order`() {
        val setList = SetList("s", "Missa", listOf("domingo"), 100L, listOf("2", "1"), mapOf("2" to "Entrada"))

        assertEquals(setList, setListFromFields("s", setList.toFields()))
    }

    @Test
    fun `missing fields become empty values`() {
        assertEquals(SetList("s", "", emptyList(), 0L, emptyList()), setListFromFields("s", emptyMap()))
        assertEquals(Song("1", 0L, "", "", null, 0, ""), songFromFields("1", emptyMap()))
    }
}
