package io.github.andreygladkov.inklineos.settings.navigation

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import android.os.Bundle
import androidx.test.core.app.ApplicationProvider
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class LauncherHandleLongPressTest {
    private val settings = Robolectric.setupContentProvider(FakeSettingsProvider::class.java, "settings")
    private val longPress = LauncherHandleLongPress(ApplicationProvider.getApplicationContext())

    @Test fun switchingOffSetsLauncherFlagToFalse() {
        longPress.setEnabled(false)
        assertEquals(listOf(Call("PUT_config", "launcher/ENABLE_LONG_PRESS_NAV_HANDLE", "false")), settings.calls)
    }

    @Test fun switchingOnDeletesTheFlagSoLauncherDefaultComesBack() {
        longPress.setEnabled(true)
        assertEquals(listOf(Call("DELETE_config", "launcher/ENABLE_LONG_PRESS_NAV_HANDLE", null)), settings.calls)
    }

    @Test fun aRefusedWriteLeavesLauncherAlone() {
        settings.refuse = true
        longPress.setEnabled(false)
    }

    data class Call(val method: String, val name: String?, val value: String?)

    class FakeSettingsProvider : ContentProvider() {
        val calls = mutableListOf<Call>()
        var refuse = false

        override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
            if (refuse) throw SecurityException("WRITE_DEVICE_CONFIG")
            calls += Call(method, arg, extras?.getString("value"))
            return null
        }

        override fun onCreate() = true
        override fun query(uri: Uri, projection: Array<String>?, selection: String?, selectionArgs: Array<String>?, sortOrder: String?) = null
        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
    }
}
