package com.suite.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRulesTest {
    @Test
    fun videoMimeIsVideo() {
        assertEquals(MediaKind.Video, mediaKind("video/mp4", "filme.mp4"))
    }

    @Test
    fun audioMimeIsAudio() {
        assertEquals(MediaKind.Audio, mediaKind("audio/mpeg", "musica.mp3"))
    }

    @Test
    fun audioOnlyDropsVideo() {
        val audio = MediaEntry("content://a", "A", "audio/mpeg", 10)
        val video = MediaEntry("content://b", "B", "video/mp4", 20)
        assertEquals(listOf(audio), audioOnly(listOf(audio, video)))
    }

    @Test
    fun libraryRoundTripEncoding() {
        val items = listOf(
            MediaEntry("content://a", "A\tB", "audio/mpeg", 10),
            MediaEntry("content://b", "Filme", "video/mp4", 20),
        )
        val decoded = decodeRecents(encodeRecents(items))
        assertEquals("content://a", decoded[0].uri)
        assertEquals("A B", decoded[0].title)
        assertEquals(items[1], decoded[1])
    }

    @Test
    fun savedKeepsUniqueAndNewestFirst() {
        val older = MediaEntry("content://a", "A", "audio/mpeg", 10)
        val newer = MediaEntry("content://b", "B", "video/mp4", 20)
        val again = MediaEntry("content://a", "A", "audio/mpeg", 30)
        val result = upsertSaved(listOf(older, newer), again)
        assertEquals(listOf(again, newer), result)
    }

    @Test
    fun savedContainsUri() {
        val items = listOf(MediaEntry("content://a", "A", "audio/mpeg", 10))
        assertTrue(isSaved(items, "content://a"))
        assertTrue(!isSaved(items, "content://b"))
    }

    @Test
    fun removeSavedDropsMatchingUri() {
        val a = MediaEntry("content://a", "A", "audio/mpeg", 10)
        val b = MediaEntry("content://b", "B", "video/mp4", 20)
        assertEquals(listOf(b), removeSaved(listOf(a, b), "content://a"))
        assertEquals(listOf(a, b), removeSaved(listOf(a, b), "content://missing"))
    }

    @Test
    fun seekBackClampsToStart() {
        assertEquals(0L, seekByOffset(4_000, 60_000, -10_000))
    }

    @Test
    fun seekForwardClampsToDuration() {
        assertEquals(20_000L, seekByOffset(15_000, 20_000, 10_000))
        assertEquals(25_000L, seekByOffset(15_000, 60_000, 10_000))
    }
}

class ApplicationIdTest {
    @Test
    fun applicationIdIsPlayer() {
        assertEquals("com.suite.player", BuildConfig.APPLICATION_ID)
    }
}
