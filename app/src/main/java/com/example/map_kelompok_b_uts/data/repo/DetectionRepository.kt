package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import androidx.core.net.toUri

/*================================== Detection Repository ================================== */

/**
 * Manages saving and retrieving detection history using DataStore.
 * Converts history items to/from a JSON string for persistence.
 */
class DetectionRepository(private val context: Context) {

    // Unique DataStore instance for detection history
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "detection_history")

    companion object {
        // Key for storing the history JSON string in DataStore
        private val HISTORY_KEY = stringPreferencesKey("detection_history")
    }

    /**
     * Provides a real-time flow of the detection history list.
     */
    val historyFlow: Flow<List<DetectionHistoryItem>> = context.dataStore.data.map { preferences ->
        // Get the stored JSON, or an empty array string if it's null
        val jsonString = preferences[HISTORY_KEY] ?: "[]"
        parseHistoryJson(jsonString)
    }

    /**
     * Adds a new detection result to the history.
     */
    suspend fun saveDetection(item: DetectionHistoryItem) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()

            // Add new item to the top of the list
            currentList.add(0, item)

            // Limit history to the 50 most recent items to save space
            if (currentList.size > 50) {
                currentList.subList(50, currentList.size).clear()
            }

            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }
    }

    /**
     * Removes a specific item from history by its ID.
     */
    suspend fun deleteDetection(itemId: String) {
        context.dataStore.edit { preferences ->
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()

            // Find and remove the item with the matching ID
            currentList.removeAll { it.id == itemId }
            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }
    }

    /**
     * Deletes all saved detection history.
     */
    suspend fun clearHistory() {
        context.dataStore.edit { preferences ->
            preferences[HISTORY_KEY] = "[]" // Overwrite with an empty JSON array
        }
    }

    /**
     * Converts a JSON string into a list of DetectionHistoryItem objects.
     */
    private fun parseHistoryJson(json: String): List<DetectionHistoryItem> {
        return try {
            val jsonArray = JSONArray(json)
            // Loop through the JSON array and map each object to a DetectionHistoryItem
            List(jsonArray.length()) { index ->
                val jsonObject = jsonArray.getJSONObject(index)
                DetectionHistoryItem(
                    id = jsonObject.getString("id"),
                    imageUri = jsonObject.getString("imageUri").toUri(),
                    timestamp = jsonObject.getLong("timestamp"),
                    result = jsonObject.getString("result"),
                    confidence = jsonObject.getDouble("confidence").toFloat()
                )
            }
        } catch (_: Exception) {
            // If parsing fails, return an empty list to prevent crashes
            emptyList()
        }
    }

    /**
     * Converts a list of DetectionHistoryItem objects into a JSON string for storage.
     */
    private fun serializeHistory(items: List<DetectionHistoryItem>): String {
        val jsonArray = JSONArray()
        items.forEach { item ->
            val jsonObject = JSONObject().apply {
                put("id", item.id)
                put("imageUri", item.imageUri.toString())
                put("timestamp", item.timestamp)
                put("result", item.result)
                put("confidence", item.confidence.toDouble())
            }
            jsonArray.put(jsonObject)
        }
        return jsonArray.toString()
    }
}

/*================================== More Explanation ================================== */
/*
 * 1. DataStore:just read on OnboardingPreference i tired to type its again
 *
 * 2. JSON (JSONArray/JSONObject): A lightweight text format for data interchange. Used here to store a list of objects as a single string.
 *
 * 3. Uri (Uniform Resource Identifier): A reference to a resource, like an image file path on the device.
 *
 * 4. Serialize/Parse: Serialization is converting an object into a string (or byte stream). Parsing is the reverse process.
 */