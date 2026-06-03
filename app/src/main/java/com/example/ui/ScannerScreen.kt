package com.example.ui

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.ParsedMedicine
import com.example.data.Medicine

@Composable
fun ScannerScreen(
    viewModel: MediMindViewModel,
    onNavigateToDashboard: () -> Unit,
    onNavigateToMedicines: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ocrState by viewModel.ocrState.collectAsState()
    val context = LocalContext.current
    
    // Check states of scanned items
    var selectedMedicinesMap = remember { mutableStateMapOf<Int, ParsedMedicine>() }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            try {
                viewModel.scanPrescriptionBitmap(bitmap)
            } catch (e: Exception) {
                errorMessage = "Failed to process image: ${e.localizedMessage}"
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, selectedUri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, selectedUri)
                }
                viewModel.scanPrescriptionBitmap(bitmap)
            } catch (e: Exception) {
                Log.e("ScannerScreen", "Failed to load image from gallery", e)
                errorMessage = "Failed to load image from gallery: ${e.localizedMessage}"
            }
        }
    }

    LaunchedEffect(ocrState) {
        if (ocrState is OcrState.Success) {
            selectedMedicinesMap.clear()
            (ocrState as OcrState.Success).parsedMedicines.forEachIndexed { idx, parsed ->
                selectedMedicinesMap[idx] = parsed
            }
        }
    }

    val triggerCamera = {
        try {
            cameraLauncher.launch(null)
        } catch (e: Exception) {
            Log.e("ScannerScreen", "Camera launch error", e)
            errorMessage = "Camera resource is unavailable on this device or emulator. Please try using 'Upload Image' instead."
        }
    }

    val triggerGallery = {
        try {
            galleryLauncher.launch("image/*")
        } catch (e: Exception) {
            Log.e("ScannerScreen", "Gallery launch error", e)
            errorMessage = "Failed to open gallery: ${e.localizedMessage}"
        }
    }

    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = { errorMessage = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Resource Unavailable", fontWeight = FontWeight.Bold)
                }
            },
            text = { Text(errorMessage!!) },
            confirmButton = {
                TextButton(onClick = { errorMessage = null }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(20.dp)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F11))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- SCANNING HEADER ROW (Screen 3 styling) ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateToDashboard,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Scan Medicine",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            IconButton(
                onClick = { },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            ) {
                Icon(Icons.Default.FlashOn, contentDescription = "Flash Toggle", tint = Color.White)
            }
        }

        // Action Viewport or State displays
        when (ocrState) {
            is OcrState.Idle -> {
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // --- CAMERA VIEWPORT WITH SCANNING GLOW ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF1B1B1E))
                            .border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp))
                            .clickable { triggerCamera() },
                        contentAlignment = Alignment.Center
                    ) {
                        // High-contrast scanning frame outline with green corners
                        Box(
                            modifier = Modifier
                                .size(width = 250.dp, height = 250.dp)
                                .border(2.dp, Color(0xFF13C25D), RoundedCornerShape(20.dp))
                                .padding(12.dp)
                        ) {
                            // Glowing scanning laser line animation simulation
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .align(Alignment.Center)
                                    .background(
                                        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF13C25D).copy(alpha = 0.1f),
                                                Color(0xFF13C25D),
                                                Color(0xFF13C25D).copy(alpha = 0.1f)
                                            )
                                        )
                                    )
                            )
                        }

                        // Tap overlay
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "TAP VIEWPORT TO TAKE PHOTO",
                                color = Color.White.copy(alpha = 0.7f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Text(
                        text = "Align the barcode/prescription within the frame",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    // Side-by-side Actions (Upload vs Enter Manually)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { triggerGallery() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C2C2E)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Icon(imageVector = Icons.Default.FileUpload, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Image", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Button(
                            onClick = {
                                viewModel.showAddFormTrigger.value = true
                                viewModel.ttsHelper.speak("Direct manual entry requested.", viewModel.voiceLang.value, viewModel.voiceSpeed.value)
                                onNavigateToMedicines()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF13C25D)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Enter Manually", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // --- RECENT SCANS LIST (From Mockup bottom section) ---
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Scans",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.5f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Amoxicillin Mock tag
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFE8F9EE)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color(0xFF13C25D), modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Amoxicillin", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Pill Extract", color = Color.Gray, fontSize = 10.sp)
                                    }
                                }
                            }

                            // Vitamin D3 Mock tag
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E22)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFFF3E0)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.LocalPharmacy, contentDescription = null, tint = Color(0xFFF0932B), modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Vitamin D3", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("Liquid Extract", color = Color.Gray, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            is OcrState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp), strokeWidth = 4.dp, color = Color(0xFF13C25D))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Reading prescription with Gemini AI OCR...", fontWeight = FontWeight.Black, color = Color.White)
                        Text("Extracting medicine names, dosages, intervals...", fontSize = 12.sp, color = Color.Gray)
                    }
                }
            }
            is OcrState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Extraction Failed", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text(
                                (ocrState as OcrState.Error).message,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
            is OcrState.Success -> {
                val parsedList = (ocrState as OcrState.Success).parsedMedicines
                
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "EXTRACTED MEDICINES (${parsedList.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { viewModel.clearOcrState() }) {
                            Text("Clear Results", color = MaterialTheme.colorScheme.error)
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(parsedList.size) { idx ->
                            val item = parsedList[idx]
                            val isChecked = selectedMedicinesMap.containsKey(idx)

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked) {
                                                selectedMedicinesMap[idx] = item
                                            } else {
                                                selectedMedicinesMap.remove(idx)
                                            }
                                        }
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                        Text("Dosage: ${item.dosage} • Type: ${item.medicineType}", fontSize = 12.sp)
                                        Text("Schedule: ${item.reminderTimes.joinToString(", ")} (${item.frequency})", fontSize = 11.sp, color = Color.Gray)
                                        if (item.instructions.isNotBlank()) {
                                            Text("Instruction: ${item.instructions}", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Import selected
                    Button(
                        onClick = {
                            if (selectedMedicinesMap.isNotEmpty()) {
                                selectedMedicinesMap.values.forEach { parsed ->
                                    val timeStr = parsed.reminderTimes.firstOrNull() ?: "08:00"
                                    val parts = timeStr.split(":")
                                    val h24 = parts.getOrNull(0)?.toIntOrNull() ?: 8
                                    val min = parts.getOrNull(1)?.toIntOrNull() ?: 0
                                    
                                    val (h12, am) = if (h24 == 0) {
                                        Pair(12, true)
                                    } else if (h24 < 12) {
                                        Pair(h24, true)
                                    } else if (h24 == 12) {
                                        Pair(12, false)
                                    } else {
                                        Pair(h24 - 12, false)
                                    }

                                    val dbMedicine = Medicine(
                                        name = parsed.name,
                                        dosage = parsed.dosage,
                                        quantity = parsed.quantity,
                                        medicineType = parsed.medicineType,
                                        frequency = parsed.frequency,
                                        reminderTimeHour = h12,
                                        reminderTimeMinute = min,
                                        isAM = am,
                                        startDate = viewModel.getTodayDateString(),
                                        endDate = "2026-12-31",
                                        instructions = parsed.instructions,
                                        purpose = parsed.purpose,
                                        allowSnooze = true,
                                        totalTablets = 30,
                                        refillThreshold = 5
                                    )
                                    viewModel.saveMedicine(dbMedicine) {}
                                }
                                viewModel.clearOcrState()
                                val announce = "Successfully imported ${selectedMedicinesMap.size} medications to your drawer."
                                viewModel.ttsHelper.speak(announce, viewModel.voiceLang.value, viewModel.voiceSpeed.value)
                                onNavigateToDashboard()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        enabled = selectedMedicinesMap.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("bulk_import_button")
                    ) {
                        Icon(imageVector = Icons.Default.FileDownload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("IMPORT SELECTED (${selectedMedicinesMap.size})", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
