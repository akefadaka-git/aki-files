package com.akitech.akifiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.akitech.akifiles.storage.GlobalFileDiscovery
import com.akitech.akifiles.storage.StorageLocation
import com.akitech.akifiles.storage.StorageStatistics
import com.akitech.akifiles.storage.StorageStatisticsScanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AnalysisWorkspacePage(
    contentPadding: PaddingValues,
    locations: List<StorageLocation>,
    currentFolder: DocumentFile?,
    onOpenFile: (DocumentFile) -> Unit,
    onOpenStorage: () -> Unit
) {
    var scope by remember { mutableStateOf("DEVICE") }
    var refreshKey by remember { mutableIntStateOf(0) }
    var wholeDevice by remember { mutableStateOf<com.akitech.akifiles.storage.GlobalDiscoveryResult?>(null) }
    var folderStats by remember { mutableStateOf<StorageStatistics?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFile by remember { mutableStateOf<DocumentFile?>(null) }

    LaunchedEffect(scope, refreshKey, locations, currentFolder?.uri) {
        error = null
        when (scope) {
            "ALL_STORAGE" -> {
                loading = true
                val result = withContext(Dispatchers.IO) { runCatching { GlobalFileDiscovery.scan(locations) } }
                result.onSuccess { wholeDevice = it }.onFailure { error = it.message ?: "The device storage scan failed." }
                loading = false
            }
            "FOLDER" -> {
                val folder = currentFolder
                if (folder == null || !folder.isDirectory) {
                    folderStats = null
                    error = "Open a storage folder first, then return to Analysis."
                } else {
                    loading = true
                    val result = withContext(Dispatchers.IO) { runCatching { StorageStatisticsScanner.scan(folder) } }
                    result.onSuccess { folderStats = it }.onFailure { error = it.message ?: "The folder scan failed." }
                    loading = false
                }
            }
        }
        if (scope != "FILE") selectedFile = null
    }

    Column(
        Modifier.fillMaxSize().padding(contentPadding).verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("ANALYSIS WORKSPACE", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text("Choose what to analyze", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Device health, all accessible storage, the currently open folder, or an individual file. Each scope is reported separately.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("DEVICE" to "Device", "ALL_STORAGE" to "All storage").forEach { (key, label) ->
                if (scope == key) Button(onClick = { scope = key }, modifier = Modifier.weight(1f)) { Text(label) }
                else OutlinedButton(onClick = { scope = key }, modifier = Modifier.weight(1f)) { Text(label) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (scope == "FOLDER") Button(onClick = { scope = "FOLDER" }, modifier = Modifier.weight(1f)) { Text("Folder ✓") }
            else OutlinedButton(onClick = { scope = "FOLDER" }, modifier = Modifier.weight(1f)) { Text("Current folder") }
            if (scope == "FILE") Button(onClick = { scope = "FILE" }, modifier = Modifier.weight(1f)) { Text("File ✓") }
            else OutlinedButton(onClick = { scope = "FILE" }, modifier = Modifier.weight(1f)) { Text("Specific file") }
        }
        when (scope) {
            "DEVICE" -> DeviceIntelligencePage(PaddingValues(0.dp), enableInternalScroll = false)
            "ALL_STORAGE" -> {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { AnalysisNotice("Device storage analysis unavailable", it) }
                wholeDevice?.let { result ->
                    val files = result.files
                    val totalBytes = files.sumOf { it.sizeBytes }
                    AnalysisMetrics(files.size.toLong(), result.scannedFolders.toLong(), totalBytes)
                    Text("ALL ACCESSIBLE STORAGE", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text("Scanned " + files.size + " files across " + result.scannedFolders +
                        " folders. This is a storage scan, not total physical disk capacity.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val byType = files.groupBy { it.category.label }.mapValues { (_, rows) -> rows.sumOf { it.sizeBytes } }
                        .toList().sortedByDescending { it.second }.take(12)
                    byType.forEach { (label, bytes) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                Text(formatIntelligenceBytes(bytes), style = MaterialTheme.typography.labelMedium)
                            }
                            LinearProgressIndicator(
                                progress = { if (totalBytes > 0L) (bytes.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f) else 0f },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text("LARGEST FILES", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    files.sortedByDescending { it.sizeBytes }.take(12).forEach { item ->
                        AnalysisFileRow(item.document, item.locationName, item.sizeBytes, onOpenFile)
                    }
                    if (result.partialReasons.isNotEmpty()) AnalysisNotice("Partial coverage",
                        result.partialReasons.joinToString("\n"))
                    if (result.truncated) Text("Some locations or entries were unavailable; totals are partial.",
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
            }
            "FOLDER" -> {
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
                error?.let { AnalysisNotice("Folder analysis unavailable", it) }
                folderStats?.let { stats ->
                    Text("FOLDER · " + (currentFolder?.name ?: "Selected folder"), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    AnalysisMetrics(stats.scannedFiles, stats.scannedFolders, stats.scannedBytes)
                    stats.categories.sortedByDescending { it.bytes }.forEach { category ->
                        Row {
                            Text(category.category.label, modifier = Modifier.weight(1f))
                            Text(category.fileCount.toString() + " · " + formatIntelligenceBytes(category.bytes),
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text("LARGEST FILES", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    stats.files.sortedByDescending { it.sizeBytes }.take(12).forEach { item ->
                        AnalysisFileRow(item.document, currentFolder?.name ?: "Folder", item.sizeBytes, onOpenFile)
                    }
                    if (stats.partialReasons.isNotEmpty()) AnalysisNotice("Partial folder scan", stats.partialReasons.joinToString("\n"))
                }
                OutlinedButton(onClick = onOpenStorage, modifier = Modifier.fillMaxWidth()) { Text("Choose another folder in Storage") }
            }
            "FILE" -> {
                Text("Choose a file from the current folder: " + (currentFolder?.name ?: "no folder open"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val candidates = folderStats?.files?.map { it.document }
                    ?: currentFolder?.listFiles()?.filter { !it.isDirectory }.orEmpty()
                if (candidates.isEmpty()) {
                    AnalysisNotice("No files available", "Open a folder in Storage to select a file for detailed analysis.")
                } else {
                    candidates.take(250).forEach { file ->
                        Text(file.name ?: "Unnamed file", modifier = Modifier.fillMaxWidth()
                            .clickable { selectedFile = file }.padding(vertical = 8.dp),
                            fontWeight = if (selectedFile?.uri == file.uri) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedFile?.uri == file.uri) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                    }
                }
                selectedFile?.let { file ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("FILE DETAILS", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            Text(file.name ?: "Unnamed file", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold)
                            AnalysisDetail("Type", file.type ?: "Not provided")
                            AnalysisDetail("Size", formatIntelligenceBytes(runCatching { file.length() }.getOrDefault(0L)))
                            AnalysisDetail("Modified", runCatching { file.lastModified() }.getOrDefault(0L).takeIf { it > 0L }
                                ?.let { DateFormat.getDateTimeInstance().format(Date(it)) } ?: "Unknown")
                            AnalysisDetail("Readable", runCatching { file.canRead() }.getOrDefault(false).toString())
                            AnalysisDetail("Writable", runCatching { file.canWrite() }.getOrDefault(false).toString())
                            Button(onClick = { onOpenFile(file) }, modifier = Modifier.fillMaxWidth()) { Text("Open file") }
                        }
                    }
                }
            }
        }
        if (scope != "DEVICE") {
            OutlinedButton(onClick = { refreshKey++ }, modifier = Modifier.fillMaxWidth()) { Text("Refresh analysis") }
        }
    }
}

@Composable
private fun AnalysisMetrics(files: Long, folders: Long, bytes: Long) {
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        AnalysisMiniMetric("Files", files.toString(), Modifier.weight(1f))
        AnalysisMiniMetric("Folders", folders.toString(), Modifier.weight(1f))
        AnalysisMiniMetric("Known size", formatIntelligenceBytes(bytes), Modifier.weight(1f))
    }
}

@Composable
private fun AnalysisMiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AnalysisFileRow(document: DocumentFile, location: String, size: Long, onOpen: (DocumentFile) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onOpen(document) }.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium)
            Text(location + " · " + (document.type ?: "Unknown type"),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(formatIntelligenceBytes(size), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AnalysisDetail(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AnalysisNotice(title: String, message: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
