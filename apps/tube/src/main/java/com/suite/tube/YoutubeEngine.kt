package com.suite.tube

import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File

private const val PROCESS_ID = "suite-tube-download"

fun runDownload(
    url: String,
    kind: DownloadKind,
    quality: VideoQuality,
    workDir: File,
    cacheDir: File,
    onProgress: (Float, String) -> Unit,
) {
    workDir.mkdirs()
    cacheDir.mkdirs()
    workDir.listFiles()?.forEach { it.delete() }
    val request = YoutubeDLRequest(url)
    request.addOption("--cache-dir", cacheDir.absolutePath)
    request.addOption("--no-mtime")
    request.addOption("--no-playlist")
    request.addOption("--restrict-filenames")
    request.addOption("--downloader", "libaria2c.so")
    request.addOption("-f", formatSelector(kind, quality))
    if (kind == DownloadKind.Video) {
        request.addOption("--merge-output-format", "mp4")
    }
    if (kind == DownloadKind.Audio) {
        request.addOption("-x")
        request.addOption("--audio-format", "mp3")
        request.addOption("--audio-quality", "0")
    }
    request.addOption("-o", File(workDir, "%(title)s.%(ext)s").absolutePath)
    YoutubeDL.getInstance().execute(request, PROCESS_ID) { progress, _, line ->
        onProgress(progress, line)
    }
}

fun cancelDownload() {
    YoutubeDL.getInstance().destroyProcessById(PROCESS_ID)
}

fun newestFile(workDir: File): File? {
    return workDir.listFiles()
        ?.filter { it.isFile && it.length() > 0L }
        ?.maxByOrNull { it.lastModified() }
}
