package io.github.andreygladkov.inklineos.settings.offline.ui

import android.content.Context
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.view.View
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.ui.InkButton
import io.github.andreygladkov.ink.ui.InkButtonRow
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.inklineos.settings.R
import io.github.andreygladkov.inklineos.settings.offline.OfflineKind
import io.github.andreygladkov.inklineos.settings.offline.PartialAvailability
import kotlin.math.roundToInt

/**
 * A null choice stands for "as the mode". While the partial kind cannot run its choice is disabled; Ink buttons
 * have no look of their own for that, so the note under the block says why.
 */
class KindChoice(context: Context, private val choices: List<OfflineKind?>, onPick: (OfflineKind?) -> Unit) {
    private val sharedBorderOverlapPx = -(InkStyle.LINE_DP * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)
    val row = InkButtonRow(context, sharedBorderOverlapPx, InkStyle.SECONDARY_SCALE)
    // Ink text set at a smaller scale is drawn heavier to keep its stems; sizing it with a span instead keeps the
    // weight of the summaries under the switch rows beside it.
    val note = InkTextView(context).apply {
        setPadding(0, (NOTE_GAP_DP * resources.displayMetrics.density).roundToInt(), 0, 0)
    }
    private val buttons = choices.mapIndexed { index, kind ->
        InkButton(context).apply {
            setText(label(kind))
            isJoinedStart = index > 0
            isJoinedEnd = index < choices.lastIndex
            setOnClickListener { onPick(kind) }
            row.addButton(this)
        }
    }

    fun show(selected: OfflineKind?, partial: PartialAvailability, summary: String?) {
        buttons.zip(choices).forEach { (button, kind) ->
            button.isSelected = kind == selected
            button.isEnabled = kind != OfflineKind.PARTIAL || partial == PartialAvailability.AVAILABLE
        }
        val text = when (partial) {
            PartialAvailability.AVAILABLE -> summary
            PartialAvailability.NEEDS_INK_LAUNCHER -> note.context.getString(R.string.kind_needs_ink_launcher)
            PartialAvailability.UNSUPPORTED -> note.context.getString(R.string.kind_unsupported)
        }
        note.text = text?.let { SpannableString(it).apply { setSpan(RelativeSizeSpan(InkStyle.SECONDARY_SCALE), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) } }
        note.visibility = if (text == null) View.GONE else View.VISIBLE
    }

    private fun label(kind: OfflineKind?) = when (kind) {
        null -> R.string.kind_as_mode
        OfflineKind.FULL -> R.string.kind_full
        OfflineKind.PARTIAL -> R.string.kind_partial
    }

    private companion object {
        const val NOTE_GAP_DP = 6f
    }
}
