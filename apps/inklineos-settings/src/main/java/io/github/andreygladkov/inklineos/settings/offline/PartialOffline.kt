package io.github.andreygladkov.inklineos.settings.offline

import android.Manifest
import android.annotation.SuppressLint
import android.app.role.RoleManager
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import java.lang.reflect.Proxy
import java.util.concurrent.Executor
import java.util.concurrent.Executors

/** Ink Launcher keeps the list of apps the user marked as drifting; the partial kind cuts those off. */
class InkLauncher(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())

    val isHome: Boolean
        get() = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == PACKAGE

    fun driftingUids(): Set<Int> = driftingPackages().mapNotNull(::uid).toSet()

    fun driftingPackages(): Set<String> =
        context.contentResolver.query(DRIFTING_APPS, null, null, null, null)?.use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }.orEmpty()

    fun driftingAppsSubscription(observer: ContentObserver) = ContentSubscription {
        context.contentResolver.registerContentObserver(DRIFTING_APPS, false, observer)
    }

    fun listen(onChange: () -> Unit) {
        val driftingApps = driftingAppsSubscription(object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) = onChange()
        })
        driftingApps.ensure()
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    driftingApps.ensure()
                    onChange()
                }
            },
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        listenToHomeChanges(onChange)
    }

    // RoleManager's listener is a system API: this platform-signed app may call it, the public SDK does not
    // declare it, so it is reached by reflection.
    private fun listenToHomeChanges(onChange: () -> Unit) {
        val roles = context.getSystemService(RoleManager::class.java)
        val listenerClass = Class.forName("android.app.role.OnRoleHoldersChangedListener")
        val listener = Proxy.newProxyInstance(listenerClass.classLoader, arrayOf(listenerClass)) { proxy, method, args ->
            when (method.name) {
                "onRoleHoldersChanged" -> if (args?.firstOrNull() == RoleManager.ROLE_HOME) onChange()
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                "toString" -> "InkLauncher home listener"
                else -> null
            }
        }
        RoleManager::class.java
            .getMethod("addOnRoleHoldersChangedListenerAsUser", Executor::class.java, listenerClass, UserHandle::class.java)
            .invoke(roles, context.mainExecutor, listener, Process.myUserHandle())
    }

    private fun uid(packageName: String): Int? = try {
        context.packageManager.getPackageUid(packageName, 0)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    companion object {
        const val PACKAGE = "io.github.andreygladkov.inklauncher"
        val DRIFTING_APPS: Uri = "content://$PACKAGE.drifting/apps".toUri()
    }
}

/**
 * Cuts apps off the network through one of the firewall chains Android keeps for the device maker.
 * Changing a chain needs NETWORK_SETTINGS, which only the platform signature gets, and the methods
 * are system API outside the public SDK.
 */
class AppFirewall(private val context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val chain = ConnectivityManager::class.java.getField(CHAIN).getInt(null)

    // Enabling a chain closes the sockets of the apps it cuts off, which ConnectivityService refuses to do
    // for a caller on its main thread (NetworkOnMainThreadException), so changes go through one worker in order.
    private val worker = Executors.newSingleThreadExecutor()

    /** False on a system build that did not sign this app with its platform key. */
    val isAvailable: Boolean
        get() = context.checkSelfPermission(NETWORK_SETTINGS) == PERMISSION_GRANTED

    fun cutOff(uids: Set<Int>) = worker.execute {
        ConnectivityManager::class.java.getMethod("replaceFirewallChain", Int::class.javaPrimitiveType, IntArray::class.java)
            .invoke(connectivity, chain, uids.toIntArray())
        ConnectivityManager::class.java.getMethod("setFirewallChainEnabled", Int::class.javaPrimitiveType, Boolean::class.javaPrimitiveType)
            .invoke(connectivity, chain, uids.isNotEmpty())
    }

    private companion object {
        // OEM_DENY_3 is the chain `cmd connectivity set-package-networking-enabled` uses for debugging.
        const val CHAIN = "FIREWALL_CHAIN_OEM_DENY_2"
        const val NETWORK_SETTINGS = "android.permission.NETWORK_SETTINGS"
    }
}

enum class PartialAvailability { AVAILABLE, NEEDS_INK_LAUNCHER, UNSUPPORTED }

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
