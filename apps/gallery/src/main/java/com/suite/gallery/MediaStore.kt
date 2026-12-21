package com.suite.gallery

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class GalleryItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val mime: String,
    val album: String,
    val takenAt: Long,
    val durationMs: Long,
    val video: Boolean,
)

data class Album(
    val name: String,
    val count: Int,
)

const val ALL_ALBUMS = ""

fun isVideoMime(mime: String): Boolean = mime.lowercase(Locale.ROOT).startsWith("video/")

fun albumsFrom(items: List<GalleryItem>): List<Album> {
    val grouped = items.groupingBy { it.album.ifBlank { "—" } }.eachCount()
    return grouped.entries
        .sortedByDescending { it.value }
        .map { Album(it.key, it.value) }
}

fun itemsInAlbum(items: List<GalleryItem>, album: String): List<GalleryItem> {
    if (album == ALL_ALBUMS) return items
    return items.filter { it.album == album }
}

fun listMedia(context: Context): List<GalleryItem> {
    val items = mutableListOf<GalleryItem>()
    items += queryCollection(
        context = context,
        uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        idColumn = MediaStore.Images.Media._ID,
        nameColumn = MediaStore.Images.Media.DISPLAY_NAME,
        mimeColumn = MediaStore.Images.Media.MIME_TYPE,
        albumColumn = MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
        takenColumn = MediaStore.Images.Media.DATE_TAKEN,
        addedColumn = MediaStore.Images.Media.DATE_ADDED,
        durationColumn = null,
        video = false,
    )
    items += queryCollection(
        context = context,
        uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        idColumn = MediaStore.Video.Media._ID,
        nameColumn = MediaStore.Video.Media.DISPLAY_NAME,
        mimeColumn = MediaStore.Video.Media.MIME_TYPE,
        albumColumn = MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        takenColumn = MediaStore.Video.Media.DATE_TAKEN,
        addedColumn = MediaStore.Video.Media.DATE_ADDED,
        durationColumn = MediaStore.Video.Media.DURATION,
        video = true,
    )
    return items.sortedByDescending { it.takenAt }
}

private fun queryCollection(
    context: Context,
    uri: Uri,
    idColumn: String,
    nameColumn: String,
    mimeColumn: String,
    albumColumn: String,
    takenColumn: String,
    addedColumn: String,
    durationColumn: String?,
    video: Boolean,
): List<GalleryItem> {
    val projection = buildList {
        add(idColumn)
        add(nameColumn)
        add(mimeColumn)
        add(albumColumn)
        add(takenColumn)
        add(addedColumn)
        if (durationColumn != null) add(durationColumn)
    }.toTypedArray()
    val items = mutableListOf<GalleryItem>()
    context.contentResolver.query(uri, projection, null, null, "$takenColumn DESC")?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(idColumn)
        val nameCol = cursor.getColumnIndexOrThrow(nameColumn)
        val mimeCol = cursor.getColumnIndexOrThrow(mimeColumn)
        val albumCol = cursor.getColumnIndexOrThrow(albumColumn)
        val takenCol = cursor.getColumnIndexOrThrow(takenColumn)
        val addedCol = cursor.getColumnIndexOrThrow(addedColumn)
        val durationCol = durationColumn?.let { cursor.getColumnIndex(it) } ?: -1
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val taken = cursor.getLong(takenCol).takeIf { it > 0 } ?: (cursor.getLong(addedCol) * 1000)
            items += GalleryItem(
                id = id,
                uri = ContentUris.withAppendedId(uri, id),
                name = cursor.getString(nameCol).orEmpty(),
                mime = cursor.getString(mimeCol).orEmpty(),
                album = cursor.getString(albumCol).orEmpty(),
                takenAt = taken,
                durationMs = if (durationCol >= 0) cursor.getLong(durationCol) else 0L,
                video = video,
            )
        }
    }
    return items
}

private val thumbCache = ConcurrentHashMap<String, Bitmap>()

fun loadThumbnail(context: Context, item: GalleryItem, sizePx: Int = 256): Bitmap? {
    val key = "${item.uri}:$sizePx"
    thumbCache[key]?.let { return it }
    val bitmap = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            context.contentResolver.loadThumbnail(item.uri, Size(sizePx, sizePx), null)
        } else {
            null
        }
    }.getOrNull()
    if (bitmap != null) {
        if (thumbCache.size > 80) thumbCache.clear()
        thumbCache[key] = bitmap
    }
    return bitmap
}

fun itemFromUri(context: Context, uri: Uri): GalleryItem {
    val mime = context.contentResolver.getType(uri).orEmpty()
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && index >= 0) cursor.getString(index) else null
        }
    }.getOrNull()?.orEmpty()?.ifBlank { uri.lastPathSegment.orEmpty() } ?: uri.lastPathSegment.orEmpty()
    val video = isVideoMime(mime) || (!mime.startsWith("image/") && name.lowercase(Locale.ROOT).let {
        it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm") || it.endsWith(".mov")
    })
    return GalleryItem(
        id = uri.hashCode().toLong(),
        uri = uri,
        name = name.ifBlank { uri.toString() },
        mime = mime.ifBlank { if (video) "video/*" else "image/*" },
        album = "",
        takenAt = System.currentTimeMillis(),
        durationMs = 0L,
        video = video,
    )
}

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0L)
    val minutes = total / 60
    val seconds = total % 60
    return "%d:%02d".format(minutes, seconds)
}
