package com.suite.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(noteDao: NoteDao) {
    val notes by noteDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    val editing = notes.firstOrNull { it.id == editingId }
    val scope = rememberCoroutineScope()

    if (creating || editing != null || editingId != null) {
        NoteEditorScreen(
            initial = editing,
            onClose = { title, body ->
                val current = editing
                scope.launch {
                    if (shouldPersistNote(title, body)) {
                        noteDao.upsert(
                            Note(
                                id = current?.id ?: 0,
                                title = title.trim(),
                                body = body.trim(),
                                updatedAt = System.currentTimeMillis(),
                            ),
                        )
                    }
                    creating = false
                    editingId = null
                }
            },
            onDelete = {
                val current = editing
                scope.launch {
                    if (current != null) noteDao.delete(current)
                    creating = false
                    editingId = null
                }
            },
        )
    } else {
        NotesScreen(
            notes = notesNewestFirst(notes),
            onCreate = { creating = true },
            onOpen = { editingId = it.id },
        )
    }
}
