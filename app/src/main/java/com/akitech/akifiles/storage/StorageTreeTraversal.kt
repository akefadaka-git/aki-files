package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.ArrayDeque

internal data class StorageTraversalRoot(
    val locationId: String,
    val locationName: String,
    val document: DocumentFile
)

internal data class StorageTraversalFile(
    val root: StorageTraversalRoot,
    val document: DocumentFile
)

internal data class StorageTraversalResult(
    val files: List<StorageTraversalFile>,
    val scannedFolders: Int,
    val inaccessibleFolders: Int,
    val inspectedEntries: Int,
    val depthLimitReached: Boolean,
    val entryLimitReached: Boolean
) {
    val partialReasons: List<String>
        get() = buildList {
            if (depthLimitReached) add("The maximum folder depth was reached.")
            if (entryLimitReached) add("The maximum number of entries was reached.")
            if (inaccessibleFolders > 0) add("$inaccessibleFolders folder(s) could not be read.")
        }

    val isPartial: Boolean get() = partialReasons.isNotEmpty()
}

/**
 * Shared breadth-first traversal for global discovery and storage statistics.
 * Limits are enforced before processing an entry, and cancellation is checked
 * between directory and entry operations so a cancelled scan stops promptly.
 */
internal object StorageTreeTraversal {
    private data class PendingDirectory(
        val root: StorageTraversalRoot,
        val directory: DocumentFile,
        val depth: Int
    )

    suspend fun scan(
        roots: List<StorageTraversalRoot>,
        maxEntries: Int,
        maxDepth: Int
    ): StorageTraversalResult {
        require(maxEntries > 0) { "maxEntries must be positive" }
        require(maxDepth >= 0) { "maxDepth cannot be negative" }

        val queue = ArrayDeque<PendingDirectory>()
        roots.forEach { queue.addLast(PendingDirectory(it, it.document, 0)) }
        val visited = HashSet<String>()
        val files = mutableListOf<StorageTraversalFile>()
        var scannedFolders = 0
        var inaccessibleFolders = 0
        var inspectedEntries = 0
        var depthLimitReached = false
        var entryLimitReached = false

        while (queue.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            if (inspectedEntries >= maxEntries) {
                entryLimitReached = true
                break
            }

            val pending = queue.removeFirst()
            val visitKey = pending.root.locationId + "|" + pending.directory.uri
            if (!visited.add(visitKey)) continue
            scannedFolders++

            val children = try {
                pending.directory.listFiles().toList()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                inaccessibleFolders++
                continue
            }

            for (child in children) {
                currentCoroutineContext().ensureActive()
                if (inspectedEntries >= maxEntries) {
                    entryLimitReached = true
                    break
                }
                inspectedEntries++

                when {
                    child.isDirectory -> {
                        if (pending.depth >= maxDepth) {
                            depthLimitReached = true
                        } else {
                            queue.addLast(PendingDirectory(pending.root, child, pending.depth + 1))
                        }
                    }
                    child.isFile -> files.add(StorageTraversalFile(pending.root, child))
                }
            }
            if (entryLimitReached) break
        }

        if (queue.isNotEmpty() && inspectedEntries >= maxEntries) {
            entryLimitReached = true
        }

        currentCoroutineContext().ensureActive()
        return StorageTraversalResult(
            files = files,
            scannedFolders = scannedFolders,
            inaccessibleFolders = inaccessibleFolders,
            inspectedEntries = inspectedEntries,
            depthLimitReached = depthLimitReached,
            entryLimitReached = entryLimitReached
        )
    }
}
