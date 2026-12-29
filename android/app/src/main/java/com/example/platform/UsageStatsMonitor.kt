package com.example.platform

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.data.model.DayUsagePoint
import com.example.data.model.InstalledAppInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TodayUsageSnapshot(
    val hasAccess: Boolean,
    val totalMinutes: Int,
    val perAppMinutes: Map<String, Int>,
    val continuousMinutes: Int,
    val lastActivePackage: String?,
    val lastActiveLabel: String?
)

class UsageStatsMonitor(private val context: Context) {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dayLabelFormatter = SimpleDateFormat("EEE", Locale.US)

    private fun usageStatsManager(): UsageStatsManager? =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    /**
     * Discovers user-facing launchable apps using the scoped <queries> launcher
     * intent filter so every app the user might want to protect appears without QUERY_ALL_PACKAGES.
     */
    suspend fun queryLaunchableApps(
        selectedPackages: Set<String>,
        todayMinutesMap: Map<String, Int>,
        softCapsMap: Map<String, Int> = emptyMap()
    ): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        resolveInfos
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isBlank()) return@mapNotNull null
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isSelectedInWallet = pkg in selectedPackages,
                    todayUsageMinutes = todayMinutesMap[pkg] ?: 0,
                    softCapMinutes = softCapsMap[pkg] ?: 0
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareByDescending<InstalledAppInfo> { it.isSelectedInWallet }
                    .thenByDescending { it.todayUsageMinutes }
                    .thenBy { it.label.lowercase(Locale.getDefault()) }
            )
    }

    /**
     * Reads real foreground usage since the user's configured daily reset hour.
     */
    suspend fun queryTodayUsage(
        walletPackages: Set<String>,
        resetHour: Int = 0
    ): TodayUsageSnapshot = withContext(Dispatchers.IO) {
        if (!SystemPermissionHelper.hasUsageAccess(context)) {
            return@withContext TodayUsageSnapshot(
                hasAccess = false,
                totalMinutes = 0,
                perAppMinutes = emptyMap(),
                continuousMinutes = 0,
                lastActivePackage = null,
                lastActiveLabel = null
            )
        }
        val manager = usageStatsManager() ?: return@withContext TodayUsageSnapshot(
            hasAccess = true,
            totalMinutes = 0,
            perAppMinutes = emptyMap(),
            continuousMinutes = 0,
            lastActivePackage = null,
            lastActiveLabel = null
        )

        val now = System.currentTimeMillis()
        val startOfDay = ScheduleEvaluator.startOfCurrentWalletDayMillis(resetHour, now)

        val perAppMillis = mutableMapOf<String, Long>()
        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
        stats?.forEach { stat ->
            val pkg = stat.packageName ?: return@forEach
            if (pkg == context.packageName) return@forEach
            val time = stat.totalTimeInForeground
            if (time > 0L) {
                perAppMillis[pkg] = (perAppMillis[pkg] ?: 0L) + time
            }
        }

        val perAppMinutes = perAppMillis.mapValues { (it.value / 60_000L).toInt() }
            .filterValues { it > 0 }
        val totalMinutes = perAppMillis.values.sum().let { (it / 60_000L).toInt() }

        val recentStart = (now - 90 * 60_000L).coerceAtLeast(startOfDay)
        val events = manager.queryEvents(recentStart, now)
        val event = UsageEvents.Event()
        val tracker = ContinuousUsageTracker(selfPackage = context.packageName, walletPackages = walletPackages)

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val kind = mapUsageEventKind(event.eventType)
            tracker.onEvent(kind = kind, packageName = event.packageName, timestampMillis = event.timeStamp)
        }

        val continuousMinutes = tracker.continuousMinutesAt(now)
        val lastPkg = tracker.lastWalletOrActivePackage

        TodayUsageSnapshot(
            hasAccess = true,
            totalMinutes = totalMinutes,
            perAppMinutes = perAppMinutes,
            continuousMinutes = continuousMinutes,
            lastActivePackage = lastPkg,
            lastActiveLabel = lastPkg?.let { resolveAppLabel(it) }
        )
    }

    suspend fun queryLast7Days(walletPackages: Set<String>): List<DayUsagePoint> =
        withContext(Dispatchers.IO) {
            val todayCal = Calendar.getInstance()
            val todayKey = dateFormatter.format(todayCal.time)

            if (!SystemPermissionHelper.hasUsageAccess(context)) {
                return@withContext (6 downTo 0).map { offset ->
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -offset) }
                    val key = dateFormatter.format(cal.time)
                    DayUsagePoint(
                        dateKey = key,
                        dayLabel = dayLabelFormatter.format(cal.time),
                        totalMinutes = 0,
                        walletMinutes = 0,
                        isToday = key == todayKey
                    )
                }
            }

            val manager = usageStatsManager() ?: return@withContext emptyList()
            (6 downTo 0).map { offset ->
                val startCal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, -offset)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val endCal = Calendar.getInstance().apply {
                    timeInMillis = startCal.timeInMillis
                    if (offset == 0) {
                        timeInMillis = System.currentTimeMillis()
                    } else {
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }
                }
                val stats = manager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    startCal.timeInMillis,
                    endCal.timeInMillis
                )
                var totalMillis = 0L
                var walletMillis = 0L
                stats?.forEach { stat ->
                    val pkg = stat.packageName ?: return@forEach
                    if (pkg == context.packageName) return@forEach
                    val fg = stat.totalTimeInForeground
                    if (fg > 0L) {
                        totalMillis += fg
                        if (pkg in walletPackages) walletMillis += fg
                    }
                }
                val key = dateFormatter.format(startCal.time)
                DayUsagePoint(
                    dateKey = key,
                    dayLabel = dayLabelFormatter.format(startCal.time),
                    totalMinutes = (totalMillis / 60_000L).toInt(),
                    walletMinutes = (walletMillis / 60_000L).toInt(),
                    isToday = key == todayKey
                )
            }
        }

    fun resolveAppLabel(packageName: String): String {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.')
                .replaceFirstChar { it.uppercase() }
        }
    }

    fun todayDateKey(): String = dateFormatter.format(Calendar.getInstance().time)

    private fun mapUsageEventKind(eventType: Int): UsageEventKind {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> return UsageEventKind.RESUMED
                UsageEvents.Event.ACTIVITY_PAUSED -> return UsageEventKind.PAUSED
                UsageEvents.Event.ACTIVITY_STOPPED -> return UsageEventKind.STOPPED
            }
        } else {
            @Suppress("DEPRECATION")
            when (eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> return UsageEventKind.RESUMED
                UsageEvents.Event.MOVE_TO_BACKGROUND -> return UsageEventKind.PAUSED
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (eventType == UsageEvents.Event.SCREEN_NON_INTERACTIVE ||
                eventType == UsageEvents.Event.KEYGUARD_SHOWN
            ) {
                return UsageEventKind.SCREEN_OFF
            }
        }
        return UsageEventKind.OTHER
    }
}

enum class UsageEventKind {
    RESUMED,
    PAUSED,
    STOPPED,
    SCREEN_OFF,
    OTHER
}

/**
 * Pure event reducer that resets continuous usage on pause, stop, screen-off,
 * keyguard, or switching to another app (including home screen).
 */
class ContinuousUsageTracker(
    private val selfPackage: String,
    private val walletPackages: Set<String>
) {
    private var activePackage: String? = null
    private var activeResumedAtMillis: Long = -1L
    var lastWalletOrActivePackage: String? = null
        private set

    fun onEvent(kind: UsageEventKind, packageName: String?, timestampMillis: Long) {
        when (kind) {
            UsageEventKind.SCREEN_OFF -> {
                activePackage = null
                activeResumedAtMillis = -1L
            }
            UsageEventKind.RESUMED -> {
                if (packageName.isNullOrBlank()) return
                if (packageName == selfPackage) {
                    activePackage = null
                    activeResumedAtMillis = -1L
                    return
                }
                val isTracked = walletPackages.isEmpty() || packageName in walletPackages
                if (isTracked) {
                    if (packageName != activePackage) {
                        activePackage = packageName
                        activeResumedAtMillis = timestampMillis
                    }
                    lastWalletOrActivePackage = packageName
                } else {
                    // Switched to home screen or a non-wallet app: end continuous wallet streak.
                    activePackage = null
                    activeResumedAtMillis = -1L
                    if (lastWalletOrActivePackage == null) {
                        lastWalletOrActivePackage = packageName
                    }
                }
            }
            UsageEventKind.PAUSED, UsageEventKind.STOPPED -> {
                if (packageName != null && packageName == activePackage) {
                    activePackage = null
                    activeResumedAtMillis = -1L
                }
            }
            UsageEventKind.OTHER -> Unit
        }
    }

    fun continuousMinutesAt(nowMillis: Long): Int {
        val pkg = activePackage ?: return 0
        if (pkg.isBlank() || activeResumedAtMillis < 0L || nowMillis <= activeResumedAtMillis) return 0
        return ((nowMillis - activeResumedAtMillis) / 60_000L).toInt().coerceAtLeast(0)
    }
}
