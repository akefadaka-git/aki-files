package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile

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
    val truncated: Boolean,
    val partialReasons: List<String> = emptyList()
)

object GlobalFileDiscovery {
    private const val MAX_ENTRIES_TOTAL = 150_000
    private const val MAX_DEPTH = 40

    suspend fun scan(locations: List<StorageLocation>): GlobalDiscoveryResult {
        val eligible = locations.filter { it.mounted && !it.needsUserGrant && it.root != null }
        val unavailableCount = locations.size - eligible.size
        val noLocationsAvailable = locations.isEmpty()
        val traversal = StorageTreeTraversal.scan(
            roots = eligible.map { location ->
                StorageTraversalRoot(location.id, location.name, location.root!!)
            },
            maxEntries = MAX_ENTRIES_TOTAL,
            maxDepth = MAX_DEPTH
        )
        val reasons = buildList {
            addAll(traversal.partialReasons)
            if (unavailableCount > 0) {
                add("$unavailableCount storage location(s) were unavailable or require user authorization.")
            }
            if (noLocationsAvailable) add("No storage locations were available for scanning.")
        }
        val files = traversal.files.map { entry ->
            val document = entry.document
            DiscoveredFile(
                locationId = entry.root.locationId,
                locationName = entry.root.locationName,
                document = document,
                sizeBytes = runCatching { document.length().coerceAtLeast(0L) }.getOrDefault(0L),
                modifiedAt = runCatching { document.lastModified() }.getOrDefault(0L),
                category = StorageStatisticsScanner.classifyFile(document.name.orEmpty(), document.type.orEmpty())
            )
        }
        return GlobalDiscoveryResult(
            files = files.sortedByDescending { it.modifiedAt },
            inaccessibleFolders = traversal.inaccessibleFolders,
            scannedFolders = traversal.scannedFolders,
            truncated = reasons.isNotEmpty(),
            partialReasons = reasons
        )
    }
}
