package com.regainfree.app.ui.screens

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.data.RegainState
import com.regainfree.app.service.FocusDeviceAdminReceiver
import com.regainfree.app.ui.components.AppIconImage
import com.regainfree.app.ui.components.PermissionsSetupDialog
import com.regainfree.app.ui.theme.RegainColors
import com.regainfree.app.util.UsageStatsHelper

@Composable
fun BlockerScreen(
    state: RegainState,
    repo: FocusRepository
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var showAppPicker by remember { mutableStateOf(false) }
    var limitTarget by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showWebsitesDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var isAdminActive by remember { mutableStateOf(UsageStatsHelper.isDeviceAdminActive(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        apps = UsageStatsHelper.getInstalledUserApps(context)
        isAdminActive = UsageStatsHelper.isDeviceAdminActive(context)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                apps = UsageStatsHelper.getInstalledUserApps(context)
                isAdminActive = UsageStatsHelper.isDeviceAdminActive(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val limitedApps = remember(apps, state.dailyLimitsMinutes) {
        apps.filter { (state.dailyLimitsMinutes[it.packageName] ?: 0) > 0 }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegainColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top Bar: Blocks + Help pill (matches Screenshots 3 & 4)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Blocks",
                color = RegainColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )

            Surface(
                color = RegainColors.CardElevated,
                shape = RoundedCornerShape(50),
                modifier = Modifier.clickable { showHelpDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = RegainColors.TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Help", color = RegainColors.TextPrimary, fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // App Limits section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "App Limits",
                color = RegainColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "+ Add App",
                color = RegainColors.Green,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { showAppPicker = true }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = RegainColors.Card,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (limitedApps.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAppPicker = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("No app limits set", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Text(
                            "Tap + Add App to set daily time budgets",
                            color = RegainColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    AddPillButton(active = false, onClick = { showAppPicker = true })
                }
            } else {
                Column {
                    limitedApps.forEachIndexed { index, app ->
                        val limit = state.dailyLimitsMinutes[app.packageName] ?: 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(packageName = app.packageName, size = 36.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${formatLimitLabel(limit)} Limit • Used ${app.todayUsageMinutes}m",
                                    color = RegainColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            AddPillButton(active = true, label = formatLimitLabel(limit)) {
                                limitTarget = app
                            }
                        }
                        if (index < limitedApps.lastIndex) {
                            HorizontalDivider(color = RegainColors.Border)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Block Shorts section (matches Screenshots 3 & 4)
        Text(
            text = "Block Shorts",
            color = RegainColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ShortBlockerCard(
                title = "YouTube Shorts",
                badgeColor = Color(0xFFFF0000),
                badgeLetter = "S",
                active = state.blockYouTubeShorts,
                onToggle = { repo.setBlockYouTubeShorts(!state.blockYouTubeShorts) }
            )
            ShortBlockerCard(
                title = "IG Reels",
                badgeColor = Color(0xFFE1306C),
                badgeLetter = "R",
                active = state.blockInstagramReels,
                onToggle = { repo.setBlockInstagramReels(!state.blockInstagramReels) }
            )
            ShortBlockerCard(
                title = "Facebook Reels",
                badgeColor = Color(0xFF1877F2),
                badgeLetter = "f",
                active = state.blockFacebookReels,
                onToggle = { repo.setBlockFacebookReels(!state.blockFacebookReels) }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Other blocks
        Text(
            text = "Other blocks",
            color = RegainColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            color = RegainColors.Card,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showWebsitesDialog = true }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = RegainColors.TextSecondary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Block Websites", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                    if (state.blockedWebsites.isNotEmpty()) {
                        Text(
                            text = "${state.blockedWebsites.size} websites blocked",
                            color = RegainColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                AddPillButton(
                    active = state.blockedWebsites.isNotEmpty(),
                    onClick = { showWebsitesDialog = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Strict mode protections (matches Screenshot 3)
        Text(
            text = "Strict mode protections",
            color = RegainColors.TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ProtectionSwitchCard(
                title = "Block StayFocused uninstall",
                subtitle = "Cannot uninstall StayFocused during strict mode",
                checked = isAdminActive,
                onCheckedChange = {
                    if (!isAdminActive) {
                        val admin = ComponentName(context, FocusDeviceAdminReceiver::class.java)
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            putExtra(
                                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Prevents uninstalling Regain Free during Strict Mode."
                            )
                        }
                        context.startActivity(intent)
                    }
                }
            )
            ProtectionSwitchCard(
                title = "Block split screen",
                subtitle = "Cannot use blocked apps in split screen",
                checked = state.blockSplitScreen,
                onCheckedChange = { repo.setBlockSplitScreen(it) }
            )
            ProtectionSwitchCard(
                title = "Block floating window",
                subtitle = "Cannot use blocked apps in floating window",
                checked = state.blockFloatingWindow,
                onCheckedChange = { repo.setBlockFloatingWindow(it) }
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
    }

    if (showAppPicker) {
        AppLimitPickerListDialog(
            apps = apps,
            onDismiss = { showAppPicker = false },
            onSelect = { selected ->
                showAppPicker = false
                limitTarget = selected
            }
        )
    }

    limitTarget?.let { target ->
        DailyLimitChooserDialog(
            appName = target.appName,
            currentLimit = state.dailyLimitsMinutes[target.packageName] ?: 0,
            todayUsageMinutes = target.todayUsageMinutes,
            strictLocked = repo.isStrictProtectionActive(),
            onDismiss = { limitTarget = null },
            onSave = { mins ->
                repo.setDailyLimit(target.packageName, mins, target.todayUsageMinutes)
                limitTarget = null
            }
        )
    }

    if (showWebsitesDialog) {
        BlockedWebsitesDialog(
            websites = state.blockedWebsites,
            onAdd = { repo.addBlockedWebsite(it) },
            onRemove = { repo.removeBlockedWebsite(it) },
            onDismiss = { showWebsitesDialog = false }
        )
    }

    if (showHelpDialog) {
        PermissionsSetupDialog(onDismiss = {
            isAdminActive = UsageStatsHelper.isDeviceAdminActive(context)
            showHelpDialog = false
        })
    }
}

@Composable
private fun ShortBlockerCard(
    title: String,
    badgeColor: Color,
    badgeLetter: String,
    active: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        color = RegainColors.Card,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                if (badgeLetter == "S") {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                } else {
                    Text(badgeLetter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = title,
                color = RegainColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                modifier = Modifier.weight(1f)
            )
            AddPillButton(active = active, onClick = onToggle)
        }
    }
}

@Composable
private fun AddPillButton(
    active: Boolean,
    label: String? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) RegainColors.GreenDarkBg else RegainColors.CardElevated,
        shape = RoundedCornerShape(50),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (active) Icons.Default.Check else Icons.Default.Add,
                contentDescription = null,
                tint = if (active) RegainColors.GreenBright else RegainColors.TextPrimary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label ?: if (active) "Active" else "Add",
                color = if (active) RegainColors.GreenBright else RegainColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ProtectionSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = RegainColors.Card,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = RegainColors.TextSecondary, fontSize = 12.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = RegainColors.Green
                )
            )
        }
    }
}

@Composable
private fun AppLimitPickerListDialog(
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSelect: (InstalledAppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.appName.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegainColors.Card,
        title = { Text("Choose App for Limit", color = RegainColors.TextPrimary) },
        text = {
            Column(modifier = Modifier.height(360.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(app) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(packageName = app.packageName, size = 32.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, color = RegainColors.TextPrimary)
                                Text("Today: ${app.todayUsageMinutes}m", color = RegainColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = RegainColors.TextSecondary) }
        }
    )
}

@Composable
private fun DailyLimitChooserDialog(
    appName: String,
    currentLimit: Int,
    todayUsageMinutes: Int,
    strictLocked: Boolean,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val presets = listOf(0, 15, 30, 60, 90, 120, 180)
    val limitReached = currentLimit > 0 && todayUsageMinutes >= currentLimit
    val lockIncrease = currentLimit > 0 && (limitReached || strictLocked)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegainColors.Card,
        title = { Text("Daily Limit: $appName", color = RegainColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (limitReached) {
                    Text(
                        text = "Daily limit reached (${todayUsageMinutes}m used). You cannot increase or remove it until tomorrow.",
                        color = RegainColors.Yellow,
                        fontSize = 12.sp
                    )
                }
                presets.forEach { mins ->
                    val isBlockedOption = lockIncrease && (mins == 0 || mins > currentLimit)
                    Surface(
                        color = when {
                            mins == currentLimit -> RegainColors.GreenDarkBg
                            isBlockedOption -> Color(0xFF1A1C19)
                            else -> RegainColors.CardElevated
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isBlockedOption) { onSave(mins) }
                    ) {
                        Text(
                            text = when {
                                mins == 0 -> if (isBlockedOption) "Remove Limit (Locked)" else "Remove Limit"
                                isBlockedOption -> "${formatLimitLabel(mins)} / day (Locked)"
                                else -> "${formatLimitLabel(mins)} / day"
                            },
                            color = when {
                                mins == currentLimit -> RegainColors.GreenBright
                                isBlockedOption -> RegainColors.TextSecondary.copy(alpha = 0.5f)
                                else -> RegainColors.TextPrimary
                            },
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = RegainColors.TextSecondary) }
        }
    )
}

@Composable
private fun BlockedWebsitesDialog(
    websites: Set<String>,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var domain by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegainColors.Card,
        title = { Text("Block Websites", color = RegainColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = domain,
                        onValueChange = { domain = it },
                        placeholder = { Text("e.g. reddit.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onAdd(domain)
                            domain = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RegainColors.Green, contentColor = Color.Black)
                    ) { Text("Add") }
                }
                websites.forEach { site ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(site, color = RegainColors.TextPrimary)
                        IconButton(onClick = { onRemove(site) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = RegainColors.TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = RegainColors.Green) }
        }
    )
}

private fun formatLimitLabel(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
