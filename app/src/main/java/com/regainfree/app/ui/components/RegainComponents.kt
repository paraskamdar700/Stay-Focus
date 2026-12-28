package com.regainfree.app.ui.components

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.data.RegainState
import com.regainfree.app.service.FocusDeviceAdminReceiver
import com.regainfree.app.ui.theme.RegainColors
import com.regainfree.app.util.UsageStatsHelper

@Composable
fun RegainBackgroundGlow(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(260.dp)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RegainColors.TopGlow,
                        RegainColors.Background
                    )
                )
            )
    )
}

@Composable
fun AppIconImage(
    packageName: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap: ImageBitmap? = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawableToBitmap(drawable).asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(RegainColors.CardElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Shield,
                contentDescription = null,
                tint = RegainColors.Green,
                modifier = Modifier.size(size * 0.55f)
            )
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val width = drawable.intrinsicWidth.coerceAtLeast(64)
    val height = drawable.intrinsicHeight.coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

@Composable
fun BlockedAppsAndUltraFocusRow(
    blockedPackages: Set<String>,
    ultraFocusEnabled: Boolean,
    onBlockedAppsClick: () -> Unit,
    onUltraFocusToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Blocked apps card
        Surface(
            color = RegainColors.CardGreenTint,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
                .clickable(onClick = onBlockedAppsClick)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = null,
                        tint = RegainColors.Green,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(">", color = RegainColors.TextSecondary, fontSize = 13.sp)
                    blockedPackages.take(3).forEach { pkg ->
                        AppIconImage(packageName = pkg, size = 22.dp)
                    }
                }
                Column {
                    Surface(
                        color = RegainColors.GreenDarkBg,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${blockedPackages.size} apps",
                            color = RegainColors.GreenBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Blocked apps",
                        color = RegainColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        // Right: Ultra focus yellow card
        Surface(
            color = if (ultraFocusEnabled) RegainColors.Yellow else RegainColors.CardElevated,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
                .clickable(onClick = onUltraFocusToggle)
        ) {
            Box(modifier = Modifier.padding(14.dp)) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = if (ultraFocusEnabled) Color(0x26000000) else Color(0x22FFFFFF),
                    modifier = Modifier
                        .size(84.dp)
                        .align(Alignment.CenterEnd)
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = if (ultraFocusEnabled) Color.Black else RegainColors.GreenDarkBg,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (ultraFocusEnabled) "ACTIVE" else "OFF",
                            color = if (ultraFocusEnabled) RegainColors.Yellow else RegainColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = "Ultra focus",
                        color = if (ultraFocusEnabled) Color.Black else RegainColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Achieve non stop focus",
                        color = if (ultraFocusEnabled) Color(0xBB000000) else RegainColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun BlockedAppsPickerDialog(
    state: RegainState,
    repo: FocusRepository,
    apps: List<InstalledAppInfo>,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.appName.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegainColors.Card,
        title = { Text("Select Blocked Apps", color = RegainColors.TextPrimary) },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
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
                        val checked = app.packageName in state.blockedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { repo.toggleBlockedPackage(app.packageName) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(packageName = app.packageName, size = 30.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = app.appName,
                                color = RegainColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { repo.toggleBlockedPackage(app.packageName) },
                                colors = CheckboxDefaults.colors(checkedColor = RegainColors.Green)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                )
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun PermissionsSetupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var hasUsage by remember { mutableStateOf(UsageStatsHelper.hasUsageStatsPermission(context)) }
    var hasAccessibility by remember { mutableStateOf(UsageStatsHelper.isAccessibilityServiceEnabled(context)) }
    var hasAdmin by remember { mutableStateOf(UsageStatsHelper.isDeviceAdminActive(context)) }
    var hasNotif by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { hasNotif = it }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RegainColors.Card,
        title = { Text("Permissions & Strict Lock", color = RegainColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionRow(
                    title = "Accessibility Blocker",
                    subtitle = "Blocks apps, Shorts, Reels & Settings tamper",
                    granted = hasAccessibility,
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                )
                PermissionRow(
                    title = "Anti-Uninstall (Device Admin)",
                    subtitle = "Prevents uninstalling during Strict Mode",
                    granted = hasAdmin,
                    onClick = {
                        val admin = ComponentName(context, FocusDeviceAdminReceiver::class.java)
                        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            putExtra(
                                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                                "Prevents uninstalling StayFocused during Strict Mode."
                            )
                        }
                        context.startActivity(intent)
                    }
                )
                PermissionRow(
                    title = "Usage Access",
                    subtitle = "Tracks screen time & daily app limits",
                    granted = hasUsage,
                    onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PermissionRow(
                        title = "Notifications",
                        subtitle = "Shows live focus timer in status bar",
                        granted = hasNotif,
                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                hasUsage = UsageStatsHelper.hasUsageStatsPermission(context)
                hasAccessibility = UsageStatsHelper.isAccessibilityServiceEnabled(context)
                hasAdmin = UsageStatsHelper.isDeviceAdminActive(context)
            }) {
                Text("Refresh", color = RegainColors.Green)
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = RegainColors.CardElevated,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = RegainColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(subtitle, color = RegainColors.TextSecondary, fontSize = 11.sp)
            }
            if (granted) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RegainColors.Green)
            } else {
                Text("Enable", color = RegainColors.Green, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}
