package io.github.andreygladkov.inklineos.settings.lockscreen

import android.content.Context
import androidx.core.content.edit

class LockScreenSummary(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) {
            prefs.edit { putBoolean(KEY_ENABLED, value) }
            DaySummaryProvider.notifyChanged(context)
        }

    private companion object {
        const val PREFS = "lock_screen"
        const val KEY_ENABLED = "summary_shown"
    }
}
