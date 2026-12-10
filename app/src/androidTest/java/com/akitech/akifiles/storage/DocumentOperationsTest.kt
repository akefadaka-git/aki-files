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

    @Test
    fun copy_preservesContent_andUsesNonConflictingName() = runBlocking {
        val source = sourceFolder.createFile("text/plain", "notes.txt")!!
        context.contentResolver.openOutputStream(source.uri)!!.use {
            it.write("AKI FILES".toByteArray())
        }
        destinationFolder.createFile("text/plain", "notes.txt")!!

        val result = DocumentOperations.copy(context, source, destinationFolder)

        assertTrue(result.isSuccess)
        val copied = result.getOrThrow()
        assertEquals("notes (1).txt", copied.name)
        val content = context.contentResolver.openInputStream(copied.uri)!!.bufferedReader().use { it.readText() }
        assertEquals("AKI FILES", content)
        assertTrue(source.exists())
    }

    @Test
    fun move_copiesContent_thenRemovesOriginal() = runBlocking {
        val source = sourceFolder.createFile("text/plain", "move.txt")!!
        context.contentResolver.openOutputStream(source.uri)!!.use { it.write("move-me".toByteArray()) }

        val result = DocumentOperations.move(context, source, destinationFolder)

        assertTrue(result.isSuccess)
        assertFalse(source.exists())
        val moved = result.getOrThrow()
        assertEquals("move.txt", moved.name)
        val content = context.contentResolver.openInputStream(moved.uri)!!.bufferedReader().use { it.readText() }
        assertEquals("move-me", content)
    }

    @Test
    fun rename_rejectsBlankAndDuplicateNames() = runBlocking {
        val first = sourceFolder.createFile("text/plain", "first.txt")!!
        sourceFolder.createFile("text/plain", "taken.txt")!!

        val blank = DocumentOperations.rename(first, "   ")
        val duplicate = DocumentOperations.rename(first, "taken.txt")

        assertTrue(blank.isFailure)
        assertTrue(duplicate.isFailure)
        assertEquals("first.txt", first.name)
    }

    @Test
    fun rename_changesName_whenNameIsAvailable() = runBlocking {
        val source = sourceFolder.createFile("text/plain", "before.txt")!!

        val result = DocumentOperations.rename(source, "after.txt")

        assertTrue(result.isSuccess)
        assertEquals("after.txt", result.getOrThrow().name)
    }

    @Test
    fun delete_removesSelectedDocument() = runBlocking {
        val source = sourceFolder.createFile("text/plain", "remove.txt")!!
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
        val source = sourceFolder.createFile("text/plain", "source.txt")!!
        val notFolder = destinationFolder.createFile("text/plain", "not-folder.txt")!!

        val result = DocumentOperations.copy(context, source, notFolder)

        assertTrue(result.isFailure)
        assertNotNull(source)
        assertTrue(source.exists())
    }
}
