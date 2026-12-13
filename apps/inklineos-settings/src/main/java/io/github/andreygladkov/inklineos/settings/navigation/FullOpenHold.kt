package io.github.andreygladkov.inklineos.settings.navigation

import android.os.Handler
import android.view.MotionEvent

/** Keeping the finger on the handle after its long press opened the shade opens the shade fully. */
class FullOpenHold(
    private val handler: Handler,
    private val delayMillis: () -> Int,
    openFully: () -> Unit,
) {
    private val fire = Runnable(openFully)

    fun onShadeOpened() {
        val delay = delayMillis()
        if (delay > 0) handler.postDelayed(fire, delay.toLong())
    }

    fun onTouch(event: MotionEvent) {
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            handler.removeCallbacks(fire)
        }
    }
}
