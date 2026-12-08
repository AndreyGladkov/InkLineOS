package io.github.andreygladkov.inklineos.settings.lockscreen

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import androidx.core.net.toUri
import io.github.andreygladkov.inklineos.settings.offline.offlineController
import java.time.Clock

/**
 * The day SystemUI shows on the lock screen (InkDaySummary in the InkLineOS patch to frameworks/base), which
 * reads this contract by name. A stretch that is still running keeps counting from [COLUMN_AT], so SystemUI
 * moves the minutes on with its own clock and asks again only when told the day changed. No row while the
 * summary is switched off.
 */
class DaySummaryProvider : ContentProvider() {
    private val clock = Clock.systemDefaultZone()

    override fun onCreate() = true

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?): Cursor {
        val context = requireNotNull(context)
        val cursor = MatrixCursor(COLUMNS)
        if (!LockScreenSummary(context).isEnabled) return cursor
        val at = clock.millis()
        val time = context.offlineController.timeToday()
        cursor.addRow(arrayOf<Any>(
            time.online.toMillis(),
            if (time.onlineRunning) 1 else 0,
            time.modeOn.toMillis(),
            if (time.modeOnRunning) 1 else 0,
            Unlocks(context, clock).today(),
            at,
        ))
        return cursor
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException()

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int = throw UnsupportedOperationException()

    companion object {
        val URI: Uri = "content://io.github.andreygladkov.inklineos.settings.day/today".toUri()
        const val COLUMN_ONLINE_MS = "online_ms"
        const val COLUMN_ONLINE_RUNNING = "online_running"
        const val COLUMN_MODE_ON_MS = "mode_on_ms"
        const val COLUMN_MODE_ON_RUNNING = "mode_on_running"
        const val COLUMN_UNLOCKS = "unlocks"
        const val COLUMN_AT = "at_ms"
        private val COLUMNS = arrayOf(COLUMN_ONLINE_MS, COLUMN_ONLINE_RUNNING, COLUMN_MODE_ON_MS, COLUMN_MODE_ON_RUNNING, COLUMN_UNLOCKS, COLUMN_AT)

        fun notifyChanged(context: Context) = context.contentResolver.notifyChange(URI, null)
    }
}
