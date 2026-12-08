package io.github.andreygladkov.inklineos.settings.ui

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.TypefaceSpan
import io.github.andreygladkov.ink.eink.InkStyle
import io.github.andreygladkov.ink.eink.StemFit
import io.github.andreygladkov.ink.ui.InkTextView
import io.github.andreygladkov.ink.ui.twoLines

fun InkTextView.headedLines(title: CharSequence, subtitle: CharSequence): CharSequence =
    SpannableStringBuilder(twoLines(title, subtitle)).apply {
        val bold = StemFit.typeface(textSize, maxOf(InkStyle.of(context).weight, InkStyle.BOLD_WEIGHT))
        setSpan(TypefaceSpan(bold), 0, title.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
