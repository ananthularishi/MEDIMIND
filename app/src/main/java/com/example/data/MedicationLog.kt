package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "medication_logs")
data class MedicationLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val medicineId: Int,
    val medicineName: String,
    val timestamp: Long, // timestamp in ms when the action happened
    val status: String, // TAKEN, SKIPPED, SNOOZED, MISSED
    val scheduledTime: String, // E.g., "08:00"
    val dateString: String // E.g., "2026-06-01" or similar
)
