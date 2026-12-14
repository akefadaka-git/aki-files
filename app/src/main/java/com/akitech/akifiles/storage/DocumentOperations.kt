package com.akitech.akifiles.storage

import android.content.Context
import android.os.Build
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * SAF-backed operations. Provider support varies; every operation reports failure
 * rather than pretending that a provider accepted a change.
 *
 * Copies are streamed with bounded memory and verified by byte count and SHA-256
 * read-back before they are reported as successful. A move never deletes its
 * source until the destination has passed that verification.
 */
object DocumentOperations {
    private data class StreamFingerprint(
        val byteCount: Long,
        val sha256: ByteArray
    )

    suspend fun copy(
        context: Context,
        source: DocumentFile,
        destination: DocumentFile
    ): Result<DocumentFile> = withContext(Dispatchers.IO) {
        runCatching { copyInternal(context, source, destination) }
    }

    suspend fun move(
        context: Context,
        source: DocumentFile,
        destination: DocumentFile
    ): Result<DocumentFile> = withContext(Dispatchers.IO) {
        runCatching {
            val copied = copyInternal(context, source, destination)
            if (!source.delete()) {
                deleteBestEffort(copied)
                throw IOException("The destination was verified, but the source provider refused deletion. The original was retained.")
            }
            copied
        }
    }

    suspend fun rename(source: DocumentFile, newName: String): Result<DocumentFile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val name = newName.trim()
                require(name.isNotEmpty()) { "Enter a file name." }
                require(name != "." && name != ".." && name.indexOf('/') < 0 && name.indexOf(92.toChar()) < 0) {
                    "The name cannot contain a path separator."
                }

                if (source.uri.scheme == "file") {
                    val current = source.uri.path?.let(::File)
                        ?: throw IOException("The source file path is unavailable.")
                    val parent = current.parentFile
                        ?: throw IOException("This file does not have an accessible parent folder.")
                    if (parent.listFiles().orEmpty().any {
                            it != current && it.name.equals(name, ignoreCase = true)
                        }) {
                        throw IOException("An item with that name already exists.")
                    }
                    val target = File(parent, name)
                    if (!current.renameTo(target)) {
                        throw IOException("The filesystem refused to rename this item.")
                    }
                    DocumentFile.fromFile(target)
                } else {
                    val parent = source.parentFile
                        ?: throw IOException("This provider does not expose the parent folder.")
                    if (parent.listFiles().any { it.uri != source.uri && it.name.equals(name, ignoreCase = true) }) {
                        throw IOException("An item with that name already exists.")
                    }
                    if (!source.renameTo(name)) {
                        throw IOException("The selected storage provider refused to rename this item.")
                    }
                    parent.findFile(name) ?: source
                }
            }
        }

    suspend fun delete(source: DocumentFile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!source.delete()) throw IOException("The selected storage provider refused to delete this item.")
        }
    }

    private fun copyInternal(
        context: Context,
        source: DocumentFile,
        destination: DocumentFile
    ): DocumentFile {
        require(source.exists()) { "The source item is no longer available." }
        require(destination.exists() && destination.isDirectory) { "Choose an available destination folder." }
        require(source.uri != destination.uri) { "An item cannot be copied into itself." }

        if (source.isDirectory) {
            val destinationIsChild = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    DocumentsContract.isChildDocument(context.contentResolver, source.uri, destination.uri)
                } catch (error: Exception) {
                    throw IOException("This storage provider cannot safely verify a folder destination.", error)
                }
            } else {
                throw IOException("Copying folders requires Android 10 or later so AKI FILES can safely prevent recursive copies. Individual files remain supported.")
            }
            require(!destinationIsChild) { "A folder cannot be copied into itself or one of its subfolders." }
            val target = destination.createDirectory(uniqueName(destination, source.name ?: "Folder"))
                ?: throw IOException("The storage provider could not create the destination folder.")
            try {
                source.listFiles().forEach { child -> copyInternal(context, child, target) }
                return target
            } catch (error: Exception) {
                deleteBestEffort(target)
                throw error
            }
        }

        val requestedName = uniqueName(destination, source.name ?: "File")
        val created = destination.createFile(
            source.type ?: "application/octet-stream",
            requestedName
        ) ?: throw IOException("The storage provider could not create the destination file.")
        val target = if (created.name == requestedName) {
            created
        } else {
            if (!created.renameTo(requestedName)) {
                deleteBestEffort(created)
                throw IOException("The storage provider changed the requested file name and refused to restore the original name.")
            }
            destination.findFile(requestedName) ?: created
        }

        try {
            val input = openInputStream(context, source.uri)
                ?: throw IOException("The source provider did not open the file for reading.")
            val sourceFingerprint = input.use { sourceStream ->
                val output = openOutputStream(context, target.uri)
                    ?: throw IOException("The destination provider did not open the file for writing.")
                output.use { destinationStream ->
                    copyAndFingerprint(sourceStream, destinationStream)
                }
            }

            val verificationStream = openInputStream(context, target.uri)
                ?: throw IOException("The destination provider did not allow the copied file to be verified.")
            val destinationFingerprint = verificationStream.use(::fingerprint)

            if (sourceFingerprint.byteCount != destinationFingerprint.byteCount ||
                !MessageDigest.isEqual(sourceFingerprint.sha256, destinationFingerprint.sha256)
            ) {
                throw IOException("The copied file failed integrity verification. The original was not changed.")
            }
            return target
        } catch (error: Exception) {
            deleteBestEffort(target)
            throw error
        }
    }

    private fun copyAndFingerprint(input: InputStream, output: OutputStream): StreamFingerprint {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var byteCount = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            output.write(buffer, 0, read)
            digest.update(buffer, 0, read)
            byteCount += read
        }
        output.flush()
        return StreamFingerprint(byteCount, digest.digest())
    }

    private fun fingerprint(input: InputStream): StreamFingerprint {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var byteCount = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            digest.update(buffer, 0, read)
            byteCount += read
        }
        return StreamFingerprint(byteCount, digest.digest())
    }

    private fun deleteBestEffort(document: DocumentFile) {
        if (document.isDirectory) {
            runCatching { document.listFiles().forEach(::deleteBestEffort) }
        }
        runCatching { document.delete() }
    }

    private fun openInputStream(context: Context, uri: android.net.Uri): InputStream? =
        if (uri.scheme == "file") uri.path?.let(::FileInputStream)
        else context.contentResolver.openInputStream(uri)

    private fun openOutputStream(context: Context, uri: android.net.Uri): OutputStream? =
        if (uri.scheme == "file") uri.path?.let(::FileOutputStream)
        else context.contentResolver.openOutputStream(uri, "w")

    private fun uniqueName(folder: DocumentFile, requestedName: String): String {
        val existing = folder.listFiles().mapNotNull { it.name }.toSet()
        if (requestedName !in existing) return requestedName

        val dot = requestedName.lastIndexOf('.')
        val stem = if (dot > 0) requestedName.substring(0, dot) else requestedName
        val extension = if (dot > 0) requestedName.substring(dot) else ""
        var index = 1
        while ("$stem ($index)$extension" in existing) index++
        return "$stem ($index)$extension"
    }
}
