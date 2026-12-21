package com.suite.files

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import java.util.Locale

data class FileEntry(
    val file: File,
    val name: String,
    val directory: Boolean,
    val size: Long,
    val modified: Long,
)

fun storageRoot(): File = android.os.Environment.getExternalStorageDirectory().canonicalFile

fun parentWithinRoot(current: File, root: File): File? {
    val base = root.canonicalFile
    val parent = current.canonicalFile.parentFile ?: return null
    val parentPath = parent.path
    val basePath = base.path
    return if (parentPath == basePath || parentPath.startsWith("$basePath${File.separator}")) parent else null
}

enum class SortField { Name, Date, Size }

data class FileSort(
    val field: SortField = SortField.Name,
    val ascending: Boolean = true,
    val foldersFirst: Boolean = true,
)

fun listEntries(
    folder: File,
    showHidden: Boolean = false,
    sort: FileSort = FileSort(),
): List<FileEntry> {
    val children = folder.listFiles() ?: return emptyList()
    return children
        .filter { showHidden || !it.name.startsWith(".") }
        .map { file ->
            FileEntry(
                file = file,
                name = file.name,
                directory = file.isDirectory,
                size = if (file.isFile) file.length() else 0L,
                modified = file.lastModified(),
            )
        }
        .sortedWith(entryOrder(sort))
}

fun entryOrder(sort: FileSort): Comparator<FileEntry> {
    val byField = when (sort.field) {
        SortField.Name -> compareBy<FileEntry> { it.name.lowercase(Locale.ROOT) }
        SortField.Date -> compareBy<FileEntry> { it.modified }.thenBy { it.name.lowercase(Locale.ROOT) }
        SortField.Size -> compareBy<FileEntry> { it.size }.thenBy { it.name.lowercase(Locale.ROOT) }
    }
    val directed = if (sort.ascending) byField else byField.reversed()
    return if (sort.foldersFirst) {
        compareByDescending<FileEntry> { it.directory }.then(directed)
    } else {
        directed
    }
}

fun isSafeName(name: String): Boolean {
    val trimmed = name.trim()
    return trimmed.isNotEmpty() &&
        trimmed != "." &&
        trimmed != ".." &&
        !trimmed.contains('/') &&
        !trimmed.contains('\\')
}

fun uniqueChild(parent: File, name: String): File {
    val direct = File(parent, name)
    if (!direct.exists()) return direct
    val dot = name.lastIndexOf('.')
    val base = if (dot > 0) name.substring(0, dot) else name
    val extension = if (dot > 0) name.substring(dot) else ""
    var index = 2
    while (true) {
        val candidate = File(parent, "$base ($index)$extension")
        if (!candidate.exists()) return candidate
        index += 1
    }
}

fun createFolder(parent: File, name: String): File {
    if (!isSafeName(name)) throw IOException("Nome inválido")
    val folder = File(parent, name.trim())
    if (folder.exists()) throw IOException("Já existe")
    if (!folder.mkdir()) throw IOException("Não foi possível criar a pasta")
    return folder
}

fun renameEntry(source: File, name: String): File {
    if (!isSafeName(name)) throw IOException("Nome inválido")
    val target = File(source.parentFile, name.trim())
    if (target.exists()) throw IOException("Já existe")
    if (!source.renameTo(target)) throw IOException("Não foi possível renomear")
    return target
}

fun deleteEntry(target: File) {
    if (!target.deleteRecursively()) throw IOException("Não foi possível apagar")
}

fun copyEntry(source: File, destinationFolder: File): File {
    if (isInside(source, destinationFolder)) throw IOException("Destino inválido")
    val target = uniqueChild(destinationFolder, source.name)
    copyRecursively(source, target)
    return target
}

fun moveEntry(source: File, destinationFolder: File): File {
    if (source.parentFile?.canonicalFile == destinationFolder.canonicalFile) return source
    if (isInside(source, destinationFolder)) throw IOException("Destino inválido")
    val target = uniqueChild(destinationFolder, source.name)
    if (source.renameTo(target)) return target
    copyRecursively(source, target)
    deleteEntry(source)
    return target
}

fun formatSize(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble() / 1024.0
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024.0
        unit += 1
    }
    return String.format(Locale.forLanguageTag("pt-BR"), "%.1f %s", value, units[unit])
}

fun formatModified(timestamp: Long): String {
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Locale.forLanguageTag("pt-BR"))
        .format(Date(timestamp))
}

fun openFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    val extension = file.extension.lowercase(Locale.ROOT)
    val mime = if (extension == "apk") {
        "application/vnd.android.package-archive"
    } else {
        MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension) ?: "*/*"
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        throw IOException("Nenhum app abre este arquivo")
    }
}

private fun copyRecursively(source: File, target: File) {
    if (source.isDirectory) {
        if (!target.exists() && !target.mkdirs()) throw IOException("Não foi possível copiar")
        source.listFiles()?.forEach { child ->
            copyRecursively(child, File(target, child.name))
        }
    } else {
        source.inputStream().use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }
}

private fun isInside(source: File, destination: File): Boolean {
    if (!source.isDirectory) return false
    val sourcePath = source.canonicalFile.path
    val destinationPath = destination.canonicalFile.path
    return destinationPath == sourcePath || destinationPath.startsWith("$sourcePath/")
}
