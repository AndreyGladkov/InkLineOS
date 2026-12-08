package io.github.andreygladkov.inklineos.settings.scrollpause

import kotlin.test.Test
import kotlin.test.assertEquals

class ScrollDistanceTest {
    private val distance = ScrollDistance(maxPx = 1_000)

    @Test fun aReportedDeltaIsTheDistanceWhicheverWay() {
        assertEquals(226, distance.of(LIST, deltaY = 226, scrollY = 0, maxScrollY = 0))
        assertEquals(150, distance.of(LIST, deltaY = -150, scrollY = 0, maxScrollY = 0))
    }

    @Test fun anUndefinedDeltaIsTheChangeOfTheScrollPosition() {
        assertEquals(0, distance.of(PAGE, deltaY = -1, scrollY = 3, maxScrollY = 13_045))
        assertEquals(400, distance.of(PAGE, deltaY = -1, scrollY = 403, maxScrollY = 13_045))
        assertEquals(100, distance.of(PAGE, deltaY = -1, scrollY = 303, maxScrollY = 13_045))
    }

    @Test fun noDeltaAndNoPositionIsNoDistance() {
        assertEquals(0, distance.of(FRAME, deltaY = -1, scrollY = 0, maxScrollY = 0))
        assertEquals(0, distance.of(FRAME, deltaY = -1, scrollY = 0, maxScrollY = 0))
    }

    @Test fun aJumpIsCappedAtAScreen() {
        distance.of(PAGE, deltaY = -1, scrollY = 0, maxScrollY = 13_045)
        assertEquals(1_000, distance.of(PAGE, deltaY = -1, scrollY = 9_000, maxScrollY = 13_045))
    }

    private companion object {
        const val LIST = "com.vk.im/androidx.recyclerview.widget.RecyclerView"
        const val PAGE = "com.android.chrome/android.webkit.WebView"
        const val FRAME = "com.android.chrome/android.widget.FrameLayout"
    }
}
