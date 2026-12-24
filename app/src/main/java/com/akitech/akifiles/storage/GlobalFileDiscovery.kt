package com.akitech.akifiles.storage

import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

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
    val partialReasons: List<String> = emptyList(),
    val inaccessibleItems: Int = 0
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
        val reasons = mutableListOf<String>().apply {
            addAll(traversal.partialReasons)
            if (unavailableCount > 0) {
                add("$unavailableCount storage location(s) were unavailable or require user authorization.")
            }
            if (noLocationsAvailable) add("No storage locations were available for scanning.")
        }
        var metadataFailures = 0
        val files = traversal.files.map { entry ->
            currentCoroutineContext().ensureActive()
            val document = entry.document
            val size = runCatching { document.length().coerceAtLeast(0L) }
            val modified = runCatching { document.lastModified() }
            val name = runCatching { document.name.orEmpty() }
            val mime = runCatching { document.type.orEmpty() }
            if (size.isFailure || modified.isFailure || name.isFailure || mime.isFailure) metadataFailures++
            DiscoveredFile(
                locationId = entry.root.locationId,
                locationName = entry.root.locationName,
                document = document,
                sizeBytes = size.getOrDefault(0L),
                modifiedAt = modified.getOrDefault(0L),
                category = StorageStatisticsScanner.classifyFile(name.getOrDefault(""), mime.getOrDefault(""))
            )
        }
        if (metadataFailures > 0) reasons.add("$metadataFailures file metadata record(s) could not be read.")
        return GlobalDiscoveryResult(
            files = files.sortedByDescending { it.modifiedAt },
            inaccessibleFolders = traversal.inaccessibleFolders,
            scannedFolders = traversal.scannedFolders,
            truncated = reasons.isNotEmpty(),
            partialReasons = reasons,
            inaccessibleItems = traversal.inaccessibleItems + metadataFailures
        )
    }
}
