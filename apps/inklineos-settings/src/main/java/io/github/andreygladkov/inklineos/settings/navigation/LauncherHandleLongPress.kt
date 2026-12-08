package io.github.andreygladkov.inklineos.settings.navigation

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.core.os.bundleOf

/**
 * Launcher3 (Trebuchet) gives a long press on the handle to Circle to Search, which opens a window over the
 * shade, unless the DeviceConfig flag launcher/ENABLE_LONG_PRESS_NAV_HANDLE is false; it rereads the flag
 * as it changes. Switched on again by deleting the flag, so Launcher3's own default comes back.
 */
class LauncherHandleLongPress(private val context: Context) {
    fun setEnabled(enabled: Boolean) {
        try {
            if (enabled) {
                context.contentResolver.call(CONFIG, METHOD_DELETE, FLAG, null)
            } else {
                context.contentResolver.call(CONFIG, METHOD_PUT, FLAG, bundleOf(KEY_VALUE to "false"))
            }
        } catch (e: SecurityException) {
            // WRITE_DEVICE_CONFIG comes with the platform signature, which an image with another key does not give.
            Log.w(TAG, "Launcher3 keeps its long press on the handle", e)
        }
    }

    private companion object {
        const val TAG = "LauncherHandleLongPress"
        // DeviceConfig.setProperty is a system API; it is this call to SettingsProvider underneath
        // (Settings.CALL_METHOD_PUT_CONFIG and CALL_METHOD_DELETE_CONFIG, NameValueTable.VALUE).
        val CONFIG: Uri = "content://settings/config".toUri()
        const val METHOD_PUT = "PUT_config"
        const val METHOD_DELETE = "DELETE_config"
        const val KEY_VALUE = "value"
        const val FLAG = "launcher/ENABLE_LONG_PRESS_NAV_HANDLE"
    }
}
