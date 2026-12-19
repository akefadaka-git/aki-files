package com.akitech.akifiles.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.util.ArrayDeque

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
                val directory = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) volume.directory else null
                if (directory == null || volume.isPrimary) return@forEachIndexed
                val state = runCatching { volume.state }.getOrDefault(Environment.MEDIA_UNKNOWN)
                val mounted = state == Environment.MEDIA_MOUNTED
                val stats = if (mounted) runCatching { StatFs(directory.absolutePath) }.getOrNull() else null
                val root = DocumentFile.fromFile(directory)
                val kind = if (volume.isRemovable) StorageLocationKind.REMOVABLE else StorageLocationKind.USB_OR_EXTERNAL
                val label = runCatching { volume.getDescription(context) }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: directory.name?.takeIf { it.isNotBlank() }
                    ?: "External storage ${index + 1}"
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
                        mounted = document.exists(),
                        totalBytes = null,
                        freeBytes = null,
                        needsUserGrant = !document.canRead(),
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
    val truncated: Boolean
) {
    fun category(category: StorageCategory): CategoryStorageStats =
        categories.firstOrNull { it.category == category } ?: CategoryStorageStats(category, 0, 0)
}

object StorageStatisticsScanner {
    private const val MAX_ENTRIES = 100_000

    fun scan(root: DocumentFile): StorageStatistics {
        val counts = StorageCategory.values().associateWith { 0L }.toMutableMap()
        val sizes = StorageCategory.values().associateWith { 0L }.toMutableMap()
        val queue = ArrayDeque<DocumentFile>()
        val visited = HashSet<String>()
        queue.add(root)
        var files = 0L
        var folders = 0L
        var bytes = 0L
        var inaccessible = 0L
        var truncated = false
        var inspected = 0

        while (queue.isNotEmpty()) {
            if (inspected >= MAX_ENTRIES) { truncated = true; break }
            val directory = queue.removeFirst()
            if (!visited.add(directory.uri.toString())) continue
            val children = runCatching { directory.listFiles().toList() }
            if (children.isFailure) { inaccessible++; continue }
            children.getOrThrow().forEach { item ->
                inspected++
                if (item.isDirectory) {
                    folders++
                    queue.addLast(item)
                } else if (item.isFile) {
                    files++
                    val size = runCatching { item.length().coerceAtLeast(0L) }.getOrDefault(0L)
                    bytes += size
                    val category = classifyFile(item.name.orEmpty(), item.type.orEmpty())
                    counts[category] = (counts[category] ?: 0L) + 1
                    sizes[category] = (sizes[category] ?: 0L) + size
                }
                if (inspected >= MAX_ENTRIES) { truncated = true; return@forEach }
            }
            if (truncated) break
        }
        return StorageStatistics(
            scannedFiles = files,
            scannedFolders = folders,
            scannedBytes = bytes,
            categories = StorageCategory.values().map { CategoryStorageStats(it, counts[it] ?: 0L, sizes[it] ?: 0L) },
            inaccessibleFolders = inaccessible,
            truncated = truncated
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
