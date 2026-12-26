package io.github.andreygladkov.inklineos.settings.offline

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NetworkSwitchesTest {
    private val off = NetworkSwitches(wifi = false, data = false)

    @Test
    fun `either switch makes the phone online`() {
        assertTrue(NetworkSwitches(wifi = true, data = false).online)
        assertTrue(NetworkSwitches(wifi = false, data = true).online)
        assertFalse(off.online)
    }

    @Test
    fun `only a switch going from off to on counts as turned on`() {
        assertTrue(NetworkSwitches(wifi = true, data = false).turnedOnSince(off))
        assertTrue(NetworkSwitches(wifi = true, data = true).turnedOnSince(NetworkSwitches(wifi = true, data = false)))
        assertFalse(NetworkSwitches(wifi = true, data = false).turnedOnSince(NetworkSwitches(wifi = true, data = false)))
        assertFalse(off.turnedOnSince(NetworkSwitches(wifi = true, data = true)))
    }

    @Test
    fun `wifi going on counts only while it is counted`() {
        assertFalse(NetworkSwitches(wifi = true, data = false).turnedOnSince(off, countingWifi = false))
        assertTrue(NetworkSwitches(wifi = true, data = true).turnedOnSince(off, countingWifi = false))
    }
}
