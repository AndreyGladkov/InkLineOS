package io.github.andreygladkov.inklineos.settings.scrollpause

import android.content.Context
import androidx.core.content.edit

class ScrollPause(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    var swipesPerMinute: Int
        get() = prefs.getInt(KEY_SWIPES, DEFAULT_SWIPES).coerceAtLeast(SWIPE_CHOICES.first())
        set(value) = prefs.edit { putInt(KEY_SWIPES, value) }

    var pauseMinutes: Int
        get() = prefs.getInt(KEY_PAUSE_MINUTES, DEFAULT_PAUSE_MINUTES)
        set(value) = prefs.edit { putInt(KEY_PAUSE_MINUTES, value.coerceAtLeast(PAUSE_CHOICES.first())) }

    companion object {
        private const val PREFS = "scroll_pause"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_SWIPES = "swipes_per_minute"
        private const val KEY_PAUSE_MINUTES = "pause_minutes"
        private const val DEFAULT_SWIPES = 30
        private const val DEFAULT_PAUSE_MINUTES = 3
        val SWIPE_CHOICES = listOf(20, 30, 40, 50)
        val PAUSE_CHOICES = listOf(1, 3, 5, 10, 15)
    }
}
