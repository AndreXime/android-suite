package com.suite.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRulesTest {
    @Test
    fun emptyNoteIsNotPersisted() {
        assertFalse(shouldPersistNote("  ", ""))
    }

    @Test
    fun noteWithTitleOrBodyIsPersisted() {
        assertTrue(shouldPersistNote("Compras", ""))
        assertTrue(shouldPersistNote("", "Leite"))
    }

    @Test
    fun notesAreOrderedByMostRecentUpdate() {
        val older = Note(id = 1, title = "A", body = "", updatedAt = 10)
        val newer = Note(id = 2, title = "B", body = "", updatedAt = 20)
        assertEquals(listOf(newer, older), notesNewestFirst(listOf(older, newer)))
    }
}
