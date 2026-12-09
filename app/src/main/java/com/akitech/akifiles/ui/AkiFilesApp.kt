package com.akitech.akifiles.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.akitech.akifiles.AppIdentity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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

    val visibleEntries = entries.filter {
        it.name.orEmpty().contains(searchQuery, ignoreCase = true)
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
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search this folder") }
                )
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
                                onClick = {
                                    if (document.isDirectory) {
                                        currentDocument?.let { parents = parents + it }
                                        currentDocument = document
                                        searchQuery = ""
                                    } else {
                                        openDocument(context, document)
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
}

@Composable
private fun FileEntry(document: DocumentFile, onClick: () -> Unit) {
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
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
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
