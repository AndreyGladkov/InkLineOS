package io.github.andreygladkov.inklineos.settings.offline

enum class DataOnLeaving {
    TURN_ON,
    AS_BEFORE,
    LEAVE_OFF;

    /** A mode entered by a build that did not record the data switch reads as entered with data on, as that build left it. */
    fun turnsOn(dataWasOn: Boolean?): Boolean = when (this) {
        TURN_ON -> true
        AS_BEFORE -> dataWasOn != false
        LEAVE_OFF -> false
    }
}
