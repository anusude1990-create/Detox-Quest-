package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val minutes: Long,
    val doomscrollFlagged: Boolean
)

data class TodayScreenStats(
    val hasPermission: Boolean,
    val totalMinutes: Long,
    val doomscrollMinutes: Long,
    val topApps: List<AppUsageEntry>
)

object UsageStatsHelper {

    private val DOOMSCROLL_PACKAGES = setOf(
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.google.android.youtube",
        "com.twitter.android",
        "com.reddit.frontpage",
        "com.snapchat.android",
        "com.netflix.mediaclient",
        "tv.twitch.android.app",
        "com.pinterest",
        "com.discord",
        "com.spotify.music"
    )

    private val DOOMSCROLL_KEYWORDS = listOf(
        "tiktok", "instagram", "facebook", "youtube", "twitter", "reddit",
        "snapchat", "netflix", "twitch", "reels", "shorts", "game", "pubg", "roblox"
    )

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageStatsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun queryTodayScreenStats(context: Context): TodayScreenStats {
        if (!hasUsageStatsPermission(context)) {
            return TodayScreenStats(
                hasPermission = false,
                totalMinutes = 0L,
                doomscrollMinutes = 0L,
                topApps = emptyList()
            )
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMillis = calendar.timeInMillis
        val endMillis = System.currentTimeMillis()

        val aggregated = usageStatsManager.queryAndAggregateUsageStats(startMillis, endMillis)
        val pm = context.packageManager

        val entries = aggregated.values
            .filter { it.totalTimeInForeground >= 60_000L && it.packageName != context.packageName }
            .map { stat ->
                val minutes = stat.totalTimeInForeground / 60_000L
                val label = resolveAppName(pm, stat.packageName)
                val lowerPkg = stat.packageName.lowercase()
                val isDoomscroll = stat.packageName in DOOMSCROLL_PACKAGES ||
                    DOOMSCROLL_KEYWORDS.any { lowerPkg.contains(it) }
                AppUsageEntry(
                    packageName = stat.packageName,
                    appName = label,
                    minutes = minutes,
                    doomscrollFlagged = isDoomscroll
                )
            }
            .sortedByDescending { it.minutes }

        val totalMinutes = entries.sumOf { it.minutes }
        val doomscrollMinutes = entries.filter { it.doomscrollFlagged }.sumOf { it.minutes }

        return TodayScreenStats(
            hasPermission = true,
            totalMinutes = totalMinutes,
            doomscrollMinutes = doomscrollMinutes,
            topApps = entries.take(5)
        )
    }

    private fun resolveAppName(pm: PackageManager, packageName: String): String {
        return try {
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }
}
