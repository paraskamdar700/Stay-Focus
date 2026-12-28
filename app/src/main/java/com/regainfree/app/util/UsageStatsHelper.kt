package com.regainfree.app.util

import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.service.FocusAccessibilityService
import com.regainfree.app.service.FocusDeviceAdminReceiver
import java.util.Calendar

object UsageStatsHelper {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, FocusAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, FocusDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(admin)
    }

    fun getTodayUsageMinutesMap(context: Context): Map<String, Int> {
        if (!hasUsageStatsPermission(context)) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        if (end <= start) return emptyMap()

        val events = usm.queryEvents(start, end) ?: return emptyMap()
        val event = UsageEvents.Event()
        val activeStart = mutableMapOf<String, Long>()
        val totalsMs = mutableMapOf<String, Long>()

        val resumedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_RESUMED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_FOREGROUND
        }
        val pausedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            UsageEvents.Event.ACTIVITY_PAUSED
        } else {
            @Suppress("DEPRECATION")
            UsageEvents.Event.MOVE_TO_BACKGROUND
        }

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            when (event.eventType) {
                resumedType -> {
                    // Only record if not already active so multiple activity resumes don't overwrite
                    if (!activeStart.containsKey(pkg)) {
                        activeStart[pkg] = event.timeStamp
                    }
                }
                pausedType -> {
                    val began = activeStart.remove(pkg)
                    if (began != null && event.timeStamp > began) {
                        totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (event.timeStamp - began)
                    }
                }
            }
        }

        // Include any app currently in the foreground up to 'end'
        for ((pkg, began) in activeStart) {
            if (end > began) {
                totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (end - began)
            }
        }

        return totalsMs.mapValues { (_, ms) -> (ms / 60_000L).toInt() }
    }

    fun getInstalledUserApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val usageMap = getTodayUsageMinutesMap(context)
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchable = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        val seen = mutableSetOf<String>()
        val list = mutableListOf<InstalledAppInfo>()

        for (resolveInfo in launchable) {
            val pkg = resolveInfo.activityInfo.packageName
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val appInfo = resolveInfo.activityInfo.applicationInfo
            val isSystemOnly = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
            // Include popular user-facing apps (like YouTube/Chrome) even if preinstalled,
            // since they have launcher icons, and skip pure internal packages.
            val label = resolveInfo.loadLabel(pm).toString()
            if (label.isNotBlank() && (!isSystemOnly || pkg.contains("youtube") || pkg.contains("chrome"))) {
                list.add(
                    InstalledAppInfo(
                        packageName = pkg,
                        appName = label,
                        todayUsageMinutes = usageMap[pkg] ?: 0
                    )
                )
            }
        }
        return list.sortedWith(
            compareByDescending<InstalledAppInfo> { it.todayUsageMinutes }
                .thenBy { it.appName.lowercase() }
        )
    }
}
