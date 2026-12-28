package com.regainfree.app.ui.screens

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.data.FocusSchedule
import com.regainfree.app.data.InstalledAppInfo
import com.regainfree.app.data.RegainState
import com.regainfree.app.ui.components.BlockedAppsAndUltraFocusRow
import com.regainfree.app.ui.components.BlockedAppsPickerDialog
import com.regainfree.app.ui.components.RegainBackgroundGlow
import com.regainfree.app.ui.theme.RegainColors
import com.regainfree.app.util.UsageStatsHelper
import java.util.Calendar

private data class ScheduleTemplate(
    val name: String,
    val startMin: Int,
    val endMin: Int,
    val subtitle: String
)

@Composable
fun SchedulesScreen(
    state: RegainState,
    repo: FocusRepository
) {
    var editingSchedule by remember { mutableStateOf<FocusSchedule?>(null) }

    if (editingSchedule != null) {
        StudyScheduleEditor(
            initial = editingSchedule!!,
            state = state,
            repo = repo,
            onBack = { editingSchedule = null },
            onSave = { updated ->
                repo.upsertSchedule(updated)
                editingSchedule = null
            }
        )
        return
    }

    val templates = remember {
        listOf(
            ScheduleTemplate("Morning Study", 6 * 60, 8 * 60, "06:00 AM - 08:00 AM | Mon - Fri"),
            ScheduleTemplate("Evening Study", 18 * 60, 20 * 60, "06:00 PM - 08:00 PM | Mon - Fri"),
            ScheduleTemplate("Deep Work", 14 * 60, 17 * 60, "02:00 PM - 05:00 PM | Mon - Fri")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RegainColors.Background)
    ) {
        RegainBackgroundGlow()

        if (state.schedules.isEmpty()) {
            // Matches Screenshot 6
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(80.dp))

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Create your\nstudy schedule",
                        color = RegainColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 32.sp
                    )
                    Spacer(modifier = Modifier.height(28.dp))

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(templates) { tpl ->
                            Surface(
                                color = RegainColors.Card,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.width(305.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.name,
                                            color = RegainColors.TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = tpl.subtitle,
                                            color = RegainColors.TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE5F0DC))
                                            .clickable {
                                                editingSchedule = FocusSchedule(
                                                    name = tpl.name,
                                                    startMinuteOfDay = tpl.startMin,
                                                    endMinuteOfDay = tpl.endMin
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Use template",
                                            tint = Color.Black,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { editingSchedule = FocusSchedule() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .padding(bottom = 24.dp)
                        .height(54.dp)
                        .width(210.dp)
                ) {
                    Text("Create Schedule", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "Schedule",
                    color = RegainColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.schedules, key = { it.id }) { schedule ->
                        val isActiveNow = schedule.isActiveAt()
                        val isLocked = isActiveNow && schedule.strictMode

                        Surface(
                            color = if (isActiveNow) RegainColors.CardGreenTint else RegainColors.Card,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLocked) { editingSchedule = schedule }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = schedule.name,
                                            color = RegainColors.TextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 16.sp
                                        )
                                        if (isLocked) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "Locked",
                                                tint = RegainColors.Yellow,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${schedule.formatTimeRange()}  |  ${formatDaysShort(schedule.daysOfWeek)}",
                                        color = RegainColors.TextSecondary,
                                        fontSize = 12.sp
                                    )
                                    if (isLocked) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Active & Locked (Ultra Focus)",
                                            color = RegainColors.Yellow,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Switch(
                                    checked = schedule.enabled,
                                    enabled = !isLocked,
                                    onCheckedChange = { enabled ->
                                        repo.upsertSchedule(schedule.copy(enabled = enabled))
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = RegainColors.Green
                                    )
                                )

                                IconButton(
                                    enabled = !isLocked,
                                    onClick = { repo.deleteSchedule(schedule.id) }
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = if (isLocked) RegainColors.Border else RegainColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { editingSchedule = FocusSchedule() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                        .height(54.dp)
                ) {
                    Text("Create Schedule", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun StudyScheduleEditor(
    initial: FocusSchedule,
    state: RegainState,
    repo: FocusRepository,
    onBack: () -> Unit,
    onSave: (FocusSchedule) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial.name) }
    var startMin by remember { mutableIntStateOf(initial.startMinuteOfDay) }
    var endMin by remember { mutableIntStateOf(initial.endMinuteOfDay) }
    var days by remember { mutableStateOf(initial.daysOfWeek) }
    var alarmReminder by remember { mutableStateOf(initial.alarmReminder) }
    var breakMinutes by remember { mutableIntStateOf(initial.breakMinutes) }
    var breakCount by remember { mutableIntStateOf(initial.breakCount) }
    var strictMode by remember { mutableStateOf(initial.strictMode) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showBlockedPicker by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }

    LaunchedEffect(Unit) {
        apps = UsageStatsHelper.getInstalledUserApps(context)
    }

    val dayButtons = listOf(
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "S"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RegainColors.Background)
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Top Bar: < Study Schedule [pencil]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = RegainColors.TextPrimary
                )
            }
            Text(
                text = name,
                color = RegainColors.TextPrimary,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = { showRenameDialog = true }) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Rename",
                    tint = RegainColors.TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Time & Active Days Card (matches Screenshot 1)
            Surface(
                color = RegainColors.Card,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(RegainColors.TextSecondary)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("From", color = RegainColors.TextSecondary, fontSize = 14.sp)
                        }
                        Surface(
                            color = RegainColors.CardElevated,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> startMin = h * 60 + m },
                                    startMin / 60,
                                    startMin % 60,
                                    false
                                ).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = FocusSchedule.formatMinute12h(startMin),
                                    color = RegainColors.TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = RegainColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("To", color = RegainColors.TextSecondary, fontSize = 14.sp)
                        }
                        Surface(
                            color = RegainColors.CardElevated,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> endMin = h * 60 + m },
                                    endMin / 60,
                                    endMin % 60,
                                    false
                                ).show()
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = FocusSchedule.formatMinute12h(endMin),
                                    color = RegainColors.TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = RegainColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    HorizontalDivider(color = RegainColors.Border)
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Active days", color = RegainColors.TextPrimary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        dayButtons.forEach { (dayInt, letter) ->
                            val selected = dayInt in days
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) RegainColors.GreenDarkBg else RegainColors.CardElevated)
                                    .clickable {
                                        days = if (selected) days - dayInt else days + dayInt
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    color = if (selected) RegainColors.GreenBright else RegainColors.TextSecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            // Alarm Reminder card
            Surface(
                color = RegainColors.Card,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF4A2511)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = RegainColors.Orange)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Alarm Reminder",
                            color = RegainColors.TextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                    }
                    Switch(
                        checked = alarmReminder,
                        onCheckedChange = { alarmReminder = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = RegainColors.Green
                        )
                    )
                }
            }

            // Breaks card
            Surface(
                color = RegainColors.Card,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        breakCount = (breakCount + 1) % 6
                        if (breakCount == 0) breakCount = 1
                    }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Breaks", color = RegainColors.TextPrimary, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "$breakMinutes min • $breakCount breaks",
                            color = RegainColors.TextSecondary,
                            fontSize = 14.sp
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = RegainColors.TextSecondary
                        )
                    }
                }
            }

            // Blocked apps & Ultra focus cards
            BlockedAppsAndUltraFocusRow(
                blockedPackages = state.blockedPackages,
                ultraFocusEnabled = strictMode,
                onBlockedAppsClick = { showBlockedPicker = true },
                onUltraFocusToggle = { strictMode = !strictMode }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Save white pill CTA
        Button(
            onClick = {
                onSave(
                    initial.copy(
                        name = name.trim().ifEmpty { "Study Schedule" },
                        startMinuteOfDay = startMin,
                        endMinuteOfDay = endMin,
                        daysOfWeek = days,
                        strictMode = strictMode,
                        alarmReminder = alarmReminder,
                        breakMinutes = breakMinutes,
                        breakCount = breakCount,
                        enabled = true
                    )
                )
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp)
                .height(54.dp)
        ) {
            Text("Save", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }

    if (showRenameDialog) {
        var tempName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = RegainColors.Card,
            title = { Text("Rename Schedule", color = RegainColors.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    name = tempName.trim().ifEmpty { "Study Schedule" }
                    showRenameDialog = false
                }) { Text("Save", color = RegainColors.Green) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel", color = RegainColors.TextSecondary) }
            }
        )
    }

    if (showBlockedPicker) {
        BlockedAppsPickerDialog(
            state = state,
            repo = repo,
            apps = apps,
            onDismiss = { showBlockedPicker = false }
        )
    }
}

private fun formatDaysShort(days: Set<Int>): String {
    val map = mapOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun"
    )
    val ordered = listOf(
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY,
        Calendar.SATURDAY,
        Calendar.SUNDAY
    ).filter { it in days }
    if (ordered.size == 5 && Calendar.SATURDAY !in days && Calendar.SUNDAY !in days) return "Mon - Fri"
    if (ordered.size == 7) return "Every day"
    return ordered.joinToString(", ") { map[it] ?: "" }
}
