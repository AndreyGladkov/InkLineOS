package io.github.andreygladkov.inklineos.settings.lockscreen

import io.github.andreygladkov.inklineos.settings.R

/**
 * Pixel art pictures offered for the lock screen, a quarter of the A9 screen on each side and drawn in the panel's
 * 16 greys, so that enlarged four times they fill the screen without a single grey the panel lacks.
 */
object LockScreenPresets {
    val all = listOf(
        R.drawable.lock_picture_desktop,
        R.drawable.lock_picture_night,
        R.drawable.lock_picture_hello,
        R.drawable.lock_picture_features,
    )
}
