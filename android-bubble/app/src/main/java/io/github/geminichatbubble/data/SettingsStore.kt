package io.github.geminichatbubble.data

import android.content.Context

/**
 * Persists non-sensitive preferences such as selected Gemini model and last bubble edge position.
 */
class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var model: String
        get() = prefs.getString(KEY_MODEL, GeminiClient.DEFAULT_MODEL)
            ?.takeIf { it.isNotBlank() }
            ?: GeminiClient.DEFAULT_MODEL
        set(value) {
            val cleaned = value.trim().ifEmpty { GeminiClient.DEFAULT_MODEL }
            prefs.edit().putString(KEY_MODEL, cleaned).apply()
        }

    var bubbleOnRightSide: Boolean
        get() = prefs.getBoolean(KEY_BUBBLE_RIGHT, true)
        set(value) {
            prefs.edit().putBoolean(KEY_BUBBLE_RIGHT, value).apply()
        }

    var bubbleY: Int
        get() = prefs.getInt(KEY_BUBBLE_Y, -1)
        set(value) {
            prefs.edit().putInt(KEY_BUBBLE_Y, value).apply()
        }

    companion object {
        private const val PREFS_NAME = "gemini_bubble_settings"
        private const val KEY_MODEL = "selected_model"
        private const val KEY_BUBBLE_RIGHT = "bubble_on_right_side"
        private const val KEY_BUBBLE_Y = "bubble_y"
    }
}
