package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.map_kelompok_b_uts.data.datastore.DataStoreManager
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/*================================== Detection Repository ================================== */

/**
 * Manages CRUD operations for detection history using DataStore.
 */
class DetectionRepository(private val context: Context) {

    // DataStore for saving detection history
    private val dataStore: DataStore<Preferences> =
        DataStoreManager.getDetectionHistoryDataStore(context.applicationContext)

    companion object {
        // Limit how many detections we keep
        private const val MAX_HISTORY_SIZE = 50

        // Key for the history JSON in DataStore
        private val HISTORY_KEY = stringPreferencesKey("detection_history")
    }

    /**
     * Exposes the detection history as a reactive stream.
     */
    val historyFlow: Flow<List<DetectionHistoryItem>> = dataStore.data.map { preferences ->
        val jsonString = preferences[HISTORY_KEY] ?: "[]"
        parseHistoryJson(jsonString)
    }

    /**
     * Saves a new detection result, trimming the list if it exceeds the size limit.
     */
    suspend fun saveDetection(item: DetectionHistoryItem) {
        dataStore.edit { preferences ->
            // Get current list
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()

            // Add new item to the top
            currentList.add(0, item)

            // Keep the list from growing too large
            if (currentList.size > MAX_HISTORY_SIZE) {
                currentList.subList(MAX_HISTORY_SIZE, currentList.size).clear()
            }

            // Save back to DataStore
            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }
    }

    /**
     * Deletes a specific item from history using its ID.
     */
    suspend fun deleteDetection(itemId: String) {
        dataStore.edit { preferences ->
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()

            // Find and remove the item by its unique ID
            currentList.removeAll { it.id == itemId }

            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }
    }

    /**
     * Wipes all detection history.
     */
    suspend fun clearHistory() {
        dataStore.edit { preferences ->
            preferences[HISTORY_KEY] = "[]"
        }
    }

    /**
     * Converts the JSON string from DataStore into a list of items.
     */
    private fun parseHistoryJson(json: String): List<DetectionHistoryItem> {
        return try {
            val jsonArray = JSONArray(json)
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
        } catch (e: Exception) {
            // On error, return empty list to prevent app crash
            emptyList()
        }
    }

    /**
     * Converts the list of items back into a JSON string for DataStore.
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
 * 1. DataStore: Modern data storage solution, replaces SharedPreferences.
 *
 * 2. Flow: A stream of data that can be collected asynchronously.
 *
 * 3. suspend fun: A function that can be paused and resumed, used for coroutines.
 *
 * 4. dataStore.edit: A safe, transactional way to update data in DataStore.
 *
 * 5. companion object: Declares members that are tied to the class, not instances.
 */