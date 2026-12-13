package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Activity
import android.app.Application
import android.graphics.ImageDecoder
import android.widget.ImageView
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.contentRoot
import io.github.andreygladkov.ink.find
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.inklineos.settings.ui.SwitchRow
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class PictureChoiceActivityTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    @Test fun everyPresetIsOfferedInTheProportionsOfTheScreen() {
        val activity = Robolectric.buildActivity(PictureChoiceActivity::class.java).setup().get()
        val tiles = contentRoot(activity).find<ImageView>().filter { it.contentDescription?.startsWith("Картинка") == true }
        assertEquals(LockScreenPresets.all.size, tiles.size)
        tiles.forEach { assertEquals(it.width * 2, it.height) }
        assertTrue(tiles.all { it.isShown })
    }

    @Test fun aTappedPresetIsReturned() {
        val activity = Robolectric.buildActivity(PictureChoiceActivity::class.java).setup().get()
        contentRoot(activity).find<ImageView>().single { it.contentDescription == "Картинка 3" }.performClick()
        assertTrue(activity.isFinishing)
        assertEquals(Activity.RESULT_OK, shadowOf(activity).resultCode)
        assertEquals(2, shadowOf(activity).resultIntent.getIntExtra(PictureChoiceActivity.EXTRA_PRESET, -2))
    }

    @Test fun withoutAStoredPictureThereIsNoSwitch() {
        val activity = Robolectric.buildActivity(PictureChoiceActivity::class.java).setup().get()
        assertFalse(contentRoot(activity).find<SwitchRow>().single().isShown)
    }

    @Test fun aStoredPictureIsSwitchedOffAndBackOnWithoutAChoice() {
        LockScreenPicture(context).import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true)
        val activity = Robolectric.buildActivity(PictureChoiceActivity::class.java).setup().get()
        val shown = contentRoot(activity).find<SwitchRow>().single()
        assertEquals("Показывать картинку\nВыключенная картинка сохранится", shown.text.toString())
        assertTrue(shown.isShown)
        assertTrue(shown.isChecked)

        shown.performClick()
        assertFalse(shown.isChecked)
        assertFalse(LockScreenPicture(context).isSet)
        assertFalse(activity.isFinishing)
        shown.performClick()
        assertTrue(LockScreenPicture(context).isSet)
    }

    @Test fun theGalleryIsReturnedAsTheGalleryChoice() {
        val activity = Robolectric.buildActivity(PictureChoiceActivity::class.java).setup().get()
        contentRoot(activity).find<InkButton>().single { it.text == "Из галереи" }.performClick()
        assertEquals(PictureChoiceActivity.GALLERY, shadowOf(activity).resultIntent.getIntExtra(PictureChoiceActivity.EXTRA_PRESET, -2))
    }
}
