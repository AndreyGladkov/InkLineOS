package io.github.andreygladkov.inklineos.settings.lockscreen

import android.graphics.Rect
import kotlin.math.roundToInt

/** How a picture of other proportions than the screen is laid on it. */
enum class PictureFit {
    /** Cut to fill the screen. */
    FILL,

    /** Whole, in the middle of the screen, on white paper. */
    CENTER,

    /** Whole, between the clock (with the day under it) and the lock icon, on white paper. */
    UNDER_CLOCK;

    /** The part of a [screen] the whole picture is fitted into, or null for a picture cut to fill it. */
    fun area(screen: Rect, clockShown: Boolean, dayShown: Boolean): Rect? = when {
        this == FILL -> null
        this == UNDER_CLOCK && clockShown -> Rect(
            screen.left,
            screen.top + (screen.height() * if (dayShown) DAY_BOTTOM else CLOCK_BOTTOM).roundToInt(),
            screen.right,
            screen.bottom - (screen.height() * LOCK_ICON_TOP).roundToInt(),
        )
        else -> Rect(screen)
    }

    companion object {
        // Measured on the A9 lock screen (824 x 1648), which moves the clock up by 75px while a notification is shown:
        // the large clock and the date end at up to 505px, the day card under them at up to 643px, and the lock icon
        // starts about 340px above the bottom. A gap of about 16dp is added under the clock.
        private const val CLOCK_BOTTOM = 0.33f
        private const val DAY_BOTTOM = 0.42f
        private const val LOCK_ICON_TOP = 0.22f

        fun fitInside(srcWidth: Int, srcHeight: Int, area: Rect): Rect =
            if (srcWidth.toLong() * area.height() > srcHeight.toLong() * area.width()) {
                val height = (srcHeight.toLong() * area.width() / srcWidth).toInt()
                val top = area.top + (area.height() - height) / 2
                Rect(area.left, top, area.right, top + height)
            } else {
                val width = (srcWidth.toLong() * area.height() / srcHeight).toInt()
                val left = area.left + (area.width() - width) / 2
                Rect(left, area.top, left + width, area.bottom)
            }
    }
}
