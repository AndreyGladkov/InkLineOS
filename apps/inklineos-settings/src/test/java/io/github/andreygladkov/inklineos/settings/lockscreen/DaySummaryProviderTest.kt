package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class DaySummaryProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    private fun query() = Robolectric.setupContentProvider(DaySummaryProvider::class.java)
        .query(DaySummaryProvider.URI, null, null, null, null)

    @Test fun theDayIsOneRowWithTheModeRunningWhileItIsOn() {
        context.offlineController.toggle()

        query().use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(1, cursor.getInt(cursor.getColumnIndexOrThrow(DaySummaryProvider.COLUMN_MODE_ON_RUNNING)))
            assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow(DaySummaryProvider.COLUMN_UNLOCKS)))
            assertEquals(true, cursor.getLong(cursor.getColumnIndexOrThrow(DaySummaryProvider.COLUMN_AT)) > 0)
        }
    }

    @Test fun nothingIsShownWhileTheSummaryIsOff() {
        LockScreenSummary(context).isEnabled = false

        query().use { cursor -> assertEquals(0, cursor.count) }
    }
}
