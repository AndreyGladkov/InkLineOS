package io.github.andreygladkov.inklineos.settings.offline.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.TypedValue
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withTranslation
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.eink.StemFit
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * RemoteViews text is always antialiased and the widget host decides the colors, so the widget is drawn
 * here as one two-tone picture, like the widgets of the other Ink apps.
 */
class WidgetPainter(context: Context, private val style: InkStyle) {
    private val metrics = context.resources.displayMetrics
    private val paint = TextPaint().also {
        it.isAntiAlias = false
        it.color = style.foreground
    }

    private data class Line(val text: String, val scale: Float, val bold: Boolean)

    fun draw(title: String, details: List<String>, width: Int, height: Int): Bitmap {
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        canvas.drawColor(style.background)
        val padding = (PADDING_DP * metrics.density).roundToInt()
        val lines = listOf(Line(title, InkStyle.TITLE_SCALE, bold = true)) + details.map { Line(it, InkStyle.SECONDARY_SCALE, bold = false) }
        var top = padding
        for (line in lines) {
            val lineHeight = use(line)
            val rows = (height - padding - top) / lineHeight
            if (rows < 1) break
            val layout = StaticLayout.Builder.obtain(line.text, 0, line.text.length, paint, width - 2 * padding)
                .setIncludePad(false)
                .setMaxLines(rows)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build()
            canvas.withTranslation(padding.toFloat(), top.toFloat()) { layout.draw(this) }
            top += layout.height
        }
        return bitmap
    }

    private fun use(line: Line): Int {
        paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, style.textSizeSp * line.scale, metrics)
        paint.typeface = StemFit.typeface(paint.textSize, if (line.bold) maxOf(style.weight, InkStyle.BOLD_WEIGHT) else style.weight)
        return ceil(paint.descent() - paint.ascent()).toInt()
    }

    private companion object {
        const val PADDING_DP = 4f
    }
}
