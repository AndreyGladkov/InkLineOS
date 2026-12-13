package io.github.andreygladkov.inklineos.settings.navigation

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.SharedPreferences
import android.database.ContentObserver
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import io.github.andreygladkov.inklineos.settings.scrollpause.InkLauncher
import io.github.andreygladkov.inklineos.settings.scrollpause.ScrollGuard
import kotlin.math.roundToInt

/**
 * Gesture navigation gives a long press on the handle to Circle to Search where the Google app offers it and
 * to nobody otherwise, so an invisible strip over the handle catches it and Launcher3's own long press is
 * switched off meanwhile. Launcher3 still sees every touch through its gesture monitor and takes over swipes,
 * which reach the strip only as a cancel. A window that opens under a held finger does not take its touch, so
 * the strip also sees the finger stay on after the shade opened.
 *
 * The same service watches scrolling for [ScrollGuard]: the image enables this one accessibility service.
 */
class HandleHoldService : AccessibilityService() {
    private val windowManager by lazy { getSystemService(WindowManager::class.java) }
    private val handleHold by lazy { HandleHold(this) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val launcherLongPress by lazy { LauncherHandleLongPress(this) }
    private var openedOnLockScreen = false
    private val fullOpenHold by lazy {
        FullOpenHold(Handler(Looper.getMainLooper()), { handleHold.fullOpenMillis }) {
            strip?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
        }
    }
    private var strip: View? = null
    private var stripTouchable = true
    private var enabledListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private val navigationModeObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = showStripIfWanted()
    }
    private val inkLauncher by lazy { InkLauncher(this) }
    private var cachedDriftingApps: Set<String>? = null
    private val driftingAppsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            cachedDriftingApps = null
        }
    }
    private val driftingAppsSubscription by lazy { inkLauncher.driftingAppsSubscription(driftingAppsObserver) }
    private val scrollGuard by lazy {
        ScrollGuard(
            this,
            driftingApps = ::driftingApps,
            activeApp = { rootInActiveWindow?.packageName?.toString() },
            onLeave = { performGlobalAction(GLOBAL_ACTION_HOME) },
        )
    }

    override fun onServiceConnected() {
        contentResolver.registerContentObserver(HandleHold.navigationModeUri, false, navigationModeObserver)
        driftingAppsSubscription.ensure()
        enabledListener = handleHold.listen(::showStripIfWanted)
        showStripIfWanted()
    }

    private fun driftingApps(): Set<String> = cachedDriftingApps ?: run {
        val watched = driftingAppsSubscription.ensure()
        inkLauncher.driftingPackages().also { if (watched) cachedDriftingApps = it }
    }

    override fun onDestroy() {
        contentResolver.unregisterContentObserver(navigationModeObserver)
        contentResolver.unregisterContentObserver(driftingAppsObserver)
        scrollGuard.stop()
        enabledListener?.let(handleHold::stopListening)
        removeStrip()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        scrollGuard.onEvent(event)
        if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) followNavigationBar()
    }

    // An overlay of an accessibility service is not told when the navigation bar hides, but the window list
    // changes then, and the metrics of the service report the bar as the focused app has it.
    private fun followNavigationBar() {
        val view = strip ?: return
        val touchable = windowManager.currentWindowMetrics.windowInsets.isVisible(WindowInsets.Type.navigationBars())
        if (touchable == stripTouchable) return
        stripTouchable = touchable
        windowManager.updateViewLayout(view, layoutParams(touchable))
    }

    override fun onInterrupt() = Unit

    private fun showStripIfWanted() {
        if (handleHold.isGestureNavigation && handleHold.isEnabled) addStrip() else removeStrip()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addStrip() {
        if (strip != null) return
        val detector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true

            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (isShadeOpen()) closeShade()
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                strip?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                if (isShadeOpen()) {
                    closeShade()
                } else {
                    openShade()
                    fullOpenHold.onShadeOpened()
                }
            }
        })
        val view = View(this).apply { setOnTouchListener { _, event -> fullOpenHold.onTouch(event); detector.onTouchEvent(event) } }
        stripTouchable = true
        windowManager.addView(view, layoutParams(stripTouchable))
        strip = view
        launcherLongPress.setEnabled(false)
    }

    // The shade is one SystemUI window for the status bar, the pulled-down shade and the lock screen: it fills
    // the screen only when pulled down. On the lock screen it always does, and its accessibility tree keeps the
    // quick settings tiles even when they are folded away, so there only the strip's own opening is known.
    private fun isShadeOpen(): Boolean {
        if (keyguard.isKeyguardLocked) return openedOnLockScreen
        openedOnLockScreen = false
        val screenHeight = windowManager.maximumWindowMetrics.bounds.height()
        return windows.any { window ->
            window.type == AccessibilityWindowInfo.TYPE_SYSTEM && Rect().also(window::getBoundsInScreen).height() == screenHeight
        }
    }

    private fun openShade() {
        performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        openedOnLockScreen = keyguard.isKeyguardLocked
    }

    private fun closeShade() {
        performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
        openedOnLockScreen = false
    }

    private fun removeStrip() {
        val view = strip ?: return
        windowManager.removeView(view)
        strip = null
        launcherLongPress.setEnabled(true)
    }

    private fun layoutParams(touchable: Boolean) = WindowManager.LayoutParams(
        dp(STRIP_WIDTH_DP),
        handleHeight(),
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            (if (touchable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
        PixelFormat.TRANSPARENT,
    ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        fitInsetsTypes = 0
    }

    private fun handleHeight(): Int = windowManager.maximumWindowMetrics.windowInsets
        .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
        .takeIf { it > 0 } ?: dp(FALLBACK_HEIGHT_DP)

    private fun dp(value: Float) = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val STRIP_WIDTH_DP = 160f
        const val FALLBACK_HEIGHT_DP = 24f
    }
}
