package com.akitech.akifiles.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.akitech.akifiles.analysis.AppUsageItem
import com.akitech.akifiles.analysis.DeviceIntelligenceRepository
import com.akitech.akifiles.analysis.DeviceIntelligenceSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun DeviceIntelligencePage(
    contentPadding: PaddingValues,
    enableInternalScroll: Boolean = true
) {
    val context = LocalContext.current
    val lifecycleOwner = context as? LifecycleOwner
    var refreshKey by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<DeviceIntelligenceSnapshot?>(null) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val owner = lifecycleOwner
        if (owner == null) onDispose { }
        else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) refreshKey++
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        }
    }

    LaunchedEffect(refreshKey) {
        loading = true
        loadError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { DeviceIntelligenceRepository.load(context) }
        }
        result.onSuccess { snapshot = it }
            .onFailure { loadError = "Device intelligence could not be loaded. ${it.message.orEmpty()}" }
        loading = false
    }

    Column(
        Modifier.fillMaxWidth().padding(contentPadding)
            .then(if (enableInternalScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("DEVICE INTELLIGENCE", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("Your device, measured", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Live system readings and seven-day app activity. This is separate from Storage Intelligence, which analyzes files and storage locations.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (loading && snapshot == null) {
            Text("Reading Android system metrics…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        loadError?.let { IntelligenceNotice("Device readings unavailable", it) }
        snapshot?.let { data ->
            Text("SYSTEM MEMORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold)
            if (data.totalRamBytes != null && data.availableRamBytes != null) {
                val total = data.totalRamBytes.coerceAtLeast(0L)
                val used = data.usedRamBytes ?: 0L
                val fraction = if (total > 0L) (used.toDouble() / total).toFloat().coerceIn(0f, 1f) else 0f
                IntelligenceMetricRow("RAM used", formatIntelligenceBytes(used), "of ${formatIntelligenceBytes(total)} total")
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                IntelligenceMetricRow("RAM available", formatIntelligenceBytes(data.availableRamBytes),
                    if (data.lowMemory == true) "Android reports low-memory pressure" else "Available to the system")
                if (data.lowMemory == true) IntelligenceNotice("Memory pressure", "Android currently reports a low-memory condition.")
            } else {
                IntelligenceNotice("System RAM unavailable", data.systemMemoryUnavailableReason ?: "Android did not provide system memory readings.")
            }

            Text("AKI FILES PROCESS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold)
            if (data.appProcessPssBytes != null) {
                IntelligenceMetricRow("Process memory (PSS)", formatIntelligenceBytes(data.appProcessPssBytes),
                    "AKI FILES only; not total device RAM")
            } else {
                IntelligenceNotice("Process memory unavailable", data.processMemoryUnavailableReason ?: "The process memory reading is unavailable.")
            }

            Text("DEVICE UPTIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold)
            if (data.uptimeMillis != null) {
                IntelligenceMetricRow("Since last boot", formatIntelligenceDuration(data.uptimeMillis),
                    "Based on Android elapsed realtime")
            } else {
                IntelligenceNotice("Uptime unavailable", "Android did not return an elapsed-realtime reading.")
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("APP USAGE · LAST 7 DAYS", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text("Updated ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(data.capturedAtMillis))}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!data.usageAccessGranted) {
                IntelligenceNotice("Usage Access required", data.usageUnavailableReason
                    ?: "Grant Usage Access to let Android provide app foreground-time statistics.")
                Button(onClick = {
                    runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                }, modifier = Modifier.fillMaxWidth()) { Text("Open Usage Access settings") }
            } else if (data.appUsage.isEmpty()) {
                IntelligenceNotice("No app activity to rank", data.usageUnavailableReason
                    ?: "No foreground app usage was returned for the seven-day window.")
            } else {
                val maxUsage = data.appUsage.maxOfOrNull { it.foregroundMillis }?.coerceAtLeast(1L) ?: 1L
                data.appUsage.take(10).forEachIndexed { index, app -> AppUsageRow(index + 1, app, maxUsage) }
                Text("Android usage history is aggregated by package for the last seven days. AKI FILES excludes its own package from the app ranking.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { refreshKey++ }, modifier = Modifier.weight(1f)) { Text("Refresh readings") }
            OutlinedButton(onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
            }, modifier = Modifier.weight(1f)) { Text("Usage permission") }
        }
        Text("Metrics are read locally from Android APIs. App usage requires the special Usage Access grant; system RAM and uptime do not. No background tracking is performed by this screen.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AppUsageRow(rank: Int, app: AppUsageItem, maximumMillis: Long) {
    val fraction = (app.foregroundMillis.toDouble() / maximumMillis.coerceAtLeast(1L)).toFloat().coerceIn(0f, 1f)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("#$rank", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text(app.displayName, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatIntelligenceDuration(app.foregroundMillis), style = MaterialTheme.typography.labelMedium)
            }
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            Text(app.packageName, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun IntelligenceMetricRow(title: String, value: String, detail: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun IntelligenceNotice(title: String, detail: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal fun formatIntelligenceBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return String.format(Locale.ROOT, "%.1f %s", value, units[unit])
}

internal fun formatIntelligenceDuration(durationMillis: Long): String {
    val totalSeconds = durationMillis.coerceAtLeast(0L) / 1000L
    val days = totalSeconds / 86_400L
    val hours = (totalSeconds % 86_400L) / 3_600L
    val minutes = (totalSeconds % 3_600L) / 60L
    return if (days > 0L) "${days}d ${hours}h ${minutes}m"
    else if (hours > 0L) "${hours}h ${minutes}m"
    else "${minutes}m"
}
