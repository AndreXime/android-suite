package com.suite.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FileStoreTest {
    @Test
    fun formatsSizes() {
        assertEquals("512 B", formatSize(512))
        assertEquals("1,0 KB", formatSize(1024))
    }

    @Test
    fun rejectsUnsafeNames() {
        assertTrue(isSafeName("foto.jpg"))
        assertFalse(isSafeName("../segredo"))
        assertFalse(isSafeName(" "))
    }

    @Test
    fun createsUniqueSiblingName() {
        val folder = File.createTempFile("suite-files", null).apply {
            delete()
            mkdir()
        }
        File(folder, "nota.txt").writeText("a")
        assertEquals("nota (2).txt", uniqueChild(folder, "nota.txt").name)
        folder.deleteRecursively()
    }

    @Test
    fun hidesDotFilesUnlessRequested() {
        val folder = File.createTempFile("suite-hidden", null).apply {
            delete()
            mkdir()
        }
        File(folder, ".oculto").writeText("a")
        File(folder, "visivel.txt").writeText("b")
        assertEquals(listOf("visivel.txt"), listEntries(folder).map { it.name })
        assertEquals(listOf(".oculto", "visivel.txt"), listEntries(folder, showHidden = true).map { it.name })
        folder.deleteRecursively()
    }

    @Test
    fun sortsByNameDescending() {
        val folder = File.createTempFile("suite-sort", null).apply {
            delete()
            mkdir()
        }
        File(folder, "b.txt").writeText("b")
        File(folder, "a.txt").writeText("a")
        val names = listEntries(folder, sort = FileSort(ascending = false)).map { it.name }
        assertEquals(listOf("b.txt", "a.txt"), names)
        folder.deleteRecursively()
    }

    @Test
    fun classifiesCommonFiles() {
        assertEquals(FileKind.Image, fileKind("foto.JPG", directory = false))
        assertEquals(FileKind.Pdf, fileKind("manual.pdf", directory = false))
        assertEquals(FileKind.Video, fileKind("clipe.mp4", directory = false))
        assertEquals(FileKind.Folder, fileKind("DCIM", directory = true))
    }

    @Test
    fun parentStopsAtStorageRoot() {
        val root = File.createTempFile("suite-root", null).apply {
            delete()
            mkdir()
        }
        val nested = File(root, "a/b").apply { mkdirs() }
        assertEquals(File(root, "a").canonicalFile, parentWithinRoot(nested, root)?.canonicalFile)
        assertEquals(null, parentWithinRoot(root, root))
        root.deleteRecursively()
    }
}
