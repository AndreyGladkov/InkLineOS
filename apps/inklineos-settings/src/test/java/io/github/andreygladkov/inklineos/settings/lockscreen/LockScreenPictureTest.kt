package io.github.andreygladkov.inklineos.settings.lockscreen

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Rect
import androidx.test.core.app.ApplicationProvider
import io.github.andreygladkov.ink.A9_QUALIFIERS
import io.github.andreygladkov.ink.eink.GreyDither
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = A9_QUALIFIERS)
class LockScreenPictureTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)

    @Test fun aWidePictureLosesItsSides() {
        assertEquals(Rect(750, 0, 1250, 1000), LockScreenPicture.centerCrop(2000, 1000, 500, 1000))
    }

    @Test fun aTallPictureLosesItsTopAndBottom() {
        assertEquals(Rect(0, 500, 500, 1500), LockScreenPicture.centerCrop(500, 2000, 500, 1000))
    }

    @Test fun aPictureOfTheScreenProportionsIsKeptWhole() {
        assertEquals(Rect(0, 0, 1000, 2000), LockScreenPicture.centerCrop(1000, 2000, 500, 1000))
    }

    @Test fun aLargePictureIsDecodedSmallerButNeverBelowTheScreen() {
        assertEquals(4, LockScreenPicture.sampleSize(4000, 8000, 824, 1647))
        assertEquals(1, LockScreenPicture.sampleSize(1000, 2000, 824, 1647))
        assertEquals(1, LockScreenPicture.sampleSize(300, 600, 824, 1647))
    }

    @Test fun anImportThatCannotReplaceThePictureLeavesNoPartialFileBehind() {
        val picture = LockScreenPicture(context, clock)
        File(picture.file, "blocker").apply { parentFile!!.mkdirs(); createNewFile() }

        assertFailsWith<IllegalStateException> { picture.import(ImageDecoder.createSource(context.resources, LockScreenPresets.all.first()), crisp = true) }
        assertEquals(listOf(picture.file.name), context.filesDir.list()!!.filter { it.startsWith(picture.file.name) })
        assertFalse(picture.isStored)
    }

    @Test fun anImportedPictureIsGrayAndTheSizeOfTheScreenInPortrait() {
        val picture = LockScreenPicture(context, clock)
        picture.import(png(Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }))

        assertTrue(picture.isSet)
        assertEquals(NOW, picture.token)
        val saved = BitmapFactory.decodeFile(picture.file.path)
        val screen = context.resources.displayMetrics
        assertEquals(minOf(screen.widthPixels, screen.heightPixels) to maxOf(screen.widthPixels, screen.heightPixels), saved.width to saved.height)
        val pixel = saved.getPixel(saved.width / 2, saved.height / 2)
        assertEquals(Color.red(pixel), Color.green(pixel))
        assertEquals(Color.green(pixel), Color.blue(pixel))
    }

    @Test fun aPictureImportedAgainInTheSameMillisecondStillGetsANewToken() {
        val picture = LockScreenPicture(context, clock)
        picture.import(png(Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)))
        picture.import(png(Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)))

        assertEquals(NOW + 1, picture.token)
    }

    @Test fun aSwitchedOffPictureLeavesTheLockScreenButStaysStored() {
        val picture = LockScreenPicture(context, clock)
        picture.import(png(Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)))
        picture.isShown = false

        assertFalse(picture.isSet)
        assertEquals(0L, picture.token)
        assertTrue(picture.isStored)
        assertTrue(picture.file.exists())
        picture.isShown = true
        assertEquals(NOW, picture.token)
    }

    @Test fun aNewPictureIsShownEvenAfterTheOldOneWasSwitchedOff() {
        val picture = LockScreenPicture(context, clock)
        picture.import(png(Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)))
        picture.isShown = false
        picture.import(png(Bitmap.createBitmap(10, 20, Bitmap.Config.ARGB_8888)))

        assertTrue(picture.isSet)
        assertEquals(NOW + 1, picture.token)
    }

    @Test fun withoutAStoredPictureThereIsNothingToShow() {
        val picture = LockScreenPicture(context, clock)
        picture.isShown = true

        assertFalse(picture.isShown)
        assertFalse(picture.isSet)
    }

    @Test fun theClockIsShownUntilSwitchedOffWithOrWithoutAPicture() {
        val picture = LockScreenPicture(context, clock)
        assertTrue(picture.isClockShown)
        picture.isClockShown = false
        assertFalse(picture.isSet)
        assertFalse(LockScreenPicture(context).isClockShown)
    }

    @Test fun aCrispPictureIsEnlargedPixelByPixel() {
        val art = Bitmap.createBitmap(2, 4, Bitmap.Config.ARGB_8888).apply {
            for (y in 0 until 4) for (x in 0 until 2) setPixel(x, y, if ((x + y) % 2 == 0) Color.BLACK else Color.WHITE)
        }
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.import(png(art), crisp = true)

        val saved = BitmapFactory.decodeFile(picture.file.path)
        val greys = IntArray(saved.width * saved.height).also { saved.getPixels(it, 0, saved.width, 0, 0, saved.width, saved.height) }
            .map { Color.red(it) }.toSet()
        assertEquals(setOf(0, 255), greys)
    }

    @Test fun aDitheredPictureHasOnlyThePanelGreys() {
        val gradient = Bitmap.createBitmap(256, 512, Bitmap.Config.ARGB_8888).apply {
            for (y in 0 until 512) for (x in 0 until 256) setPixel(x, y, Color.rgb(x, x, x))
        }
        val picture = LockScreenPicture(context, clock, dithers = true)
        picture.import(png(gradient))

        val saved = BitmapFactory.decodeFile(picture.file.path)
        val greys = IntArray(saved.width * saved.height).also { saved.getPixels(it, 0, saved.width, 0, 0, saved.width, saved.height) }
            .map { Color.red(it) }.toSet()
        assertTrue(greys.all { it % GreyDither.STEP == 0 }, "$greys")
        assertTrue(greys.size > 8)
    }

    @Test fun everyPresetIsPixelArtInThePanelGreysAndTheScreenProportions() {
        LockScreenPresets.all.forEach { id ->
            val art = BitmapFactory.decodeResource(context.resources, id)
            assertEquals(art.width * 2, art.height)
            val greys = IntArray(art.width * art.height).also { art.getPixels(it, 0, art.width, 0, 0, art.width, art.height) }
            assertTrue(greys.all { Color.red(it) == Color.green(it) && Color.green(it) == Color.blue(it) && Color.red(it) % GreyDither.STEP == 0 })
        }
    }

    @Test fun aPictureIsCutToFillTheScreenUntilAnotherFitIsChosen() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        assertEquals(PictureFit.FILL, picture.fit)
        picture.import(png(solid(1600, 900)))

        assertEquals(0, grey(picture, 0.5f, 0.02f))
    }

    @Test fun aWholePictureLiesInTheMiddleOnWhitePaper() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.refit(PictureFit.CENTER)
        picture.import(png(solid(1600, 900)))

        assertEquals(255, grey(picture, 0.5f, 0.02f))
        assertEquals(0, grey(picture, 0.5f, 0.5f))
        assertEquals(255, grey(picture, 0.5f, 0.98f))
    }

    @Test fun aNewFitLaysTheKeptPictureAgainUnderANewToken() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.import(png(solid(1600, 900)))
        picture.refit(PictureFit.CENTER)

        assertEquals(PictureFit.CENTER, LockScreenPicture(context).fit)
        assertEquals(NOW + 1, picture.token)
        assertEquals(255, grey(picture, 0.5f, 0.02f))
    }

    @Test fun underTheClockThePictureStartsBelowItAndRisesWhenTheClockGoes() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.refit(PictureFit.UNDER_CLOCK)
        picture.import(png(solid(100, 200)))
        assertEquals(255, grey(picture, 0.5f, 0.40f))
        assertEquals(0, grey(picture, 0.5f, 0.44f))

        LockScreenSummary(context).isEnabled = false
        picture.relay()
        assertEquals(255, grey(picture, 0.5f, 0.31f))
        assertEquals(0, grey(picture, 0.5f, 0.40f))

        picture.isClockShown = false
        picture.relay()
        assertEquals(0, grey(picture, 0.5f, 0.31f))
    }

    @Test fun aSwitchedOffPictureStaysOffWhenLaidAgain() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.import(png(solid(10, 20)))
        picture.isShown = false
        picture.refit(PictureFit.CENTER)

        assertFalse(picture.isShown)
        assertTrue(picture.isStored)
    }

    @Test fun aPictureFromBeforeOriginalsWereKeptIsLaidAgainFromThePictureAsItWasLaid() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.import(png(solid(1600, 900)))
        picture.original.delete()
        picture.refit(PictureFit.UNDER_CLOCK)

        assertEquals(NOW + 1, picture.token)
        assertEquals(255, grey(picture, 0.5f, 0.02f))
        assertEquals(0, grey(picture, 0.5f, 0.6f))
        picture.refit(PictureFit.FILL)
        assertEquals(0, grey(picture, 0.5f, 0.02f))
    }

    @Test fun aLargePhotoIsKeptOnlyAsLargeAsItsFillNeeds() {
        val picture = LockScreenPicture(context, clock, dithers = false)
        picture.import(png(solid(4000, 3000)))

        val kept = BitmapFactory.decodeFile(picture.original.path)
        val screen = context.resources.displayMetrics
        assertEquals(maxOf(screen.widthPixels, screen.heightPixels), kept.height)
    }

    @Test fun onlyAPictureClearOfTheClockGoesWithoutTheFade() {
        val picture = LockScreenPicture(context, clock)
        picture.fadePercent = 75
        assertEquals(75, picture.appliedFadePercent)
        picture.refit(PictureFit.CENTER)
        assertEquals(75, picture.appliedFadePercent)
        picture.refit(PictureFit.UNDER_CLOCK)
        assertEquals(0, picture.appliedFadePercent)
    }

    private fun solid(width: Int, height: Int) = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLACK) }

    private fun grey(picture: LockScreenPicture, x: Float, y: Float): Int {
        val saved = BitmapFactory.decodeFile(picture.file.path)
        return Color.red(saved.getPixel((saved.width * x).toInt(), (saved.height * y).toInt()))
    }

    private fun png(bitmap: Bitmap): ImageDecoder.Source {
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        return ImageDecoder.createSource(ByteBuffer.wrap(bytes))
    }

    private companion object {
        const val NOW = 1_796_400_000_000L
    }
}
