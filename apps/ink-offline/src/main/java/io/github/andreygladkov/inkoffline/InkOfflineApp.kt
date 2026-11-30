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

    override fun onCreate() {
        super.onCreate()
        StemFit.attach(this)
        controller = OfflineController(OfflineStore(this), AndroidNetwork(this))
        val refresher = WidgetRefresher(this, controller)
        controller.onChange = refresher::refresh
        controller.start()
        refresher.start()
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) = controller.onShutdown()
            },
            IntentFilter(Intent.ACTION_SHUTDOWN),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}

val Context.offlineController: OfflineController get() = (applicationContext as InkOfflineApp).controller
