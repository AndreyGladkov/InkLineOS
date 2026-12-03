package io.github.andreygladkov.inklineos.settings.offline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.widget.RemoteViews
import androidx.core.content.edit
import androidx.core.os.BundleCompat
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.offline.ui.OfflineActivity
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.math.roundToInt

object WidgetUpdater {
    private const val TAG = "WidgetUpdater"
    private const val PREFS = "widget"
    private const val PREF_DRAWN = "drawn_"
    private val DEFAULT_SIZE_DP = SizeF(180f, 90f)
    private val drawing: Executor = Executors.newSingleThreadExecutor()

    fun ids(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, OfflineWidget::class.java))

    /** Without [force] a widget is redrawn only when what it shows has changed, since every redraw flashes the panel. */
    fun update(context: Context, content: WidgetContent, ids: IntArray = ids(context), force: Boolean = false) {
        if (ids.isEmpty()) return
        val app = context.applicationContext
        drawing.execute { draw(app, content, ids, force) }
    }

    fun forget(context: Context, ids: IntArray) = prefs(context).edit { ids.forEach { remove(PREF_DRAWN + it) } }

    private fun draw(context: Context, content: WidgetContent, ids: IntArray, force: Boolean) {
        val manager = AppWidgetManager.getInstance(context)
        val words = ResourceWords(context)
        val title = content.title(words)
        val details = content.details(words)
        val style = InkStyle.of(context)
        val painter = WidgetPainter(context, style)
        ids.forEach { id ->
            val size = sizeDp(manager.getAppWidgetOptions(id))
            val width = px(context, size.width)
            val height = px(context, size.height)
            val key = listOf(title, details, width, height, style).hashCode().toString()
            if (!force && prefs(context).getString(PREF_DRAWN + id, null) == key) return@forEach
            val views = RemoteViews(context.packageName, R.layout.widget).apply {
                setImageViewBitmap(R.id.widget_image, painter.draw(title, details, width, height))
                setContentDescription(R.id.widget_image, (listOf(title) + details).joinToString(", "))
                setOnClickPendingIntent(R.id.widget_image, PendingIntent.getActivity(context, 0,
                    Intent(context, OfflineActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
            }
            try {
                manager.updateAppWidget(id, views)
                prefs(context).edit { putString(PREF_DRAWN + id, key) }
            } catch (failure: RuntimeException) {
                Log.w(TAG, "widget $id was not drawn", failure)
            }
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun sizeDp(options: Bundle): SizeF {
        BundleCompat.getParcelableArrayList(options, AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)?.firstOrNull()?.let { return it }
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        return if (width > 0 && height > 0) SizeF(width.toFloat(), height.toFloat()) else DEFAULT_SIZE_DP
    }

    private fun px(context: Context, dp: Float): Int {
        val metrics = context.resources.displayMetrics
        return (dp * metrics.density).roundToInt().coerceIn(1, maxOf(metrics.widthPixels, metrics.heightPixels))
    }
}
