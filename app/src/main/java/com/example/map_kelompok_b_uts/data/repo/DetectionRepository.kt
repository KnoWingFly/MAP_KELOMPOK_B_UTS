package com.example.map_kelompok_b_uts.data.repo

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.map_kelompok_b_uts.data.datastore.DataStoreManager
import com.example.map_kelompok_b_uts.detection.models.DetectionHistoryItem
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/*================================== Detection Repository ==================================*/

/**
 * Manages depression detection history. Stores results locally using DataStore
 * and syncs with Firestore for cross-device access.
 */
class DetectionRepository(private val context: Context) {

    private val dataStore: DataStore<Preferences> =
        DataStoreManager.getDetectionHistoryDataStore(context.applicationContext)

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    companion object {
        private const val MAX_HISTORY_SIZE = 50  // Limits stored detection records
        private val HISTORY_KEY = stringPreferencesKey("detection_history")
    }

    private fun getUserId(): String? = auth.currentUser?.uid

    private fun getDetectionHistoryRef() =
        getUserId()?.let { firestore.collection("users").document(it).collection("detectionHistory") }

    private fun getLocalImageDir(): File {
        val dir = File(context.filesDir, "detection_images")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    val historyFlow: Flow<List<DetectionHistoryItem>> = callbackFlow {
        val userId = getUserId()

        if (userId == null) {
            val localFlow = dataStore.data.map { preferences ->
                val jsonString = preferences[HISTORY_KEY] ?: "[]"
                parseHistoryJson(jsonString)
            }
            localFlow.collect { trySend(it) }
            return@callbackFlow
        }

        val listener = getDetectionHistoryRef()
            ?.orderBy("timestamp", Query.Direction.DESCENDING)
            ?.limit(MAX_HISTORY_SIZE.toLong())
            ?.addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener

                val historyList = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val localPath = doc.getString("localImagePath")
                        val localUri = if (localPath != null) {
                            val file = File(localPath)
                            if (file.exists()) file.toUri() else null
                        } else null

                        DetectionHistoryItem(
                            id = doc.id,
                            imageUrl = "",
                            localUri = localUri,
                            timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis(),
                            result = doc.getString("result") ?: "Unknown",
                            confidence = doc.getDouble("confidence")?.toFloat() ?: 0f
                        )
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()

                trySend(historyList)
            }

        awaitClose { listener?.remove() }
    }

    suspend fun saveDetection(item: DetectionHistoryItem) {
        var savedImagePath: String? = null

        if (item.localUri != null) {
            savedImagePath = saveImageLocally(item.id, item.localUri)
        }

        val itemWithPath = if (savedImagePath != null) {
            item.copy(localUri = File(savedImagePath).toUri())
        } else {
            item
        }

        saveToLocal(itemWithPath)

        val userId = getUserId() ?: return

        try {
            val data = hashMapOf(
                "localImagePath" to savedImagePath,
                "timestamp" to item.timestamp,
                "result" to item.result,
                "confidence" to item.confidence
            )

            getDetectionHistoryRef()?.document(item.id)?.set(data)?.await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveImageLocally(itemId: String, uri: Uri): String? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val outputFile = File(getLocalImageDir(), "$itemId.jpg")
            FileOutputStream(outputFile).use { output ->
                inputStream.copyTo(output)
            }
            inputStream.close()
            outputFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private suspend fun saveToLocal(item: DetectionHistoryItem) {
        dataStore.edit { preferences ->
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()

            currentList.add(0, item)

            if (currentList.size > MAX_HISTORY_SIZE) {
                currentList.subList(MAX_HISTORY_SIZE, currentList.size).clear()
            }

            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }
    }

    suspend fun deleteDetection(itemId: String) {
        dataStore.edit { preferences ->
            val currentJson = preferences[HISTORY_KEY] ?: "[]"
            val currentList = parseHistoryJson(currentJson).toMutableList()
            currentList.removeAll { it.id == itemId }
            preferences[HISTORY_KEY] = serializeHistory(currentList)
        }

        try {
            val imageFile = File(getLocalImageDir(), "$itemId.jpg")
            if (imageFile.exists()) imageFile.delete()
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val userId = getUserId() ?: return

        try {
            getDetectionHistoryRef()?.document(itemId)?.delete()?.await()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun clearHistory() {
        dataStore.edit { preferences ->
            preferences[HISTORY_KEY] = "[]"
        }

        try {
            getLocalImageDir().listFiles()?.forEach { it.delete() }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val userId = getUserId() ?: return

        try {
            val snapshot = getDetectionHistoryRef()?.get()?.await()
            snapshot?.documents?.forEach { doc ->
                doc.reference.delete().await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun parseHistoryJson(json: String): List<DetectionHistoryItem> {
        return try {
            val jsonArray = JSONArray(json)
            List(jsonArray.length()) { index ->
                val jsonObject = jsonArray.getJSONObject(index)
                val localPath = jsonObject.optString("localUri", "")
                val localUri = if (localPath.isNotEmpty()) {
                    val file = File(localPath.removePrefix("file://"))
                    if (file.exists()) file.toUri() else null
                } else null

                DetectionHistoryItem(
                    id = jsonObject.getString("id"),
                    imageUrl = "",
                    localUri = localUri,
                    timestamp = jsonObject.getLong("timestamp"),
                    result = jsonObject.getString("result"),
                    confidence = jsonObject.getDouble("confidence").toFloat()
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun serializeHistory(items: List<DetectionHistoryItem>): String {
        val jsonArray = JSONArray()
        items.forEach { item ->
            val jsonObject = JSONObject().apply {
                put("id", item.id)
                put("imageUrl", "")
                put("localUri", item.localUri?.toString() ?: "")
                put("timestamp", item.timestamp)
                put("result", item.result)
                put("confidence", item.confidence.toDouble())
            }
            jsonArray.put(jsonObject)
        }
        return jsonArray.toString()
    }
}