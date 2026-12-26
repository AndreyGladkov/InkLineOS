package io.github.andreygladkov.inklineos.settings.offline.ui

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.graphics.Rect
import android.os.Looper
import android.text.Spanned
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.text.style.TypefaceSpan
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.render
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.inklineos.settings.offline.DataOnLeaving
import io.github.andreygladkov.inklineos.settings.offline.OfflineInterval
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import java.time.DayOfWeek
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = A9_QUALIFIERS)
class OfflineActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun aNamedIntervalIsListedUnderItsNameWithItsTimeBelow() {
        context.offlineController.saveInterval(null, OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), DayOfWeek.entries.toSet(), name = "Сон"))
        context.offlineController.saveInterval(null, OfflineInterval(LocalTime.of(13, 0), LocalTime.of(14, 0), setOf(DayOfWeek.MONDAY)))
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val listed = contentRoot(activity).find<InkButton>().map { it.text.toString() }
        assertTrue("Сон\n23:00 – 07:00 · Каждый день" in listed, listed.toString())
        assertTrue("13:00 – 14:00\nПн" in listed, listed.toString())
    }

    @Test fun itemTitlesAreBoldLikeOnTheMainSettingsScreen() {
        context.offlineController.saveInterval(null, OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), DayOfWeek.entries.toSet(), name = "Сон"))
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val bold = InkTextView(activity).apply { isBold = true }.typeface
        val items = contentRoot(activity).find<InkButton>().filter { it.text.startsWith("Отключать Bluetooth") || it.text.startsWith("Сон") }
        assertEquals(2, items.size)
        items.forEach { item ->
            val text = item.text as Spanned
            assertSame(bold, text.getSpans(0, text.indexOf('\n'), TypefaceSpan::class.java).single().typeface, text.toString())
        }
    }

    @Test fun theSwitchOnTheStatusLineTakesThePhoneOfflineAndBack() {
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().visible().get()
        val status = contentRoot(activity).find<SwitchRow>().first()
        assertEquals("В сети", status.text.toString())
        assertTrue(status.isChecked)

        tap(status, status.width - 1f)
        assertTrue(context.offlineController.widgetContent().modeOn)
        assertFalse(status.isChecked)
        assertTrue(status.text.startsWith("Офлайн"), status.text.toString())

        tap(status, status.width - 1f)
        assertFalse(context.offlineController.widgetContent().modeOn)
        assertTrue(status.isChecked)
    }

    @Test fun theWidgetOpensTheScreenWithTheLauncherIntentToReuseItsTask() {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(ComponentName(context, OfflineActivity::class.java))
        assertTrue(OfflineActivity.standalone(context).filterEquals(launcher), launcher.toString())
    }

    @Test fun everyRowAndTextStartsAtTheEdgeOfTheAddButton() {
        context.offlineController.saveInterval(null, OfflineInterval(LocalTime.of(23, 0), LocalTime.of(7, 0), DayOfWeek.entries.toSet(), name = "Сон"))
        val root = contentRoot(Robolectric.buildActivity(OfflineActivity::class.java).setup().get())
        render(root)
        val edge = root.leftOf(root.find<InkButton>().single { it.text.toString() == "Добавить интервал" })
        val rows = root.find<InkButton>().filter { it.text.startsWith("Отключать") || it.text.startsWith("Сон") } + root.find<SwitchRow>().first()
        rows.forEach { assertEquals(edge, root.leftOf(it) + it.paddingLeft, it.text.toString()) }
        val texts = root.find<InkTextView>().filter { it !is InkButton && it.isShown && it.text.isNotEmpty() }
        assertTrue(texts.size >= 3, texts.map { it.text }.toString())
        texts.forEach { assertEquals(edge, root.leftOf(it) + it.paddingLeft, it.text.toString()) }
    }

    @Test fun turningBluetoothOffWithTheModeAsksForThePermissionFirst() {
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single { it.text.startsWith("Отключать Bluetooth") }

        row.performClick()

        assertEquals(Manifest.permission.BLUETOOTH_CONNECT, shadowOf(activity).lastRequestedPermission.requestedPermissions.single())
        assertFalse(context.offlineController.settings.turnsOffBluetooth)
        assertFalse(row.isChecked)
    }

    @Test fun withThePermissionBluetoothIsTurnedOffWithTheModeAndCanBeLeftOnAgain() {
        shadowOf(context).grantPermissions(Manifest.permission.BLUETOOTH_CONNECT)
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single { it.text.startsWith("Отключать Bluetooth") }

        row.performClick()
        assertTrue(context.offlineController.settings.turnsOffBluetooth)
        assertTrue(row.isChecked)

        row.performClick()
        assertFalse(context.offlineController.settings.turnsOffBluetooth)
    }

    @Test fun wifiCanBeLeftOutOfTheModeAndPutBack() {
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val row = contentRoot(activity).find<SwitchRow>().single { it.text.startsWith("Отключать Wi-Fi") }
        assertTrue(row.isChecked)

        row.performClick()
        assertFalse(context.offlineController.settings.turnsOffWifi)
        assertFalse(row.isChecked)

        row.performClick()
        assertTrue(context.offlineController.settings.turnsOffWifi)
    }

    @Test fun theWaysOfBringingMobileDataBackFitTheirButtonsOnTheA9() {
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val labels = listOf("Включать", "Как было", "Не включать")
        val choices = contentRoot(activity).find<InkButton>().filter { it.text.toString() in labels }

        assertEquals(labels.size, choices.size)
        choices.forEach { assertEquals(0, it.layout.getEllipsisCount(0), it.text.toString()) }
    }

    @Test fun theChosenWayOfBringingMobileDataBackIsSavedAndShown() {
        val activity = Robolectric.buildActivity(OfflineActivity::class.java).setup().get()
        val choices = contentRoot(activity).find<InkButton>()
        val turnOn = choices.single { it.text.toString() == "Включать" }
        val leaveOff = choices.single { it.text.toString() == "Не включать" }
        assertTrue(turnOn.isSelected)

        leaveOff.performClick()

        assertEquals(DataOnLeaving.LEAVE_OFF, context.offlineController.settings.dataOnLeaving)
        assertTrue(leaveOff.isSelected)
        assertFalse(turnOn.isSelected)
    }

    private fun ViewGroup.leftOf(view: View) = Rect().also { view.getDrawingRect(it) }.apply { offsetDescendantRectToMyCoords(view, this) }.left

    private fun tap(view: View, x: Float) {
        val y = view.height / 2f
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            MotionEvent.obtain(0, 0, action, x, y, 0).also { view.dispatchTouchEvent(it) }.recycle()
        }
        shadowOf(Looper.getMainLooper()).idle()
    }
}
