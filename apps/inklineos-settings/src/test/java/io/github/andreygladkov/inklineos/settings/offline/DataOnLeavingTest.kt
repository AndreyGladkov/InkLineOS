package io.github.andreygladkov.inklineos.settings.offline

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DataOnLeavingTest {
    @Test
    fun `turn on brings data back even when it was off`() {
        assertTrue(DataOnLeaving.TURN_ON.turnsOn(dataWasOn = false))
    }

    @Test
    fun `as before brings data back only when it was on`() {
        assertTrue(DataOnLeaving.AS_BEFORE.turnsOn(dataWasOn = true))
        assertFalse(DataOnLeaving.AS_BEFORE.turnsOn(dataWasOn = false))
    }

    @Test
    fun `as before brings data back for a mode entered without a record`() {
        assertTrue(DataOnLeaving.AS_BEFORE.turnsOn(dataWasOn = null))
    }

    @Test
    fun `leave off keeps data off even when it was on`() {
        assertFalse(DataOnLeaving.LEAVE_OFF.turnsOn(dataWasOn = true))
    }
}
