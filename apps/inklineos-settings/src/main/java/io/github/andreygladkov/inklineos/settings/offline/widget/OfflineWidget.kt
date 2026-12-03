package io.github.andreygladkov.inklineos.settings.offline.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import io.github.andreygladkov.inklineos.settings.offline.offlineController

class OfflineWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        WidgetUpdater.update(context, context.offlineController.widgetContent(), ids, force = true)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        WidgetUpdater.update(context, context.offlineController.widgetContent(), intArrayOf(id))

    override fun onDeleted(context: Context, ids: IntArray) = WidgetUpdater.forget(context, ids)
}
