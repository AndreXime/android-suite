package com.suite.player

enum class MediaKind { Audio, Video }

data class MediaEntry(
    val uri: String,
    val title: String,
    val mime: String,
    val openedAt: Long,
)

fun mediaKind(mime: String, title: String): MediaKind {
    val lowerMime = mime.lowercase()
    val lowerName = title.lowercase()
    if (lowerMime.startsWith("video/") || videoExtension(lowerName)) return MediaKind.Video
    return MediaKind.Audio
}

fun audioOnly(items: List<MediaEntry>): List<MediaEntry> {
    return items.filter { mediaKind(it.mime, it.title) == MediaKind.Audio }
}

private fun videoExtension(name: String): Boolean {
    return name.endsWith(".mp4") ||
        name.endsWith(".mkv") ||
        name.endsWith(".webm") ||
        name.endsWith(".avi") ||
        name.endsWith(".mov")
}

fun upsertSaved(items: List<MediaEntry>, next: MediaEntry): List<MediaEntry> {
    return (listOf(next) + items.filterNot { it.uri == next.uri }).take(40)
}

fun isSaved(items: List<MediaEntry>, uri: String): Boolean {
    return items.any { it.uri == uri }
}

fun removeSaved(items: List<MediaEntry>, uri: String): List<MediaEntry> {
    return items.filterNot { it.uri == uri }
}

const val SKIP_MS = 10_000L

fun seekByOffset(position: Long, duration: Long, deltaMs: Long): Long {
    val next = (position + deltaMs).coerceAtLeast(0L)
    return if (duration > 0) next.coerceAtMost(duration) else next
}

fun encodeRecents(items: List<MediaEntry>): String {
    return items.joinToString("\n") { entry ->
        listOf(entry.uri, entry.title, entry.mime, entry.openedAt.toString())
            .joinToString("\t") { it.replace("\t", " ").replace("\n", " ") }
    }
}

fun decodeRecents(raw: String): List<MediaEntry> {
    if (raw.isBlank()) return emptyList()
    return raw.lineSequence().mapNotNull { line ->
        val parts = line.split("\t")
        if (parts.size < 4) return@mapNotNull null
        val openedAt = parts[3].toLongOrNull() ?: return@mapNotNull null
        MediaEntry(parts[0], parts[1], parts[2], openedAt)
    }.toList()
}
