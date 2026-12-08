package io.github.andreygladkov.inklineos.settings.offline.ui

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkEditText
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.InkTimeActivity
import io.github.andreygladkov.inklineos.settings.offline.OfflineInterval
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = A9_QUALIFIERS)
class IntervalEditActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val controller = context.offlineController

    @Test fun aNewIntervalIsSavedOnBack() {
        val activity = open(IntervalEditActivity.create(context))
        chooseTime(activity, "23:00", LocalTime.of(22, 30))
        button(activity, "Сб").performClick()
        back(activity)
        assertTrue(activity.isFinishing)
        assertEquals(listOf(OfflineInterval(LocalTime.of(22, 30), LocalTime.of(7, 0), DayOfWeek.entries.toSet() - DayOfWeek.SATURDAY)), controller.intervals)
    }

    @Test fun aNewIntervalLeftUntouchedIsNotMade() {
        val activity = open(IntervalEditActivity.create(context))
        back(activity)
        assertTrue(activity.isFinishing)
        assertEquals(emptyList(), controller.intervals)
    }

    @Test fun anEditedIntervalReplacesTheOldOne() {
        controller.saveInterval(null, OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY)))
        val activity = open(IntervalEditActivity.edit(context, 0))
        button(activity, "Вт").performClick()
        @Suppress("DEPRECATION") activity.onBackPressed()
        assertTrue(activity.isFinishing)
        assertEquals(listOf(OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY))), controller.intervals)
    }

    @Test fun anIntervalWithoutDaysStaysOpenUntilBackIsPressedAgain() {
        controller.saveInterval(null, OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY)))
        val activity = open(IntervalEditActivity.edit(context, 0))
        button(activity, "Пн").performClick()
        back(activity)
        assertFalse(activity.isFinishing)
        assertTrue(texts(activity).any { it.startsWith("Выберите") })
        back(activity)
        assertTrue(activity.isFinishing)
        assertEquals(setOf(DayOfWeek.MONDAY), controller.intervals.single().days)
    }

    @Test fun aNewIntervalIsSavedWithTheNameTyped() {
        val activity = open(IntervalEditActivity.create(context))
        nameField(activity).setText("  Сон ")
        back(activity)
        assertTrue(activity.isFinishing)
        assertEquals("Сон", controller.intervals.single().name)
    }

    @Test fun anIntervalShowsItsNameAndIsRenamed() {
        controller.saveInterval(null, OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY), name = "Обед"))
        val activity = open(IntervalEditActivity.edit(context, 0))
        assertEquals("Обед", nameField(activity).text.toString())
        nameField(activity).setText("")
        back(activity)
        assertTrue(activity.isFinishing)
        assertEquals(OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY)), controller.intervals.single())
    }

    private fun open(intent: Intent) = Robolectric.buildActivity(IntervalEditActivity::class.java, intent).setup().get()

    private fun chooseTime(activity: IntervalEditActivity, shown: String, time: LocalTime) {
        button(activity, shown).performClick()
        val picker = shadowOf(activity).nextStartedActivityForResult
        shadowOf(activity).receiveResult(picker.intent, Activity.RESULT_OK, InkTimeActivity.intent(context, "", time))
    }

    private fun back(activity: IntervalEditActivity) = contentRoot(activity).find<InkButton>().single { it.contentDescription == "Назад" }.performClick()

    private fun button(activity: IntervalEditActivity, label: String) = contentRoot(activity).find<InkButton>().first { it.text.toString() == label }

    private fun nameField(activity: IntervalEditActivity) = contentRoot(activity).find<InkEditText>().single()

    private fun texts(activity: IntervalEditActivity) = contentRoot(activity).find<InkTextView>().map { it.text.toString() }
}
