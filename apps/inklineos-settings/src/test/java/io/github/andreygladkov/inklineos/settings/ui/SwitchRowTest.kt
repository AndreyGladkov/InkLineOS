package io.github.andreygladkov.inklineos.settings.ui

import android.app.Application
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.pixels
import io.github.andreygladkov.ink.render
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = A9_QUALIFIERS)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SwitchRowTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun theTrackHasNoStepAtItsTopOrBottomWhateverTheRowHeight() {
        for (height in 125..126) for (checked in listOf(true, false)) {
            val row = SwitchRow(context).apply { isChecked = checked }
            val rows = inkPerRow(render(row, WIDTH, height), WIDTH)
            val inked = rows.filter { it > 0 }
            assertEquals(TRACK_HEIGHT_PX, inked.size, "height $height, checked $checked: $inked")
            assertEquals(inked.first(), inked.last(), "height $height, checked $checked: $inked")
        }
    }

    @Test fun onlyThePressOnTheSwitchIsTakenNotTheOneOnTheTitle() {
        val row = SwitchRow(context).apply {
            text = "Заголовок"
            setOnClickListener {}
            measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(126, View.MeasureSpec.EXACTLY))
            layout(0, 0, WIDTH, 126)
        }

        assertFalse(row.dispatchTouchEvent(down(1f)))
        assertFalse(row.isPressed)
        assertTrue(row.dispatchTouchEvent(down(WIDTH - 1f)))
    }

    @Test fun aPressedRowStaysOnPaperAndShowsTheSwitchInItsNewPosition() {
        val pressed = row(checked = false).apply { isPressed = true }
        assertContentEquals(render(row(checked = true), WIDTH, HEIGHT).pixels(), render(pressed, WIDTH, HEIGHT).pixels())
    }

    @Test fun theClickEndsThePreviewSoTheSwitchShowsOnlyWhatTheClickDid() {
        val pressed = row(checked = false).apply { isPressed = true }
        pressed.performClick()
        assertContentEquals(render(row(checked = false), WIDTH, HEIGHT).pixels(), render(pressed, WIDTH, HEIGHT).pixels())
    }

    private fun row(checked: Boolean) = SwitchRow(context).apply {
        text = "Заголовок"
        isChecked = checked
    }

    private fun down(x: Float) = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, x, 63f, 0)

    private fun inkPerRow(bitmap: android.graphics.Bitmap, width: Int): List<Int> =
        bitmap.pixels().toList().chunked(width).map { row -> row.count { it == Color.BLACK } }

    private companion object {
        const val WIDTH = 400
        const val HEIGHT = 126
        const val TRACK_HEIGHT_PX = 54
    }
}
