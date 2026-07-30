package com.meshlink.model

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * In-memory + on-disk store: endpointId -> list of messages.
 * Uses SharedPreferences with JSON serialization (no Room, per project constraints).
 */
object ChatHistory {

    private const val PREFS_NAME = "meshlink_chat_prefs"
    private const val KEY_HISTORY = "chat_history_json"

    private lateinit var prefs: SharedPreferences
    private val history = mutableMapOf<String, MutableList<Message>>()
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        loadFromDisk()
        initialized = true
    }

    fun getMessages(endpointId: String): List<Message> {
        return history[endpointId] ?: emptyList()
    }

    fun addMessage(endpointId: String, message: Message) {
        val list = history.getOrPut(endpointId) { mutableListOf() }
        list.add(message)
        saveToDisk()
    }

    fun clear(endpointId: String) {
        history.remove(endpointId)
        saveToDisk()
    }

    private fun loadFromDisk() {
        val json = prefs.getString(KEY_HISTORY, null) ?: return
        try {
            val root = JSONObject(json)
            root.keys().forEach { endpointId ->
                val arr = root.getJSONArray(endpointId)
                val list = mutableListOf<Message>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        Message(
                            text = obj.getString("text"),
                            isMine = obj.getBoolean("isMine"),
                            timestamp = obj.getLong("timestamp")
                        )
                    )
                }
                history[endpointId] = list
            }
        } catch (e: Exception) {
            // Corrupted or empty data — start fresh
        }
    }

    private fun saveToDisk() {
        val root = JSONObject()
        history.forEach { (endpointId, messages) ->
            val arr = JSONArray()
            messages.forEach { msg ->
                val obj = JSONObject()
                obj.put("text", msg.text)
                obj.put("isMine", msg.isMine)
                obj.put("timestamp", msg.timestamp)
                arr.put(obj)
            }
            root.put(endpointId, arr)
        }
        prefs.edit().putString(KEY_HISTORY, root.toString()).apply()
    }
}