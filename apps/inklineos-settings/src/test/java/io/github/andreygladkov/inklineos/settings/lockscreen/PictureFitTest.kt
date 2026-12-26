package io.github.andreygladkov.inklineos.settings.lockscreen

import android.graphics.Rect
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class PictureFitTest {
    private val screen = Rect(0, 0, 800, 1600)

    @Test fun aFilledPictureHasNoAreaOfItsOwn() {
        assertNull(PictureFit.FILL.area(screen, clockShown = true, dayShown = true))
    }

    @Test fun aCenteredPictureMayTakeTheWholeScreen() {
        assertEquals(screen, PictureFit.CENTER.area(screen, clockShown = true, dayShown = true))
    }

    @Test fun underTheClockThePictureKeepsBetweenTheDateAndTheLockIcon() {
        assertEquals(Rect(0, 528, 800, 1248), PictureFit.UNDER_CLOCK.area(screen, clockShown = true, dayShown = false))
    }

    @Test fun underTheClockThePictureKeepsBelowTheDayShownUnderTheClock() {
        assertEquals(Rect(0, 672, 800, 1248), PictureFit.UNDER_CLOCK.area(screen, clockShown = true, dayShown = true))
    }

    @Test fun withoutTheClockThePlaceUnderItIsTheWholeScreen() {
        assertEquals(screen, PictureFit.UNDER_CLOCK.area(screen, clockShown = false, dayShown = true))
    }

    @Test fun aWidePictureTakesTheWidthInTheMiddleOfTheArea() {
        assertEquals(Rect(0, 600, 800, 1000), PictureFit.fitInside(2000, 1000, Rect(0, 400, 800, 1200)))
    }

    @Test fun aTallPictureTakesTheHeightInTheMiddleOfTheArea() {
        assertEquals(Rect(200, 400, 600, 1200), PictureFit.fitInside(500, 1000, Rect(0, 400, 800, 1200)))
    }

    @Test fun aSmallPictureIsEnlargedToTheArea() {
        assertEquals(Rect(0, 0, 800, 1600), PictureFit.fitInside(10, 20, screen))
    }
}
