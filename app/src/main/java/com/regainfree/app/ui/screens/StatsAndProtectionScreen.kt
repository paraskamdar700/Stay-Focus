package com.regainfree.app.ui.screens

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.data.RegainState
import com.regainfree.app.service.FocusDeviceAdminReceiver
import com.regainfree.app.util.UsageStatsHelper

@Composable
fun StatsAndProtectionScreen(state: RegainState) {
    val context = LocalContext.current
    var hasUsage by remember { mutableStateOf(UsageStatsHelper.hasUsageStatsPermission(context)) }
    var hasAccessibility by remember { mutableStateOf(UsageStatsHelper.isAccessibilityServiceEnabled(context)) }
    var hasAdmin by remember { mutableStateOf(UsageStatsHelper.isDeviceAdminActive(context)) }
    var hasNotifications by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var topApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifications = granted
    }

    LaunchedEffect(Unit) {
        topApps = UsageStatsHelper.getInstalledUserApps(context).take(5)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Stats & Strict Lock",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // Focus stats summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = "Today",
                value = "${state.stats.todayFocusMinutes}m",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Sessions",
                value = "${state.stats.todaySessionsCompleted}",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Streak",
                value = "${state.stats.currentStreakDays}d",
                modifier = Modifier.weight(1f)
            )
        }

        // Protection & Permissions
        Text(
            text = "Permissions & Anti-Uninstall",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        PermissionCard(
            title = "Accessibility Blocker",
            description = "Required to block apps, YouTube Shorts, Instagram Reels, and Settings tampering.",
            isGranted = hasAccessibility,
            actionLabel = "Open Accessibility",
            onAction = {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        )

        PermissionCard(
            title = "Device Admin (Anti-Uninstall)",
            description = "Disables the Uninstall button so the app cannot be removed during Strict Mode.",
            isGranted = hasAdmin,
            actionLabel = "Activate Admin",
            onAction = {
                val adminComponent = ComponentName(context, FocusDeviceAdminReceiver::class.java)
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "Prevents uninstalling Regain Free while a strict focus session or schedule is active."
                    )
                }
                context.startActivity(intent)
            }
        )

        PermissionCard(
            title = "Usage Access",
            description = "Required to track screen time and enforce daily app limits.",
            isGranted = hasUsage,
            actionLabel = "Grant Usage Access",
            onAction = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            PermissionCard(
                title = "Notifications",
                description = "Shows the active focus timer in your status bar.",
                isGranted = hasNotifications,
                actionLabel = "Allow Notifications",
                onAction = {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            )
        }

        OutlinedButton(
            onClick = {
                hasUsage = UsageStatsHelper.hasUsageStatsPermission(context)
                hasAccessibility = UsageStatsHelper.isAccessibilityServiceEnabled(context)
                hasAdmin = UsageStatsHelper.isDeviceAdminActive(context)
                topApps = UsageStatsHelper.getInstalledUserApps(context).take(5)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Refresh Status & Usage")
        }

        if (topApps.isNotEmpty()) {
            Text(
                text = "Most Used Apps Today",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    topApps.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.appName)
                            Text("${app.todayUsageMinutes}m", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = if (isGranted) "$title (Active)" else title,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isGranted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isGranted) {
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}
