package io.github.andreygladkov.inklineos.settings.offline

import kotlin.test.Test
import kotlin.test.assertEquals

class OfflineSwitchTest {
    private val sent = mutableListOf<Boolean>()
    private val switch = OfflineSwitch { on -> sent += on }

    @Test fun aSwitchTheModeNeverTurnedOffIsLeftAlone() {
        switch.follow(off = false)
        switch.follow(off = false)
        assertEquals(emptyList(), sent)
    }

    @Test fun theModeTurnsTheSwitchOffAndBackOnWhenItEnds() {
        switch.follow(off = false)
        switch.follow(off = true)
        switch.follow(off = false)
        assertEquals(listOf(false, true), sent)
    }

    @Test fun aRepeatedStateSendsNothingMore() {
        switch.follow(off = true)
        switch.follow(off = true)
        assertEquals(listOf(false), sent)
    }
}
