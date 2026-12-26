package io.github.andreygladkov.inklineos.settings.offline

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

data class NetworkSwitches(val wifi: Boolean, val data: Boolean) {
    val online: Boolean get() = wifi || data

    fun turnedOnSince(earlier: NetworkSwitches, countingWifi: Boolean = true): Boolean =
        (countingWifi && wifi && !earlier.wifi) || (data && !earlier.data)
}

class AndroidNetwork(private val context: Context) {
    private val wifiManager = context.getSystemService(WifiManager::class.java)
    private val telephony = context.getSystemService(TelephonyManager::class.java)

    // MODIFY_PHONE_STATE, granted to this privileged app by the image, also lets it read the data switch.
    @get:SuppressLint("MissingPermission")
    val switches: NetworkSwitches get() = NetworkSwitches(wifiManager.isWifiEnabled, dataTelephony()?.isDataEnabledForReason(USER) == true)

    // Android lets only system apps targeting Q and above switch Wi-Fi; this app is one.
    @Suppress("DEPRECATION")
    fun turnOff(wifi: Boolean) {
        if (wifi) wifiManager.isWifiEnabled = false
        dataTelephony()?.setDataEnabledForReason(USER, false)
    }

    @Suppress("DEPRECATION")
    fun turnOn(wifi: Boolean, data: Boolean) {
        if (wifi) wifiManager.isWifiEnabled = true
        if (data) dataTelephony()?.setDataEnabledForReason(USER, true)
    }

    /**
     * Mobile data is watched through its global setting, `mobile_data<subId>` for the data SIM,
     * because a data-enabled listener needs READ_PHONE_STATE, a runtime permission the user could revoke.
     */
    fun listen(onChange: () -> Unit) {
        val handler = Handler(Looper.getMainLooper())
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = onChange()
            },
            IntentFilter(WifiManager.WIFI_STATE_CHANGED_ACTION),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        context.contentResolver.registerContentObserver(
            Settings.Global.CONTENT_URI,
            true,
            object : ContentObserver(handler) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    if (uri?.lastPathSegment?.startsWith(MOBILE_DATA) == true) onChange()
                }
            },
        )
    }

    private fun dataTelephony(): TelephonyManager? {
        val subscription = SubscriptionManager.getDefaultDataSubscriptionId()
        if (subscription == SubscriptionManager.INVALID_SUBSCRIPTION_ID) return null
        return telephony.createForSubscriptionId(subscription)
    }

    private companion object {
        const val USER = TelephonyManager.DATA_ENABLED_REASON_USER
        const val MOBILE_DATA = "mobile_data"
    }
}
