package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LockScreenPictureProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val provider = Robolectric.setupContentProvider(LockScreenPictureProvider::class.java)

    @Test fun withoutAPictureTheStateHasNoTokenAndThereIsNoImage() {
        assertEquals(0L to 1, state())
        assertFailsWith<FileNotFoundException> { provider.openFile(LockScreenPictureProvider.IMAGE, "r") }
    }

    @Test fun thePictureIsServedWithItsTokenAndClockSetting() {
        val picture = LockScreenPicture(context)
        picture.import(ImageDecoder.createSource(ByteBuffer.wrap(png())))
        picture.isClockShown = false

        assertEquals(picture.token to 0, state())
        val served = provider.openFile(LockScreenPictureProvider.IMAGE, "r").use { FileInputStream(it.fileDescriptor).readBytes() }
        assertContentEquals(picture.file.readBytes(), served)
    }

    @Test fun aSwitchedOffPictureIsServedAsNone() {
        val picture = LockScreenPicture(context)
        picture.import(ImageDecoder.createSource(ByteBuffer.wrap(png())))
        picture.isShown = false

        assertEquals(0L to 1, state())
        assertFailsWith<FileNotFoundException> { provider.openFile(LockScreenPictureProvider.IMAGE, "r") }
    }

    @Test fun theFadeIsHalfUntilChosen() {
        assertEquals(50, fadePercent())
        LockScreenPicture(context).fadePercent = 25
        assertEquals(25, fadePercent())
    }

    @Test fun aPictureUnderTheClockIsServedWithoutTheFade() {
        LockScreenPicture(context).refit(PictureFit.UNDER_CLOCK)
        assertEquals(0, fadePercent())
    }

    @Test fun thePictureCannotBeOpenedForWriting() {
        assertFailsWith<IllegalArgumentException> { provider.openFile(LockScreenPictureProvider.IMAGE, "rw") }
    }

    private fun fadePercent() = provider.query(LockScreenPictureProvider.STATE, null, null, null, null).use { cursor ->
        cursor.moveToFirst()
        cursor.getInt(cursor.getColumnIndexOrThrow(LockScreenPictureProvider.COLUMN_FADE_PERCENT))
    }

    private fun state() = provider.query(LockScreenPictureProvider.STATE, null, null, null, null).use { cursor ->
        assertEquals(1, cursor.count)
        cursor.moveToFirst()
        cursor.getLong(cursor.getColumnIndexOrThrow(LockScreenPictureProvider.COLUMN_TOKEN)) to
            cursor.getInt(cursor.getColumnIndexOrThrow(LockScreenPictureProvider.COLUMN_CLOCK_SHOWN))
    }

    private fun png() = ByteArrayOutputStream().also {
        Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()
}
