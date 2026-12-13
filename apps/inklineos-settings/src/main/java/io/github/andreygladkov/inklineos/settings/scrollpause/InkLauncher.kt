package io.github.andreygladkov.inklineos.settings.scrollpause

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import androidx.core.net.toUri
import io.github.andreygladkov.inklineos.settings.offline.ContentSubscription

/** Ink Launcher keeps the list of apps the user marked as drifting. */
class InkLauncher(private val context: Context) {
    fun driftingPackages(): Set<String> =
        context.contentResolver.query(DRIFTING_APPS, null, null, null, null)?.use { cursor ->
            buildSet { while (cursor.moveToNext()) add(cursor.getString(0)) }
        }.orEmpty()

    fun driftingAppsSubscription(observer: ContentObserver) = ContentSubscription {
        context.contentResolver.registerContentObserver(DRIFTING_APPS, false, observer)
    }

    companion object {
        const val PACKAGE = "io.github.andreygladkov.inklauncher"
        val DRIFTING_APPS: Uri = "content://$PACKAGE.drifting/apps".toUri()
    }
}
