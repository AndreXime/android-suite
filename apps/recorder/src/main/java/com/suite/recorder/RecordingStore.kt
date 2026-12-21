package com.suite.recorder

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class Recording(
    val id: Long,
    val uri: Uri,
    val title: String,
    val durationMs: Long,
    val addedAt: Long,
    val size: Long,
)

fun defaultRecordingTitle(nowMs: Long = System.currentTimeMillis()): String {
    val stamp = DateFormat.getDateTimeInstance(
        DateFormat.MEDIUM,
        DateFormat.SHORT,
        Locale.forLanguageTag("pt-BR"),
    ).format(Date(nowMs))
    return "Gravação $stamp"
}

fun createPendingRecording(context: Context, title: String): Pair<Uri, android.os.ParcelFileDescriptor>? {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, recordingFileName(title))
        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
        put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_RECORDINGS + "/$RECORDINGS_FOLDER")
        put(MediaStore.Audio.Media.IS_PENDING, 1)
        put(MediaStore.Audio.Media.IS_MUSIC, 0)
    }
    val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    val descriptor = context.contentResolver.openFileDescriptor(uri, "rw") ?: run {
        context.contentResolver.delete(uri, null, null)
        return null
    }
    return uri to descriptor
}

fun finishPendingRecording(context: Context, uri: Uri, durationMs: Long) {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.IS_PENDING, 0)
        put(MediaStore.Audio.Media.DURATION, durationMs)
    }
    context.contentResolver.update(uri, values, null, null)
}

fun abandonPendingRecording(context: Context, uri: Uri) {
    runCatching { context.contentResolver.delete(uri, null, null) }
}

fun listRecordings(context: Context): List<Recording> {
    val items = mutableListOf<Recording>()
    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.DISPLAY_NAME,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.DATE_ADDED,
        MediaStore.Audio.Media.SIZE,
        MediaStore.Audio.Media.RELATIVE_PATH,
    )
    context.contentResolver.query(
        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
        projection,
        "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?",
        arrayOf("%$RECORDINGS_FOLDER%"),
        "${MediaStore.Audio.Media.DATE_ADDED} DESC",
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
        val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
        val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            items += Recording(
                id = id,
                uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id),
                title = cursor.getString(nameCol).orEmpty().removeSuffix(".m4a"),
                durationMs = cursor.getLong(durationCol),
                addedAt = cursor.getLong(addedCol) * 1000,
                size = cursor.getLong(sizeCol),
            )
        }
    }
    return items
}

fun renameRecording(context: Context, uri: Uri, title: String) {
    val values = ContentValues().apply {
        put(MediaStore.Audio.Media.DISPLAY_NAME, recordingFileName(title))
    }
    context.contentResolver.update(uri, values, null, null)
}

fun deleteRecording(context: Context, uri: Uri) {
    context.contentResolver.delete(uri, null, null)
}
