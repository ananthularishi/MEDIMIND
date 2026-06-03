package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.api.GeminiService
import com.example.api.ParsedMedicine
import com.example.data.AppDatabase
import com.example.data.MedicationLog
import com.example.data.Medicine
import com.example.data.MedicineRepository
import com.example.utils.AlarmScheduler
import com.example.utils.TextToSpeechHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// UI States
sealed interface OcrState {
    object Idle : OcrState
    object Loading : OcrState
    data class Success(val parsedMedicines: List<ParsedMedicine>) : OcrState
    data class Error(val message: String) : OcrState
}

sealed class ChatState {
    object Idle : ChatState()
    object Loading : ChatState()
    data class Response(val answer: String) : ChatState()
    data class Error(val message: String) : ChatState()
}

class MediMindViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MedicineRepository(db.medicineDao())
    private val geminiService = GeminiService()
    private val alarmScheduler = AlarmScheduler(application)
    
    val ttsHelper = TextToSpeechHelper(application)

    // Observable flows
    val medicines: StateFlow<List<Medicine>> = repository.allMedicines
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<MedicationLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Date navigation for analytics
    private val _selectedDate = MutableStateFlow(getTodayDateString())
    val selectedDate = _selectedDate.asStateFlow()

    // Filtered logs for selected date
    val logsForSelectedDate: StateFlow<List<MedicationLog>> = combine(logs, _selectedDate) { allLogs, date ->
        allLogs.filter { it.dateString == date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Reminder Overlay State
    private val _activeReminder = MutableStateFlow<Medicine?>(null)
    val activeReminder = _activeReminder.asStateFlow()

    private val _activeReminderTime = MutableStateFlow("")
    val activeReminderTime = _activeReminderTime.asStateFlow()

    // OCR / AI States
    private val _ocrState = MutableStateFlow<OcrState>(OcrState.Idle)
    val ocrState = _ocrState.asStateFlow()

    private val _chatState = MutableStateFlow<ChatState>(ChatState.Idle)
    val chatState = _chatState.asStateFlow()

    private val _userMessage = MutableStateFlow<String?>(null)
    val userMessage = _userMessage.asStateFlow()

    private val prefs = application.getSharedPreferences("medimind_prefs", Context.MODE_PRIVATE)

    // User settings states
    val fontScale = MutableStateFlow(prefs.getFloat("font_scale", 1.0f)) // 1.0 = Regular, 1.25 = Large, 1.5 = Extra Large
    val highContrast = MutableStateFlow(prefs.getBoolean("high_contrast", false))
    val darkTheme = MutableStateFlow(prefs.getBoolean("dark_theme", false))
    val voiceLang = MutableStateFlow(prefs.getString("voice_lang", "en") ?: "en") // en, hi, te
    val voiceSpeed = MutableStateFlow(prefs.getFloat("voice_speed", 1.0f)) // 0.8f to 1.5f
    val showAddFormTrigger = MutableStateFlow(false)
    val globalSnoozeEnabled = MutableStateFlow(prefs.getBoolean("global_snooze", true))
    val userName = MutableStateFlow(prefs.getString("user_name", "Patient") ?: "Patient")

    init {
        // App starts immediately with clean real data sources and settings loaded above. No mock records injected.
    }

    fun updateFontScale(scale: Float) {
        fontScale.value = scale
        prefs.edit().putFloat("font_scale", scale).apply()
    }

    fun updateHighContrast(enabled: Boolean) {
        highContrast.value = enabled
        prefs.edit().putBoolean("high_contrast", enabled).apply()
    }

    fun updateDarkTheme(enabled: Boolean) {
        darkTheme.value = enabled
        prefs.edit().putBoolean("dark_theme", enabled).apply()
    }

    fun updateVoiceLang(lang: String) {
        voiceLang.value = lang
        prefs.edit().putString("voice_lang", lang).apply()
    }

    fun updateVoiceSpeed(speed: Float) {
        voiceSpeed.value = speed
        prefs.edit().putFloat("voice_speed", speed).apply()
    }

    fun updateGlobalSnooze(enabled: Boolean) {
        globalSnoozeEnabled.value = enabled
        prefs.edit().putBoolean("global_snooze", enabled).apply()
    }

    fun updateUserName(name: String) {
        userName.value = name
        prefs.edit().putString("user_name", name).apply()
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    // --- Medicines operations ---

    fun saveMedicine(medicine: Medicine, onSuccess: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = repository.insertMedicine(medicine)
                val medicineWithId = if (medicine.id == 0) medicine.copy(id = id.toInt()) else medicine
                alarmScheduler.scheduleAlarm(medicineWithId)
                withContext(Dispatchers.Main) {
                    _userMessage.value = "Medication '${medicine.name}' saved successfully"
                    onSuccess()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _userMessage.value = "Failed to save medication: ${e.localizedMessage}"
                }
            }
        }
    }

    fun deleteMedicine(medicine: Medicine) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                alarmScheduler.cancelAlarm(medicine)
                repository.deleteMedicine(medicine)
                withContext(Dispatchers.Main) {
                    _userMessage.value = "Medication '${medicine.name}' deleted"
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _userMessage.value = "Error deleting medication"
                }
            }
        }
    }

    fun clearUserMessage() {
        _userMessage.value = null
    }

    fun checkIntentForReminder(medicineId: Int) {
        if (medicineId == -1) return
        viewModelScope.launch(Dispatchers.IO) {
            val medicine = repository.getMedicineById(medicineId)
            if (medicine != null) {
                withContext(Dispatchers.Main) {
                    triggerReminder(medicine, medicine.getFormattedTime())
                }
            }
        }
    }

    // --- Logs tracking & response ---

    fun markTaken(medicine: Medicine, scheduledTime: String) {
        viewModelScope.launch(Dispatchers.IO) {
            // Log taken
            val log = MedicationLog(
                medicineId = medicine.id,
                medicineName = medicine.name,
                timestamp = System.currentTimeMillis(),
                status = "TAKEN",
                scheduledTime = scheduledTime,
                dateString = getTodayDateString()
            )
            repository.insertLog(log)

            // Decrement Stock
            val newTotal = (medicine.totalTablets - medicine.quantity).coerceAtLeast(0)
            val updatedMedicine = medicine.copy(totalTablets = newTotal)
            repository.insertMedicine(updatedMedicine)

            // Voice readouts
            withContext(Dispatchers.Main) {
                val text = "Great job! You have taken ${medicine.name}."
                ttsHelper.speak(text, voiceLang.value, voiceSpeed.value)
                dismissReminder()
            }
        }
    }

    fun markSkipped(medicine: Medicine, scheduledTime: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val log = MedicationLog(
                medicineId = medicine.id,
                medicineName = medicine.name,
                timestamp = System.currentTimeMillis(),
                status = "SKIPPED",
                scheduledTime = scheduledTime,
                dateString = getTodayDateString()
            )
            repository.insertLog(log)

            withContext(Dispatchers.Main) {
                ttsHelper.speak("Medicine skipped.", voiceLang.value, voiceSpeed.value)
                dismissReminder()
            }
        }
    }

    fun snoozeReminder(medicine: Medicine, scheduledTime: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val log = MedicationLog(
                medicineId = medicine.id,
                medicineName = medicine.name,
                timestamp = System.currentTimeMillis(),
                status = "SNOOZED",
                scheduledTime = scheduledTime,
                dateString = getTodayDateString()
            )
            repository.insertLog(log)

            withContext(Dispatchers.Main) {
                val text = "Reminder snoozed for ${medicine.snoozeIntervalMinutes} minutes."
                ttsHelper.speak(text, voiceLang.value, voiceSpeed.value)
                dismissReminder()
            }
        }
    }

    fun refillMedicine(medicine: Medicine, amount: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = medicine.copy(totalTablets = medicine.totalTablets + amount)
            repository.insertMedicine(updated)
        }
    }

    // --- Active Reminders overlays ---

    fun triggerReminder(medicine: Medicine, time: String) {
        _activeReminder.value = medicine
        _activeReminderTime.value = time

        val ttsMsg = "Time for your medicine: ${medicine.name}. Dosage: ${medicine.dosage}. Instruction: ${medicine.instructions}."
        ttsHelper.speak(ttsMsg, voiceLang.value, voiceSpeed.value)
    }

    fun dismissReminder() {
        _activeReminder.value = null
        _activeReminderTime.value = ""
    }

    // --- OCR Scanning helper ---

    fun scanPrescriptionBitmap(bitmap: Bitmap) {
        _ocrState.value = OcrState.Loading
        viewModelScope.launch(Dispatchers.Default) {
            // Compress and encode
            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 75, stream)
            val byteArray = stream.toByteArray()
            val base64 = Base64.encodeToString(byteArray, Base64.NO_WRAP)

            try {
                val result = geminiService.scanPrescription(base64)
                if (result != null && !result.medicines.isNullOrEmpty()) {
                    _ocrState.value = OcrState.Success(result.medicines)
                } else {
                    _ocrState.value = OcrState.Error("No medicines could be parsed from prescription. Please try a clearer picture.")
                }
            } catch (e: Exception) {
                _ocrState.value = OcrState.Error("Failed to connect to Gemini: ${e.localizedMessage}")
            }
        }
    }

    fun clearOcrState() {
        _ocrState.value = OcrState.Idle
    }

    fun setOcrError(message: String) {
        _ocrState.value = OcrState.Error(message)
    }

    // --- Chat Helper ---

    fun querySideEffects(medicineName: String) {
        _chatState.value = ChatState.Loading
        viewModelScope.launch {
            val prompt = "Provide clear, short, easy-to-read warnings about $medicineName side effects, purpose, and potential food/drug interactions. Keep it visually structured with bullet points. User query: $medicineName"
            try {
                val answer = geminiService.askGemini(
                    prompt = prompt,
                    systemInstruction = "You are a professional geriatric pharmacist assisting senior patients."
                )
                _chatState.value = ChatState.Response(answer)
            } catch (e: Exception) {
                _chatState.value = ChatState.Error(e.localizedMessage ?: "Unknown Error")
            }
        }
    }

    fun askAboutMedicine(query: String) {
        _chatState.value = ChatState.Loading
        viewModelScope.launch {
            try {
                val answer = geminiService.askGemini(query)
                _chatState.value = ChatState.Response(answer)
            } catch (e: Exception) {
                _chatState.value = ChatState.Error(e.localizedMessage ?: "Error querying helper")
            }
        }
    }

    fun clearChatState() {
        _chatState.value = ChatState.Idle
    }

    // --- Analytics helpers ---

    fun getAdherencePercentage(): Float {
        val todayLogs = logs.value.filter { it.dateString == getTodayDateString() }
        val taken = todayLogs.count { it.status == "TAKEN" }
        val total = todayLogs.size
        if (total == 0) return 100.0f
        return (taken.toFloat() / total.toFloat()) * 100.0f
    }

    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    override fun onCleared() {
        super.onCleared()
        ttsHelper.shutdown()
    }
}
