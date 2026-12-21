package com.suite.tube

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.io.File
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.security.MessageDigest

class PauseException : Exception()

object DirectDownloadControl {
    @Volatile
    var pauseRequested: Boolean = false

    @Volatile
    var cancelRequested: Boolean = false

    fun reset() {
        pauseRequested = false
        cancelRequested = false
    }
}

data class ProbeInfo(
    val url: String,
    val contentLength: Long,
    val acceptRanges: String?,
    val fileName: String,
    val mime: String,
)

private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 SuiteBaixar/1.0"
private const val BUFFER_SIZE = 64 * 1024

fun downloadId(url: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }.take(16)
}

fun directDir(filesDir: File, url: String): File {
    val id = downloadId(url)
    return File(filesDir, "direct/$id")
}

fun probeDirect(url: String): ProbeInfo {
    openConnection(url, "HEAD").useConnection { head ->
        val code = head.responseCode
        if (code in 200..399) {
            val length = head.contentLengthLong
            if (length > 0L) {
                return probeFrom(head, url, length, head.getHeaderField("Accept-Ranges"))
            }
        }
    }
    val ranged = openConnection(url, "GET")
    ranged.setRequestProperty("Range", "bytes=0-0")
    ranged.useConnection { get ->
        val length = parseContentRangeTotal(get.getHeaderField("Content-Range"))
            ?: get.contentLengthLong
        val accept = get.getHeaderField("Accept-Ranges")
            ?: if (get.responseCode == 206) "bytes" else null
        return probeFrom(get, url, length, accept)
    }
}

private fun probeFrom(
    connection: HttpURLConnection,
    originalUrl: String,
    length: Long,
    accept: String?,
): ProbeInfo {
    val finalUrl = connection.url.toString()
    val name = fileNameFromDisposition(connection.getHeaderField("Content-Disposition"))
        ?: fileNameFromUrl(finalUrl).ifBlank { fileNameFromUrl(originalUrl) }
    val mime = connection.contentType?.substringBefore(';')?.trim().orEmpty()
    return ProbeInfo(finalUrl, length, accept, safeFileName(name), mime)
}

suspend fun runDirectDownload(
    url: String,
    filesDir: File,
    onProgress: (Float, String) -> Unit,
): File {
    val probe = probeDirect(url)
    val dir = directDir(filesDir, url)
    dir.mkdirs()
    val part = File(dir, probe.fileName + ".part")
    val split = canSplitDownload(probe.contentLength, probe.acceptRanges)
    val connections = if (split) connectionCount(probe.contentLength) else 1
    val chunksLock = Any()
    var chunks = loadChunks(dir, url, probe.contentLength)
        ?: if (split) {
            splitRanges(probe.contentLength, connections).map { ChunkProgress(it, 0L) }
        } else {
            listOf(ChunkProgress(ByteRange(0, (probe.contentLength - 1).coerceAtLeast(0L)), 0L))
        }
    if (probe.contentLength > 0L) {
        RandomAccessFile(part, "rw").use { it.setLength(probe.contentLength) }
    }
    saveDirectState(dir, url, probe.fileName, probe.contentLength, chunks)
    RandomAccessFile(part, "rw").use { raf ->
        val channel = raf.channel
        coroutineScope {
            chunks.mapIndexed { index, initial ->
                async(Dispatchers.IO) {
                    var current = initial
                    fun publish() {
                        synchronized(chunksLock) {
                            chunks = chunks.toMutableList().also { it[index] = current }
                            saveDirectState(dir, url, probe.fileName, probe.contentLength, chunks)
                        }
                        val percent = downloadProgressPercent(chunks, probe.contentLength)
                        val line = if (connections > 1) {
                            "Baixando em $connections conexões"
                        } else {
                            "Baixando…"
                        }
                        onProgress(percent, line)
                    }
                    val left = remainingRange(current)
                    current = if (left == null) {
                        current
                    } else if (!split || probe.contentLength <= 0L) {
                        downloadWhole(url, raf, onWritten = { written ->
                            current = current.copy(written = written)
                            publish()
                        })
                    } else {
                        downloadRange(url, channel, current, left) { updated ->
                            current = updated
                            publish()
                        }
                    }
                    current
                }
            }.awaitAll()
        }
    }
    if (DirectDownloadControl.pauseRequested) throw PauseException()
    if (DirectDownloadControl.cancelRequested) throw InterruptedException()
    val done = File(dir, probe.fileName)
    if (done.exists()) done.delete()
    if (!part.renameTo(done)) {
        part.copyTo(done, overwrite = true)
        part.delete()
    }
    File(dir, "state.txt").delete()
    return done
}

private fun downloadRange(
    url: String,
    channel: java.nio.channels.FileChannel,
    chunk: ChunkProgress,
    range: ByteRange,
    onUpdate: (ChunkProgress) -> Unit,
): ChunkProgress {
    val connection = openConnection(url, "GET")
    connection.setRequestProperty("Range", rangeHeader(range))
    var current = chunk
    try {
        connection.connect()
        val code = connection.responseCode
        if (range.start > 0L && code != 206) error("HTTP $code")
        if (code != 206 && code != 200) error("HTTP $code")
        var position = range.start
        connection.inputStream.use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (position <= range.endInclusive) {
                throwIfStopped()
                val n = input.read(buffer)
                if (n <= 0) break
                val allowed = (range.endInclusive - position + 1).coerceAtMost(n.toLong()).toInt()
                channel.write(ByteBuffer.wrap(buffer, 0, allowed), position)
                position += allowed
                current = chunk.copy(written = position - chunk.range.start)
                onUpdate(current)
            }
        }
    } finally {
        connection.disconnect()
    }
    return current
}

private fun downloadWhole(
    url: String,
    raf: RandomAccessFile,
    onWritten: (Long) -> Unit,
): ChunkProgress {
    val connection = openConnection(url, "GET")
    try {
        connection.connect()
        if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
        var written = 0L
        connection.inputStream.use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            raf.seek(0)
            while (true) {
                throwIfStopped()
                val n = input.read(buffer)
                if (n <= 0) break
                raf.write(buffer, 0, n)
                written += n
                onWritten(written)
            }
        }
        return ChunkProgress(ByteRange(0, (written - 1).coerceAtLeast(0L)), written)
    } finally {
        connection.disconnect()
    }
}

private fun throwIfStopped() {
    if (DirectDownloadControl.cancelRequested) throw InterruptedException()
    if (DirectDownloadControl.pauseRequested) throw PauseException()
}

private fun openConnection(url: String, method: String): HttpURLConnection {
    val connection = URL(url).openConnection() as HttpURLConnection
    connection.requestMethod = method
    connection.instanceFollowRedirects = true
    connection.connectTimeout = 15_000
    connection.readTimeout = 30_000
    connection.setRequestProperty("User-Agent", USER_AGENT)
    connection.setRequestProperty("Accept-Encoding", "identity")
    return connection
}

private inline fun <T> HttpURLConnection.useConnection(block: (HttpURLConnection) -> T): T {
    try {
        connect()
        return block(this)
    } finally {
        disconnect()
    }
}

private fun saveDirectState(
    dir: File,
    url: String,
    fileName: String,
    total: Long,
    chunks: List<ChunkProgress>,
) {
    File(dir, "state.txt").writeText(
        buildString {
            appendLine("v1")
            appendLine(url)
            appendLine(fileName)
            appendLine(total)
            append(encodeChunkState(chunks))
        },
    )
}

private fun loadChunks(dir: File, url: String, total: Long): List<ChunkProgress>? {
    val file = File(dir, "state.txt")
    if (!file.isFile) return null
    val lines = file.readLines()
    if (lines.size < 4 || lines[0] != "v1" || lines[1] != url) return null
    if (lines[3].toLongOrNull() != total) return null
    val chunks = decodeChunkState(lines.drop(4).joinToString("\n"))
    return chunks.takeIf { it.isNotEmpty() }
}
