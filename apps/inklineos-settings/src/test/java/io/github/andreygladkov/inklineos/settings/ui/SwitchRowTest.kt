package io.github.andreygladkov.inklineos.settings.ui

import android.app.Application
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.pixels
import io.github.andreygladkov.ink.render
import kotlin.test.Test
import kotlin.test.assertEquals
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

    private fun inkPerRow(bitmap: android.graphics.Bitmap, width: Int): List<Int> =
        bitmap.pixels().toList().chunked(width).map { row -> row.count { it == Color.BLACK } }

    private companion object {
        const val WIDTH = 400
        const val TRACK_HEIGHT_PX = 54
    }
}
