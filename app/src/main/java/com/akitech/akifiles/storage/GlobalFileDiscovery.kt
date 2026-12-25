package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile
import java.util.ArrayDeque

data class DiscoveredFile(
    val locationId: String,
    val locationName: String,
    val document: DocumentFile,
    val sizeBytes: Long,
    val modifiedAt: Long,
    val category: StorageCategory
)

data class GlobalDiscoveryResult(
    val files: List<DiscoveredFile>,
    val inaccessibleFolders: Int,
    val scannedFolders: Int,
    val truncated: Boolean
)

object GlobalFileDiscovery {
    private const val MAX_ENTRIES_TOTAL = 150_000
    private const val MAX_DEPTH = 40

    fun scan(locations: List<StorageLocation>): GlobalDiscoveryResult {
        val results = mutableListOf<DiscoveredFile>()
        val visited = HashSet<String>()
        var inaccessible = 0
        var scannedFolders = 0
        var inspected = 0
        var truncated = false

        locations.filter { it.mounted && !it.needsUserGrant && it.root != null }.forEach { location ->
            val queue = ArrayDeque<Pair<DocumentFile, Int>>()
            queue.add(location.root!! to 0)
            while (queue.isNotEmpty()) {
                if (inspected >= MAX_ENTRIES_TOTAL) { truncated = true; break }
                val (folder, depth) = queue.removeFirst()
                if (!visited.add(folder.uri.toString())) continue
                scannedFolders++
                val children = runCatching { folder.listFiles().toList() }
                if (children.isFailure) {
                    inaccessible++
                    continue
                }
                for (child in children.getOrThrow()) {
                    inspected++
                    if (child.isDirectory) {
                        if (depth < MAX_DEPTH) queue.addLast(child to depth + 1)
                    } else if (child.isFile) {
                        val name = child.name.orEmpty()
                        results.add(
                            DiscoveredFile(
                                locationId = location.id,
                                locationName = location.name,
                                document = child,
                                sizeBytes = runCatching { child.length().coerceAtLeast(0L) }.getOrDefault(0L),
                                modifiedAt = runCatching { child.lastModified() }.getOrDefault(0L),
                                category = StorageStatisticsScanner.classifyFile(name, child.type.orEmpty())
                            )
                        )
                    }
                    if (inspected >= MAX_ENTRIES_TOTAL) { truncated = true; break }
                }
                if (truncated) break
            }
            if (truncated) return@forEach
        }
        return GlobalDiscoveryResult(
            files = results.sortedByDescending { it.modifiedAt },
            inaccessibleFolders = inaccessible,
            scannedFolders = scannedFolders,
            truncated = truncated
        )
    }
}
