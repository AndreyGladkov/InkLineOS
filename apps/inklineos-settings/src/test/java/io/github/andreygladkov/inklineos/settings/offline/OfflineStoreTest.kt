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
}
