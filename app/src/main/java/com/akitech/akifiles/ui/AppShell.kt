package com.akitech.akifiles.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.akitech.akifiles.AppIdentity
import com.akitech.akifiles.storage.StorageLocation
import com.akitech.akifiles.storage.StorageStatistics
import com.akitech.akifiles.storage.StorageCategory
import com.akitech.akifiles.storage.DiscoveredFile
import java.util.Locale
import kotlinx.coroutines.launch

internal fun initialAppDestination(): AppDestination = AppDestination.STORAGE

internal enum class AppDestination(val title: String, val description: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", "Your workspace overview", Icons.Outlined.Dashboard),
    STORAGE("Storage", "Browse files and folders", Icons.Outlined.FolderOpen),
    ANALYSIS("Analysis", "Understand your storage", Icons.Outlined.Analytics),
    VAULT("Vault", "Protected private files", Icons.Outlined.Lock),
    FILE_SHARE("File Share", "Send and receive files", Icons.Outlined.Share),
    SETTINGS("Settings & Configuration", "Control your app experience", Icons.Outlined.Settings),
    HELP("Help", "Guides and support", Icons.Outlined.HelpOutline)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppShell(
    destination: AppDestination,
    onDestinationSelected: (AppDestination) -> Unit,
    storageHeader: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(304.dp)) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Surface(Modifier.size(48.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Text(AppIdentity.NAME, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Private-first file workspace", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                AppDestination.values().forEach { item ->
                    NavigationDrawerItem(
                        label = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        selected = destination == item,
                        icon = { Icon(item.icon, contentDescription = null) },
                        onClick = {
                            onDestinationSelected(item)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text("LOCAL-FIRST  ·  PRIVATE BY DESIGN", Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    ) {
        Scaffold(
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(if (destination == AppDestination.SETTINGS) "Settings" else destination.title,
                                    style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(destination.description, style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Outlined.Menu, contentDescription = "Open navigation")
                            }
                        }
                    )
                    if (destination == AppDestination.STORAGE) storageHeader?.invoke()
                }
            },
            bottomBar = {
                Text("AKI FILES  ·  LOCAL-FIRST", Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        ) { padding -> content(padding) }
    }
}

@Composable
internal fun AppWelcomeScreen(onContinue: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val primary = MaterialTheme.colorScheme.primary
            val secondary = MaterialTheme.colorScheme.secondary
            Canvas(Modifier.size(184.dp)) {
                drawCircle(primary.copy(alpha = 0.10f), radius = size.minDimension * 0.48f)
                drawCircle(primary.copy(alpha = 0.18f), radius = size.minDimension * 0.31f,
                    center = Offset(size.width * 0.38f, size.height * 0.40f))
                drawCircle(secondary.copy(alpha = 0.25f), radius = size.minDimension * 0.15f,
                    center = Offset(size.width * 0.66f, size.height * 0.64f))
            }
            Spacer(Modifier.height(22.dp))
            Text(AppIdentity.NAME, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold)
            Text("Everything you need to manage your files.", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text("Browse folders, find documents and media, organize your storage, and protect private items in your Secure Folder. Choose what to open, move, or share — you stay in control.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Open AKI FILES") }
            Spacer(Modifier.height(14.dp))
            Text("LOCAL-FIRST  ·  PRIVATE BY DESIGN", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AppDashboardPage(
    onNavigate: (AppDestination) -> Unit,
    locations: List<StorageLocation>,
    statistics: StorageStatistics?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onOpenCategory: (StorageCategory) -> Unit,
    onOpenRecentFile: (DiscoveredFile) -> Unit
) {
    val used = locations.sumOf { it.usedBytes ?: 0L }
    val total = locations.sumOf { it.totalBytes ?: 0L }
    val free = locations.sumOf { it.freeBytes ?: 0L }
    val usedPercent = if (total > 0L) (used.toDouble() * 100.0 / total).toFloat().coerceIn(0f, 100f) else 0f
    val categories = statistics?.categories.orEmpty().filter { it.fileCount > 0 }.sortedByDescending { it.bytes }
    val downloads = statistics?.files.orEmpty().filter {
        it.document.parentFile?.name.orEmpty().equals("Download", true) ||
            it.document.parentFile?.name.orEmpty().equals("Downloads", true)
    }
    val recent = statistics?.files.orEmpty().sortedByDescending { it.document.lastModified() }.take(5)
    val destinations = AppDestination.values().filter { it != AppDestination.DASHBOARD }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Your files, at a glance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Storage overview and quick access", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            androidx.compose.material3.IconButton(onClick = onRefresh) {
                Text("↻", style = MaterialTheme.typography.titleLarge)
            }
        }
        Card(shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("▰", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Storage locations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(if (total > 0L) "${dashboardFormatSize(used)} used of ${dashboardFormatSize(total)}" else "Capacity details unavailable",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(if (total > 0L) String.format(Locale.ROOT, "%.0f%%", usedPercent) else "—",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (total > 0L) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { usedPercent / 100f }, modifier = Modifier.fillMaxWidth()
                    )
                    Row {
                        Text("Used ${dashboardFormatSize(used)}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                        Text("Free ${dashboardFormatSize(free)}", style = MaterialTheme.typography.labelSmall)
                    }
                }
                locations.forEach { location ->
                    Row(Modifier.fillMaxWidth().clickable { onNavigate(AppDestination.STORAGE) }.padding(vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("▣", color = MaterialTheme.colorScheme.primary)
                        Text(location.name, modifier = Modifier.weight(1f).padding(start = 9.dp),
                            style = MaterialTheme.typography.bodyMedium)
                        Text(location.usedBytes?.let { dashboardFormatSize(it) } ?: "Not scanned",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FILE CATEGORIES", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(if (statistics == null) "Awaiting scan" else "${statistics.scannedFiles} files · ${statistics.scannedFolders} folders",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (loading) {
            androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
        } else if (statistics == null) {
            Card {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Storage analysis is not available yet", fontWeight = FontWeight.SemiBold)
                    Text("Refresh to scan an accessible storage location. Counts and sizes will only appear after a successful scan.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.material3.TextButton(onClick = onRefresh) { Text("Scan storage") }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.heightIn(max = 520.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                items(categories, key = { it.category.name }) { item ->
                    val folderCount = statistics.files.filter { it.category == item.category }
                        .mapNotNull { it.document.parentFile?.uri }.distinct().size
                    val share = if (statistics.scannedBytes > 0L)
                        item.bytes.toDouble() * 100.0 / statistics.scannedBytes else 0.0
                    Card(Modifier.fillMaxWidth().clickable { onOpenCategory(item.category) },
                        shape = RoundedCornerShape(16.dp)) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(categoryGlyph(item.category.label), style = MaterialTheme.typography.headlineMedium)
                            Text(item.category.label, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(dashboardFormatSize(item.bytes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("${item.fileCount} files · $folderCount folders",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format(Locale.ROOT, "%.1f%% of scan", share),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 132.dp),
            modifier = Modifier.heightIn(max = 240.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            val quickTiles = listOf(
                Triple("Downloads", "⇩", AppDestination.STORAGE),
                Triple("Storage analysis", "◔", AppDestination.STORAGE),
                Triple("Device intelligence", "▤", AppDestination.ANALYSIS),
                Triple("Secure vault", "▣", AppDestination.VAULT),
                Triple("File sharing", "⇧", AppDestination.FILE_SHARE),
                Triple("Settings", "⚙", AppDestination.SETTINGS)
            )
            items(quickTiles, key = { it.first }) { tile ->
                Card(Modifier.fillMaxWidth().clickable { onNavigate(tile.third) }) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(tile.second, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(tile.first, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(if (tile.first == "Downloads") "${downloads.size} scanned files" else "Open workspace",
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Text("RECENT FILES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold)
        if (recent.isEmpty()) {
            Text("No recent files in the current scan.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            recent.forEach { file ->
                Row(Modifier.fillMaxWidth().clickable { onOpenRecentFile(file) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(categoryGlyph(file.category.label), style = MaterialTheme.typography.titleLarge)
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(file.document.name ?: "Unnamed file", maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(file.category.label + " · " + dashboardFormatSize(file.sizeBytes),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (statistics?.partialReasons?.isNotEmpty() == true) {
            Text("Partial scan: " + statistics.partialReasons.joinToString(" "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
        if (statistics?.truncated == true) {
            Text("The scan reached its safety limit. Some files may not be included.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(10.dp))
    }
}

private fun categoryGlyph(label: String): String = when (label.lowercase(Locale.ROOT)) {
    "images", "image", "pictures" -> "▧"
    "audio", "music" -> "♫"
    "videos", "video" -> "▣"
    "documents", "pdf", "word", "spreadsheet", "presentation", "text" -> "▤"
    "archives", "compressed" -> "▱"
    "applications", "apk", "apps" -> "▦"
    else -> "▧"
}



private fun dashboardFormatSize(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = -1
    do { value /= 1024.0; index++ } while (value >= 1024.0 && index < units.lastIndex)
    return String.format(Locale.ROOT, "%.1f %s", value, units[index.coerceAtMost(units.lastIndex)])
}
