package com.example.ui.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import com.example.ui.math.AngleMode
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class HistoryItem(
    val id: Long,
    val expression: String,
    val result: String,
    val timestamp: Long
)

class CalculatorPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HistoryItem(
                            id = obj.optLong("id", i.toLong()),
                            expression = obj.optString("expression", ""),
                            result = obj.optString("result", ""),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveHistory(items: List<HistoryItem>) {
        val trimmed = items.take(MAX_HISTORY_ITEMS)
        val arr = JSONArray()
        for (item in trimmed) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("expression", item.expression)
                    put("result", item.result)
                    put("timestamp", item.timestamp)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    fun loadDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)
    fun saveDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun loadScientificMode(): Boolean = prefs.getBoolean(KEY_SCIENTIFIC_MODE, false)
    fun saveScientificMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SCIENTIFIC_MODE, enabled).apply()
    }

    fun loadAngleMode(): AngleMode {
        val name = prefs.getString(KEY_ANGLE_MODE, AngleMode.DEG.name)
        return runCatching { AngleMode.valueOf(name ?: AngleMode.DEG.name) }
            .getOrDefault(AngleMode.DEG)
    }

    fun saveAngleMode(mode: AngleMode) {
        prefs.edit().putString(KEY_ANGLE_MODE, mode.name).apply()
    }

    fun loadMemory(): Double {
        val raw = prefs.getString(KEY_MEMORY, null) ?: return 0.0
        return raw.toDoubleOrNull() ?: 0.0
    }

    fun saveMemory(value: Double) {
        prefs.edit().putString(KEY_MEMORY, value.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "neumorphic_calculator_prefs"
        private const val KEY_HISTORY = "history_v1"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_SCIENTIFIC_MODE = "scientific_mode"
        private const val KEY_ANGLE_MODE = "angle_mode"
        private const val KEY_MEMORY = "memory_value"
        private const val MAX_HISTORY_ITEMS = 100
    }
}
