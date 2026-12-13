package io.github.andreygladkov.inklineos.settings.offline

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.LocationManager
import android.os.Process
import android.os.UserHandle

/**
 * Since Android 13 BluetoothManagerService lets only system apps turn Bluetooth on and off, and only with the
 * BLUETOOTH_CONNECT runtime permission, which the user grants when choosing the setting. Without it nothing changes.
 */
class BluetoothSwitch(private val context: Context) {
    private val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter

    val isPermitted: Boolean
        get() = context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PERMISSION_GRANTED

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun set(on: Boolean) {
        val adapter = adapter ?: return
        if (!isPermitted) return
        if (on) adapter.enable() else adapter.disable()
    }
}

/** Turning location on and off is system API needing WRITE_SECURE_SETTINGS. */
class LocationSwitch(context: Context) {
    private val location = context.getSystemService(LocationManager::class.java)

    fun set(on: Boolean) {
        LocationManager::class.java
            .getMethod("setLocationEnabledForUser", Boolean::class.javaPrimitiveType, UserHandle::class.java)
            .invoke(location, on, Process.myUserHandle())
    }
}
