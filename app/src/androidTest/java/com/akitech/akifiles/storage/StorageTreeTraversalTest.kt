package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class StorageTreeTraversalTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun freshDirectory(name: String): File =
        File(context.cacheDir, "storage-traversal-$name").apply {
            deleteRecursively()
            check(mkdirs())
        }

    @Test
    fun depthBoundaryIsReportedInsteadOfClaimingCompleteCoverage() {
        runBlocking {
        val root = freshDirectory("depth")
        val child = File(root, "level-1").apply { mkdir() }
        File(child, "visible.txt").writeText("visible")
        val result = StorageTreeTraversal.scan(
            roots = listOf(StorageTraversalRoot("test", "Test", DocumentFile.fromFile(root))),
            maxEntries = 100,
            maxDepth = 0
        )

        assertTrue(result.depthLimitReached)
        assertTrue(result.isPartial)
        assertTrue(result.files.isEmpty())
        root.deleteRecursively()
        }
    }

    @Test
    fun entryLimitStopsAtTheBoundaryAndReportsPartialCoverage() {
        runBlocking {
        val root = freshDirectory("entries")
        repeat(5) { File(root, "file-$it.txt").writeText("item-$it") }
        val result = StorageTreeTraversal.scan(
            roots = listOf(StorageTraversalRoot("test", "Test", DocumentFile.fromFile(root))),
            maxEntries = 2,
            maxDepth = 10
        )

        assertEquals(2, result.inspectedEntries)
        assertEquals(2, result.files.size)
        assertTrue(result.entryLimitReached)
        assertTrue(result.isPartial)
        root.deleteRecursively()
        }
    }

    @Test
    fun cancellationIsObservedWhileScanningALargeDirectory() {
        runBlocking {
        val root = freshDirectory("cancellation")
        repeat(12_000) { index -> File(root, "item-$index.bin").writeBytes(byteArrayOf(1)) }
        val scanJob = launch(Dispatchers.IO) {
            StorageTreeTraversal.scan(
                roots = listOf(StorageTraversalRoot("test", "Test", DocumentFile.fromFile(root))),
                maxEntries = 20_000,
                maxDepth = 10
            )
        }

        delay(2)
        scanJob.cancelAndJoin()

        assertTrue("The large scan must stop when its coroutine is cancelled", scanJob.isCancelled)
        root.deleteRecursively()
        }
    }

    @Test
    fun depthFortyIsAllowedButDepthFortyOneIsReported() {
        runBlocking {
        val root = freshDirectory("depth-40")
        var cursor = root
        repeat(41) { index ->
            cursor = File(cursor, "d$index").apply { mkdir() }
        }
        File(cursor, "deep.txt").writeText("deep")
        val result = StorageTreeTraversal.scan(
            roots = listOf(StorageTraversalRoot("test", "Test", DocumentFile.fromFile(root))),
            maxEntries = 1_000,
            maxDepth = 40
        )

        assertTrue(result.depthLimitReached)
        assertTrue(result.partialReasons.any { it.contains("depth", ignoreCase = true) })
        assertFalse(result.files.any { it.document.name == "deep.txt" })
        root.deleteRecursively()
        }
    }
}
