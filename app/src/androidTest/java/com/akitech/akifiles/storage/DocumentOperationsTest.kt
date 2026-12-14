package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DocumentOperationsTest {
    private lateinit var root: File
    private lateinit var sourceFolder: DocumentFile
    private lateinit var destinationFolder: DocumentFile

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        root = File(context.cacheDir, "document-operations-tests").apply {
            deleteRecursively()
            mkdirs()
        }
        sourceFolder = DocumentFile.fromFile(File(root, "source").apply { mkdirs() })
        destinationFolder = DocumentFile.fromFile(File(root, "destination").apply { mkdirs() })
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun file(folder: DocumentFile, name: String, contents: String = ""): DocumentFile {
        val parent = File(folder.uri.path!!)
        return DocumentFile.fromFile(File(parent, name).apply { writeText(contents) })
    }

    @Test
    fun copy_preservesContent_andUsesNonConflictingName() = runBlocking {
        val source = file(sourceFolder, "notes.txt", "AKI FILES")
        file(destinationFolder, "notes.txt")

        val result = DocumentOperations.copy(context, source, destinationFolder)

        assertTrue(result.isSuccess)
        val copied = result.getOrThrow()
        assertEquals("notes (1).txt", copied.name)
        val content = File(copied.uri.path!!).readText()
        assertEquals("AKI FILES", content)
        assertTrue(source.exists())
    }

    @Test
    fun copy_streamsLargeFilesWithoutChangingBytes() = runBlocking {
        val expected = Random(42).nextBytes(512 * 1024)
        val sourceFile = File(sourceFolder.uri.path!!, "large.bin").apply { writeBytes(expected) }
        val source = DocumentFile.fromFile(sourceFile)

        val result = DocumentOperations.copy(context, source, destinationFolder)

        assertTrue(result.isSuccess)
        val copied = File(result.getOrThrow().uri.path!!)
        assertEquals(expected.size.toLong(), copied.length())
        assertTrue(expected.contentEquals(copied.readBytes()))
        assertTrue(source.exists())
    }

    @Test
    fun move_copiesContent_thenRemovesOriginal() = runBlocking {
        val source = file(sourceFolder, "move.txt", "move-me")

        val result = DocumentOperations.move(context, source, destinationFolder)

        assertTrue(result.isSuccess)
        assertFalse(source.exists())
        val moved = result.getOrThrow()
        assertEquals("move.txt", moved.name)
        val content = File(moved.uri.path!!).readText()
        assertEquals("move-me", content)
    }

    @Test
    fun rename_rejectsBlankAndDuplicateNames() = runBlocking {
        val first = file(sourceFolder, "first.txt")
        file(sourceFolder, "taken.txt")

        val blank = DocumentOperations.rename(first, "   ")
        val duplicate = DocumentOperations.rename(first, "taken.txt")

        assertTrue(blank.isFailure)
        assertTrue(duplicate.isFailure)
        assertEquals("first.txt", first.name)
    }

    @Test
    fun rename_changesName_whenNameIsAvailable() = runBlocking {
        val source = file(sourceFolder, "before.txt")

        val result = DocumentOperations.rename(source, "after.txt")

        assertTrue(result.isSuccess)
        assertEquals("after.txt", result.getOrThrow().name)
    }

    @Test
    fun delete_removesSelectedDocument() = runBlocking {
        val source = file(sourceFolder, "remove.txt")
        assertTrue(source.exists())

        val result = DocumentOperations.delete(source)

        assertTrue(result.isSuccess)
        assertFalse(source.exists())
    }

    @Test
    fun copy_failsForMissingSource_andDoesNotCreateDestination() = runBlocking {
        val missing = DocumentFile.fromFile(File(root, "missing.txt"))

        val result = DocumentOperations.copy(context, missing, destinationFolder)

        assertTrue(result.isFailure)
        assertTrue(destinationFolder.listFiles().isEmpty())
    }

    @Test
    fun copy_failsWhenDestinationIsNotDirectory() = runBlocking {
        val source = file(sourceFolder, "source.txt")
        val notFolder = file(destinationFolder, "not-folder.txt")

        val result = DocumentOperations.copy(context, source, notFolder)

        assertTrue(result.isFailure)
        assertNotNull(source)
        assertTrue(source.exists())
    }
}
