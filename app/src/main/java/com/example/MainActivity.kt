package com.example

import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.*
import com.example.ui.theme.MyApplicationTheme
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri

class MainActivity : ComponentActivity() {
    private val viewModel: MediMindViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle intent from AlarmReceiver
        val triggerId = intent.getIntExtra("trigger_reminder_id", -1)
        if (triggerId != -1) {
            viewModel.checkIntentForReminder(triggerId)
        }

        setContent {
            val context = LocalContext.current
            val highContrast by viewModel.highContrast.collectAsState()
            val darkTheme by viewModel.darkTheme.collectAsState()
            val fontScale by viewModel.fontScale.collectAsState()

            // Permission handling
            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                // Handle result if needed
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
                
                // For exact alarms on Android 12+
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    if (!alarmManager.canScheduleExactAlarms()) {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.fromParts("package", packageName, null)
                        }
                        context.startActivity(intent)
                    }
                }
            }

            // Dynamic font scale injector
            val currentDensity = LocalDensity.current
            val customDensity = Density(
                density = currentDensity.density,
                fontScale = currentDensity.fontScale * fontScale
            )

            MyApplicationTheme(darkTheme = darkTheme, highContrast = highContrast) {
                CompositionLocalProvider(LocalDensity provides customDensity) {
                    var currentTab by remember { mutableStateOf("dashboard") }

                    val activeReminder by viewModel.activeReminder.collectAsState()
                    val activeReminderTime by viewModel.activeReminderTime.collectAsState()

                    Box(modifier = Modifier.fillMaxSize()) {
                        Scaffold(
                            bottomBar = {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    tonalElevation = 8.dp
                                ) {
                                    NavigationBarItem(
                                        selected = currentTab == "dashboard",
                                        onClick = { currentTab = "dashboard" },
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                                        label = { Text("Home", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == "medicines",
                                        onClick = { currentTab = "medicines" },
                                        icon = { Icon(Icons.Default.MedicalServices, contentDescription = "Medicines") },
                                        label = { Text("Medicines", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == "scan",
                                        onClick = { currentTab = "scan" },
                                        icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Prescription") },
                                        label = { Text("Scanner", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == "history",
                                        onClick = { currentTab = "history" },
                                        icon = { Icon(Icons.Default.History, contentDescription = "History") },
                                        label = { Text("History", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == "settings",
                                        onClick = { currentTab = "settings" },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                        label = { Text("Settings", fontWeight = FontWeight.Bold, fontSize = 11.sp) }
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .background(MaterialTheme.colorScheme.background)
                            ) {
                                when (currentTab) {
                                    "dashboard" -> DashboardScreen(
                                        viewModel = viewModel,
                                        onTabChange = { currentTab = it }
                                    )
                                    "medicines" -> MedicinesScreen(viewModel = viewModel)
                                    "scan" -> ScannerScreen(
                                        viewModel = viewModel,
                                        onNavigateToDashboard = { currentTab = "dashboard" },
                                        onNavigateToMedicines = { currentTab = "medicines" }
                                    )
                                    "history" -> HistoryScreen(viewModel = viewModel)
                                    "settings" -> SettingsScreen(viewModel = viewModel)
                                }
                            }
                        }

                        // Super overlay medication alert shown on top of standard scaffolding!
                        AnimatedVisibility(
                            visible = activeReminder != null,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            if (activeReminder != null) {
                                ReminderOverlay(
                                    viewModel = viewModel,
                                    medicine = activeReminder!!,
                                    scheduledTime = activeReminderTime
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        val triggerId = intent.getIntExtra("trigger_reminder_id", -1)
        if (triggerId != -1) {
            viewModel.checkIntentForReminder(triggerId)
        }
    }
}
