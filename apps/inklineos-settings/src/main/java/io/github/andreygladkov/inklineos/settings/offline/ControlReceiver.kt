package io.github.andreygladkov.inklineos.settings.offline

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * The protocol for A9 Service, which turns the mode on and off from the E-Ink button and draws the
 * OFFLINE strip next to it. Both directions need [PERMISSION_CONTROL], granted only to privileged apps.
 */
class ControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> context.offlineController.toggle()
            ACTION_REQUEST_STATE -> context.stateAnnouncer.announce(force = true)
        }
    }

    companion object {
        const val PERMISSION_CONTROL = "io.github.andreygladkov.inklineos.settings.permission.CONTROL"
        const val ACTION_TOGGLE = "io.github.andreygladkov.inklineos.settings.action.TOGGLE_OFFLINE"
        const val ACTION_REQUEST_STATE = "io.github.andreygladkov.inklineos.settings.action.REQUEST_OFFLINE_STATE"
        const val ACTION_STATE = "io.github.andreygladkov.inklineos.settings.action.OFFLINE_STATE"
        const val EXTRA_ON = "on"
    }
}

class StateAnnouncer(private val context: Context, private val controller: OfflineController) {
    private var announced: Boolean? = null

    fun announce(force: Boolean = false) {
        val on = controller.isOn
        if (!force && on == announced) return
        announced = on
        context.sendBroadcast(
            Intent(ControlReceiver.ACTION_STATE).putExtra(ControlReceiver.EXTRA_ON, on),
            ControlReceiver.PERMISSION_CONTROL,
        )
    }
}
