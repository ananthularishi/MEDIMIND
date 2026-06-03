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
import androidx.compose.material.icons.automirrored.filled.*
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
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesScreen(
    viewModel: MediMindViewModel,
    modifier: Modifier = Modifier
) {
    val medicines by viewModel.medicines.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(userMessage) {
        userMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearUserMessage()
        }
    }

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
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) }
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
                val bitmap = remember(medicine.imagePath) {
                    medicine.imagePath?.let { path ->
                        try {
                            BitmapFactory.decodeFile(path)
                        } catch (e: Exception) {
                            null
                        }
                    }
                }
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
                    text = "Time: ${medicine.getFormattedTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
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
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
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
    var quantity by remember { mutableIntStateOf(medicine?.quantity ?: 1) }
    var medicineType by remember { mutableStateOf(medicine?.medicineType ?: "Tablet") }
    var frequency by remember { mutableStateOf(medicine?.frequency ?: "Daily") }
    
    var reminderTimeHour by remember { mutableIntStateOf(medicine?.reminderTimeHour ?: 8) }
    var reminderTimeMinute by remember { mutableIntStateOf(medicine?.reminderTimeMinute ?: 0) }
    var isAM by remember { mutableStateOf(medicine?.isAM ?: true) }

    var startDate by remember { mutableStateOf(medicine?.startDate ?: viewModel.getTodayDateString()) }
    var endDate by remember { mutableStateOf(medicine?.endDate ?: "2026-12-31") }
    var instructions by remember { mutableStateOf(medicine?.instructions ?: "") }
    var purpose by remember { mutableStateOf(medicine?.purpose ?: "") }
    var allowSnooze by remember { mutableStateOf(medicine?.allowSnooze ?: true) }
    var isCritical by remember { mutableStateOf(medicine?.isCritical ?: false) }
    var snoozeIntervalMin by remember { mutableIntStateOf(medicine?.snoozeIntervalMinutes ?: 5) }
    var totalTablets by remember { mutableIntStateOf(medicine?.totalTablets ?: 30) }
    var refillThreshold by remember { mutableIntStateOf(medicine?.refillThreshold ?: 5) }
    var imagePath by remember { mutableStateOf(medicine?.imagePath) }

    var nameError by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val timePickerState = rememberTimePickerState(
        initialHour = if (isAM) {
            if (reminderTimeHour == 12) 0 else reminderTimeHour
        } else {
            if (reminderTimeHour == 12) 12 else reminderTimeHour + 12
        },
        initialMinute = reminderTimeMinute,
        is24Hour = false
    )

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val h24 = timePickerState.hour
                    reminderTimeMinute = timePickerState.minute
                    if (h24 == 0) {
                        reminderTimeHour = 12
                        isAM = true
                    } else if (h24 < 12) {
                        reminderTimeHour = h24
                        isAM = true
                    } else if (h24 == 12) {
                        reminderTimeHour = 12
                        isAM = false
                    } else {
                        reminderTimeHour = h24 - 12
                        isAM = false
                    }
                    showTimePicker = false
                }) {
                    Text("OK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("CANCEL")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    // Camera action contracts
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            // Save to file
            val file = File(context.filesDir, "med_${System.currentTimeMillis()}.jpg")
            file.outputStream().use { 
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
            }
            imagePath = file.absolutePath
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
                
                val file = File(context.filesDir, "med_${System.currentTimeMillis()}.jpg")
                file.outputStream().use { 
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it)
                }
                imagePath = file.absolutePath
            } catch (e: Exception) {
                Log.e("MedicinesScreen", "Error loading gallery image", e)
            }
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

    val safeLaunchGallery = {
        try {
            galleryLauncher.launch("image/*")
        } catch (e: Exception) {
            Log.e("MedicinesScreen", "Error launching gallery", e)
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
                
                // Parse first time from list
                firstMed.reminderTimes.firstOrNull()?.let { timeStr ->
                    try {
                        val parts = timeStr.split(":")
                        val h24 = parts[0].toInt()
                        reminderTimeMinute = parts[1].toInt()
                        if (h24 == 0) {
                            reminderTimeHour = 12
                            isAM = true
                        } else if (h24 < 12) {
                            reminderTimeHour = h24
                            isAM = true
                        } else if (h24 == 12) {
                            reminderTimeHour = 12
                            isAM = false
                        } else {
                            reminderTimeHour = h24 - 12
                            isAM = false
                        }
                    } catch (e: Exception) {}
                }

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
                title = { Text(if (medicine == null) "Add New Medicine" else "Edit Medicine Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Cancel and close form")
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // AI SCANNER PROMPT
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { safeLaunchOcr() }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "USE AI SCANNER",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Scan label to fill this form automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            if (ocrState is OcrState.Loading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Photo preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (imagePath != null) {
                    val bmp = remember(imagePath) { 
                        try {
                            BitmapFactory.decodeFile(imagePath)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Medication Image Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { safeLaunchCamera() },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = "Retake", tint = Color.White)
                            }
                            IconButton(
                                onClick = { safeLaunchGallery() },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Default.FileUpload, contentDescription = "Upload", tint = Color.White)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { safeLaunchCamera() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Take Photo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        
                        VerticalDivider(modifier = Modifier.height(60.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { safeLaunchGallery() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Upload Image", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Basic Info Section
            Text("BASIC INFORMATION", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            OutlinedTextField(
                value = name,
                onValueChange = { 
                    name = it
                    if (it.isNotBlank()) nameError = false
                },
                label = { Text("Medicine Name", fontSize = 16.sp) },
                placeholder = { Text("e.g. Paracetamol") },
                singleLine = true,
                isError = nameError,
                supportingText = { if (nameError) Text("Name is required") },
                modifier = Modifier.fillMaxWidth().testTag("medicine_name_input"),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Dosage") },
                    placeholder = { Text("500mg") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = quantity.toString(),
                    onValueChange = { quantity = it.toIntOrNull() ?: 1 },
                    label = { Text("Qty") },
                    placeholder = { Text("1") },
                    modifier = Modifier.weight(0.6f),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )

                OutlinedTextField(
                    value = medicineType,
                    onValueChange = { medicineType = it },
                    label = { Text("Type") },
                    placeholder = { Text("Tablet") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Scheduling Section
            Text("REMINDER SCHEDULE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            Card(
                onClick = { showTimePicker = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column {
                            Text("Reminder Time", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = String.format("%02d:%02d %s", reminderTimeHour, reminderTimeMinute, if (isAM) "AM" else "PM"),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("CHANGE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Additional Info
            Text("ADDITIONAL DETAILS", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("How to take?") },
                placeholder = { Text("e.g. After breakfast with water") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = purpose,
                onValueChange = { purpose = it },
                label = { Text("What is it for?") },
                placeholder = { Text("e.g. Blood pressure") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = totalTablets.toString(),
                    onValueChange = { totalTablets = it.toIntOrNull() ?: 30 },
                    label = { Text("Stock Level") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
                OutlinedTextField(
                    value = refillThreshold.toString(),
                    onValueChange = { refillThreshold = it.toIntOrNull() ?: 5 },
                    label = { Text("Refill at") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
            }

            // Toggles
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Critical Medication", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Louder alarms and caregiver alerts", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(checked = isCritical, onCheckedChange = { isCritical = it })
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Allow Snooze", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Enable 5-minute delay button", fontSize = 12.sp, color = Color.Gray)
                    }
                    Switch(checked = allowSnooze, onCheckedChange = { allowSnooze = it })
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        val finalMed = Medicine(
                            id = medicine?.id ?: 0,
                            name = name,
                            dosage = dosage,
                            quantity = quantity,
                            medicineType = medicineType,
                            frequency = frequency,
                            reminderTimeHour = reminderTimeHour,
                            reminderTimeMinute = reminderTimeMinute,
                            isAM = isAM,
                            startDate = startDate,
                            endDate = endDate,
                            instructions = instructions,
                            purpose = purpose,
                            imagePath = imagePath,
                            allowSnooze = allowSnooze,
                            isCritical = isCritical,
                            snoozeIntervalMinutes = snoozeIntervalMin,
                            totalTablets = totalTablets,
                            refillThreshold = refillThreshold
                        )
                        onSave(finalMed)
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("save_medicine_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(12.dp))
                Text("SAVE MEDICATION", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
            
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, isLarge: Boolean = false, color: Color = Color.Unspecified) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.Gray)
        Text(
            text = value, 
            fontSize = if (isLarge) 20.sp else 16.sp, 
            fontWeight = if (isLarge) FontWeight.ExtraBold else FontWeight.Medium,
            color = color
        )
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
                Text(medicine.name, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 34.sp)
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit medicine details", modifier = Modifier.size(32.dp))
                    }
                    var showDeleteConfirm by remember { mutableStateOf(false) }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Delete medicine", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(32.dp))
                    }
                    
                    if (showDeleteConfirm) {
                        AlertDialog(
                            onDismissRequest = { showDeleteConfirm = false },
                            title = { Text("Delete ${medicine.name}?") },
                            text = { Text("Are you sure you want to remove this medication and all its reminders?") },
                            confirmButton = {
                                Button(
                                    onClick = { 
                                        showDeleteConfirm = false
                                        onDelete() 
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                ) {
                                    Text("DELETE", fontWeight = FontWeight.Bold)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showDeleteConfirm = false }) {
                                    Text("CANCEL")
                                }
                            }
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Info block - LARGER TEXT FOR ELDERLY
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailRow(label = "DOSAGE", value = "${medicine.dosage} (${medicine.medicineType})", isLarge = true)
                        DetailRow(label = "TIME", value = medicine.getFormattedTime(), isLarge = true, color = MaterialTheme.colorScheme.primary)
                        DetailRow(label = "INSTRUCTIONS", value = medicine.instructions.ifBlank { "No special instructions" })
                        DetailRow(label = "PURPOSE", value = medicine.purpose.ifBlank { "General Health" })
                        
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        
                        DetailRow(
                            label = "CURRENT STOCK", 
                            value = "${medicine.totalTablets} qty remaining", 
                            color = if (medicine.totalTablets <= medicine.refillThreshold) MaterialTheme.colorScheme.error else Color.Unspecified
                        )
                    }
                }

                // Show Image if exists
                medicine.imagePath?.let { path ->
                    val bmp = remember(path) {
                        try {
                            BitmapFactory.decodeFile(path)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Medicine image",
                            modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                // AI Pharmacist header
                HorizontalDivider()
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
                        Icon(imageVector = Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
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
