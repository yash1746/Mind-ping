package com.example.data

import android.util.Log
import com.example.BuildConfig
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object GeminiClient {
    private const val TAG = "GeminiClient"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // Query Gemini 3.5-flash to parse voice text input into a structured task
    suspend fun parseVoiceInput(input: String): ParsedTask = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is placeholder or empty. Using fallback parsing.")
            return@withContext fallbackParse(input)
        }

        // Prompt that requests JSON response structure
        val systemInstruction = "You are a precise task manager assistant. Analyze the user's voice input and extract task details in JSON format. Do not return any markdown or extra text. ONLY return a raw JSON object with these EXACT keys: 'title' (string), 'category' (string: one of 'Work', 'Errands', 'Personal', 'Groceries', or 'High Priority'), 'locationName' (string, name of place if mentioned, or empty string), 'isHighPriority' (boolean), 'isPendingStop' (boolean)."
        val prompt = "Extract task details from: \"$input\""

        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.1)
            })
            put("systemInstruction", JSONObject().apply {
                put("parts", JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", systemInstruction)
                    })
                })
            })
        }

        val requestBody = requestJson.toString().toRequestBody(JSON_MEDIA_TYPE)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e(TAG, "Request failed: ${response.code} ${response.message}")
                    return@withContext fallbackParse(input)
                }

                val bodyString = response.body?.string() ?: return@withContext fallbackParse(input)
                Log.d(TAG, "Response: $bodyString")

                val jsonResponse = JSONObject(bodyString)
                val candidates = jsonResponse.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    val firstCandidate = candidates.getJSONObject(0)
                    val content = firstCandidate.optJSONObject("content")
                    val parts = content?.optJSONArray("parts")
                    if (parts != null && parts.length() > 0) {
                        val text = parts.getJSONObject(0).optString("text")
                        if (!text.isNullOrEmpty()) {
                            try {
                                val cleanText = text.trim()
                                val parsedJson = JSONObject(cleanText)
                                val title = parsedJson.optString("title", input)
                                val category = parsedJson.optString("category", "Personal")
                                val locationName = parsedJson.optString("locationName", "")
                                val isHighPriority = parsedJson.optBoolean("isHighPriority", false)
                                val isPendingStop = parsedJson.optBoolean("isPendingStop", false)
                                return@withContext ParsedTask(title, category, locationName, isHighPriority, isPendingStop)
                            } catch (e: Exception) {
                                Log.e(TAG, "JSON parsing of model response failed", e)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Network or unexpected exception", e)
        }

        return@withContext fallbackParse(input)
    }

    // Query Gemini 3.5-flash to generate custom dynamic routing/efficiency suggestions
    suspend fun getEfficiencyTip(taskTitlesAndLocations: List<String>): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext "Return books is right next to your route to Whole Foods. Save 12 mins by doing both now."
        }

        val prompt = "Given this list of tasks: ${taskTitlesAndLocations.joinToString(", ")}. Generate a short, highly motivating 1-2 sentence AI suggestion showing route efficiency or task combining optimization. Keep it friendly and concise like a smart routing alert. Do not refer to things we don't know."

        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.7)
            })
        }

        val requestBody = requestJson.toString().toRequestBody(JSON_MEDIA_TYPE)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string()
                    if (bodyString != null) {
                        val jsonResponse = JSONObject(bodyString)
                        val candidates = jsonResponse.optJSONArray("candidates")
                        if (candidates != null && candidates.length() > 0) {
                            val firstCandidate = candidates.getJSONObject(0)
                            val content = firstCandidate.optJSONObject("content")
                            val parts = content?.optJSONArray("parts")
                            if (parts != null && parts.length() > 0) {
                                val text = parts.getJSONObject(0).optString("text").trim()
                                if (text.isNotEmpty()) {
                                    return@withContext text
                                }
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating efficiency tip", e)
        }

        return@withContext "\"Return books\" is right next to your route to \"Whole Foods\". Save 12 mins by doing both now."
    }

    private fun fallbackParse(input: String): ParsedTask {
        val lowercase = input.lowercase()
        return when {
            lowercase.contains("tax") || lowercase.contains("form") -> {
                ParsedTask("Drop off tax forms", "Errands", "Registry Office", isHighPriority = false, isPendingStop = true)
            }
            lowercase.contains("coffee") || lowercase.contains("starbucks") -> {
                ParsedTask("Pick up coffee", "Groceries", "Starbucks", isHighPriority = false, isPendingStop = true)
            }
            lowercase.contains("milk") || lowercase.contains("grocer") -> {
                ParsedTask("Buy milk", "Groceries", "Whole Foods Market", isHighPriority = false, isPendingStop = true)
            }
            lowercase.contains("book") || lowercase.contains("library") -> {
                ParsedTask("Return books", "Errands", "Public Library", isHighPriority = false, isPendingStop = true)
            }
            lowercase.contains("review") || lowercase.contains("strategy") -> {
                ParsedTask("Q3 Strategy Review", "High Priority", "Office", isHighPriority = true, isPendingStop = false)
            }
            lowercase.contains("workout") || lowercase.contains("gym") -> {
                ParsedTask("Workout: High-Intensity Noir", "Errands", "Vanguard Gym", isHighPriority = false, isPendingStop = true)
            }
            else -> {
                // Generic parse
                val words = input.split(" ")
                val title = if (words.size > 5) words.take(5).joinToString(" ") + "..." else input
                ParsedTask(title, "Personal", "", isHighPriority = false, isPendingStop = false)
            }
        }
    }
}

data class ParsedTask(
    val title: String,
    val category: String,
    val locationName: String,
    val isHighPriority: Boolean,
    val isPendingStop: Boolean
)
