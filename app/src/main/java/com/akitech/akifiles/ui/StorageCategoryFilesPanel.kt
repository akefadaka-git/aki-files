package com.akitech.akifiles.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.akitech.akifiles.storage.StorageCategory
import com.akitech.akifiles.storage.StorageStatisticsFile
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun StorageCategoryFilesPanel(
    locationName: String,
    category: StorageCategory,
    files: List<StorageStatisticsFile>,
    onBack: () -> Unit,
    onOpen: (DocumentFile) -> Unit
) {
    val matching = files.filter { it.category == category }.sortedByDescending { it.sizeBytes }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Analysis") }
            Column(Modifier.weight(1f)) {
                Text(category.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(locationName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(matching.size.toString() + " files · " + formatAnalysisSize(matching.sumOf { it.sizeBytes }) + " total",
            style = MaterialTheme.typography.labelMedium)
        if (matching.isEmpty()) {
            Text("No accessible files were found in this category.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(matching, key = { it.document.uri.toString() }) { item ->
                    Card(Modifier.fillMaxWidth().clickable { onOpen(item.document) }) {
                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Text((item.document.parentFile?.name ?: locationName) + " · " + item.document.uri.toString(),
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(if (item.modifiedAt > 0L) DateFormat.getDateTimeInstance().format(Date(item.modifiedAt)) else "Date unknown",
                                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatAnalysisSize(item.sizeBytes), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

private fun formatAnalysisSize(bytes: Long): String = when {
    bytes < 1024 -> bytes.toString() + " B"
    bytes < 1024 * 1024 -> String.format(Locale.ROOT, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.ROOT, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}
