package com.akitech.akifiles.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

enum class StorageLocationKind { INTERNAL, REMOVABLE, USB_OR_EXTERNAL, DOCUMENT_PROVIDER }

data class StorageLocation(
    val id: String,
    val name: String,
    val kind: StorageLocationKind,
    val rootUri: Uri?,
    val root: DocumentFile?,
    val mounted: Boolean,
    val totalBytes: Long?,
    val freeBytes: Long?,
    val needsUserGrant: Boolean,
    val description: String,
    val availabilityKnown: Boolean = true
) {
    val usedBytes: Long? get() = if (totalBytes != null && freeBytes != null) (totalBytes - freeBytes).coerceAtLeast(0) else null
}

object StorageLocationRegistry {
    fun discover(context: Context): List<StorageLocation> {
        val results = linkedMapOf<String, StorageLocation>()

        val internal = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
        if (internal != null && runCatching { internal.exists() }.getOrDefault(false)) {
            val stats = runCatching { StatFs(internal.absolutePath) }.getOrNull()
            val root = DocumentFile.fromFile(internal)
            val mounted = runCatching {
                Environment.getExternalStorageState(internal) == Environment.MEDIA_MOUNTED
            }.getOrDefault(false)
            val canRead = runCatching { root.canRead() }.getOrDefault(false)
            val id = "internal:${internal.absolutePath}"
            results[id] = StorageLocation(
                id = id,
                name = "Internal shared storage",
                kind = StorageLocationKind.INTERNAL,
                rootUri = Uri.fromFile(internal),
                root = root,
                mounted = mounted,
                totalBytes = stats?.totalBytes,
                freeBytes = stats?.availableBytes,
                needsUserGrant = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                    !runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)) || !canRead,
                description = "Device shared files"
            )
        }

        val manager = runCatching {
            context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        }.getOrNull()
        val volumes = runCatching { manager?.storageVolumes.orEmpty() }.getOrDefault(emptyList())
        volumes.forEachIndexed { index, volume ->
            if (runCatching { volume.isPrimary }.getOrDefault(false)) return@forEachIndexed

            // Individual StorageVolume/provider metadata can fail when removable media
            // disappears during discovery. Isolate each volume so one bad provider cannot
            // crash app composition or hide every other storage location.
            val inspection = runCatching {
                val state = runCatching { volume.state }.getOrDefault(Environment.MEDIA_UNKNOWN)
                val stateKnown = state != Environment.MEDIA_UNKNOWN
                val mounted = state == Environment.MEDIA_MOUNTED
                val uuid = runCatching { volume.uuid }.getOrNull()?.takeIf { it.isNotBlank() }
                val label = runCatching { volume.getDescription(context) }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: uuid ?: "External storage ${index + 1}"
                val removable = runCatching { volume.isRemovable }.getOrDefault(false)
                val kind = if (removable) StorageLocationKind.REMOVABLE else StorageLocationKind.USB_OR_EXTERNAL
                val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    runCatching { volume.directory }.getOrNull()
                } else null

                if (directory == null) {
                    // API 28–29 expose StorageVolume metadata but not its filesystem directory.
                    // Represent the volume honestly and let the user connect it through SAF.
                    val identity = uuid ?: "slot-$index"
                    val id = "volume-unresolved:$identity"
                    results.putIfAbsent(id, StorageLocation(
                        id = id,
                        name = label,
                        kind = kind,
                        rootUri = null,
                        root = null,
                        mounted = mounted,
                        totalBytes = null,
                        freeBytes = null,
                        needsUserGrant = true,
                        description = "Android does not expose this volume's filesystem path on this API level. Connect it with the Android storage picker.",
                        availabilityKnown = stateKnown
                    ))
                } else {
                    val stats = if (mounted) runCatching { StatFs(directory.absolutePath) }.getOrNull() else null
                    val root = DocumentFile.fromFile(directory)
                    val canRead = runCatching { root.canRead() }.getOrDefault(false)
                    val id = "volume:${directory.absolutePath}"
                    results[id] = StorageLocation(
                        id = id,
                        name = label,
                        kind = kind,
                        rootUri = Uri.fromFile(directory),
                        root = root.takeIf { mounted && canRead },
                        mounted = mounted,
                        totalBytes = stats?.totalBytes,
                        freeBytes = stats?.availableBytes,
                        needsUserGrant = !stateKnown || (mounted && ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                            !runCatching { Environment.isExternalStorageManager() }.getOrDefault(false)) || !canRead)),
                        description = if (removable) "Removable storage" else "External shared storage",
                        availabilityKnown = stateKnown
                    )
                }
            }
            if (inspection.isFailure) {
                val id = "volume-unavailable:$index"
                results.putIfAbsent(id, StorageLocation(
                    id = id,
                    name = "External storage ${index + 1}",
                    kind = StorageLocationKind.USB_OR_EXTERNAL,
                    rootUri = null,
                    root = null,
                    mounted = false,
                    totalBytes = null,
                    freeBytes = null,
                    needsUserGrant = true,
                    description = "Android could not inspect this volume. Reconnect it or select its root with the Android storage picker.",
                    availabilityKnown = false
                ))
            }
        }

        val persistedPermissions = runCatching {
            context.contentResolver.persistedUriPermissions.filter { it.isReadPermission }
        }.getOrDefault(emptyList())
        persistedPermissions.forEachIndexed { index, permission ->
            val providerInspection = runCatching {
                val uri = permission.uri
                val document = DocumentFile.fromTreeUri(context, uri) ?: return@runCatching
                val name = runCatching { document.name }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: "Granted location ${index + 1}"
                val exists = runCatching { document.exists() }.getOrDefault(false)
                val canRead = runCatching { document.canRead() }.getOrDefault(false)
                val id = "provider:$uri"
                if (id !in results) {
                    results[id] = StorageLocation(
                        id = id,
                        name = name,
                        kind = StorageLocationKind.DOCUMENT_PROVIDER,
                        rootUri = uri,
                        root = document.takeIf { exists && canRead },
                        mounted = exists,
                        availabilityKnown = exists,
                        totalBytes = null,
                        freeBytes = null,
                        needsUserGrant = !exists || !canRead,
                        description = "User-authorized folder or document provider"
                    )
                }
            }
            if (providerInspection.isFailure) {
                val uri = runCatching { permission.uri }.getOrNull()
                if (uri != null) {
                    val id = "provider-unavailable:$uri"
                    results.putIfAbsent(id, StorageLocation(
                        id = id,
                        name = "Granted location ${index + 1}",
                        kind = StorageLocationKind.DOCUMENT_PROVIDER,
                        rootUri = uri,
                        root = null,
                        mounted = false,
                        totalBytes = null,
                        freeBytes = null,
                        needsUserGrant = true,
                        description = "The saved document provider could not be read. Reconnect this location with the Android storage picker.",
                        availabilityKnown = false
                    ))
                }
            }
        }
        return results.values.toList()
    }

    fun resolve(context: Context, uri: Uri): DocumentFile? = runCatching {
        if (uri.scheme == "file") uri.path?.let { DocumentFile.fromFile(File(it)) }
        else DocumentFile.fromTreeUri(context, uri)
    }.getOrNull()
}
enum class StorageCategory(val label: String) {
    PDF("PDF"), WORD("Word"), SPREADSHEET("Excel / spreadsheets"),
    PRESENTATION("PowerPoint"), TEXT("Text / notes"), OTHER_DOCUMENTS("Other documents"),
    IMAGE("Images"), VIDEO("Videos"), AUDIO("Music / audio"),
    ARCHIVE("Archives"), APK("Apps / APKs"), OTHER("Other files")
}

data class CategoryStorageStats(val category: StorageCategory, val fileCount: Long, val bytes: Long)

data class StorageStatisticsFile(
    val document: DocumentFile,
    val category: StorageCategory,
    val sizeBytes: Long,
    val modifiedAt: Long
)

data class StorageStatistics(
    val scannedFiles: Long,
    val scannedFolders: Long,
    val scannedBytes: Long,
    val categories: List<CategoryStorageStats>,
    val inaccessibleFolders: Long,
    val truncated: Boolean,
    val partialReasons: List<String> = emptyList(),
    val inaccessibleItems: Long = 0,
    val files: List<StorageStatisticsFile> = emptyList()
) {
    fun category(category: StorageCategory): CategoryStorageStats =
        categories.firstOrNull { it.category == category } ?: CategoryStorageStats(category, 0, 0)
}

object StorageStatisticsScanner {
    private const val MAX_ENTRIES = 100_000

    suspend fun scan(root: DocumentFile): StorageStatistics {
        val traversal = StorageTreeTraversal.scan(
            roots = listOf(StorageTraversalRoot("statistics-root", runCatching { root.name }.getOrNull() ?: "Selected storage", root)),
            maxEntries = MAX_ENTRIES,
            maxDepth = Int.MAX_VALUE
        )
        val counts = StorageCategory.values().associateWith { 0L }.toMutableMap()
        val sizes = StorageCategory.values().associateWith { 0L }.toMutableMap()
        var bytes = 0L
        var metadataFailures = 0L
        val scannedFiles = mutableListOf<StorageStatisticsFile>()
        traversal.files.forEach { entry ->
            currentCoroutineContext().ensureActive()
            val document = entry.document
            val sizeResult = runCatching { document.length().coerceAtLeast(0L) }
            val nameResult = runCatching { document.name.orEmpty() }
            val mimeResult = runCatching { document.type.orEmpty() }
            val modifiedResult = runCatching { document.lastModified() }
            if (sizeResult.isFailure || nameResult.isFailure || mimeResult.isFailure || modifiedResult.isFailure) metadataFailures++
            val size = sizeResult.getOrDefault(0L)
            bytes += size
            val category = classifyFile(nameResult.getOrDefault(""), mimeResult.getOrDefault(""))
            counts[category] = (counts[category] ?: 0L) + 1
            sizes[category] = (sizes[category] ?: 0L) + size
            scannedFiles += StorageStatisticsFile(document, category, size, modifiedResult.getOrDefault(0L))
        }
        val partialReasons = traversal.partialReasons + if (metadataFailures > 0) {
            listOf("$metadataFailures file metadata record(s) could not be read.")
        } else emptyList()
        return StorageStatistics(
            scannedFiles = traversal.files.size.toLong(),
            scannedFolders = (traversal.scannedFolders - 1).coerceAtLeast(0).toLong(),
            scannedBytes = bytes,
            categories = StorageCategory.values().map { CategoryStorageStats(it, counts[it] ?: 0L, sizes[it] ?: 0L) },
            inaccessibleFolders = traversal.inaccessibleFolders.toLong(),
            truncated = partialReasons.isNotEmpty(),
            partialReasons = partialReasons,
            inaccessibleItems = traversal.inaccessibleItems.toLong() + metadataFailures,
            files = scannedFiles
        )
    }

    fun classifyFile(name: String, mime: String): StorageCategory {
        val ext = name.substringAfterLast('.', "").lowercase()
        val type = mime.lowercase()
        return when {
            ext == "pdf" || type == "application/pdf" -> StorageCategory.PDF
            ext in setOf("doc", "docx", "odt", "rtf") -> StorageCategory.WORD
            ext in setOf("xls", "xlsx", "ods", "csv") -> StorageCategory.SPREADSHEET
            ext in setOf("ppt", "pptx", "odp") -> StorageCategory.PRESENTATION
            ext in setOf("txt", "md", "log") || type.startsWith("text/") -> StorageCategory.TEXT
            type.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "gif", "webp", "heic", "bmp", "svg") -> StorageCategory.IMAGE
            type.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") -> StorageCategory.VIDEO
            type.startsWith("audio/") || ext in setOf("mp3", "wav", "aac", "flac", "ogg", "m4a", "wma") -> StorageCategory.AUDIO
            ext in setOf("zip", "rar", "7z", "tar", "gz", "bz2") -> StorageCategory.ARCHIVE
            ext == "apk" -> StorageCategory.APK
            ext in setOf("fdf", "docm", "pages", "numbers", "key") -> StorageCategory.OTHER_DOCUMENTS
            else -> StorageCategory.OTHER
        }
    }
}
