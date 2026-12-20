package com.dosei.music.repertoire.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class ConvertersTest {

    private val converters = Converters()

    @Test
    fun `empty list round-trips`() {
        val encoded = converters.fromStringList(emptyList())
        assertEquals(emptyList<String>(), converters.toStringList(encoded))
    }

    @Test
    fun `preserves order`() {
        val original = listOf("id-3", "id-1", "id-2")
        val restored = converters.toStringList(converters.fromStringList(original))
        assertEquals(original, restored)
    }

    @Test
    fun `handles values containing commas`() {
        val original = listOf("rock, blues", "mpb")
        val restored = converters.toStringList(converters.fromStringList(original))
        assertEquals(original, restored)
    }

    @Test
    fun `map round-trips and empty string decodes to empty map`() {
        val original = mapOf("id-1" to "Entrada", "id-2" to "Salmo, do dia")
        assertEquals(original, converters.toStringMap(converters.fromStringMap(original)))
        assertEquals(emptyMap<String, String>(), converters.toStringMap(""))
    }

    @Test
    fun `empty string decodes to empty list`() {
        assertEquals(emptyList<String>(), converters.toStringList(""))
    }
}
