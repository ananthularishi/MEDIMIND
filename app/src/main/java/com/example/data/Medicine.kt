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
    val reminderTimeHour: Int, // 1-12 for 12-hour format
    val reminderTimeMinute: Int,
    val isAM: Boolean, // true for AM, false for PM
    val startDate: String,
    val endDate: String,
    val instructions: String, // e.g. "After Breakfast", "Before Meals", "With Water"
    val purpose: String, // e.g. "Blood Sugar", "Pain Relief"
    val imagePath: String? = null, // path to medication image
    val imageData: String? = null, // Base64 string for offline storage (Legacy)
    val allowSnooze: Boolean = true,
    val isCritical: Boolean = false,
    val snoozeIntervalMinutes: Int = 5,
    val totalTablets: Int = 30, // stock level
    val dailyConsumption: Int = 1,
    val refillThreshold: Int = 5,
    val isActive: Boolean = true
) {
    // Helper to get formatted time string
    fun getFormattedTime(): String {
        val amPm = if (isAM) "AM" else "PM"
        return String.format("%02d:%02d %s", reminderTimeHour, reminderTimeMinute, amPm)
    }

    // Convert to 24-hour format for internal logic if needed
    fun get24HourTime(): Pair<Int, Int> {
        var hour = reminderTimeHour
        if (isAM) {
            if (hour == 12) hour = 0
        } else {
            if (hour != 12) hour += 12
        }
        return Pair(hour, reminderTimeMinute)
    }
}
