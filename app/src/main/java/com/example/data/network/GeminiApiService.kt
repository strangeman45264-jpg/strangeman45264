package com.example.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(loggingInterceptor)
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    // Secondary helper to decode the JSON of VieronAssistantResponse from the raw string returned by Gemini
    fun parseVieronResponse(rawJson: String): VieronAssistantResponse {
        return try {
            val adapter = moshi.adapter(VieronAssistantResponse::class.java)
            adapter.fromJson(rawJson) ?: VieronAssistantResponse(
                responseText = rawJson,
                detectedEmotion = "HAPPY"
            )
        } catch (e: Exception) {
            // Fallback parsing if JSON was somewhat malformed or enclosed in markdown code blocks
            var cleanedJson = rawJson.trim()
            if (cleanedJson.startsWith("```json")) {
                cleanedJson = cleanedJson.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (cleanedJson.startsWith("```")) {
                cleanedJson = cleanedJson.substringAfter("```").substringBeforeLast("```").trim()
            }
            try {
                val adapter = moshi.adapter(VieronAssistantResponse::class.java)
                adapter.fromJson(cleanedJson) ?: VieronAssistantResponse(
                    responseText = rawJson,
                    detectedEmotion = "HAPPY"
                )
            } catch (e2: Exception) {
                // Return fallback: try regex to extract responseText and detectedEmotion
                val responseTextRegex = """"responseText"\s*:\s*"(.*?)"[,\s}]""".toRegex(RegexOption.DOT_MATCHES_ALL)
                val emotionRegex = """"detectedEmotion"\s*:\s*"(HAPPY|SAD|SURPRISED|THINKING|EXCITED|SLEEP)"""".toRegex()

                val text = responseTextRegex.find(rawJson)?.groups?.get(1)?.value ?: rawJson
                val emotion = emotionRegex.find(rawJson)?.groups?.get(1)?.value ?: "HAPPY"
                VieronAssistantResponse(responseText = text, detectedEmotion = emotion)
            }
        }
    }
}
