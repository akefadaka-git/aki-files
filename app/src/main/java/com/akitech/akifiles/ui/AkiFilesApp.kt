package com.akitech.akifiles.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.fragment.app.FragmentActivity
import androidx.media3.common.util.UnstableApi
import com.akitech.akifiles.AppIdentity
import com.akitech.akifiles.vault.VaultBiometricAuthenticator
import com.akitech.akifiles.vault.VaultKeyStore
import com.akitech.akifiles.vault.VaultSession
import com.akitech.akifiles.vault.VaultStorage
import com.akitech.akifiles.storage.BuiltInViewer
import com.akitech.akifiles.storage.DocumentOperations
import com.akitech.akifiles.storage.FileOpenRouter
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@UnstableApi
@Composable
fun AkiFilesApp() {
    val context = LocalContext.current
    val persistedTree = remember {
        context.contentResolver.persistedUriPermissions
            .firstOrNull { it.isReadPermission }
            ?.uri
    }
    var rootUri by remember { mutableStateOf<Uri?>(persistedTree) }
    var rootDocument by remember { mutableStateOf<DocumentFile?>(null) }
    var currentDocument by remember { mutableStateOf<DocumentFile?>(null) }
    var parents by remember { mutableStateOf(emptyList<DocumentFile>()) }
    var searchQuery by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val entries = remember { mutableStateListOf<DocumentFile>() }
    val selectedUris = remember { mutableStateListOf<Uri>() }
    val scope = rememberCoroutineScope()
    var pendingMove by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DocumentFile?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var textViewerDocument by remember { mutableStateOf<DocumentFile?>(null) }
    var pdfViewerDocument by remember { mutableStateOf<DocumentFile?>(null) }
    var mediaPlayerDocument by remember { mutableStateOf<DocumentFile?>(null) }
    var mediaPlayerIsVideo by remember { mutableStateOf(false) }
    var galleryDocuments by remember { mutableStateOf(emptyList<DocumentFile>()) }
    var galleryStartIndex by remember { mutableIntStateOf(0) }
    val vaultUnlocked = VaultSession.unlocked
    var vaultUnlockCounter by remember { mutableIntStateOf(0) }
    var vaultAuthError by remember { mutableStateOf<String?>(null) }
    var legacyMigrationAvailable by remember { mutableStateOf(false) }
    var showLegacyMigrationConfirmation by remember { mutableStateOf(false) }
    var migrationBusy by remember { mutableStateOf(false) }
    var migrationMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(vaultUnlockCounter) {
        if (vaultUnlockCounter > 0) {
            VaultSession.unlock()
            delay(VaultKeyStore.AUTHENTICATION_WINDOW_SECONDS * 1000L)
            VaultSession.lock()
        }
    }

    LaunchedEffect(vaultUnlocked) {
        legacyMigrationAvailable = if (vaultUnlocked) {
            withContext(Dispatchers.IO) { VaultStorage(context).hasLegacyItems() }
        } else {
            false
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    errorMessage = "Folder access could not be saved. Please choose the folder again."
                }
            }
            rootUri = uri
            searchQuery = ""
            parents = emptyList()
            errorMessage = null
        }
    }

    val destinationPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val destination = DocumentFile.fromTreeUri(context, uri)
            if (destination == null || !destination.isDirectory) {
                android.widget.Toast.makeText(context, "The selected destination is unavailable.", android.widget.Toast.LENGTH_LONG).show()
            } else {
                scope.launch {
                    var failure: String? = null
                    entries.filter { it.uri in selectedUris }.forEach { source ->
                        val result = if (pendingMove) DocumentOperations.move(context, source, destination)
                        else DocumentOperations.copy(context, source, destination)
                        result.exceptionOrNull()?.let { if (failure == null) failure = it.message }
                    }
                    selectedUris.clear()
                    refreshKey++
                    android.widget.Toast.makeText(context, failure ?: if (pendingMove) "Move completed." else "Copy completed.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LaunchedEffect(rootUri) {
        val uri = rootUri
        rootDocument = uri?.let { DocumentFile.fromTreeUri(context, it) }
        currentDocument = rootDocument
        parents = emptyList()
        refreshKey++
    }

    LaunchedEffect(currentDocument?.uri, refreshKey) {
        val folder = currentDocument
        if (folder != null) {
            loading = true
            errorMessage = null
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    folder.listFiles().sortedWith(
                        compareBy<DocumentFile> { !it.isDirectory }
                            .thenBy { it.name.orEmpty().lowercase(Locale.ROOT) }
                    )
                }
            }
            entries.clear()
            result.onSuccess { entries.addAll(it) }
                .onFailure { errorMessage = "Unable to read this folder. Check that access is still available." }
            loading = false
        } else {
            entries.clear()
        }
    }

    val selectedEntries = entries.filter { it.uri in selectedUris }
    val visibleEntries = entries.filter {
        it.name.orEmpty().contains(searchQuery, ignoreCase = true)
    }

    if (showLegacyMigrationConfirmation) {
        AlertDialog(
            onDismissRequest = { if (!migrationBusy) showLegacyMigrationConfirmation = false },
            title = { Text("Migrate existing vault items?") },
            text = {
                Text("AKI FILES will authenticate each legacy encrypted item, re-encrypt it with the current authentication-bound key, verify the replacement, and preserve the original if migration is interrupted.")
            },
            confirmButton = {
                TextButton(
                    enabled = !migrationBusy,
                    onClick = {
                        showLegacyMigrationConfirmation = false
                        migrationBusy = true
                        scope.launch {
                            val result = VaultStorage(context).migrateLegacyItems()
                            result.onSuccess { report ->
                                legacyMigrationAvailable = VaultStorage(context).hasLegacyItems()
                                migrationMessage = "Migration complete: ${report.migrated} item(s) migrated; ${report.remaining} remaining."
                            }.onFailure { error ->
                                migrationMessage = error.message ?: "Migration failed. Original encrypted items were preserved."
                            }
                            migrationBusy = false
                        }
                    }
                ) { Text(if (migrationBusy) "Migrating…" else "Migrate securely") }
            },
            dismissButton = {
                TextButton(enabled = !migrationBusy, onClick = { showLegacyMigrationConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete selected items?") },
            text = { Text("The selected storage provider will be asked to delete ${selectedEntries.size} item(s). This action may not be undoable.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirmation = false
                    scope.launch {
                        var failure: String? = null
                        selectedEntries.forEach { item ->
                            DocumentOperations.delete(item).exceptionOrNull()?.let { if (failure == null) failure = it.message }
                        }
                        selectedUris.clear()
                        refreshKey++
                        android.widget.Toast.makeText(context, failure ?: "Delete completed.", android.widget.Toast.LENGTH_LONG).show()
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") } }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename item") },
            text = {
                OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, singleLine = true, label = { Text("New name") })
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        val result = DocumentOperations.rename(target, renameValue)
                        android.widget.Toast.makeText(context, result.exceptionOrNull()?.message ?: "Rename completed.", android.widget.Toast.LENGTH_LONG).show()
                        renameTarget = null
                        selectedUris.clear()
                        refreshKey++
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppIdentity.NAME,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppIdentity.TAGLINE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { folderPicker.launch(rootUri) }) {
                    Text(if (rootUri == null) "Choose folder" else "Change folder")
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Your files, your control", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Browse a folder you choose. AKI FILES does not request broad storage access.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("⌁", style = MaterialTheme.typography.headlineLarge)
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Secure vault", fontWeight = FontWeight.SemiBold)
                            Text(
                                if (vaultUnlocked) "Authenticated for a short session"
                                else "Encrypted storage protected by your device authentication",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                val host = context as? FragmentActivity
                                if (host == null) {
                                    vaultAuthError = "Secure authentication is unavailable in this screen."
                                } else {
                                    vaultAuthError = null
                                    VaultBiometricAuthenticator(host).authenticate { result ->
                                        result.onSuccess { vaultUnlockCounter++ }
                                            .onFailure { vaultAuthError = it.message ?: "Authentication was not completed." }
                                    }
                                }
                            }
                        ) {
                            Text(if (vaultUnlocked) "Unlock again" else "Unlock")
                        }
                    }
                    if (vaultUnlocked && legacyMigrationAvailable) {
                        TextButton(onClick = { showLegacyMigrationConfirmation = true }) {
                            Text("Migrate existing vault items")
                        }
                    }
                    if (migrationBusy) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            Text(" Securing existing vault items…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    migrationMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    vaultAuthError?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (rootUri != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentDocument?.name ?: "Selected folder",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (parents.isNotEmpty()) {
                        TextButton(onClick = {
                            currentDocument = parents.last()
                            parents = parents.dropLast(1)
                            searchQuery = ""
                        }) { Text("Up") }
                    }
                    TextButton(onClick = { refreshKey++ }) { Text("Refresh") }
                    TextButton(onClick = {
                        galleryDocuments = entries.filter { item ->
                            !item.isDirectory && FileOpenRouter.resolve(item.type, item.name).viewer == BuiltInViewer.IMAGE
                        }
                        galleryStartIndex = 0
                    }, enabled = entries.any { item -> !item.isDirectory && FileOpenRouter.resolve(item.type, item.name).viewer == BuiltInViewer.IMAGE }) { Text("Gallery") }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search this folder") }
                )
                if (selectedEntries.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${selectedEntries.size} selected", style = MaterialTheme.typography.labelSmall)
                        TextButton(onClick = { pendingMove = false; destinationPicker.launch(null) }) { Text("Copy") }
                        TextButton(onClick = { pendingMove = true; destinationPicker.launch(null) }) { Text("Move") }
                        TextButton(onClick = { renameTarget = selectedEntries.singleOrNull(); renameValue = renameTarget?.name.orEmpty() }, enabled = selectedEntries.size == 1) { Text("Rename") }
                        TextButton(onClick = { showDeleteConfirmation = true }) { Text("Delete") }
                        TextButton(onClick = { selectedUris.clear() }) { Text("Clear") }
                    }
                }
                when {
                    loading -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalArrangement = Arrangement.Center
                        ) { CircularProgressIndicator(modifier = Modifier.size(28.dp)) }
                    }
                    errorMessage != null -> EmptyState(
                        title = "Folder unavailable",
                        message = errorMessage.orEmpty(),
                        action = "Choose folder again",
                        onAction = { folderPicker.launch(rootUri) }
                    )
                    visibleEntries.isEmpty() -> EmptyState(
                        title = if (searchQuery.isBlank()) "This folder is empty" else "No matching files",
                        message = if (searchQuery.isBlank()) {
                            "Files and folders you can access will appear here."
                        } else {
                            "Try another name or clear your search."
                        },
                        action = if (searchQuery.isBlank()) null else "Clear search",
                        onAction = { searchQuery = "" }
                    )
                    else -> LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(visibleEntries, key = { it.uri.toString() }) { document ->
                            FileEntry(
                                document = document,
                                selected = document.uri in selectedUris,
                                onLongClick = { if (document.uri !in selectedUris) selectedUris.add(document.uri) },
                                onClick = {
                                    if (selectedUris.isNotEmpty()) {
                                        if (document.uri in selectedUris) selectedUris.remove(document.uri) else selectedUris.add(document.uri)
                                    } else if (document.isDirectory) {
                                        currentDocument?.let { parents = parents + it }
                                        currentDocument = document
                                        searchQuery = ""
                                    } else {
                                        val route = FileOpenRouter.resolve(document.type, document.name)
                                        when (route.viewer) {
                                            BuiltInViewer.TEXT -> textViewerDocument = document
                                            BuiltInViewer.PDF -> pdfViewerDocument = document
                                            BuiltInViewer.AUDIO -> { mediaPlayerDocument = document; mediaPlayerIsVideo = false }
                                            BuiltInViewer.VIDEO -> { mediaPlayerDocument = document; mediaPlayerIsVideo = true }
                                            BuiltInViewer.IMAGE -> {
                                                val images = entries.filter { item ->
                                                    !item.isDirectory && FileOpenRouter.resolve(item.type, item.name).viewer == BuiltInViewer.IMAGE
                                                }
                                                galleryDocuments = images
                                                galleryStartIndex = images.indexOfFirst { it.uri == document.uri }.let { if (it < 0) 0 else it }
                                            }
                                            else -> openDocument(context, document)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
                EmptyState(
                    title = "Start with a folder",
                    message = "Choose a folder to browse its files. Android will ask you to grant access, and you can change that choice at any time.",
                    action = "Choose a folder",
                    onAction = { folderPicker.launch(null) }
                )
                Spacer(modifier = Modifier.weight(1f))
            }

            Text(
                text = "Private by default • Folder access is granted by you",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    textViewerDocument?.let { document ->
        TextReaderDialog(document = document, onDismiss = { textViewerDocument = null })
    }
    pdfViewerDocument?.let { document ->
        PdfReaderDialog(document = document, onDismiss = { pdfViewerDocument = null })
    }
    mediaPlayerDocument?.let { document ->
        MediaPlayerDialog(document = document, isVideo = mediaPlayerIsVideo, onDismiss = { mediaPlayerDocument = null })
    }
    if (galleryDocuments.isNotEmpty()) {
        ImageViewerDialog(images = galleryDocuments, startIndex = galleryStartIndex, onDismiss = { galleryDocuments = emptyList() })
    }
}

@Composable
private fun FileEntry(document: DocumentFile, selected: Boolean, onLongClick: () -> Unit, onClick: () -> Unit) {
    val name = document.name ?: "Unnamed item"
    val details = if (document.isDirectory) {
        "Folder"
    } else {
        listOfNotNull(
            document.type?.substringAfter('/')?.uppercase(Locale.ROOT),
            formatSize(document.length())
        ).joinToString(" • ").ifBlank { "File" }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (document.isDirectory) "📁" else "📄",
                modifier = Modifier.padding(end = 12.dp),
                style = MaterialTheme.typography.titleLarge
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (document.isDirectory) "›" else "↗",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    message: String,
    action: String?,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("📂", style = MaterialTheme.typography.displaySmall)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}

private fun openDocument(context: android.content.Context, document: DocumentFile) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(document.uri, document.type ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(
            context,
            "No installed app can open this file type.",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    } catch (_: SecurityException) {
        android.widget.Toast.makeText(
            context,
            "Android could not grant access to this file.",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.ROOT, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
