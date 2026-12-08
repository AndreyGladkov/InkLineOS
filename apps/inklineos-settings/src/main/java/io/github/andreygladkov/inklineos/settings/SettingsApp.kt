package io.github.andreygladkov.inklineos.settings

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import io.github.andreygladkov.ink.eink.StemFit
import io.github.andreygladkov.inklineos.settings.lockscreen.DaySummaryProvider
import io.github.andreygladkov.inklineos.settings.offline.AndroidNetwork
import io.github.andreygladkov.inklineos.settings.offline.AppFirewall
import io.github.andreygladkov.inklineos.settings.offline.BluetoothSwitch
import io.github.andreygladkov.inklineos.settings.offline.InkLauncher
import io.github.andreygladkov.inklineos.settings.offline.LocationSwitch
import io.github.andreygladkov.inklineos.settings.offline.OfflineController
import io.github.andreygladkov.inklineos.settings.offline.OfflineStore
import io.github.andreygladkov.inklineos.settings.offline.ScheduleAlarm
import io.github.andreygladkov.inklineos.settings.offline.StateAnnouncer
import io.github.andreygladkov.inklineos.settings.offline.widget.WidgetRefresher

class SettingsApp : Application() {
    lateinit var controller: OfflineController
        private set
    lateinit var stateAnnouncer: StateAnnouncer
        private set

    override fun onCreate() {
        super.onCreate()
        StemFit.attach(this)
        controller = OfflineController(
            OfflineStore(this),
            AndroidNetwork(this),
            ScheduleAlarm(this),
            InkLauncher(this),
            AppFirewall(this),
            LocationSwitch(this),
            BluetoothSwitch(this),
        )
        val refresher = WidgetRefresher(this, controller)
        controller.addListener(refresher::refresh)
        stateAnnouncer = StateAnnouncer(this, controller)
        controller.addListener { stateAnnouncer.announce() }
        controller.addListener { DaySummaryProvider.notifyChanged(this) }
        controller.start()
        refresher.start()
        listen(Intent.ACTION_SHUTDOWN) { controller.onShutdown() }
        listen(Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED) { controller.onScheduleTick() }
    }

    private fun listen(vararg actions: String, onReceive: () -> Unit) {
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = onReceive()
            },
            IntentFilter().apply { actions.forEach(::addAction) },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}
