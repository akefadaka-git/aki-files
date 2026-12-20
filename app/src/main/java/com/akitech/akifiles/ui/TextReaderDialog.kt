package com.akitech.akifiles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.documentfile.provider.DocumentFile
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.rememberCoroutineScope
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

private const val MAX_TEXT_EDIT_BYTES = 1_048_576

@Composable
fun TextReaderDialog(document: DocumentFile, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var original by remember(document.uri) { mutableStateOf<String?>(null) }
    var content by remember(document.uri) { mutableStateOf<String?>(null) }
    var error by remember(document.uri) { mutableStateOf<String?>(null) }
    var saveError by remember(document.uri) { mutableStateOf<String?>(null) }
    var saveNotice by remember(document.uri) { mutableStateOf<String?>(null) }
    var editing by remember(document.uri) { mutableStateOf(false) }
    var saving by remember(document.uri) { mutableStateOf(false) }
    var truncated by remember(document.uri) { mutableStateOf(false) }
    val dirty = content != null && content != original

    LaunchedEffect(document.uri) {
        original = null
        content = null
        error = null
        truncated = false
        try {
            val result = withContext(Dispatchers.IO) {
                val stream = context.contentResolver.openInputStream(document.uri)
                    ?: throw IOException("The selected provider could not open this text file.")
                stream.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var wasTruncated = false
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        val remaining = MAX_TEXT_EDIT_BYTES + 1 - output.size()
                        if (remaining <= 0) { wasTruncated = true; break }
                        output.write(buffer, 0, minOf(count, remaining))
                        if (output.size() > MAX_TEXT_EDIT_BYTES) { wasTruncated = true; break }
                    }
                    val raw = output.toByteArray()
                    val bytes = if (raw.size > MAX_TEXT_EDIT_BYTES) raw.copyOf(MAX_TEXT_EDIT_BYTES) else raw
                    TextPreview(decodeText(bytes), wasTruncated)
                }
            }
            original = result.text
            content = result.text
            truncated = result.truncated
        } catch (exception: Exception) {
            error = exception.message ?: "This file could not be displayed as text."
        }
    }

    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(document.name ?: "Text editor", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (editing) {
                        TextButton(onClick = {
                            content = original
                            editing = false
                            saveError = null
                            saveNotice = null
                        }, enabled = !saving) { Text("Discard") }
                    } else if (!truncated && content != null) {
                        TextButton(onClick = { editing = true; saveError = null }) { Text("Edit") }
                    }
                    TextButton(onClick = onDismiss, enabled = !saving) { Text("Close") }
                }
                Text(
                    when {
                        truncated -> "Read-only preview • Files over 1 MiB cannot be edited in this editor"
                        editing -> "Editing local file • Changes are saved only when you tap Save"
                        else -> "Read-only preview • Original file remains unchanged"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when {
                    content == null && error == null -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    editing -> OutlinedTextField(
                        value = content.orEmpty(),
                        onValueChange = { content = it; saveError = null },
                        modifier = Modifier.fillMaxSize().weight(1f),
                        label = { Text("Text content") },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                    )
                    else -> SelectionContainer {
                        Text(content.orEmpty(), modifier = Modifier.fillMaxSize().weight(1f).verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
                    }
                }
                saveError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                saveNotice?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
                if (editing) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                        TextButton(onClick = {
                            saving = true
                            saveError = null
                            val updated = content.orEmpty()
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bytes = updated.toByteArray(StandardCharsets.UTF_8)
                                        require(bytes.size <= MAX_TEXT_EDIT_BYTES) { "Edited text exceeds the 1 MiB safety limit." }
                                        replaceTextDocumentSafely(context, document, bytes)
                                    }
                                }
                                result.onSuccess { backupRetained ->
                                    original = updated
                                    editing = false
                                    saveNotice = if (backupRetained) "Saved. The original backup is retained beside this file because the provider could not remove it." else "Saved successfully."
                                }.onFailure {
                                    saveError = it.message ?: "The file could not be saved."
                                }
                                saving = false
                            }
                        }, enabled = dirty && !saving) {
                            if (saving) CircularProgressIndicator() else Text("Save changes")
                        }
                    }
                }
            }
        }
    }
}

private data class TextPreview(val text: String, val truncated: Boolean)

private fun decodeText(bytes: ByteArray): String {
    val (charset, offset) = when {
        bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte() -> StandardCharsets.UTF_8 to 3
        bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() -> StandardCharsets.UTF_16LE to 2
        bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte() -> StandardCharsets.UTF_16BE to 2
        else -> StandardCharsets.UTF_8 to 0
    }
    if (offset == 0 && bytes.any { it == 0.toByte() }) throw IOException("This appears to be a binary file, not readable text.")
    return try {
        charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, offset, bytes.size - offset)).toString()
    } catch (exception: Exception) {
        throw IOException("The text encoding is not supported. UTF-8 and UTF-16 are supported.", exception)
    }
}


/**
 * Replace a SAF text document without truncating the original before the new
 * content has been written and verified. Providers that cannot rename safely
 * are rejected rather than falling back to a destructive in-place overwrite.
 *
 * @return true when the verified backup could not be removed after replacement.
 */
private fun replaceTextDocumentSafely(
    context: android.content.Context,
    document: DocumentFile,
    bytes: ByteArray
): Boolean {
    val parent = document.parentFile
        ?: throw IOException("This storage provider does not expose a parent folder; the original file was not changed.")
    val originalName = document.name
        ?: throw IOException("This file has no stable name; the original file was not changed.")
    val mimeType = document.type ?: "text/plain"
    val token = UUID.randomUUID().toString().take(12)
    val tempName = ".$originalName.aki-tmp-$token"
    val backupName = ".$originalName.aki-backup-$token"
    val temporary = parent.createFile(mimeType, tempName)
        ?: throw IOException("The storage provider could not create a safe temporary file.")
    var originalRenamed = false
    var replacementInstalled = false
    try {
        val output = context.contentResolver.openOutputStream(temporary.uri, "wt")
            ?: throw IOException("The storage provider could not write the temporary file.")
        output.use { it.write(bytes); it.flush() }

        val verified = context.contentResolver.openInputStream(temporary.uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val count = input.read(chunk)
                if (count < 0) break
                if (buffer.size() + count > MAX_TEXT_EDIT_BYTES) {
                    throw IOException("The temporary file exceeded the editor safety limit.")
                }
                buffer.write(chunk, 0, count)
            }
            buffer.toByteArray()
        } ?: throw IOException("The storage provider could not verify the saved temporary file.")
        if (!verified.contentEquals(bytes)) {
            throw IOException("The temporary file did not match the edited content; the original was not changed.")
        }

        if (!document.renameTo(backupName)) {
            throw IOException("This storage provider does not support safe file replacement. The original was not changed.")
        }
        originalRenamed = true
        if (!temporary.renameTo(originalName)) {
            val backup = parent.findFile(backupName)
            if (backup == null || !backup.renameTo(originalName)) {
                throw IOException("Replacement failed. Your original is preserved as $backupName; do not delete it.")
            }
            originalRenamed = false
            throw IOException("Replacement failed; the original file has been restored.")
        }
        originalRenamed = false
        replacementInstalled = true
        val backup = parent.findFile(backupName)
        val backupRetained = backup != null && !backup.delete()
        return backupRetained
    } catch (exception: Exception) {
        if (originalRenamed) {
            val backup = parent.findFile(backupName)
            if (backup != null && backup.renameTo(originalName)) {
                originalRenamed = false
            } else {
                throw IOException("Save failed. Your original is preserved as $backupName; do not delete it.", exception)
            }
        }
        throw exception
    } finally {
        if (!replacementInstalled) temporary.delete()
    }
}
