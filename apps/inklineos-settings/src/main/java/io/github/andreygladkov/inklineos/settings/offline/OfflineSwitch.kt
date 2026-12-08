package io.github.andreygladkov.inklineos.settings.offline

/**
 * A system switch the mode turns off while it is on. It is left alone until the mode first turns it off, so a
 * switch the user keeps off is not turned on by a mode that never touched it, and turned back on when the mode ends.
 */
class OfflineSwitch(private val set: (on: Boolean) -> Unit) {
    private var off: Boolean? = null

    fun follow(off: Boolean) {
        if (off != this.off && (off || this.off != null)) set(!off)
        this.off = off
    }
}
