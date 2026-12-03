package io.github.andreygladkov.inklineos.settings.navigation

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.Settings
import androidx.core.content.edit

class HandleHold(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit { putBoolean(KEY_ENABLED, value) }

    fun listen(onChange: () -> Unit): SharedPreferences.OnSharedPreferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == KEY_ENABLED) onChange() }
            .also(prefs::registerOnSharedPreferenceChangeListener)

    fun stopListening(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    val isGestureNavigation: Boolean
        get() = Settings.Secure.getInt(context.contentResolver, NAVIGATION_MODE, -1) == NAVIGATION_MODE_GESTURES

    companion object {
        private const val PREFS = "navigation"
        private const val KEY_ENABLED = "hold_handle_opens_shade"
        // Settings.Secure.NAVIGATION_MODE and NAV_BAR_MODE_GESTURAL are hidden; both are stable since Android 10.
        private const val NAVIGATION_MODE = "navigation_mode"
        private const val NAVIGATION_MODE_GESTURES = 2

        val navigationModeUri: Uri = Settings.Secure.getUriFor(NAVIGATION_MODE)
    }
}
