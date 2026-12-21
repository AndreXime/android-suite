package com.suite.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi

private const val PREFS = "player"
private const val KEY_SAVED = "saved"

fun loadSaved(context: Context): List<MediaEntry> {
    return audioOnly(loadList(context, KEY_SAVED))
}

fun rememberSaved(context: Context, entry: MediaEntry) {
    saveList(context, KEY_SAVED, upsertSaved(loadSaved(context), entry))
}

fun forgetSaved(context: Context, uri: String) {
    saveList(context, KEY_SAVED, removeSaved(loadSaved(context), uri))
}

private fun loadList(context: Context, key: String): List<MediaEntry> {
    val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, "").orEmpty()
    return decodeRecents(raw)
}

private fun saveList(context: Context, key: String, items: List<MediaEntry>) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(key, encodeRecents(items))
        .apply()
}

fun persistReadAccess(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION,
        )
    }
}

fun displayName(context: Context, uri: Uri, fallback: String): String {
    val resolver = context.contentResolver
    return runCatching {
        resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
        }
    }.getOrNull()?.takeIf { !it.isNullOrBlank() } ?: fallback.ifBlank { uri.lastPathSegment.orEmpty() }
}

fun mimeFor(context: Context, uri: Uri): String {
    return context.contentResolver.getType(uri).orEmpty()
}

fun mediaItemFor(entry: MediaEntry): MediaItem {
    return MediaItem.Builder()
        .setMediaId(entry.uri)
        .setUri(entry.uri)
        .setMimeType(entry.mime.ifBlank { null })
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(entry.title.ifBlank { entry.uri })
                .build(),
        )
        .build()
}

@OptIn(UnstableApi::class)
fun entryFrom(item: MediaItem): MediaEntry {
    val uri = item.mediaId.ifBlank { item.localConfiguration?.uri?.toString().orEmpty() }
    val title = item.mediaMetadata.title?.toString().orEmpty()
    val mime = item.localConfiguration?.mimeType.orEmpty()
    return MediaEntry(uri, title, mime, System.currentTimeMillis())
}
