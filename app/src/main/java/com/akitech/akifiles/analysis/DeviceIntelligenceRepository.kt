package com.akitech.akifiles.analysis

import android.app.ActivityManager
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.app.usage.UsageStatsManager

data class AppUsageItem(
    val packageName: String,
    val displayName: String,
    val foregroundMillis: Long
)

data class DeviceIntelligenceSnapshot(
    val capturedAtMillis: Long,
    val totalRamBytes: Long?,
    val availableRamBytes: Long?,
    val lowMemory: Boolean?,
    val appProcessPssBytes: Long?,
    val uptimeMillis: Long?,
    val usageAccessGranted: Boolean,
    val usageWindowStartMillis: Long,
    val usageWindowEndMillis: Long,
    val appUsage: List<AppUsageItem>,
    val usageUnavailableReason: String?,
    val systemMemoryUnavailableReason: String? = null,
    val processMemoryUnavailableReason: String? = null
) {
    val usedRamBytes: Long?
        get() = if (totalRamBytes != null && availableRamBytes != null) {
            (totalRamBytes - availableRamBytes).coerceAtLeast(0L)
        } else null
}

object DeviceIntelligenceRepository {
    private const val USAGE_WINDOW_DAYS = 7L
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        return runCatching {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                android.os.Process.myUid(),
                context.packageName
            ) == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun load(context: Context, nowMillis: Long = System.currentTimeMillis()): DeviceIntelligenceSnapshot {
        val memory = runCatching {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
        }
        val processMemory = runCatching {
            Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss.toLong() * 1024L
        }
        val usageStart = (nowMillis - USAGE_WINDOW_DAYS * MILLIS_PER_DAY).coerceAtLeast(0L)
        val usageGranted = hasUsageAccess(context)
        val usageResult = if (usageGranted) {
            runCatching {
                val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val packageManager = context.packageManager
                manager.queryAndAggregateUsageStats(usageStart, nowMillis)
                    .orEmpty()
                    .mapNotNull { (packageName, stats) ->
                        val foreground = stats.totalTimeInForeground.coerceAtLeast(0L)
                        if (foreground <= 0L || packageName == context.packageName) return@mapNotNull null
                        val label = runCatching {
                            @Suppress("DEPRECATION")
                            packageManager.getApplicationInfo(packageName, 0).let {
                                packageManager.getApplicationLabel(it).toString()
                            }
                        }.getOrDefault(packageName)
                        AppUsageItem(packageName, label, foreground)
                    }
                    .sortedWith(compareByDescending<AppUsageItem> { it.foregroundMillis }.thenBy { it.displayName.lowercase() })
            }
        } else {
            Result.failure(IllegalStateException("Android Usage Access has not been granted."))
        }

        return DeviceIntelligenceSnapshot(
            capturedAtMillis = nowMillis,
            totalRamBytes = memory.getOrNull()?.totalMem,
            availableRamBytes = memory.getOrNull()?.availMem,
            lowMemory = memory.getOrNull()?.lowMemory,
            appProcessPssBytes = processMemory.getOrNull(),
            uptimeMillis = runCatching { SystemClock.elapsedRealtime() }.getOrNull(),
            usageAccessGranted = usageGranted,
            usageWindowStartMillis = usageStart,
            usageWindowEndMillis = nowMillis,
            appUsage = usageResult.getOrDefault(emptyList()),
            usageUnavailableReason = when {
                !usageGranted -> "Grant Usage Access in Android Settings to view app-usage rankings."
                usageResult.isFailure -> "Android did not return usage history. Check Usage Access and try again."
                usageResult.getOrNull().isNullOrEmpty() -> "No app foreground usage was reported in the selected seven-day window."
                else -> null
            },
            systemMemoryUnavailableReason = memory.exceptionOrNull()?.let {
                "Android system memory information is currently unavailable."
            },
            processMemoryUnavailableReason = processMemory.exceptionOrNull()?.let {
                "AKI FILES process memory could not be measured."
            }
        )
    }

    internal fun rankUsage(items: List<AppUsageItem>): List<AppUsageItem> =
        items.sortedWith(compareByDescending<AppUsageItem> { it.foregroundMillis }.thenBy { it.displayName.lowercase() })
}
