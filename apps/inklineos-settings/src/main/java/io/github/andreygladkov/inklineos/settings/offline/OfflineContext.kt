package io.github.andreygladkov.inklineos.settings.offline

import android.content.Context
import io.github.andreygladkov.inklineos.settings.SettingsApp

val Context.offlineController: OfflineController get() = (applicationContext as SettingsApp).controller

val Context.stateAnnouncer: StateAnnouncer get() = (applicationContext as SettingsApp).stateAnnouncer
