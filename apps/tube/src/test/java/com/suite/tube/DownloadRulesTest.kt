package com.suite.tube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class DownloadRulesTest {
    @Test
    fun extractsHttpUrlFromPastedText() {
        val pasted = "Olha isso https://youtu.be/dQw4w9WgXcQ demais"
        assertEquals("https://youtu.be/dQw4w9WgXcQ", extractMediaUrl(pasted))
    }

    @Test
    fun ignoresTextWithoutUrl() {
        assertNull(extractMediaUrl("sem link"))
    }

    @Test
    fun videoFormatPrefersMuxedMp4BeforeMerge() {
        assertEquals(
            "best[height<=720][ext=mp4]/bestvideo[height<=720][ext=mp4]+bestaudio[ext=m4a]/best[height<=720]/best",
            formatSelector(DownloadKind.Video, VideoQuality.Hd),
        )
    }

    @Test
    fun bestQualityPrefersMuxedMp4BeforeMerge() {
        assertEquals(
            "best[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/best",
            formatSelector(DownloadKind.Video, VideoQuality.Best),
        )
    }

    @Test
    fun audioUsesBestAudio() {
        assertEquals("bestaudio/best", formatSelector(DownloadKind.Audio, VideoQuality.Best))
    }

    @Test
    fun fileNameDropsPathCharacters() {
        assertEquals("musica_ao_vivo.mp3", safeFileName("musica/ao:vivo.mp3"))
    }

    @Test
    fun notificationWaitsOneSecond() {
        assertEquals(false, shouldRefreshNotification(nowMs = 500, lastPostedMs = 0))
        assertEquals(true, shouldRefreshNotification(nowMs = 1000, lastPostedMs = 0))
        assertEquals(false, shouldRefreshNotification(nowMs = 1999, lastPostedMs = 1000))
        assertEquals(true, shouldRefreshNotification(nowMs = 2000, lastPostedMs = 1000))
    }

    @Test
    fun extractorCacheLivesInAppFiles() {
        val files = File("/data/user/0/com.suite.tube/files")
        assertEquals(
            File(files, "yt-dlp-cache"),
            ytDlpCacheDir(files),
        )
    }

    @Test
    fun downloadIdIsStableAndNotPlainHash() {
        val first = downloadId("https://cdn.example.com/filme.mp4")
        val second = downloadId("https://cdn.example.com/filme.mp4")
        assertEquals(first, second)
        assertEquals(16, first.length)
        assertEquals(false, first == "https://cdn.example.com/filme.mp4".hashCode().toUInt().toString(16))
    }

    @Test
    fun pastedUrlPicksSource() {
        assertEquals(DownloadSource.Youtube, sourceForUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(DownloadSource.Direct, sourceForUrl("https://cdn.example.com/filme.mp4"))
    }

    @Test
    fun youtubeHostsAreNotDirect() {
        assertEquals(true, isYoutubeUrl("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(true, isYoutubeUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals(false, isDirectFileUrl("https://m.youtube.com/watch?v=1"))
        assertEquals(true, isDirectFileUrl("https://cdn.example.com/filme.mp4"))
    }

    @Test
    fun splitFourRangesCoverFileWithoutOverlap() {
        val ranges = splitRanges(100_000_000L, 4)
        assertEquals(4, ranges.size)
        assertEquals(ByteRange(0, 24_999_999), ranges[0])
        assertEquals(ByteRange(25_000_000, 49_999_999), ranges[1])
        assertEquals(ByteRange(50_000_000, 74_999_999), ranges[2])
        assertEquals(ByteRange(75_000_000, 99_999_999), ranges[3])
        assertEquals(100_000_000L, ranges.sumOf { it.length })
    }

    @Test
    fun lastRangeAbsorbsRemainder() {
        val ranges = splitRanges(10, 3)
        assertEquals(listOf(ByteRange(0, 2), ByteRange(3, 5), ByteRange(6, 9)), ranges)
    }

    @Test
    fun remainingRangeSkipsBytesAlreadyWritten() {
        val chunk = ChunkProgress(ByteRange(0, 99), written = 40)
        assertEquals(ByteRange(40, 99), remainingRange(chunk))
        assertEquals(null, remainingRange(ChunkProgress(ByteRange(0, 99), written = 100)))
    }

    @Test
    fun rangeHeaderUsesInclusiveBytes() {
        assertEquals("bytes=0-24999999", rangeHeader(ByteRange(0, 24_999_999)))
    }

    @Test
    fun partialDownloadNeedsLengthAndAcceptRanges() {
        assertEquals(true, canSplitDownload(contentLength = 80L, acceptRanges = "bytes"))
        assertEquals(false, canSplitDownload(contentLength = 80L, acceptRanges = "none"))
        assertEquals(false, canSplitDownload(contentLength = -1L, acceptRanges = "bytes"))
    }

    @Test
    fun smallFilesUseSingleConnection() {
        assertEquals(1, connectionCount(500_000L, requested = 4))
        assertEquals(4, connectionCount(50_000_000L, requested = 4))
    }

    @Test
    fun fileNameFromUrlStripsQuery() {
        assertEquals("filme.mp4", fileNameFromUrl("https://cdn.example.com/a/filme.mp4?token=1"))
    }

    @Test
    fun fileNameFromDispositionTakesQuotedName() {
        assertEquals(
            "clip.mkv",
            fileNameFromDisposition("attachment; filename=\"clip.mkv\""),
        )
    }

    @Test
    fun contentRangeTotalIsAfterSlash() {
        assertEquals(12345L, parseContentRangeTotal("bytes 0-0/12345"))
        assertEquals(null, parseContentRangeTotal("bytes 0-0/*"))
    }

    @Test
    fun progressUsesWrittenBytes() {
        val chunks = listOf(
            ChunkProgress(ByteRange(0, 49), written = 50),
            ChunkProgress(ByteRange(50, 99), written = 10),
        )
        assertEquals(60f, downloadProgressPercent(chunks, total = 100), 0.01f)
    }
}

class ApplicationIdTest {
    @Test
    fun applicationIdIsTube() {
        assertEquals("com.suite.tube", BuildConfig.APPLICATION_ID)
    }
}
