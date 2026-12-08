package io.github.andreygladkov.inklineos.settings.backlight

import android.app.Activity
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkHeader
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkWindow
import io.github.andreygladkov.ink.ui.addSection
import io.github.andreygladkov.inklineos.settings.R
import kotlin.math.roundToInt

class BacklightActivity : Activity(), SensorEventListener {
    private val threshold by lazy { BacklightThreshold(this) }
    private val sensors by lazy { getSystemService(SensorManager::class.java) }
    private val lightSensor by lazy { sensors.getDefaultSensor(Sensor.TYPE_LIGHT) }
    private var shownLux: Int? = null
    private lateinit var adaptiveOff: InkTextView
    private lateinit var now: InkTextView
    private lateinit var fromHere: InkButton
    private lateinit var fromHereSummary: InkTextView
    private lateinit var current: InkTextView
    private lateinit var darker: InkButton
    private lateinit var lighter: InkButton
    private lateinit var reset: InkButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        InkWindow.setContent(this, LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            addView(InkHeader.of(this@BacklightActivity, getString(R.string.backlight), ::finish))
            addView(body())
        })
    }

    override fun onResume() {
        super.onResume()
        lightSensor?.let { sensors.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL) }
        show()
    }

    override fun onPause() {
        sensors.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        val lux = BacklightThreshold.rounded(event.values[0])
        if (lux == shownLux) return
        shownLux = lux
        show()
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    private fun body() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(PADDING_DP)
        setPadding(padding, padding, padding, padding)
        addView(text(getString(R.string.backlight_explanation)), wide())
        adaptiveOff = text(getString(R.string.backlight_adaptive_off)).apply { isBold = true }
        addView(adaptiveOff, wide().apply { topMargin = dp(GAP_DP) })
        addSection(getString(R.string.backlight_now))
        addView(lightNow(), wide().apply { topMargin = dp(GAP_DP) })
        fromHereSummary = text(getString(R.string.backlight_from_here_summary))
        addView(fromHereSummary, wide().apply { topMargin = dp(GAP_DP) })
        addSection(getString(R.string.backlight_threshold))
        current = InkTextView(this@BacklightActivity).apply { textScale = InkStyle.DISPLAY_SCALE }
        addView(current, wide().apply { topMargin = dp(GAP_DP) })
        addView(steps(), wide().apply { topMargin = dp(GAP_DP) })
        reset = InkButton(this@BacklightActivity).apply {
            text = getString(R.string.backlight_reset, BacklightThreshold.DEFAULT_LUX)
            setOnClickListener {
                threshold.reset()
                show()
            }
        }
        addView(reset, wide().apply { topMargin = dp(GAP_DP) })
    }

    private fun lightNow() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        now = InkTextView(this@BacklightActivity).apply { textScale = InkStyle.DISPLAY_SCALE }
        addView(now, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        fromHere = InkButton(this@BacklightActivity).apply {
            setText(R.string.backlight_from_here)
            textScale = InkStyle.SECONDARY_SCALE
            setOnClickListener {
                shownLux?.let { threshold.offLux = it }
                show()
            }
        }
        addView(fromHere, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun steps() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        darker = stepButton(R.string.backlight_darker) { threshold.darker() }.apply { isJoinedEnd = true }
        lighter = stepButton(R.string.backlight_lighter) { threshold.lighter() }.apply { isJoinedStart = true }
        addView(darker, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        addView(lighter, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = -(InkStyle.LINE_DP * resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
        })
    }

    private fun stepButton(label: Int, step: () -> Unit) = InkButton(this).apply {
        setText(label)
        textScale = InkStyle.SECONDARY_SCALE
        setOnClickListener {
            step()
            show()
        }
    }

    private fun show() {
        adaptiveOff.visibility = if (isAdaptiveBrightnessOn()) View.GONE else View.VISIBLE
        now.text = if (lightSensor == null) getString(R.string.backlight_no_sensor) else shownLux?.let { getString(R.string.backlight_lux, it) } ?: "—"
        val canTakeLightNow = if (shownLux == null) View.GONE else View.VISIBLE
        fromHere.visibility = canTakeLightNow
        fromHereSummary.visibility = canTakeLightNow
        val offLux = threshold.offLux
        current.text = getString(R.string.backlight_lux, offLux)
        darker.isEnabled = threshold.canDarken
        lighter.isEnabled = threshold.canLighten
        reset.visibility = if (offLux == BacklightThreshold.DEFAULT_LUX) View.GONE else View.VISIBLE
    }

    private fun isAdaptiveBrightnessOn() =
        Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL) ==
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

    private fun text(value: String) = InkTextView(this).apply {
        text = value
        textScale = InkStyle.SECONDARY_SCALE
    }

    private fun wide() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val PADDING_DP = 16f
        const val GAP_DP = 8f
    }
}
