package com.akitech.akifiles.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.documentfile.provider.DocumentFile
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
    val description: String
) {
    val usedBytes: Long? get() = if (totalBytes != null && freeBytes != null) (totalBytes - freeBytes).coerceAtLeast(0) else null
}

object StorageLocationRegistry {
    fun discover(context: Context): List<StorageLocation> {
        val results = linkedMapOf<String, StorageLocation>()
        val internal = Environment.getExternalStorageDirectory()
        if (internal.exists()) {
            val stats = runCatching { StatFs(internal.absolutePath) }.getOrNull()
            val root = DocumentFile.fromFile(internal)
            results["internal:${internal.absolutePath}"] = StorageLocation(
                id = "internal:${internal.absolutePath}",
                name = "Internal shared storage",
                kind = StorageLocationKind.INTERNAL,
                rootUri = Uri.fromFile(internal),
                root = root,
                mounted = Environment.getExternalStorageState(internal) == Environment.MEDIA_MOUNTED,
                totalBytes = stats?.totalBytes,
                freeBytes = stats?.availableBytes,
                needsUserGrant = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) || !root.canRead(),
                description = "Device shared files"
            )
        }

        val manager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (manager != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            manager.storageVolumes.forEachIndexed { index, volume ->
                if (volume.isPrimary) return@forEachIndexed
                val state = runCatching { volume.state }.getOrDefault(Environment.MEDIA_UNKNOWN)
                val mounted = state == Environment.MEDIA_MOUNTED
                val label = runCatching { volume.getDescription(context) }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: volume.uuid?.takeIf { it.isNotBlank() }
                    ?: "External storage ${index + 1}"
                val kind = if (volume.isRemovable) StorageLocationKind.REMOVABLE else StorageLocationKind.USB_OR_EXTERNAL
                val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) volume.directory else null

                if (directory == null) {
                    // API 28–29 expose StorageVolume metadata but not its filesystem directory.
                    // Represent the volume honestly and let the user connect it through SAF.
                    val identity = volume.uuid?.takeIf { it.isNotBlank() } ?: "slot-$index"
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
                        description = "Android does not expose this volume's filesystem path on this API level. Connect it with the Android storage picker."
                    ))
                    return@forEachIndexed
                }

                val stats = if (mounted) runCatching { StatFs(directory.absolutePath) }.getOrNull() else null
                val root = DocumentFile.fromFile(directory)
                val id = "volume:${directory.absolutePath}"
                results[id] = StorageLocation(
                    id = id,
                    name = label,
                    kind = kind,
                    rootUri = Uri.fromFile(directory),
                    root = root.takeIf { mounted && it.canRead() },
                    mounted = mounted,
                    totalBytes = stats?.totalBytes,
                    freeBytes = stats?.availableBytes,
                    needsUserGrant = mounted && ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) || !root.canRead()),
                    description = if (volume.isRemovable) "Removable storage" else "External shared storage"
                )
            }
        }

        runCatching { context.contentResolver.persistedUriPermissions }
            .getOrDefault(emptyList())
            .filter { it.isReadPermission }
            .forEachIndexed { index, permission ->
                val uri = permission.uri
                val document = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
                val id = "provider:$uri"
                if (document != null && id !in results) {
                    results[id] = StorageLocation(
                        id = id,
                        name = document.name?.takeIf { it.isNotBlank() } ?: "Granted location ${index + 1}",
                        kind = StorageLocationKind.DOCUMENT_PROVIDER,
                        rootUri = uri,
                        root = document,
                        mounted = runCatching { document.exists() }.getOrDefault(false),
                        totalBytes = null,
                        freeBytes = null,
                        needsUserGrant = !runCatching { document.canRead() }.getOrDefault(false),
                        description = "User-authorized folder or document provider"
                    )
                }
            }
        return results.values.toList()
    }

    fun resolve(context: Context, uri: Uri): DocumentFile? =
        if (uri.scheme == "file") uri.path?.let { DocumentFile.fromFile(File(it)) }
        else DocumentFile.fromTreeUri(context, uri)
}

enum class StorageCategory(val label: String) {
    PDF("PDF"), WORD("Word"), SPREADSHEET("Excel / spreadsheets"),
    PRESENTATION("PowerPoint"), TEXT("Text / notes"), OTHER_DOCUMENTS("Other documents"),
    IMAGE("Images"), VIDEO("Videos"), AUDIO("Music / audio"),
    ARCHIVE("Archives"), APK("Apps / APKs"), OTHER("Other files")
}

data class CategoryStorageStats(val category: StorageCategory, val fileCount: Long, val bytes: Long)

data class StorageStatistics(
    val scannedFiles: Long,
    val scannedFolders: Long,
    val scannedBytes: Long,
    val categories: List<CategoryStorageStats>,
    val inaccessibleFolders: Long,
    val truncated: Boolean,
    val partialReasons: List<String> = emptyList()
) {
    fun category(category: StorageCategory): CategoryStorageStats =
        categories.firstOrNull { it.category == category } ?: CategoryStorageStats(category, 0, 0)
}

object StorageStatisticsScanner {
    private const val MAX_ENTRIES = 100_000

    suspend fun scan(root: DocumentFile): StorageStatistics {
        val traversal = StorageTreeTraversal.scan(
            roots = listOf(StorageTraversalRoot("statistics-root", root.name ?: "Selected storage", root)),
            maxEntries = MAX_ENTRIES,
            maxDepth = Int.MAX_VALUE
        )
        val counts = StorageCategory.values().associateWith { 0L }.toMutableMap()
        val sizes = StorageCategory.values().associateWith { 0L }.toMutableMap()
        var bytes = 0L
        traversal.files.forEach { entry ->
            val document = entry.document
            val size = runCatching { document.length().coerceAtLeast(0L) }.getOrDefault(0L)
            bytes += size
            val category = classifyFile(document.name.orEmpty(), document.type.orEmpty())
            counts[category] = (counts[category] ?: 0L) + 1
            sizes[category] = (sizes[category] ?: 0L) + size
        }
        return StorageStatistics(
            scannedFiles = traversal.files.size.toLong(),
            scannedFolders = (traversal.scannedFolders - 1).coerceAtLeast(0).toLong(),
            scannedBytes = bytes,
            categories = StorageCategory.values().map { CategoryStorageStats(it, counts[it] ?: 0L, sizes[it] ?: 0L) },
            inaccessibleFolders = traversal.inaccessibleFolders.toLong(),
            truncated = traversal.isPartial,
            partialReasons = traversal.partialReasons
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
