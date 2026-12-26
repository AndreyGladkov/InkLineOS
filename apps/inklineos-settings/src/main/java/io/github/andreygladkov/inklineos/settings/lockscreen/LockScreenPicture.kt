package io.github.andreygladkov.inklineos.settings.lockscreen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.view.WindowManager
import androidx.core.content.edit
import androidx.core.graphics.createBitmap
import io.github.andreygladkov.ink.eink.A9Panel
import io.github.andreygladkov.ink.eink.GreyDither
import java.io.File
import java.io.FileOutputStream
import java.time.Clock
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The picture SystemUI draws under the lock screen and AOD, kept as a gray PNG the size of the screen in portrait and
 * laid on it by [fit], whether the clock is drawn there and how much the picture is faded with white under it. A picture switched off
 * stays stored, so that switching it back on needs no new choice. SystemUI holds the A9 panel in CLEAR while the
 * picture is on screen, so the picture is dithered to the panel's 16 greys, as Ink Gallery does for photos.
 */
class LockScreenPicture(
    private val context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val dithers: Boolean = A9Panel.isInstalled(context),
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val file: File get() = File(context.filesDir, FILE)

    /** The chosen picture before it is laid on the screen, so that a new [fit] needs no new choice. */
    val original: File get() = File(context.filesDir, ORIGINAL_FILE)

    private val storedToken: Long get() = prefs.getLong(KEY_TOKEN, 0L)

    /** Changes with every new picture and is 0 while none is on the lock screen. */
    val token: Long get() = if (isShown) storedToken else 0L

    val isStored: Boolean get() = storedToken != 0L

    val isSet: Boolean get() = token != 0L

    var isShown: Boolean
        get() = isStored && prefs.getBoolean(KEY_SHOWN, true)
        set(value) {
            prefs.edit { putBoolean(KEY_SHOWN, value) }
            LockScreenPictureProvider.notifyChanged(context)
        }

    var isClockShown: Boolean
        get() = prefs.getBoolean(KEY_CLOCK_SHOWN, true)
        set(value) {
            prefs.edit { putBoolean(KEY_CLOCK_SHOWN, value) }
            LockScreenPictureProvider.notifyChanged(context)
        }

    var fadePercent: Int
        get() = prefs.getInt(KEY_FADE_PERCENT, DEFAULT_FADE_PERCENT)
        set(value) {
            prefs.edit { putInt(KEY_FADE_PERCENT, value) }
            LockScreenPictureProvider.notifyChanged(context)
        }

    var fit: PictureFit
        get() = prefs.getString(KEY_FIT, null)?.let { name -> PictureFit.entries.firstOrNull { it.name == name } } ?: PictureFit.FILL
        private set(value) = prefs.edit { putString(KEY_FIT, value.name) }

    /** The fade SystemUI lays over the picture under the clock, none for a picture that keeps clear of the clock. */
    val appliedFadePercent: Int get() = if (fit == PictureFit.UNDER_CLOCK) 0 else fadePercent

    /** A [crisp] picture is pixel art: it is enlarged pixel by pixel instead of smoothed. */
    fun import(source: ImageDecoder.Source, crisp: Boolean = false) {
        val screen = portraitScreen()
        val picture = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, screen.width(), screen.height()))
        }
        val kept = coveringScreen(picture, screen, crisp)
        if (kept !== picture) picture.recycle()
        write(kept, original, if (crisp) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG)
        prefs.edit {
            putBoolean(KEY_CRISP, crisp)
            putBoolean(KEY_SHOWN, true)
        }
        lay(kept)
        kept.recycle()
    }

    /** Lays the picture anew by [fit]. */
    fun refit(fit: PictureFit) {
        this.fit = fit
        relay()
    }

    /** Lays the picture anew, as the place under the clock follows whether the clock and the day are shown. */
    fun relay() {
        if (!isStored) return
        keepTheLaidPictureAsOriginal()
        val kept = BitmapFactory.decodeFile(original.path) ?: return
        lay(kept)
        kept.recycle()
    }

    /** Builds that kept no original leave only the picture as laid, which then stands in for it. */
    private fun keepTheLaidPictureAsOriginal() {
        if (original.exists() || !file.exists()) return
        file.copyTo(original)
        prefs.edit { putBoolean(KEY_CRISP, false) }
    }

    private fun lay(picture: Bitmap) {
        val screen = portraitScreen()
        val gray = createBitmap(screen.width(), screen.height())
        val canvas = Canvas(gray)
        val paint = grayPaint(prefs.getBoolean(KEY_CRISP, false))
        when (val area = fit.area(screen, isClockShown, LockScreenSummary(context).isEnabled)) {
            null -> canvas.drawBitmap(picture, centerCrop(picture.width, picture.height, gray.width, gray.height), screen, paint)
            else -> {
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(picture, null, PictureFit.fitInside(picture.width, picture.height, area), paint)
            }
        }
        if (dithers) GreyDither.quantize(gray)
        write(gray, file, Bitmap.CompressFormat.PNG)
        gray.recycle()
        prefs.edit { putLong(KEY_TOKEN, max(clock.millis(), storedToken + 1)) }
        LockScreenPictureProvider.notifyChanged(context)
    }

    private fun write(bitmap: Bitmap, target: File, format: Bitmap.CompressFormat) {
        // Each import writes its own partial file: an import left running by a closed screen may overlap a new one.
        val partial = File.createTempFile(target.name, ".tmp", context.filesDir)
        try {
            FileOutputStream(partial).use { out ->
                bitmap.compress(format, JPEG_QUALITY, out)
                out.fd.sync()
            }
            check(partial.renameTo(target)) { "Could not replace $target" }
        } finally {
            partial.delete()
        }
    }

    /** The picture scaled down to just cover the [screen], which leaves every fit as sharp as the screen allows. */
    private fun coveringScreen(picture: Bitmap, screen: Rect, crisp: Boolean): Bitmap {
        val scale = max(screen.width().toFloat() / picture.width, screen.height().toFloat() / picture.height)
        if (crisp || scale >= 1f) return picture
        return Bitmap.createScaledBitmap(picture, (picture.width * scale).roundToInt(), (picture.height * scale).roundToInt(), true)
    }

    private fun portraitScreen(): Rect {
        val bounds = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
        return Rect(0, 0, min(bounds.width(), bounds.height()), max(bounds.width(), bounds.height()))
    }

    // Paint filters bitmaps by default since Android P, so a crisp picture has to switch filtering off.
    private fun grayPaint(crisp: Boolean) = Paint().apply {
        isFilterBitmap = !crisp
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }

    companion object {
        private const val PREFS = "lock_screen"
        private const val KEY_TOKEN = "picture_token"
        private const val KEY_SHOWN = "picture_shown"
        private const val KEY_CLOCK_SHOWN = "clock_shown"
        private const val KEY_FADE_PERCENT = "fade_percent"
        private const val KEY_FIT = "picture_fit"
        private const val KEY_CRISP = "picture_crisp"
        private const val ORIGINAL_FILE = "lock_screen_original"
        private const val JPEG_QUALITY = 95
        private const val DEFAULT_FADE_PERCENT = 50
        private const val FILE = "lock_screen_picture.png"
        val FADE_CHOICES = listOf(0, 25, 50, 75)

        /** The middle part of the source with the proportions of the destination. */
        fun centerCrop(srcWidth: Int, srcHeight: Int, dstWidth: Int, dstHeight: Int): Rect =
            if (srcWidth.toLong() * dstHeight > srcHeight.toLong() * dstWidth) {
                val width = (srcHeight.toLong() * dstWidth / dstHeight).toInt()
                val left = (srcWidth - width) / 2
                Rect(left, 0, left + width, srcHeight)
            } else {
                val height = (srcWidth.toLong() * dstHeight / dstWidth).toInt()
                val top = (srcHeight - height) / 2
                Rect(0, top, srcWidth, top + height)
            }

        /** The largest power-of-two step down that still leaves the cropped part at least the size of the screen. */
        fun sampleSize(srcWidth: Int, srcHeight: Int, dstWidth: Int, dstHeight: Int): Int {
            val crop = centerCrop(srcWidth, srcHeight, dstWidth, dstHeight)
            var size = 1
            while (crop.width() / (size * 2) >= dstWidth && crop.height() / (size * 2) >= dstHeight) size *= 2
            return size
        }
    }
}
