package com.example.api

import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    val apiService: GeminiApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApi::class.java)
    }

    val moshiParser: Moshi = moshi
}

class GeminiService {
    private val api = RetrofitClient.apiService
    private val apiKey = BuildConfig.GEMINI_API_KEY

    suspend fun scanPrescription(base64Image: String): ParsedMedicineList? {
        val prompt = """
            You are an expert clinical pharmacologist and advanced clinical OCR scanner.
            Analyze the provided prescription or medicine box image.
            Extract all medication details from the image. 
            Return the response strictly as a JSON object of type ParsedMedicineList, adhering exactly to the following structure:
            {
               "medicines": [
                  {
                     "name": "Amoxicillin",
                     "dosage": "500mg",
                     "quantity": 1,
                     "medicineType": "Tablet",
                     "frequency": "Daily",
                     "reminderTimes": ["08:00", "20:00"],
                     "instructions": "Before Meals",
                     "purpose": "Antibiotic"
                  }
               ]
            }
            Valid medicineType values are: Tablet, Capsule, Syrup, Injection, Drops, Inhaler, Other.
            Valid frequency values are: Daily, Weekly, Custom.
            Ensure reminderTimes lists 24-hour formatted timestamps (HH:MM).
            If no medicines reside in the image or it is invalid/empty, respond with an empty list: {"medicines": []}.
            Do NOT enclose your response with markdown backticks (e.g. ```json ) or separate reasoning text. Return only the raw valid JSON payload.
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            ),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        return try {
            val response = api.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            Log.d("GeminiService", "Raw Response: $jsonText")
            if (jsonText != null) {
                val adapter = RetrofitClient.moshiParser.adapter(ParsedMedicineList::class.java)
                adapter.fromJson(jsonText)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("GeminiService", "OCR scanning failed", e)
            null
        }
    }

    suspend fun askGemini(prompt: String, systemInstruction: String = "You are a professional clinical pharmacist helper for MediMind"): String {
        val request = GenerateContentRequest(
            contents = listOf(
                Content(parts = listOf(Part(text = prompt)))
            ),
            systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
        )

        return try {
            val response = api.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response from MediMind helper."
        } catch (e: Exception) {
            Log.e("GeminiService", "AI query failed", e)
            "Error querying MediMind helper: ${e.localizedMessage}"
        }
    }
}
