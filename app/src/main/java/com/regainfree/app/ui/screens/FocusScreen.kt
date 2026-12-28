package com.regainfree.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.FocusSchedule
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.data.RegainState
import com.regainfree.app.data.TimerMode
import com.regainfree.app.data.TimerPhase
import com.regainfree.app.service.FocusTimerService
import com.regainfree.app.ui.components.AppIconImage
import com.regainfree.app.ui.components.BlockedAppsAndUltraFocusRow
import com.regainfree.app.ui.components.BlockedAppsPickerDialog
import com.regainfree.app.ui.components.PermissionsSetupDialog
import com.regainfree.app.ui.components.RegainBackgroundGlow
import com.regainfree.app.ui.theme.RegainColors
import com.regainfree.app.util.UsageStatsHelper
import java.util.Calendar

private data class SuggestedScheduleItem(
    val name: String,
    val startMin: Int,
    val endMin: Int,
    val subtitle: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusScreen(
    state: RegainState,
    repo: FocusRepository
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var totalScreenMinutes by remember { mutableStateOf(0) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showBlockedPicker by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }
    var showScreenTimeDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val installed = UsageStatsHelper.getInstalledUserApps(context)
        apps = installed
        totalScreenMinutes = installed.sumOf { it.todayUsageMinutes }
    }

    val timer = state.timerState
    val strictLocked = timer.isRunning && timer.isStrictMode

    val suggested = remember {
        listOf(
            SuggestedScheduleItem("Evening Study", 18 * 60, 20 * 60, "6:00 pm - 8:00 pm  |  Mon - Fri"),
            SuggestedScheduleItem("Morning Study", 6 * 60, 8 * 60, "6:00 am - 8:00 am  |  Mon - Fri"),
            SuggestedScheduleItem("Deep Work", 14 * 60, 17 * 60, "2:00 pm - 5:00 pm  |  Mon - Fri")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RegainColors.Background)
    ) {
        RegainBackgroundGlow()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Top bar: Left avatar + Right hourglass streak/permissions badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFB3D4F7))
                        .clickable { showPermissions = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "S",
                        color = Color(0xFF1A2A3A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF2D2510))
                        .clickable { showPermissions = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = "Permissions & Lock",
                        tint = RegainColors.Yellow,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Focus Goal Ring with top green arrow badge
            val goalMinutes = state.stats.dailyFocusGoalMinutes.coerceAtLeast(1)
            val progress = if (timer.isRunning && timer.mode != TimerMode.STOPWATCH && timer.totalSeconds > 0) {
                1f - (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
            } else {
                (state.stats.todayFocusMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
            }

            Box(
                modifier = Modifier
                    .size(204.dp)
                    .clickable { if (!timer.isRunning) showGoalDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(184.dp)) {
                    val stroke = 20.dp.toPx()
                    drawArc(
                        color = Color(0xFF272926),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (progress > 0f) {
                        drawArc(
                            color = RegainColors.Green,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }

                // Top 12-o'clock green circle with arrow
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-2).dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(RegainColors.GreenBright),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val centerPrimary = if (timer.isRunning) {
                        val sec = if (timer.mode == TimerMode.STOPWATCH) timer.elapsedSeconds else timer.remainingSeconds
                        formatClock(sec)
                    } else {
                        formatDurationShort(state.stats.todayFocusMinutes)
                    }
                    val centerSub = if (timer.isRunning) {
                        val phaseStr = if (timer.mode == TimerMode.POMODORO) {
                            if (timer.phase == TimerPhase.FOCUS) "Focusing" else "Break"
                        } else timer.mode.label
                        if (timer.isStrictMode) "$phaseStr • Ultra Focus" else phaseStr
                    } else {
                        "Focus goal ${goalMinutes / 60}h"
                    }

                    Text(
                        text = centerPrimary,
                        color = RegainColors.TextPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = centerSub,
                        color = RegainColors.TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Screen Time Card (matches Screenshot 2)
            Surface(
                color = RegainColors.Card,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showScreenTimeDialog = true }
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = formatDurationShort(totalScreenMinutes),
                                color = RegainColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Screen Time",
                                color = RegainColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = RegainColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    // Multi-segment horizontal bar (green focus + orange screen time + dark track)
                    val focusRatio = (state.stats.todayFocusMinutes.toFloat() / 480f).coerceIn(0.06f, 0.35f)
                    val screenRatio = (totalScreenMinutes.toFloat() / 480f).coerceIn(0.10f, 0.60f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF2B2E29)),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(focusRatio)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(RegainColors.Green)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(screenRatio)
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(RegainColors.Orange)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Suggested schedule carousel
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Suggested schedule",
                    color = RegainColors.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 12.dp)
                ) {
                    itemsIndexed(suggested) { _, item ->
                        Surface(
                            color = RegainColors.Card,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.width(300.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        color = RegainColors.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.subtitle,
                                        color = RegainColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(RegainColors.CardElevated)
                                        .clickable {
                                            repo.upsertSchedule(
                                                FocusSchedule(
                                                    name = item.name,
                                                    startMinuteOfDay = item.startMin,
                                                    endMinuteOfDay = item.endMin,
                                                    daysOfWeek = setOf(
                                                        Calendar.MONDAY,
                                                        Calendar.TUESDAY,
                                                        Calendar.WEDNESDAY,
                                                        Calendar.THURSDAY,
                                                        Calendar.FRIDAY
                                                    ),
                                                    strictMode = true,
                                                    enabled = true
                                                )
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add schedule",
                                        tint = RegainColors.TextPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(110.dp))
        }

        // Floating "Start focus timer" white pill at bottom (matches Screenshot 2)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            if (!timer.isRunning) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable { showTimerSheet = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Start focus timer",
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RegainColors.GreenBright),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Start",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = if (strictLocked) RegainColors.CardElevated else Color.White,
                    shape = RoundedCornerShape(36.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clickable(enabled = !strictLocked) { FocusTimerService.stop(context) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 24.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (strictLocked) "Ultra Focus locked" else "Stop focus timer",
                            color = if (strictLocked) RegainColors.TextPrimary else Color.Black,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (strictLocked) RegainColors.Yellow else RegainColors.Red),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (strictLocked) Icons.Default.Lock else Icons.Default.Stop,
                                contentDescription = null,
                                tint = if (strictLocked) Color.Black else Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Start Focus Timer Bottom Sheet (matches Screenshot 5)
    if (showTimerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTimerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF141613)
        ) {
            StartTimerBottomSheetContent(
                state = state,
                repo = repo,
                onOpenBlockedApps = { showBlockedPicker = true },
                onContinue = {
                    val now = System.currentTimeMillis()
                    repo.updateTimerState {
                        val total = when (it.mode) {
                            TimerMode.POMODORO -> it.pomodoroWorkMinutes * 60
                            TimerMode.COUNTDOWN -> it.countdownMinutes * 60
                            TimerMode.STOPWATCH -> 0
                        }
                        it.copy(
                            isRunning = true,
                            phase = TimerPhase.FOCUS,
                            remainingSeconds = total,
                            totalSeconds = total,
                            elapsedSeconds = 0,
                            startEpochMillis = now,
                            endEpochMillis = if (it.mode == TimerMode.STOPWATCH) 0L else now + total * 1000L
                        )
                    }
                    FocusTimerService.start(context)
                    showTimerSheet = false
                }
            )
        }
    }

    if (showBlockedPicker) {
        BlockedAppsPickerDialog(
            state = state,
            repo = repo,
            apps = apps,
            onDismiss = { showBlockedPicker = false }
        )
    }

    if (showPermissions) {
        PermissionsSetupDialog(onDismiss = { showPermissions = false })
    }

    if (showScreenTimeDialog) {
        AlertDialog(
            onDismissRequest = { showScreenTimeDialog = false },
            containerColor = RegainColors.Card,
            title = { Text("Today's Screen Time", color = RegainColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    apps.take(6).forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AppIconImage(packageName = app.packageName, size = 28.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.appName, color = RegainColors.TextPrimary, modifier = Modifier.weight(1f))
                            Text(
                                text = formatDurationShort(app.todayUsageMinutes),
                                color = RegainColors.TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScreenTimeDialog = false }) {
                    Text("Close", color = RegainColors.Green)
                }
            }
        )
    }

    if (showGoalDialog) {
        val goals = listOf(2, 4, 6, 8, 10, 12)
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            containerColor = RegainColors.Card,
            title = { Text("Daily Focus Goal", color = RegainColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    goals.forEach { hours ->
                        Surface(
                            color = RegainColors.CardElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    repo.setDailyFocusGoalMinutes(hours * 60)
                                    showGoalDialog = false
                                }
                        ) {
                            Text(
                                text = "$hours hours / day",
                                color = RegainColors.TextPrimary,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoalDialog = false }) {
                    Text("Cancel", color = RegainColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun StartTimerBottomSheetContent(
    state: RegainState,
    repo: FocusRepository,
    onOpenBlockedApps: () -> Unit,
    onContinue: () -> Unit
) {
    val timer = state.timerState
    val focusDurations = listOf(25, 45, 60, 120, 180, 240)
    val breakCounts = listOf(0, 1, 2, 3, 4)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Segmented mode selector: Timer | Stopwatch | Pomodoro
        Surface(
            color = RegainColors.Card,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp)
            ) {
                TimerMode.entries.forEach { mode ->
                    val selected = timer.mode == mode
                    Surface(
                        color = if (selected) RegainColors.GreenDarkBg else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                repo.updateTimerState {
                                    val sec = when (mode) {
                                        TimerMode.POMODORO -> it.pomodoroWorkMinutes * 60
                                        TimerMode.COUNTDOWN -> it.countdownMinutes * 60
                                        TimerMode.STOPWATCH -> 0
                                    }
                                    it.copy(
                                        mode = mode,
                                        phase = TimerPhase.FOCUS,
                                        remainingSeconds = sec,
                                        elapsedSeconds = 0,
                                        totalSeconds = sec
                                    )
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) RegainColors.GreenBright else RegainColors.TextPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // Focus time & Break card
        if (timer.mode != TimerMode.STOPWATCH) {
            Surface(
                color = RegainColors.Card,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    val currentMinutes = if (timer.mode == TimerMode.POMODORO) {
                        timer.pomodoroWorkMinutes
                    } else {
                        timer.countdownMinutes
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextIdx = (focusDurations.indexOf(currentMinutes) + 1) % focusDurations.size
                                val nextMin = focusDurations[nextIdx]
                                repo.updateTimerState {
                                    if (it.mode == TimerMode.POMODORO) {
                                        it.copy(
                                            pomodoroWorkMinutes = nextMin,
                                            remainingSeconds = nextMin * 60,
                                            totalSeconds = nextMin * 60
                                        )
                                    } else {
                                        it.copy(
                                            countdownMinutes = nextMin,
                                            remainingSeconds = nextMin * 60,
                                            totalSeconds = nextMin * 60
                                        )
                                    }
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Focus time", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatFocusDurationLabel(currentMinutes),
                                color = RegainColors.TextSecondary
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = RegainColors.TextSecondary
                            )
                        }
                    }

                    HorizontalDivider(color = RegainColors.Border)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val nextIdx = (breakCounts.indexOf(timer.breakCount) + 1) % breakCounts.size
                                repo.updateTimerState { it.copy(breakCount = breakCounts[nextIdx]) }
                            }
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Break", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (timer.mode == TimerMode.POMODORO) {
                                    "${timer.pomodoroBreakMinutes} min"
                                } else {
                                    "${timer.breakCount} breaks"
                                },
                                color = RegainColors.TextSecondary
                            )
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = RegainColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Blocked apps & Ultra focus row (matches Screenshot 5)
        BlockedAppsAndUltraFocusRow(
            blockedPackages = state.blockedPackages,
            ultraFocusEnabled = timer.isStrictMode,
            onBlockedAppsClick = onOpenBlockedApps,
            onUltraFocusToggle = {
                repo.updateTimerState { it.copy(isStrictMode = !it.isStrictMode) }
            }
        )

        // Continue white pill CTA
        Button(
            onClick = onContinue,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text("Continue", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}

private fun formatClock(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

private fun formatDurationShort(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

private fun formatFocusDurationLabel(minutes: Int): String {
    return if (minutes >= 60 && minutes % 60 == 0) {
        val h = minutes / 60
        if (h == 1) "1 hour" else "$h hours"
    } else {
        "$minutes min"
    }
}
