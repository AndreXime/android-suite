package com.suite.files

import android.content.Context

private const val PREFS = "arquivos"
private const val SHOW_HIDDEN = "show_hidden"
private const val SORT_FIELD = "sort_field"
private const val SORT_ASCENDING = "sort_ascending"
private const val FOLDERS_FIRST = "folders_first"

data class FileSettings(
    val showHidden: Boolean = false,
    val sort: FileSort = FileSort(),
)

fun loadFileSettings(context: Context): FileSettings {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val field = runCatching { SortField.valueOf(prefs.getString(SORT_FIELD, SortField.Name.name) ?: SortField.Name.name) }
        .getOrDefault(SortField.Name)
    return FileSettings(
        showHidden = prefs.getBoolean(SHOW_HIDDEN, false),
        sort = FileSort(
            field = field,
            ascending = prefs.getBoolean(SORT_ASCENDING, true),
            foldersFirst = prefs.getBoolean(FOLDERS_FIRST, true),
        ),
    )
}

fun saveFileSettings(context: Context, settings: FileSettings) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putBoolean(SHOW_HIDDEN, settings.showHidden)
        .putString(SORT_FIELD, settings.sort.field.name)
        .putBoolean(SORT_ASCENDING, settings.sort.ascending)
        .putBoolean(FOLDERS_FIRST, settings.sort.foldersFirst)
        .apply()
}
