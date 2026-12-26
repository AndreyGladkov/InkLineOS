package io.github.andreygladkov.inklineos.settings.offline

import android.app.Application
import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class OfflineStoreTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val prefs = context.getSharedPreferences("offline", Context.MODE_PRIVATE)

    @Test fun aPartialModeLeftByAnOlderBuildReadsAsOffBecauseItKeptTheNetworkOn() {
        prefs.edit { putBoolean("on", true).putString("kind", "PARTIAL").putString("leaves_at", "2026-12-12T07:00") }

        assertFalse(OfflineStore(context).state.on)
    }

    @Test fun aFullModeLeftByAnOlderBuildStaysOn() {
        prefs.edit { putBoolean("on", true).putString("kind", "FULL").putString("leaves_at", "2026-12-12T07:00") }

        assertEquals(OfflineState(on = true, leavesAt = LocalDateTime.of(2026, 12, 12, 7, 0)), OfflineStore(context).state)
    }

    @Test fun savingTheStateDropsTheKindOfAnOlderBuild() {
        prefs.edit { putString("kind", "PARTIAL").putString("settings_kind", "PARTIAL") }
        val store = OfflineStore(context)

        store.state = OfflineState(on = true)
        store.settings = OfflineSettings()

        assertTrue(store.state.on)
        assertFalse(prefs.contains("kind"))
        assertFalse(prefs.contains("settings_kind"))
    }

    @Test fun mobileDataIsTurnedOnUntilAnotherChoiceIsSaved() {
        val store = OfflineStore(context)
        assertEquals(DataOnLeaving.TURN_ON, store.settings.dataOnLeaving)

        store.settings = store.settings.copy(dataOnLeaving = DataOnLeaving.LEAVE_OFF)

        assertEquals(DataOnLeaving.LEAVE_OFF, OfflineStore(context).settings.dataOnLeaving)
    }

    @Test fun wifiIsTurnedOffWithTheModeUntilItIsLeftOut() {
        val store = OfflineStore(context)
        assertTrue(store.settings.turnsOffWifi)

        store.settings = store.settings.copy(turnsOffWifi = false)

        assertFalse(OfflineStore(context).settings.turnsOffWifi)
    }

    @Test fun aModeReadsAsHavingTurnedWifiOffUntilItRecordsOtherwise() {
        val store = OfflineStore(context)
        assertTrue(store.wifiOffByMode)

        store.saveWifiOffByMode(false)

        assertFalse(OfflineStore(context).wifiOffByMode)
    }

    @Test fun theDataSwitchBeforeOfflineIsUnknownUntilTheModeRecordsIt() {
        val store = OfflineStore(context)
        assertNull(store.dataBeforeOffline)

        store.saveDataBeforeOffline(false)

        assertEquals(false, OfflineStore(context).dataBeforeOffline)
    }
}
