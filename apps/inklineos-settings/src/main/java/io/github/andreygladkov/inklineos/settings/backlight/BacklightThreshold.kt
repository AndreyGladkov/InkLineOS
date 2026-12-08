package io.github.andreygladkov.inklineos.settings.backlight

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlin.math.roundToInt

/**
 * The ambient light, in lux, from which adaptive brightness keeps the frontlight off. The display service of
 * InkLine OS stretches its brightness curve to end at [KEY] instead of at the curve's last level, [DEFAULT_LUX].
 */
class BacklightThreshold(context: Context) {
    private val resolver = context.contentResolver
    private val handler = Handler(Looper.getMainLooper())
    private var adjustmentToRestore: Float? = null
    private val restoreAdjustment = Runnable {
        adjustmentToRestore?.let { Settings.System.putFloat(resolver, AUTO_BRIGHTNESS_ADJUSTMENT, it) }
        adjustmentToRestore = null
    }

    var offLux: Int
        get() = Settings.Secure.getFloat(resolver, KEY, DEFAULT_LUX.toFloat()).roundToInt()
        set(value) {
            Settings.Secure.putFloat(resolver, KEY, value.coerceIn(STEPS.first(), STEPS.last()).toFloat())
            recalculateAdaptiveBrightness()
        }

    val canDarken: Boolean get() = offLux > STEPS.first()
    val canLighten: Boolean get() = offLux < STEPS.last()

    fun darker() {
        STEPS.lastOrNull { it < offLux }?.let { offLux = it }
    }

    fun lighter() {
        STEPS.firstOrNull { it > offLux }?.let { offLux = it }
    }

    fun reset() {
        offLux = DEFAULT_LUX
    }

    // The display service reads the threshold only when it recalculates the brightness, which the ambient light
    // starts once it moves past its hysteresis, and a change of the adaptive brightness adjustment starts at once.
    // The adjustment is moved by an amount too small to see and put back a moment later.
    private fun recalculateAdaptiveBrightness() {
        val current = Settings.System.getFloat(resolver, AUTO_BRIGHTNESS_ADJUSTMENT, 0f)
        val original = adjustmentToRestore ?: current
        adjustmentToRestore = original
        val nudged = if (original + NUDGE <= 1f) original + NUDGE else original - NUDGE
        Settings.System.putFloat(resolver, AUTO_BRIGHTNESS_ADJUSTMENT, if (current == original) nudged else original)
        handler.removeCallbacks(restoreAdjustment)
        handler.postDelayed(restoreAdjustment, RESTORE_DELAY_MS)
    }

    companion object {
        const val KEY = "inklineos_backlight_off_lux"
        const val DEFAULT_LUX = 150
        val STEPS = listOf(5, 10, 15, 20, 30, 40, 50, 60, 80, 100, 125, 150, 200, 300)
        const val AUTO_BRIGHTNESS_ADJUSTMENT = "screen_auto_brightness_adj"
        private const val NUDGE = 0.001f
        private const val RESTORE_DELAY_MS = 1000L

        /** Lux as the screen shows them: steady enough not to redraw the e-ink panel at every reading. */
        fun rounded(lux: Float): Int = when {
            lux < 20f -> lux.roundToInt()
            lux < 100f -> (lux / 5f).roundToInt() * 5
            else -> (lux / 10f).roundToInt() * 10
        }
    }
}
