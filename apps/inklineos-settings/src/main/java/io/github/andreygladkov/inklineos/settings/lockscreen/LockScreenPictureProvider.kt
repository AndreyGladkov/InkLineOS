package io.github.andreygladkov.inklineos.settings.lockscreen

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.net.toUri
import java.io.FileNotFoundException

/**
 * The lock screen picture for SystemUI (InkLockPicture in the InkLineOS patch to frameworks/base), which reads this
 * contract by name. [STATE] is one row: [COLUMN_TOKEN] changes with every new picture and is 0 while none is on the
 * lock screen, and [COLUMN_FADE_PERCENT] is how much of white SystemUI lays over the picture under the clock. [IMAGE] is
 * the PNG itself.
 */
class LockScreenPictureProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor {
        require(MATCHER.match(uri) == MATCH_STATE) { "Unknown $uri" }
        val picture = LockScreenPicture(requireNotNull(context))
        return MatrixCursor(arrayOf(COLUMN_TOKEN, COLUMN_CLOCK_SHOWN, COLUMN_FADE_PERCENT)).apply {
            addRow(arrayOf<Any>(picture.token, if (picture.isClockShown) 1 else 0, picture.appliedFadePercent))
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        require(MATCHER.match(uri) == MATCH_IMAGE) { "Unknown $uri" }
        require(mode == "r") { "The picture is read-only" }
        val picture = LockScreenPicture(requireNotNull(context))
        if (!picture.isSet || !picture.file.exists()) throw FileNotFoundException("No lock screen picture")
        return ParcelFileDescriptor.open(picture.file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String? = if (MATCHER.match(uri) == MATCH_IMAGE) "image/png" else null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = throw UnsupportedOperationException()

    companion object {
        private const val AUTHORITY = "io.github.andreygladkov.inklineos.settings.picture"
        val STATE: Uri = "content://$AUTHORITY/state".toUri()
        val IMAGE: Uri = "content://$AUTHORITY/image".toUri()
        const val COLUMN_TOKEN = "token"
        const val COLUMN_CLOCK_SHOWN = "clock_shown"
        const val COLUMN_FADE_PERCENT = "fade_percent"
        private const val MATCH_STATE = 1
        private const val MATCH_IMAGE = 2
        private val MATCHER = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, "state", MATCH_STATE)
            addURI(AUTHORITY, "image", MATCH_IMAGE)
        }

        fun notifyChanged(context: Context) = context.contentResolver.notifyChange(STATE, null)
    }
}
