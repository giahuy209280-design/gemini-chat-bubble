package io.github.geminichatbubble.bubble

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan

/**
 * Lightweight Markdown-to-Spannable renderer for compact mini-chat bubbles.
 * Strips fenced ``` markers, formats headings/lists/bold/inline-code without Html.fromHtml.
 */
object MarkdownLite {

    fun render(text: String): CharSequence {
        val builder = SpannableStringBuilder()
        val lines = text.replace("\r\n", "\n").split('\n')
        var inCodeBlock = false

        lines.forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trim()
            if (trimmed.startsWith("```")) {
                inCodeBlock = !inCodeBlock
                return@forEachIndexed
            }

            if (builder.isNotEmpty()) {
                builder.append('\n')
            }

            if (inCodeBlock) {
                val start = builder.length
                builder.append(rawLine)
                builder.setSpan(
                    TypefaceSpan("monospace"),
                    start,
                    builder.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                return@forEachIndexed
            }

            val headingMatch = HEADING_REGEX.matchEntire(rawLine)
            if (headingMatch != null) {
                val start = builder.length
                appendInline(builder, headingMatch.groupValues[1])
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    builder.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                return@forEachIndexed
            }

            val bulletMatch = BULLET_REGEX.matchEntire(rawLine)
            if (bulletMatch != null) {
                builder.append("• ")
                appendInline(builder, bulletMatch.groupValues[1])
                return@forEachIndexed
            }

            appendInline(builder, rawLine)
        }

        return builder
    }

    private fun appendInline(builder: SpannableStringBuilder, line: String) {
        var cursor = 0
        val length = line.length

        while (cursor < length) {
            if (line.startsWith("**", cursor)) {
                val close = line.indexOf("**", cursor + 2)
                if (close > cursor + 2) {
                    val spanStart = builder.length
                    builder.append(line, cursor + 2, close)
                    builder.setSpan(
                        StyleSpan(Typeface.BOLD),
                        spanStart,
                        builder.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    cursor = close + 2
                    continue
                }
            }

            if (line[cursor] == '`') {
                val close = line.indexOf('`', cursor + 1)
                if (close > cursor + 1) {
                    val spanStart = builder.length
                    builder.append(line, cursor + 1, close)
                    builder.setSpan(
                        TypefaceSpan("monospace"),
                        spanStart,
                        builder.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    cursor = close + 1
                    continue
                }
            }

            builder.append(line[cursor])
            cursor++
        }
    }

    private val HEADING_REGEX = Regex("^\\s*#{1,3}\\s+(.+)$")
    private val BULLET_REGEX = Regex("^\\s*(?:-|\\*|•)\\s+(.+)$")
}
