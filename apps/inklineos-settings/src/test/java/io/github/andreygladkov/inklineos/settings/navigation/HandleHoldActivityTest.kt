package io.github.andreygladkov.inklineos.settings.navigation

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.assertPureBlackAndWhite
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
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
class HandleHoldActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun holdingIsOnUntilSwitchedOffAndOpensFullyAfter300MillisByDefault() {
        val root = contentRoot(Robolectric.buildActivity(HandleHoldActivity::class.java).setup().get())
        val row = root.find<SwitchRow>().single()
        assertTrue(row.isChecked)
        assertEquals(300, HandleHold(context).fullOpenMillis)
        assertPureBlackAndWhite(render(root))
        row.performClick()
        assertFalse(HandleHold(context).isEnabled)
        assertFalse(row.isChecked)
    }

    @Test fun theFullOpeningDelayIsChosenOrSwitchedOff() {
        val root = contentRoot(Robolectric.buildActivity(HandleHoldActivity::class.java).setup().get())
        assertEquals(listOf("Нет", "200 мс", "300 мс", "500 мс", "800 мс"),
            root.find<InkButton>().map { it.text.toString() }.filter { it == "Нет" || it.endsWith("мс") })
        root.find<InkButton>().single { it.text == "500 мс" }.performClick()
        assertEquals(500, HandleHold(context).fullOpenMillis)
        root.find<InkButton>().single { it.text == "Нет" }.performClick()
        assertEquals(0, HandleHold(context).fullOpenMillis)
    }
}
