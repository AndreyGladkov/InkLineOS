package io.github.andreygladkov.inklineos.settings.scrollpause

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class ScrollPauseActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun thePauseIsOffUntilSwitchedOnAndItsChoicesAreKept() {
        val root = contentRoot(Robolectric.buildActivity(ScrollPauseActivity::class.java).setup().get())
        val row = root.find<SwitchRow>().single()
        assertFalse(row.isChecked)
        row.performClick()
        assertTrue(ScrollPause(context).isEnabled)
        assertTrue(row.isChecked)
        root.find<InkButton>().single { it.text == "20" }.performClick()
        root.find<InkButton>().single { it.text == "10 мин" }.performClick()
        assertEquals(20, ScrollPause(context).swipesPerMinute)
        assertEquals(10, ScrollPause(context).pauseMinutes)
        assertPureBlackAndWhite(render(root))
    }

    @Test fun theSwitchLabelStartsWhereTheExplanationDoes() {
        val root = contentRoot(Robolectric.buildActivity(ScrollPauseActivity::class.java).setup().get())
        render(root)
        val row = root.find<SwitchRow>().single()
        val explanation = root.find<InkTextView>().first { it.text.startsWith("Если") }
        assertEquals(explanation.left, row.left + row.paddingLeft)
    }

    @Test fun aRateBelowTheLowestStepReadsAsTheLowestStep() {
        context.getSharedPreferences("scroll_pause", 0).edit().putInt("swipes_per_minute", 10).commit()
        assertEquals(20, ScrollPause(context).swipesPerMinute)
    }
}
