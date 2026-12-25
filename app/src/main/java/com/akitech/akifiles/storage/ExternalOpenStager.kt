package com.akitech.akifiles.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies a user-selected document into app-owned cache before handing it to
 * another application. This gives the receiving app a stable, grantable
 * content:// URI independent of the source DocumentsProvider implementation.
 *
 * Call from Dispatchers.IO. Cache entries are retained for 24 hours so a
 * receiving app can open a document after the chooser closes.
 */
internal object ExternalOpenStager {
    internal data class StagedFile(
        val uri: Uri,
        val mimeType: String,
        val displayName: String,
        val file: File
    )

    fun stage(context: Context, document: DocumentFile): StagedFile {
        val sourceUri = document.uri
        val displayName = safeDisplayName(document.name)
        val declaredMime = runCatching { context.contentResolver.getType(sourceUri) }.getOrNull()
            ?: document.type
        val mimeType = FileOpenRouter.resolve(declaredMime, document.name)
            .effectiveMimeType
            ?.takeIf { it.isNotBlank() }
            ?: "*/*"

        val directory = File(context.cacheDir, "external-open")
        if (!directory.exists() && !directory.mkdirs()) {
            throw java.io.IOException("Could not create the external-open cache")
        }

        val cutoff = System.currentTimeMillis() - CACHE_RETENTION_MS
        directory.listFiles().orEmpty()
            .filter { it.isFile && it.lastModified() < cutoff }
            .forEach { it.delete() }

        val stagedFile = File(directory, "${UUID.randomUUID()}-$displayName")
        try {
            val input = when (sourceUri.scheme) {
                "file" -> sourceUri.path?.let { FileInputStream(File(it)) }
                else -> context.contentResolver.openInputStream(sourceUri)
            } ?: throw FileNotFoundException("The selected document could not be read")

            input.use { source ->
                FileOutputStream(stagedFile).use { destination ->
                    source.copyTo(destination, COPY_BUFFER_SIZE)
                    destination.fd.sync()
                }
            }

            val stagedUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                stagedFile
            )
            return StagedFile(stagedUri, mimeType, displayName, stagedFile)
        } catch (error: Exception) {
            stagedFile.delete()
            throw error
        }
    }

    private fun safeDisplayName(name: String?): String {
        val sanitized = name.orEmpty()
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .trim('.')
            .takeLast(MAX_NAME_LENGTH)
        return sanitized.ifBlank { "shared-file" }
    }

    private const val COPY_BUFFER_SIZE = 64 * 1024
    private const val MAX_NAME_LENGTH = 120
    private const val CACHE_RETENTION_MS = 24L * 60L * 60L * 1000L
}
