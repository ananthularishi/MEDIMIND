package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MedicationLog
import com.example.data.Medicine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DashboardScreen(
    viewModel: MediMindViewModel,
    onTabChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val medicines by viewModel.medicines.collectAsState()
    val logs by viewModel.logsForSelectedDate.collectAsState()
    val userName by viewModel.userName.collectAsState()

    // 1. Calculate dynamic, reactive daily progress stats
    val todaySchedule = remember(medicines, logs) {
        val list = mutableListOf<ScheduledMedItem>()
        medicines.forEach { med ->
            val time = med.getFormattedTime()
            val medLog = logs.firstOrNull { it.medicineId == med.id && it.scheduledTime == time }
            list.add(ScheduledMedItem(med, time, medLog))
        }
        // Sort by actual time (24h)
        list.sortBy { it.medicine.get24HourTime().let { (h, m) -> h * 60 + m } }
        list
    }

    val totalCount = todaySchedule.size
    val takenCount = todaySchedule.count { it.log?.status == "TAKEN" }
    val missedCount = todaySchedule.count { it.log?.status == "SKIPPED" }
    val soonCount = totalCount - takenCount - missedCount
    val complianceRate = if (totalCount == 0) 100 else (takenCount * 100) / totalCount

    // Today's date formatting
    val todayFormattedDate = remember {
        val sdf = SimpleDateFormat("EEEE, MMMM dd", Locale.getDefault())
        "🗓️ " + sdf.format(Date())
    }

    // Modal view states for interactive details
    var showCareHelper by remember { mutableStateOf(false) }
    var showNotificationsDrawer by remember { mutableStateOf(false) }

    // Dynamically resolve user initials
    val initials = remember(userName) {
        val parts = userName.trim().split("\\s+".toRegex())
        if (parts.size >= 2) {
            "${parts[0].firstOrNull()?.uppercase() ?: ""}${parts[1].firstOrNull()?.uppercase() ?: ""}"
        } else if (parts.isNotEmpty()) {
            parts[0].take(2).uppercase()
        } else {
            "P"
        }
    }

    // Dynamic system notifications based on live logs / low stock levels
    val systemNotifications = remember(medicines, logs, userName) {
        val list = mutableListOf<NotificationModel>()
        
        // Live low stock alerts
        medicines.filter { it.totalTablets <= it.refillThreshold }.forEach { med ->
            list.add(
                NotificationModel(
                    title = "Stock Alert: ${med.name}",
                    desc = "Your capsule count is low (${med.totalTablets} left). Click REFILL on the dashboard to restock.",
                    timeStr = "Active"
                )
            )
        }
        
        // Active taken logs
        logs.take(5).forEach { log ->
            val simpleTime = try {
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(log.timestamp))
            } catch (e: Exception) {
                "Recent"
            }
            val descText = when (log.status) {
                "TAKEN" -> "$userName, your dose scheduled for ${log.scheduledTime} was successfully recorded."
                "SNOOZED" -> "Your dose scheduled for ${log.scheduledTime} was snoozed as requested."
                "SKIPPED" -> "Your dose scheduled for ${log.scheduledTime} was skipped."
                else -> "Status: ${log.status}"
            }
            list.add(
                NotificationModel(
                    title = "${log.medicineName} Logged",
                    desc = descText,
                    timeStr = simpleTime
                )
            )
        }
        
        if (list.isEmpty()) {
            list.add(
                NotificationModel(
                    title = "System Synced",
                    desc = "No stock alerts or recent medication logs detected for today, $userName.",
                    timeStr = "Now"
                )
            )
        }
        list
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- CUSTOM HEADER ROW (Screen 1 styling) ---
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Styled Senior Citizen Avatar
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Text(
                                    text = initials,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 20.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(14.dp))
                        
                        Column {
                            Text(
                                text = "Good morning,",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = userName,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = todayFormattedDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    // Notification Bell with badge
                    IconButton(
                        onClick = { showNotificationsDrawer = true },
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Alert notifications",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            // Red notification dot
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                                    .align(Alignment.TopEnd)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                    }
                }
            }
        }

        // --- TODAY'S PROGRESS VIEW ---
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(
                        width = 1.dp,
                        color = Color.LightGray.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .testTag("adherence_widget")
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Today's Progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (totalCount == 0) "No doses scheduled yet" else "Keep up the medication times!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Compact Adherence Badge Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$complianceRate% Done",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Linear accessibility progress indicator
                    LinearProgressIndicator(
                        progress = { complianceRate.toFloat() / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Adherence numbers split cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCard(modifier = Modifier.weight(1f), title = "Total", value = "$totalCount", icon = Icons.Default.MedicalServices, color = MaterialTheme.colorScheme.primary)
                        StatCard(modifier = Modifier.weight(1f), title = "Taken", value = "$takenCount", icon = Icons.Default.CheckCircle, color = Color(0xFF2E7D32))
                        StatCard(modifier = Modifier.weight(1f), title = "Soon", value = "$soonCount", icon = Icons.Default.AccessTime, color = Color(0xFFEF6C00))
                        StatCard(modifier = Modifier.weight(1f), title = "Missed", value = "$missedCount", icon = Icons.Default.Warning, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        // --- LOW STOCK ALERT LEVEL ROW (If any medications are below refill thresholds) ---
        val lowStockMedicines = medicines.filter { it.totalTablets <= it.refillThreshold }
        if (lowStockMedicines.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "REFILL ASSISTANT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    lowStockMedicines.forEach { med ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = "Refill Alert",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = med.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Only ${med.totalTablets} left (Limit: ${med.refillThreshold})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        viewModel.refillMedicine(med, 30)
                                        viewModel.ttsHelper.speak("Restocked ${med.name} with thirty tablets.", viewModel.voiceLang.value, viewModel.voiceSpeed.value)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "REFILL", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- ROUNDED QUICK ACTIONS (Screen 1 styling) ---
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "QUICK ACTIONS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.outline,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    QuickActionCircleBtn(
                        label = "Add",
                        icon = Icons.Default.Add,
                        isActive = true,
                        onClick = {
                            viewModel.showAddFormTrigger.value = true
                            onTabChange("medicines")
                        }
                    )
                    QuickActionCircleBtn(
                        label = "Scan",
                        icon = Icons.Default.QrCodeScanner,
                        onClick = { onTabChange("scan") }
                    )
                    QuickActionCircleBtn(
                        label = "Schedule",
                        icon = Icons.Default.CalendarToday,
                        onClick = { onTabChange("history") }
                    )
                    QuickActionCircleBtn(
                        label = "Care",
                        icon = Icons.Default.Favorite,
                        onClick = { showCareHelper = true }
                    )
                }
            }
        }

        // --- UPCOMING DOSES HEADING ---
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming Doses",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground
                )

                TextButton(onClick = { onTabChange("history") }) {
                    Text(text = "See all", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // --- LIST OF SCHEDULED MEDS ---
        if (todaySchedule.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            modifier = Modifier.size(54.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No doses scheduled",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "You're all set! Click '+' above to schedule medication reminders.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(todaySchedule) { scheduleItem ->
                DoseScheduleCard(
                    scheduleItem = scheduleItem,
                    onTakeClick = { viewModel.markTaken(scheduleItem.medicine, scheduleItem.time) },
                    onTriggerTestReminder = { viewModel.triggerReminder(scheduleItem.medicine, scheduleItem.time) }
                )
            }
        }
    }

    // --- INTERACTIVE SENIOR SUPPORT DIALOG (Care Suite) ---
    if (showCareHelper) {
        AlertDialog(
            onDismissRequest = { showCareHelper = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "Senior Care & Support", fontWeight = FontWeight.Black, fontSize = 20.sp)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Access quick safety hotlines and support contacts below. Tap a contact to trigger a safety announcement.",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )

                    // Caregiver contact card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.ttsHelper.speak("Alerting Primary Caregiver John. Sending medical check request.", viewModel.voiceLang.value, viewModel.voiceSpeed.value)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("John W. (Caregiver / Son)", fontWeight = FontWeight.Bold)
                                Text("Tap to alert / send SMS", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Doctor contact card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.ttsHelper.speak("Connecting with Clinic Doctor Robertson office.", viewModel.voiceLang.value, viewModel.voiceSpeed.value)
                            }
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Dr. Robertson (Primary Care Clinic)", fontWeight = FontWeight.Bold)
                                Text("Tap to generate voice calling assist", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    // Senior Wellness advice block
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("👴 Senior Health Tip of the Day", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Always consume ample amounts of water with capsule pills. Avoid caffeine right before sleeping to guarantee optimum recovery cycles.",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCareHelper = false }) {
                    Text("DONE", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    // --- NOTIFICATIONS BOX ---
    if (showNotificationsDrawer) {
        AlertDialog(
            onDismissRequest = { showNotificationsDrawer = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Safety Notification Inbox", fontWeight = FontWeight.Black)
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    systemNotifications.forEach { item ->
                        NotificationItemRow(title = item.title, desc = item.desc, timeStr = item.timeStr)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDrawer = false }) {
                    Text("CLOSE", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: ImageVector,
    color: Color
) {
    val containerBg = color.copy(alpha = 0.08f)
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerBg),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .padding(vertical = 14.dp, horizontal = 4.dp)
                .fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                color = Color.DarkGray,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun QuickActionCircleBtn(
    label: String,
    icon: ImageVector,
    isActive: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(
                    if (isActive) MaterialTheme.colorScheme.primary 
                    else Color(0xFFF0FDF4) // Soft green tint
                )
                .border(
                    width = 1.dp,
                    color = if (isActive) Color.Transparent else Color(0xFFDCFCE7),
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun DoseScheduleCard(
    scheduleItem: ScheduledMedItem,
    onTakeClick: () -> Unit,
    onTriggerTestReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val medicine = scheduleItem.medicine
    val time = scheduleItem.time
    val log = scheduleItem.log

    val isTaken = log?.status == "TAKEN"
    val isSkipped = log?.status == "SKIPPED"

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isTaken) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .border(
                width = 1.dp,
                color = if (isTaken) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Colored representation of medicine category on left
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isTaken) MaterialTheme.colorScheme.outlineVariant
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                ) {
                    Icon(
                        imageVector = when (medicine.medicineType.lowercase()) {
                            "capsule" -> Icons.Default.MedicalServices
                            "syrup" -> Icons.Default.Vaccines
                            "injection" -> Icons.Default.CompassCalibration
                            else -> Icons.Default.LocalPharmacy
                        },
                        contentDescription = null,
                        tint = if (isTaken) Color.Gray else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Metadata Details
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = medicine.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isTaken) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f) else MaterialTheme.colorScheme.onSurface
                        )
                        if (medicine.isCritical) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = "Critical Warning",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = "${medicine.dosage} • ${medicine.instructions.ifBlank { "take with water" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Yellow / Green beautiful pill indicator
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isTaken) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isTaken) Icons.Default.Check else Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = if (isTaken) Color(0xFF2E7D32) else Color(0xFFE65100),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isTaken) "Taken • $time" else "scheduled • $time",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isTaken) Color(0xFF2E7D32) else Color(0xFFE65100)
                            )
                        }
                    }
                }
            }

            // Quick trigger button or direct log check action
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Test alarm trigger
                IconButton(
                    onClick = onTriggerTestReminder,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Trigger test alarm simulation",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                if (isTaken) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Success",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (isSkipped) {
                    Text(
                        text = "SKIPPED",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                } else {
                    IconButton(
                        onClick = onTakeClick,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItemRow(title: String, desc: String, timeStr: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(text = timeStr, fontSize = 10.sp, color = Color.Gray)
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = desc, fontSize = 11.sp, color = Color.Gray)
        }
    }
}

data class ScheduledMedItem(
    val medicine: Medicine,
    val time: String,
    val log: MedicationLog?
)

data class NotificationModel(
    val title: String,
    val desc: String,
    val timeStr: String
)
