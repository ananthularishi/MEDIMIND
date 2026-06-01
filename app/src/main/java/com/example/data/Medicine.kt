package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medicines")
data class Medicine(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val dosage: String,
    val quantity: Int = 1,
    val medicineType: String, // Tablet, Capsule, Syrup, Injection, Drops, Inhaler, Other
    val frequency: String, // Daily, Weekly, Custom
    val reminderTimesStr: String, // Comma-separated times: "08:00,14:00,20:00"
    val startDate: String,
    val endDate: String,
    val instructions: String, // e.g. "After Breakfast", "Before Meals", "With Water"
    val purpose: String, // e.g. "Blood Sugar", "Pain Relief"
    val imageData: String? = null, // Base64 string for offline storage
    val allowSnooze: Boolean = true,
    val isCritical: Boolean = false,
    val snoozeIntervalMinutes: Int = 5,
    val totalTablets: Int = 30, // stock level
    val dailyConsumption: Int = 1,
    val refillThreshold: Int = 5,
    val isActive: Boolean = true
) {
    // Helper to get time list
    fun getReminderTimesList(): List<String> {
        if (reminderTimesStr.isBlank()) return emptyList()
        return reminderTimesStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }
}
