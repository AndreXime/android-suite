package com.suite.recorder

import java.util.Locale

fun formatElapsed(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.forLanguageTag("pt-BR"), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.forLanguageTag("pt-BR"), "%02d:%02d", minutes, seconds)
    }
}

fun safeRecordingName(name: String): String {
    val trimmed = name.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_")
    return trimmed.ifBlank { "Gravação" }
}

fun recordingFileName(title: String): String {
    val base = safeRecordingName(title)
    return if (base.lowercase(Locale.ROOT).endsWith(".m4a")) base else "$base.m4a"
}

const val RECORDINGS_FOLDER = "Gravacoes"
