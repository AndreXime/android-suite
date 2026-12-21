package com.suite.gallery

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryRulesTest {
    @Test
    fun detectsVideoMime() {
        assertEquals(true, isVideoMime("video/mp4"))
        assertEquals(false, isVideoMime("image/jpeg"))
    }

    @Test
    fun formatsVideoClock() {
        assertEquals("1:05", formatDuration(65_000))
    }

    @Test
    fun allAlbumKeepsEveryItem() {
        assertEquals(ALL_ALBUMS, "")
    }
}

class ApplicationIdTest {
    @Test
    fun applicationIdIsGallery() {
        assertEquals("com.suite.gallery", BuildConfig.APPLICATION_ID)
    }
}
