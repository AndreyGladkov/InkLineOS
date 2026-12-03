package io.github.andreygladkov.inkoffline

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import io.github.andreygladkov.ink.eink.StemFit
import io.github.andreygladkov.inkoffline.widget.WidgetRefresher

class InkOfflineApp : Application() {
    lateinit var controller: OfflineController
        private set
    lateinit var stateAnnouncer: StateAnnouncer
        private set

    override fun onCreate() {
        super.onCreate()
        StemFit.attach(this)
        controller = OfflineController(OfflineStore(this), AndroidNetwork(this), ScheduleAlarm(this))
        val refresher = WidgetRefresher(this, controller)
        controller.addListener(refresher::refresh)
        stateAnnouncer = StateAnnouncer(this, controller)
        controller.addListener { stateAnnouncer.announce() }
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

val Context.offlineController: OfflineController get() = (applicationContext as InkOfflineApp).controller

val Context.stateAnnouncer: StateAnnouncer get() = (applicationContext as InkOfflineApp).stateAnnouncer
