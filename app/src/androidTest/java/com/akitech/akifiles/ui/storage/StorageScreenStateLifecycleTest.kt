package com.akitech.akifiles.ui.storage

import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StorageScreenStateLifecycleTest {
    @Test
    fun beginningNewFolderLoadImmediatelyClearsPreviousFolderEntries() {
        val state = StorageScreenState()
        val first = DocumentFile.fromFile(File("/tmp/aki-folder-a.txt"))
        val second = DocumentFile.fromFile(File("/tmp/aki-folder-b.txt"))

        val firstGeneration = state.beginFolderLoad(Uri.parse("content://aki/folder-a"))
        state.publishFolderLoad(firstGeneration, Result.success(listOf(first)))
        state.finishFolderLoad(firstGeneration)
        assertEquals(listOf(first), state.entries.toList())

        val secondGeneration = state.beginFolderLoad(Uri.parse("content://aki/folder-b"))

        assertTrue(state.entries.isEmpty())
        assertTrue(state.loading.value)
        assertNull(state.errorMessage.value)

        state.publishFolderLoad(secondGeneration, Result.success(listOf(second)))
        state.finishFolderLoad(secondGeneration)

        assertEquals(listOf(second), state.entries.toList())
        assertFalse(state.loading.value)
    }

    @Test
    fun staleFolderListingCannotOverwriteNewerFolder() {
        val state = StorageScreenState()
        val first = DocumentFile.fromFile(File("/tmp/aki-stale-folder.txt"))
        val current = DocumentFile.fromFile(File("/tmp/aki-current-folder.txt"))

        val staleGeneration = state.beginFolderLoad(Uri.parse("content://aki/stale"))
        val currentGeneration = state.beginFolderLoad(Uri.parse("content://aki/current"))

        state.publishFolderLoad(staleGeneration, Result.success(listOf(first)))
        state.finishFolderLoad(staleGeneration)

        assertTrue(state.entries.isEmpty())
        assertTrue(state.loading.value)

        state.publishFolderLoad(currentGeneration, Result.success(listOf(current)))
        state.finishFolderLoad(currentGeneration)

        assertEquals(listOf(current), state.entries.toList())
        assertFalse(state.loading.value)
    }

    @Test
    fun nullFolderClearsEntriesAndDoesNotRemainLoading() {
        val state = StorageScreenState()
        val document = DocumentFile.fromFile(File("/tmp/aki-folder.txt"))
        val generation = state.beginFolderLoad(Uri.parse("content://aki/folder"))
        state.publishFolderLoad(generation, Result.success(listOf(document)))
        state.finishFolderLoad(generation)

        state.beginFolderLoad(null)

        assertTrue(state.entries.isEmpty())
        assertFalse(state.loading.value)
        assertNull(state.errorMessage.value)
    }

    @Test
    fun failedCurrentListingReportsErrorAndFinishesLoading() {
        val state = StorageScreenState()
        val generation = state.beginFolderLoad(Uri.parse("content://aki/denied"))

        state.publishFolderLoad(generation, Result.failure(IllegalStateException("denied")))
        state.finishFolderLoad(generation)

        assertTrue(state.entries.isEmpty())
        assertFalse(state.loading.value)
        assertEquals(
            "Unable to read this folder. Check that access is still available.",
            state.errorMessage.value
        )
    }
}
