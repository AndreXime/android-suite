package com.suite.notes

fun shouldPersistNote(title: String, body: String): Boolean {
    return title.isNotBlank() || body.isNotBlank()
}

fun notesNewestFirst(notes: List<Note>): List<Note> {
    return notes.sortedByDescending { it.updatedAt }
}
