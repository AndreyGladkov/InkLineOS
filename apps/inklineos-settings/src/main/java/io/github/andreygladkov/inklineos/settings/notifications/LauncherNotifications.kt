package io.github.andreygladkov.inklineos.settings.notifications

import android.content.Context
import android.provider.Settings

/**
 * While on, SystemUI keeps ordinary notifications out of the shade, the lock screen, heads-up and the
 * status bar icons, and Ink Launcher shows them. SystemUI of InkLine OS watches [KEY]; calls, alarms,
 * full-screen and ongoing notifications stay in SystemUI.
 */
class LauncherNotifications(private val context: Context) {
    var isEnabled: Boolean
        get() = Settings.Secure.getInt(context.contentResolver, KEY, 0) == 1
        set(value) {
            Settings.Secure.putInt(context.contentResolver, KEY, if (value) 1 else 0)
        }

    companion object {
        const val KEY = "inklineos_notifications_in_launcher"
    }
}
