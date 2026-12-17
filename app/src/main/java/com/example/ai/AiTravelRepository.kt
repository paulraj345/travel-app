package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

class AiTravelRepository {
    private val TAG = "AiTravelRepo"
    private val PRIMARY_TIMEOUT_MS = 25_000L
    private val FALLBACK_TIMEOUT_MS = 35_000L

    private val itinerarySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Catchy title for the trip"),
            "summary" to Schema.string("Brief overview of the trip"),
            "days" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "dayNumber" to Schema.integer("Day number, e.g. 1"),
                        "theme" to Schema.string("Theme for the day, e.g. Historic Exploration"),
                        "activities" to Schema.array(Schema.string("Activity description"))
                    )
                )
            )
        )
    )

    private val attractionsSchema = Schema.obj(
        properties = mapOf(
            "attractions" to Schema.array(
                Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string("Attraction name"),
                        "city" to Schema.string("City name"),
                        "description" to Schema.string("Engaging description"),
                        "category" to Schema.string("Category"),
                        "rating" to Schema.double("Rating from 4.0 to 5.0")
                    )
                )
            )
        )
    )

    private fun createModel(modelName: String, level: ThinkingLevel, isItinerary: Boolean): GenerativeModel {
        val jsonSchema = if (isItinerary) itinerarySchema else attractionsSchema
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = jsonSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private val primaryItineraryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, true)
    }
    private val fallbackItineraryModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, true)
    }

    private val primaryAttractionModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW, false)
    }
    private val fallbackAttractionModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, false)
    }

    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable", "overloaded", "high demand", "resource exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateItineraryJson(destination: String, days: Int, travelStyle: String, budget: String): Result<String> {
        return try {
            val prompt = "Create a detailed $days-day travel itinerary for $destination. Travel style: $travelStyle, Budget: $budget. Return strictly as JSON matching the schema."
            val jsonText = runWithFallback(primaryItineraryModel, fallbackItineraryModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) Result.failure(Exception("AI returned empty itinerary"))
            else Result.success(jsonText)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to generate itinerary", e)
            Result.failure(e)
        }
    }

    suspend fun discoverAttractionsJson(city: String, interests: String): Result<String> {
        return try {
            val prompt = "Discover top local attractions in $city for someone interested in $interests. Return strictly as JSON matching the schema."
            val jsonText = runWithFallback(primaryAttractionModel, fallbackAttractionModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) Result.failure(Exception("AI returned empty attractions"))
            else Result.success(jsonText)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to discover attractions", e)
            Result.failure(e)
        }
    }
}
