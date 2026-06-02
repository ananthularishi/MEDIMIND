package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MediMindViewModel,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val medicines by viewModel.medicines.collectAsState()

    val fontScaleValue by viewModel.fontScale.collectAsState()
    val highContrastValue by viewModel.highContrast.collectAsState()
    val darkThemeValue by viewModel.darkTheme.collectAsState()
    val voiceLangValue by viewModel.voiceLang.collectAsState()
    val voiceSpeedValue by viewModel.voiceSpeed.collectAsState()
    val globalSnoozeValue by viewModel.globalSnoozeEnabled.collectAsState()
    val userNameValue by viewModel.userName.collectAsState()

    var nameInput by remember(userNameValue) { mutableStateOf(userNameValue) }
    var showLangSelector by remember { mutableStateOf(false) }
    var simulationActive by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // --- PREMIUM CURVED GREEN HEADER (Settings styling) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(MaterialTheme.colorScheme.primary)
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Settings",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Configure accessibility & profile preferences",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // --- USER PROFILE SETTINGS ---
            Text(
                text = "USER PROFILE DETAILS",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.LightGray.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Patient Nickname / Name", fontWeight = FontWeight.Bold)
                    }

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = {
                            nameInput = it
                            viewModel.updateUserName(it)
                        },
                        placeholder = { Text("Enter patient name...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("user_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = Color.LightGray
                        )
                    )
                    Text("Updates welcome headers and system announcements dynamically.", fontSize = 11.sp, color = Color.Gray)
                }
            }

            // --- SENIOR ACCESSIBILITY SUITE ---
            Text(
                text = "SENIOR ACCESSIBILITY SUITE",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.LightGray.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // High contrast switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("High Contrast Mode", fontWeight = FontWeight.Bold)
                            Text("Maximizes accessibility visual weighting", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = highContrastValue,
                        onCheckedChange = { viewModel.updateHighContrast(it) },
                        modifier = Modifier.testTag("high_contrast_switch")
                    )
                }

                Divider()

                // Snooze toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Snooze, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Snooze Reminders", fontWeight = FontWeight.Bold)
                            Text("Allows snoozing upcoming active doses", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                    Switch(
                        checked = globalSnoozeValue,
                        onCheckedChange = { viewModel.updateGlobalSnooze(it) },
                        modifier = Modifier.testTag("snooze_switch")
                    )
                }

                Divider()

                // Font modifier slider
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.TextFormat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Responsive Font Scaling", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = fontScaleValue,
                        onValueChange = { viewModel.updateFontScale(it) },
                        valueRange = 1.0f..1.5f,
                        steps = 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Normal (1.0x)", fontSize = 11.sp, color = Color.Gray)
                        Text("Large (1.25x)", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                        Text("Extra Large (1.5x)", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // --- VOCAL SYNTHESIS SUITE ---
        Text(
            text = "SPEECH ANNOUNCEMENTS CONFIG",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp
        )

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.LightGray.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                
                // Speaker language dropdown mimicking
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLangSelector = !showLangSelector },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Speech Speaker Language", fontWeight = FontWeight.Bold)
                            Text(
                                text = when (voiceLangValue) {
                                    "hi" -> "Hindi (भारत)"
                                    "te" -> "Telugu (తెలుగు)"
                                    else -> "English (US)"
                                },
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Icon(imageVector = if (showLangSelector) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null)
                }

                if (showLangSelector) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    ) {
                        listOf("en" to "English (US)", "hi" to "Hindi (भारत)", "te" to "Telugu (తెలుగు)").forEach { (code, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.updateVoiceLang(code)
                                        showLangSelector = false
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, fontWeight = if (voiceLangValue == code) FontWeight.Bold else FontWeight.Normal)
                                if (voiceLangValue == code) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                Divider()

                // Speed factor adjusting
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Vocal Speech Rate", fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = voiceSpeedValue,
                        onValueChange = { viewModel.updateVoiceSpeed(it) },
                        valueRange = 0.8f..1.4f
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Slow (${String.format("%.1f", voiceSpeedValue)}x)", fontSize = 11.sp, color = Color.Gray)
                        Text("Normal (1.0x)", fontSize = 11.sp, color = Color.Gray)
                        Text("Fast (1.4x)", fontSize = 11.sp, color = Color.Gray)
                    }
                }

                Divider()

                // Test voice synthesis
                Button(
                    onClick = {
                        val testMsg = when (voiceLangValue) {
                            "hi" -> "नमस्ते! मेडीमाइंड में आपका स्वागत है, आपकी सुरक्षित दवा नियंत्रण साथी।"
                            "te" -> "నమస్తే! మెడిమైండ్‌కు స్వాగతం, మీ సురక్షిత మందుల నిర్వాహకుడు."
                            else -> "Greetings! Welcome to MediMind, your assistant for safe medication control."
                        }
                        viewModel.ttsHelper.speak(testMsg, voiceLangValue, voiceSpeedValue)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Default.VolumeUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("TEST VOICE READING", fontWeight = FontWeight.Bold)
                }
            }
        }

        // --- TEST LAB REMINDERS SIMULATION ---
        Text(
            text = "SIMULATION TESTING LAB",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 1.sp
        )

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Launch Test Reminder Simulator",
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Simulate an incoming prescription reminder in 2 seconds. Demonstrates TTS, overlays, big touch panels, and accessibility configurations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = {
                        coroutineScope.launch {
                            simulationActive = true
                            delay(2000)
                            simulationActive = false
                            val meds = medicines
                            if (meds.isNotEmpty()) {
                                viewModel.triggerReminder(meds.first(), "08:00")
                            } else {
                                android.widget.Toast.makeText(
                                    viewModel.getApplication(),
                                    "Please add a medication first to trigger simulation.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("simulate_alarm_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    enabled = !simulationActive
                ) {
                    if (simulationActive) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("TRIGGER SIMULATION NOW", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}
}
