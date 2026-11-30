package io.github.andreygladkov.inkoffline

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ControlReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) context.offlineController.toggle()
    }

    companion object {
        const val ACTION_TOGGLE = "io.github.andreygladkov.inkoffline.action.TOGGLE"
    }
}
