package io.github.andreygladkov.inklineos.settings.ui

import android.content.Context
import android.widget.LinearLayout
import io.github.andreygladkov.ink.ui.InkButton
import kotlin.math.roundToInt

fun flushRowParams(context: Context) =
    LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
        val inset = (InkButton.PADDING_DP * context.resources.displayMetrics.density).roundToInt()
        marginStart = -inset
        marginEnd = -inset
    }
