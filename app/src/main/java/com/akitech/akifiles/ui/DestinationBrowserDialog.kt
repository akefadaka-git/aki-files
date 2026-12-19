package com.akitech.akifiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.akitech.akifiles.storage.StorageLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-app destination navigator for Copy and Move.
 * Selects a destination only; the caller executes DocumentOperations, preserving
 * SHA-256 read-back verification and the move-after-verified-copy invariant.
 */
@Composable
internal fun DestinationBrowserDialog(
    locations: List<StorageLocation>,
    initialLocationId: String?,
    operationLabel: String,
    selectedCount: Int,
    onDismiss: () -> Unit,
    onConfirm: (DocumentFile) -> Unit
) {
    val availableLocations = remember(locations) {
        locations.filter { it.mounted && !it.needsUserGrant && it.root?.isDirectory == true }
    }
    var locationMenuOpen by remember { mutableStateOf(false) }
    var locationId by remember(initialLocationId, availableLocations) {
        mutableStateOf(
            availableLocations.firstOrNull { it.id == initialLocationId }?.id
                ?: availableLocations.firstOrNull()?.id.orEmpty()
        )
    }
    val activeLocation = availableLocations.firstOrNull { it.id == locationId }
    var currentFolder by remember(locationId) { mutableStateOf(activeLocation?.root) }
    var parents by remember(locationId) { mutableStateOf(emptyList<DocumentFile>()) }
    var childFolders by remember { mutableStateOf(emptyList<DocumentFile>()) }
    var loading by remember { mutableStateOf(false) }
    var readError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentFolder?.uri) {
        val folder = currentFolder
        if (folder == null) {
            childFolders = emptyList()
            return@LaunchedEffect
        }
        loading = true
        readError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { folder.listFiles().filter { it.isDirectory }.sortedBy { it.name.orEmpty().lowercase() } }
        }
        childFolders = result.getOrDefault(emptyList())
        readError = result.exceptionOrNull()?.message
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose " + operationLabel.lowercase() + " destination") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    selectedCount.toString() + " item(s) · Choose a folder inside an accessible storage location.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (availableLocations.isEmpty()) {
                    Text(
                        "No accessible destination is currently available. Grant access to a storage location first.",
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Column {
                        Text("STORAGE LOCATION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { locationMenuOpen = true }) {
                                Text(activeLocation?.name ?: "Choose location", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            DropdownMenu(
                                expanded = locationMenuOpen,
                                onDismissRequest = { locationMenuOpen = false }
                            ) {
                                availableLocations.forEach { item ->
                                    DropdownMenuItem(
                                        text = { Text(item.name) },
                                        onClick = {
                                            locationId = item.id
                                            locationMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            enabled = parents.isNotEmpty(),
                            onClick = {
                                currentFolder = parents.lastOrNull()
                                parents = parents.dropLast(1)
                            }
                        ) { Text("↑ Up") }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            (listOf(activeLocation?.name ?: "Storage") + parents.map { it.name ?: "Folder" } +
                                listOf(currentFolder?.name ?: "Root")).joinToString("  ›  "),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider()
                    when {
                        loading -> Text("Loading folders…", style = MaterialTheme.typography.bodyMedium)
                        readError != null -> Text(
                            "This folder could not be listed. " + readError.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                        childFolders.isEmpty() -> Text(
                            "No subfolders. You can choose this folder as the destination.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        else -> LazyColumn(
                            Modifier.weight(1f, fill = true),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(childFolders, key = { it.uri.toString() }) { folder ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable {
                                            currentFolder?.let { parents = parents + it }
                                            currentFolder = folder
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("▰", color = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        folder.name ?: "Unnamed folder",
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = currentFolder?.isDirectory == true && !loading && availableLocations.isNotEmpty(),
                onClick = { currentFolder?.let(onConfirm) }
            ) { Text(operationLabel + " here") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
