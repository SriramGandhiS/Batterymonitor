package com.voltwatch.data.repository

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.voltwatch.data.remote.GroqApiService
import com.voltwatch.data.remote.GroqMessage
import com.voltwatch.data.remote.GroqRequest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

class GroqRepository {
    private val apiKey = "Bearer YOUR_GROQ_API_KEY_HERE"
    private val baseUrl = "https://api.groq.com/openai/"
    private val modelId = "llama-3.3-70b-versatile"

    private val json = Json { 
        ignoreUnknownKeys = true 
        encodeDefaults = true
    }
    
    private val client = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val api = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(GroqApiService::class.java)

    suspend fun fetchBatteryInsights(level: Int, status: String, temp: Float): String {
        val prompt = """
            Battery Level: $level%
            Charging Status: $status
            Current Temperature: $temp°C
            Provide 3 short battery health tips (max 5 words each). No numbers, just bullet points.
        """.trimIndent()

        return try {
            val response = api.getChatCompletion(
                apiKey,
                GroqRequest(
                    model = modelId,
                    messages = listOf(
                        GroqMessage("system", "You are a battery expert. Give concise tips."),
                        GroqMessage("user", prompt)
                    )
                )
            )
            response.choices.firstOrNull()?.message?.content ?: ""
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    suspend fun getChatResponse(history: List<GroqMessage>): String {
        return try {
            val response = api.getChatCompletion(
                apiKey,
                GroqRequest(
                    model = modelId,
                    messages = history,
                    max_completion_tokens = 256
                )
            )
            response.choices.firstOrNull()?.message?.content ?: "I'm sorry, I couldn't process that."
        } catch (e: Exception) {
            e.printStackTrace()
            "Connection error: ${e.message}"
        }
    }

    suspend fun transcribeAudio(audioFile: java.io.File): String {
        return try {
            val requestFile = okhttp3.RequestBody.create("audio/*".toMediaType(), audioFile)
            val body = okhttp3.MultipartBody.Part.createFormData("file", audioFile.name, requestFile)
            val modelBody = okhttp3.RequestBody.create("text/plain".toMediaType(), "whisper-large-v3")

            val response = api.transcribeAudio(apiKey, body, modelBody)
            response.text
        } catch (e: Exception) {
            e.printStackTrace()
            "Transcription failed: ${e.message}"
        }
    }
}
