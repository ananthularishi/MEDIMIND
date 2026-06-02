package com.example.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Medicine
import java.io.ByteArrayOutputStream
import android.util.Base64
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesScreen(
    viewModel: MediMindViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val medicines by viewModel.medicines.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Active") }
    
    val filteredMedicines = medicines.filter {
        val matchesSearch = it.name.contains(searchQuery, ignoreCase = true) || it.purpose.contains(searchQuery, ignoreCase = true)
        val matchesCategory = when (selectedCategory) {
            "Active" -> it.isActive && it.totalTablets > 0
            "Paused" -> !it.isActive
            "Completed" -> it.totalTablets <= 0
            else -> true
        }
        matchesSearch && matchesCategory
    }

    var selectedMedicineForDetails by remember { mutableStateOf<Medicine?>(null) }
    
    val addFormTrigger by viewModel.showAddFormTrigger.collectAsState()
    var showAddEditForm by remember { mutableStateOf(false) }
    
    LaunchedEffect(addFormTrigger) {
        if (addFormTrigger) {
            showAddEditForm = true
            viewModel.showAddFormTrigger.value = false
        }
    }
    
    var editingMedicine by remember { mutableStateOf<Medicine?>(null) }

    if (showAddEditForm) {
        MedicineForm(
            medicine = editingMedicine,
            onDismiss = {
                showAddEditForm = false
                editingMedicine = null
            },
            onSave = { med ->
                viewModel.saveMedicine(med) {
                    showAddEditForm = false
                    editingMedicine = null
                }
            },
            viewModel = viewModel
        )
    } else if (selectedMedicineForDetails != null) {
        MedicineDetailsDialog(
            medicine = selectedMedicineForDetails!!,
            viewModel = viewModel,
            onDismiss = { selectedMedicineForDetails = null },
            onEdit = {
                editingMedicine = selectedMedicineForDetails
                selectedMedicineForDetails = null
                showAddEditForm = true
            },
            onDelete = {
                viewModel.deleteMedicine(selectedMedicineForDetails!!)
                selectedMedicineForDetails = null
            }
        )
    } else {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // --- PREMIUM CURVED GREEN HEADER (Screen 2 styling) ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 28.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "My Medicines",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            // Silent helper bell matching layout
                            IconButton(
                                onClick = { },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Alerts",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Seamless search bar embedded inside header
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search medicines...", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp) },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.8f)) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.White.copy(alpha = 0.2f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.15f),
                                cursorColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Inner content layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Category Filter Row (All, Active, Paused, Completed per mockup Screen 2)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("All", "Active", "Paused", "Completed").forEach { category ->
                            val isSelected = selectedCategory == category
                            val count = when (category) {
                                "All" -> medicines.size
                                "Active" -> medicines.count { it.isActive && it.totalTablets > 0 }
                                "Paused" -> medicines.count { !it.isActive }
                                "Completed" -> medicines.count { it.totalTablets <= 0 }
                                else -> 0
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                    )
                                    .clickable { selectedCategory = category }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (category == "All") "All" else category,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    if (filteredMedicines.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Inbox,
                                    contentDescription = null,
                                    modifier = Modifier.size(54.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No medications found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredMedicines) { medicine ->
                                var showDeleteConfirm by remember { mutableStateOf(false) }
                                
                                if (showDeleteConfirm) {
                                    AlertDialog(
                                        onDismissRequest = { showDeleteConfirm = false },
                                        title = { Text("Delete Medication?", fontWeight = FontWeight.Bold) },
                                        text = { Text("Are you sure you want to completely delete ${medicine.name} from your cabinet? All associated scheduled reminders and logs will be deleted.") },
                                        confirmButton = {
                                            TextButton(
                                                onClick = {
                                                    viewModel.deleteMedicine(medicine)
                                                    showDeleteConfirm = false
                                                },
                                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                            ) {
                                                Text("DELETE", fontWeight = FontWeight.Bold)
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showDeleteConfirm = false }) {
                                                Text("CANCEL")
                                            }
                                        },
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                }

                                MedicineCabinCard(
                                    medicine = medicine,
                                    onClick = { selectedMedicineForDetails = medicine },
                                    onDeleteClick = { showDeleteConfirm = true }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Wide Add Medicine button matching mockup Screen 2
                    Button(
                        onClick = {
                            editingMedicine = null
                            showAddEditForm = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("add_medicine_button")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Medicine",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MedicineCabinCard(
    medicine: Medicine,
    onClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon or base64 Image preview on left
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                if (medicine.imageData != null) {
                    val bitmap = remember(medicine.imageData) { decodeBase64ToBitmap(medicine.imageData) }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = medicine.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        FallbackMedIcon(medicine.medicineType)
                    }
                } else {
                    FallbackMedIcon(medicine.medicineType)
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Text info
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = medicine.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (medicine.isCritical) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (!medicine.isActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Paused", color = MaterialTheme.colorScheme.error, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (medicine.totalTablets <= 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Empty", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Dosage: ${medicine.dosage} (${medicine.medicineType})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Remaining: ${medicine.totalTablets} qty",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (medicine.totalTablets <= medicine.refillThreshold) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onDeleteClick() }
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Medicine",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun FallbackMedIcon(medType: String, modifier: Modifier = Modifier) {
    Icon(
        imageVector = when (medType.lowercase()) {
            "capsule" -> Icons.Default.LocalPharmacy
            "syrup" -> Icons.Default.Vaccines
            "injection" -> Icons.Default.CompassCalibration // simple fallback
            else -> Icons.Default.MedicalServices
        },
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = modifier.size(28.dp)
    )
}

// Helper to convert base64 to Bitmap
fun decodeBase64ToBitmap(base64Str: String): Bitmap? {
    if (base64Str.isBlank()) return null
    return try {
        val decodedBytes = Base64.decode(base64Str, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
    } catch (t: Throwable) {
        null
    }
}

// Forms definition
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicineForm(
    medicine: Medicine?,
    viewModel: MediMindViewModel,
    onDismiss: () -> Unit,
    onSave: (Medicine) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(medicine?.name ?: "") }
    var dosage by remember { mutableStateOf(medicine?.dosage ?: "") }
    var quantity by remember { mutableStateOf(medicine?.quantity ?: 1) }
    var medicineType by remember { mutableStateOf(medicine?.medicineType ?: "Tablet") }
    var frequency by remember { mutableStateOf(medicine?.frequency ?: "Daily") }
    var reminderTimesStr by remember { mutableStateOf(medicine?.reminderTimesStr ?: "08:00") }
    var startDate by remember { mutableStateOf(medicine?.startDate ?: viewModel.getTodayDateString()) }
    var endDate by remember { mutableStateOf(medicine?.endDate ?: "2026-12-31") }
    var instructions by remember { mutableStateOf(medicine?.instructions ?: "") }
    var purpose by remember { mutableStateOf(medicine?.purpose ?: "") }
    var allowSnooze by remember { mutableStateOf(medicine?.allowSnooze ?: true) }
    var isCritical by remember { mutableStateOf(medicine?.isCritical ?: false) }
    var snoozeIntervalMin by remember { mutableStateOf(medicine?.snoozeIntervalMinutes ?: 5) }
    var totalTablets by remember { mutableStateOf(medicine?.totalTablets ?: 30) }
    var refillThreshold by remember { mutableStateOf(medicine?.refillThreshold ?: 5) }
    var imageData by remember { mutableStateOf(medicine?.imageData) }

    // Camera action contracts
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
            val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            imageData = base64
        }
    }

    // Prescription OCR camera contract for auto-filling!
    val ocrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            viewModel.scanPrescriptionBitmap(bitmap)
        }
    }

    val ocrState by viewModel.ocrState.collectAsState()

    val safeLaunchOcr = {
        try {
            ocrLauncher.launch(null)
        } catch (e: Exception) {
            Log.e("MedicinesScreen", "Error launching OCR camera", e)
            viewModel.setOcrError("No camera app found or camera permission denied: ${e.localizedMessage}")
        }
    }

    val safeLaunchCamera = {
        try {
            cameraLauncher.launch(null)
        } catch (e: Exception) {
            Log.e("MedicinesScreen", "Error launching medicine camera", e)
        }
    }

    // Automatically auto-fill if OCR is successful
    LaunchedEffect(ocrState) {
        if (ocrState is OcrState.Success) {
            val parsedMedicines = (ocrState as OcrState.Success).parsedMedicines
            val firstMed = parsedMedicines.firstOrNull()
            if (firstMed != null) {
                name = firstMed.name
                dosage = firstMed.dosage
                quantity = firstMed.quantity
                medicineType = firstMed.medicineType
                frequency = firstMed.frequency
                reminderTimesStr = firstMed.reminderTimes.joinToString(",")
                instructions = firstMed.instructions
                purpose = firstMed.purpose
                viewModel.clearOcrState()
                viewModel.ttsHelper.speak("Prescription scanned. Details loaded.", viewModel.voiceLang.value, viewModel.voiceSpeed.value)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (medicine == null) "Add Medicine" else "Edit Medicine") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Real AI scanning trigger inside form
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { safeLaunchOcr() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "SCAN PRESCRIPTION TO AUTOFILL",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Auto-extract medicine details using Gemini AI OCR",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            if (ocrState is OcrState.Loading) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Reading prescription with Gemini AI...", fontWeight = FontWeight.Bold)
                    }
                }
            } else if (ocrState is OcrState.Error) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.clickable { viewModel.clearOcrState() }
                ) {
                    Text(
                        text = "Scan Error: ${(ocrState as OcrState.Error).message} (Tap to dismiss)",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Photo preview / selector action
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { safeLaunchCamera() }
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (imageData != null) {
                    val bmp = remember(imageData) { decodeBase64ToBitmap(imageData!!) }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Medication Image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("Take Medicine Box Photo", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Medicine Name (required)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("medicine_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosage (e.g. 500mg)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = medicineType,
                    onValueChange = { medicineType = it },
                    label = { Text("Type (Tablet...)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }

            OutlinedTextField(
                value = reminderTimesStr,
                onValueChange = { reminderTimesStr = it },
                label = { Text("Reminder Times (comma-separated, 24h)") },
                placeholder = { Text("08:00,14:00,20:00") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instruction (After Breakfast...)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text("Purpose (Sugar control...)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = totalTablets.toString(),
                    onValueChange = { totalTablets = it.toIntOrNull() ?: 30 },
                    label = { Text("Stock Level") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = refillThreshold.toString(),
                    onValueChange = { refillThreshold = it.toIntOrNull() ?: 5 },
                    label = { Text("Refill Threshold") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Is Critical medication", fontWeight = FontWeight.Bold)
                    Text("Always alarms + alerts caregiver", fontSize = 11.sp, color = Color.Gray)
                }
                Switch(checked = isCritical, onCheckedChange = { isCritical = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Snooze Enabled", fontWeight = FontWeight.Bold)
                    Text("Allows snoozing alarms", fontSize = 11.sp, color = Color.Gray)
                }
                Switch(checked = allowSnooze, onCheckedChange = { allowSnooze = it })
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val finalMed = Medicine(
                            id = medicine?.id ?: 0,
                            name = name,
                            dosage = dosage,
                            quantity = quantity,
                            medicineType = medicineType,
                            frequency = frequency,
                            reminderTimesStr = reminderTimesStr,
                            startDate = startDate,
                            endDate = endDate,
                            instructions = instructions,
                            purpose = purpose,
                            imageData = imageData,
                            allowSnooze = allowSnooze,
                            isCritical = isCritical,
                            snoozeIntervalMinutes = snoozeIntervalMin,
                            totalTablets = totalTablets,
                            refillThreshold = refillThreshold
                        )
                        onSave(finalMed)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_medicine_button")
            ) {
                Text("SAVE MEDICATION", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// Medicine Detailed overlay Dialog showing metrics + Ask AI chat integrations!
@Composable
fun MedicineDetailsDialog(
    medicine: Medicine,
    viewModel: MediMindViewModel,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val chatState by viewModel.chatState.collectAsState()
    var userQuestion by remember { mutableStateOf("") }

    // Query side effects when loading the medication card
    LaunchedEffect(medicine) {
        viewModel.querySideEffects(medicine.name)
    }

    AlertDialog(
        onDismissRequest = {
            viewModel.clearChatState()
            onDismiss()
        },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(medicine.name, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Info block
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Dosage: ${medicine.dosage} (${medicine.medicineType})", fontWeight = FontWeight.Bold)
                        Text("Schedules: ${medicine.reminderTimesStr}", fontSize = 14.sp)
                        Text("Instructions: ${medicine.instructions.ifBlank { "None" }}", fontSize = 14.sp)
                        Text("Purpose: ${medicine.purpose.ifBlank { "General Health" }}", fontSize = 14.sp)
                        Text("Current Stock: ${medicine.totalTablets} tablets (Threshold: ${medicine.refillThreshold})", fontWeight = FontWeight.Bold, color = if (medicine.totalTablets <= medicine.refillThreshold) MaterialTheme.colorScheme.error else Color.Unspecified)
                    }
                }

                // AI Pharmacist header
                Divider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Face,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "GERIATRIC AI PHARMACIST",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // AI responses containing Side effects / warning metrics
                when (chatState) {
                    is ChatState.Loading -> {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Querying pharmacologist...", fontSize = 14.sp)
                        }
                    }
                    is ChatState.Response -> {
                        Text(
                            text = (chatState as ChatState.Response).answer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        )
                    }
                    is ChatState.Error -> {
                        Text(
                            text = "Failed to load pharmacological advice: ${(chatState as ChatState.Error).message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    else -> {}
                }

                // Custom AI question input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = userQuestion,
                        onValueChange = { userQuestion = it },
                        placeholder = { Text("Ask pharmacy helper...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (userQuestion.isNotBlank()) {
                                viewModel.askAboutMedicine("Concerning ${medicine.name}: $userQuestion")
                                userQuestion = ""
                            }
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    viewModel.clearChatState()
                    onDismiss()
                }
            ) {
                Text("CLOSE DETAILS", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    val updatedMed = medicine.copy(isActive = !medicine.isActive)
                    viewModel.saveMedicine(updatedMed) {}
                    viewModel.clearChatState()
                    onDismiss()
                }
            ) {
                Text(
                    text = if (medicine.isActive) "PAUSE " else "RESUME",
                    fontWeight = FontWeight.Bold,
                    color = if (medicine.isActive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}
