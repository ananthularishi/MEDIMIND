package com.example.api

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

@JsonClass(generateAdapter = true)
data class InlineData(
    val mimeType: String,
    val data: String // base64 representation of image
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    val responseMimeType: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content? = null
)

// Parsed structures
@JsonClass(generateAdapter = true)
data class ParsedMedicineList(
    val medicines: List<ParsedMedicine>? = null
)

@JsonClass(generateAdapter = true)
data class ParsedMedicine(
    val name: String,
    val dosage: String,
    val quantity: Int = 1,
    val medicineType: String = "Tablet", // Tablet, Capsule, Syrup, injection, etc.
    val frequency: String = "Daily", // Daily, Weekly
    val reminderTimes: List<String> = listOf("08:00"),
    val instructions: String = "",
    val purpose: String = ""
)
