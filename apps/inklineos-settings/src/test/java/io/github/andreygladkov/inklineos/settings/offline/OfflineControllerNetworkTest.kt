package io.github.andreygladkov.inklineos.settings.offline

import android.app.Application
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSubscriptionManager
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class OfflineControllerNetworkTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val controller = context.offlineController
    private val wifi = context.getSystemService(WifiManager::class.java)
    private val data = context.getSystemService(TelephonyManager::class.java)

    @Before fun setUp() {
        ShadowSubscriptionManager.setDefaultDataSubscriptionId(SUBSCRIPTION)
        shadowOf(data).setTelephonyManagerForSubscriptionId(SUBSCRIPTION, data)
        setWifi(true)
    }

    @Test fun asBeforeLeavesDataOffWhenItWasOffBeforeTheMode() {
        controller.settings = controller.settings.copy(dataOnLeaving = DataOnLeaving.AS_BEFORE)
        setData(false)

        controller.toggle()
        controller.toggle()

        assertTrue(wifi.isWifiEnabled)
        assertFalse(dataOn())
    }

    @Test fun asBeforeBringsDataBackWhenItWasOnBeforeTheMode() {
        controller.settings = controller.settings.copy(dataOnLeaving = DataOnLeaving.AS_BEFORE)
        setData(true)

        controller.toggle()
        assertFalse(dataOn())
        controller.toggle()

        assertTrue(dataOn())
    }

    @Test fun turnOnBringsDataBackEvenWhenItWasOff() {
        controller.settings = controller.settings.copy(dataOnLeaving = DataOnLeaving.TURN_ON)
        setData(false)

        controller.toggle()
        controller.toggle()

        assertTrue(dataOn())
    }

    @Test fun leaveOffKeepsDataOffEvenWhenItWasOn() {
        controller.settings = controller.settings.copy(dataOnLeaving = DataOnLeaving.LEAVE_OFF)
        setData(true)

        controller.toggle()
        controller.toggle()

        assertTrue(wifi.isWifiEnabled)
        assertFalse(dataOn())
    }

    @Test fun aModeLeftWithoutWifiNeverTurnsWifiOn() {
        controller.settings = controller.settings.copy(turnsOffWifi = false)
        setWifi(false)

        toggleMode()
        toggleMode()

        assertFalse(wifi.isWifiEnabled)
    }

    @Test fun aModeLeftWithoutWifiLeavesWifiOn() {
        controller.settings = controller.settings.copy(turnsOffWifi = false)

        toggleMode()

        assertTrue(controller.isOn)
        assertTrue(wifi.isWifiEnabled)
        assertFalse(dataOn())
    }

    @Test fun aModeLeftWithoutWifiKeepsWifiOnAndIsNotEndedByIt() {
        controller.settings = controller.settings.copy(turnsOffWifi = false)
        setWifi(false)
        toggleMode()

        setWifi(true)

        assertTrue(controller.isOn)
        assertFalse(dataOn())
    }

    @Test fun turningWifiOnByHandEndsAModeThatTurnedItOff() {
        toggleMode()

        setWifi(true)

        assertFalse(controller.isOn)
    }

    @Test fun wifiTurnedOffByTheModeComesBackAfterItIsLeftOutOfTheModeMidway() {
        toggleMode()
        assertFalse(wifi.isWifiEnabled)

        controller.settings = controller.settings.copy(turnsOffWifi = false)
        toggleMode()

        assertTrue(wifi.isWifiEnabled)
    }

    private fun toggleMode() {
        controller.toggle()
        announceWifi()
    }

    private fun setWifi(on: Boolean) {
        wifi.isWifiEnabled = on
        announceWifi()
    }

    private fun announceWifi() {
        context.sendBroadcast(Intent(WifiManager.WIFI_STATE_CHANGED_ACTION).setPackage(context.packageName))
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun setData(on: Boolean) = data.setDataEnabledForReason(TelephonyManager.DATA_ENABLED_REASON_USER, on)

    private fun dataOn() = data.isDataEnabledForReason(TelephonyManager.DATA_ENABLED_REASON_USER)

    private companion object {
        const val SUBSCRIPTION = 1
    }
}
