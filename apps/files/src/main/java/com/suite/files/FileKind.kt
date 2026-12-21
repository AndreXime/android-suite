package com.suite.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import java.io.File
import java.util.Locale

enum class FileKind {
    Folder,
    Image,
    Video,
    Audio,
    Pdf,
    Text,
    Document,
    Spreadsheet,
    Archive,
    Apk,
    Code,
    Other,
}

fun fileKind(name: String, directory: Boolean): FileKind {
    if (directory) return FileKind.Folder
    return when (name.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif" -> FileKind.Image
        "mp4", "mkv", "webm", "3gp", "avi", "mov" -> FileKind.Video
        "mp3", "wav", "aac", "flac", "ogg", "m4a", "opus" -> FileKind.Audio
        "pdf" -> FileKind.Pdf
        "txt", "md", "log", "csv", "json", "xml" -> FileKind.Text
        "doc", "docx", "odt", "rtf" -> FileKind.Document
        "xls", "xlsx", "ods" -> FileKind.Spreadsheet
        "zip", "rar", "7z", "tar", "gz" -> FileKind.Archive
        "apk" -> FileKind.Apk
        "kt", "java", "py", "js", "ts", "html", "css", "c", "cpp", "h" -> FileKind.Code
        else -> FileKind.Other
    }
}

private val previewCache = object : LinkedHashMap<String, Bitmap>(32, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean = size > 48
}

fun loadImagePreview(file: File, maxSide: Int = 160): Bitmap? {
    val key = "${file.absolutePath}:${file.lastModified()}:$maxSide"
    synchronized(previewCache) {
        previewCache[key]?.let { return it }
    }
    val decoded = runCatching {
        val source = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height).coerceAtLeast(1)
            decoder.setTargetSampleSize(Integer.highestOneBit((largest / maxSide).coerceAtLeast(1)))
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    }.getOrNull()
    if (decoded != null) return decoded
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
        sample *= 2
    }
    val fallback = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    val bitmap = decoded ?: fallback
    if (bitmap != null) {
        synchronized(previewCache) { previewCache[key] = bitmap }
    }
    return bitmap
}

fun loadApkIcon(context: Context, file: File, maxSide: Int = 128): Bitmap? {
    val packageManager = context.packageManager
    val packageInfo = packageManager.getPackageArchiveInfo(file.path, 0) ?: return null
    val appInfo = packageInfo.applicationInfo ?: return null
    appInfo.sourceDir = file.path
    appInfo.publicSourceDir = file.path
    val drawable = runCatching { appInfo.loadIcon(packageManager) }.getOrNull() ?: return null
    val bitmap = Bitmap.createBitmap(maxSide, maxSide, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
