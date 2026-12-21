package com.suite.tube

import java.io.File

enum class DownloadKind { Video, Audio }

enum class VideoQuality { Best, FullHd, Hd, Sd }

enum class DownloadSource { Direct, Youtube }

fun extractMediaUrl(text: String): String? {
    val match = Regex("https?://\\S+").find(text.trim()) ?: return null
    return match.value.trimEnd('.', ',', ')', ']', '"', '\'')
}

fun formatSelector(kind: DownloadKind, quality: VideoQuality): String {
    if (kind == DownloadKind.Audio) return "bestaudio/best"
    val height = when (quality) {
        VideoQuality.Best -> null
        VideoQuality.FullHd -> 1080
        VideoQuality.Hd -> 720
        VideoQuality.Sd -> 480
    }
    return if (height == null) {
        "best[ext=mp4]/bestvideo[ext=mp4]+bestaudio[ext=m4a]/best"
    } else {
        "best[height<=$height][ext=mp4]/bestvideo[height<=$height][ext=mp4]+bestaudio[ext=m4a]/best[height<=$height]/best"
    }
}

fun safeFileName(name: String): String {
    val cleaned = name.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim()
    return cleaned.ifEmpty { "video" }
}

fun ytDlpCacheDir(filesDir: File): File = File(filesDir, "yt-dlp-cache")

fun isYoutubeUrl(url: String): Boolean {
    val host = runCatching { java.net.URI(url).host?.lowercase() }.getOrNull() ?: return false
    return host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
}

fun isDirectFileUrl(url: String): Boolean {
    val http = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
    return http && !isYoutubeUrl(url)
}

fun sourceForUrl(url: String): DownloadSource {
    return if (isYoutubeUrl(url)) DownloadSource.Youtube else DownloadSource.Direct
}

data class ByteRange(val start: Long, val endInclusive: Long) {
    val length: Long get() = endInclusive - start + 1
}

data class ChunkProgress(val range: ByteRange, val written: Long)

fun splitRanges(totalBytes: Long, connections: Int): List<ByteRange> {
    val parts = connections.coerceAtLeast(1)
    if (totalBytes <= 0L) return emptyList()
    val size = totalBytes / parts
    return (0 until parts).map { index ->
        val start = index * size
        val end = if (index == parts - 1) totalBytes - 1 else start + size - 1
        ByteRange(start, end)
    }
}

fun remainingRange(chunk: ChunkProgress): ByteRange? {
    if (chunk.written >= chunk.range.length) return null
    return ByteRange(chunk.range.start + chunk.written, chunk.range.endInclusive)
}

fun rangeHeader(range: ByteRange): String = "bytes=${range.start}-${range.endInclusive}"

fun canSplitDownload(contentLength: Long, acceptRanges: String?): Boolean {
    return contentLength > 0L && acceptRanges.orEmpty().lowercase().contains("bytes")
}

fun connectionCount(totalBytes: Long, requested: Int = 4): Int {
    if (totalBytes < 1_000_000L) return 1
    return requested.coerceIn(1, 16)
}

fun fileNameFromUrl(url: String): String {
    val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty()
    val last = path.substringAfterLast('/').substringBefore('?')
    return last.ifBlank { "arquivo" }
}

fun fileNameFromDisposition(header: String?): String? {
    if (header.isNullOrBlank()) return null
    val quoted = Regex("filename\\s*=\\s*\"([^\"]+)\"", RegexOption.IGNORE_CASE).find(header)
    if (quoted != null) return quoted.groupValues[1]
    val plain = Regex("filename\\s*=\\s*([^;]+)", RegexOption.IGNORE_CASE).find(header) ?: return null
    return plain.groupValues[1].trim().trim('\'')
}

fun downloadProgressPercent(chunks: List<ChunkProgress>, total: Long): Float {
    if (total <= 0L) return 0f
    val written = chunks.sumOf { it.written.coerceAtMost(it.range.length) }
    return (written.toFloat() / total.toFloat()) * 100f
}

fun parseContentRangeTotal(header: String?): Long? {
    if (header.isNullOrBlank()) return null
    val total = header.substringAfter('/', missingDelimiterValue = "").trim()
    if (total.isEmpty() || total == "*") return null
    return total.toLongOrNull()
}

fun encodeChunkState(chunks: List<ChunkProgress>): String {
    return chunks.joinToString("\n") { "${it.range.start},${it.range.endInclusive},${it.written}" }
}

fun decodeChunkState(raw: String): List<ChunkProgress> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
        val parts = line.split(",")
        if (parts.size < 3) return@mapNotNull null
        val start = parts[0].toLongOrNull() ?: return@mapNotNull null
        val end = parts[1].toLongOrNull() ?: return@mapNotNull null
        val written = parts[2].toLongOrNull() ?: return@mapNotNull null
        ChunkProgress(ByteRange(start, end), written)
    }.toList()
}

fun shouldRefreshNotification(nowMs: Long, lastPostedMs: Long, intervalMs: Long = 1_000): Boolean {
    return nowMs - lastPostedMs >= intervalMs
}
