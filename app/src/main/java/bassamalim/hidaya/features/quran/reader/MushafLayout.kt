package bassamalim.hidaya.features.quran.reader

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.text.TextPaint

/** A word's advance and the horizontal extent of its ink from the advance's left, in px. */
internal class WordInk(val advance: Float, val left: Float, val right: Float) {
    val width get() = right - left
}

/**
 * A mushaf page's font size, and where its words' ink falls, measured at the exact pixel size they
 * are drawn at. Words are spaced by their ink rather than their advance boxes, because Uthmanic
 * glyphs reach past their advances, and boxes that only touch still let words draw into each other.
 *
 * The size is the largest at which, on every line, the words' ink plus a [MIN_GAP_EM] gap between
 * each pair fits the width, and the tallest ink on the page fits one line's slot. With every line's
 * ink inside its own slot and apart from its neighbors', no two words can overlap.
 */
internal class MushafPageLayout(
    val fontSizePx: Float,
    /** The baseline's distance from the top of a line's slot */
    val baseline: Float,
    /** The gap between words on a centered line, which isn't spread across the width */
    val centeredGap: Float,
    /** Each text line's words' ink, by the line's index on the page */
    val lineInks: Map<Int, List<WordInk>>
) {

    companion object {
        /** The least ink-to-ink gap between two words, about the font's own space */
        private const val MIN_GAP_EM = 0.2f
        /** A centered line's gap between words */
        private const val CENTERED_GAP_EM = 0.3f
        /** Kept clear between one line's ink and the next's */
        private const val LINE_GAP_EM = 0.05f
        private const val REFERENCE_SIZE_PX = 100f

        fun measure(
            lines: List<Section?>,
            typeface: Typeface,
            linearText: Boolean,
            widthPx: Float,
            lineHeightPx: Float
        ): MushafPageLayout {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                this.typeface = typeface
                // As the words are drawn: hinted, or linear for the printed fonts (TextMotion.Animated)
                isLinearText = linearText
                isSubpixelText = linearText
                hinting = if (linearText) Paint.HINTING_OFF else Paint.HINTING_ON
            }
            val textLines = lines.withIndex()
                .filter { it.value is MushafLineSection }
                .associate { (i, line) -> i to (line as MushafLineSection).words.map { it.text } }
            if (textLines.isEmpty()) {
                // Only headers to size, by the slot
                return MushafPageLayout(lineHeightPx * 0.55f, lineHeightPx * 0.7f, 0f, emptyMap())
            }

            // Ink scales with the size, so one measure gives the size; hinting shifts it a little,
            // so it is checked at that size and shrunk until everything fits
            var size = REFERENCE_SIZE_PX * minOf(
                textLines.values.minOf { words ->
                    val ref = measureAt(paint, words, REFERENCE_SIZE_PX)
                    widthPx / (ref.inks.sumOf { it.width.toDouble() }.toFloat() +
                            (words.size - 1) * MIN_GAP_EM * REFERENCE_SIZE_PX)
                },
                lineHeightPx / (pageInkHeight(paint, textLines, REFERENCE_SIZE_PX) +
                        LINE_GAP_EM * REFERENCE_SIZE_PX)
            )

            // Ends: each step shrinks the size, and below 1px it stops trying
            while (true) {
                val measured = textLines.mapValues { (_, words) -> measureAt(paint, words, size) }
                val top = measured.values.minOfOrNull { it.top } ?: 0f
                val bottom = measured.values.maxOfOrNull { it.bottom } ?: 0f
                // A pixel each for rounding the words' positions and boxes
                val minGap = MIN_GAP_EM * size + 2f
                val fitsWidth = measured.values.all { line ->
                    line.inks.sumOf { it.width.toDouble() } + (line.inks.size - 1) * minGap <= widthPx
                }
                val fitsHeight = bottom - top + LINE_GAP_EM * size + 2f <= lineHeightPx

                if ((fitsWidth && fitsHeight) || size < 1f) {
                    return MushafPageLayout(
                        fontSizePx = size,
                        // The page's ink centered in each slot
                        baseline = (lineHeightPx - (bottom - top)) / 2f - top,
                        centeredGap = CENTERED_GAP_EM * size,
                        lineInks = measured.mapValues { it.value.inks }
                    )
                }
                size *= 0.98f
            }
        }

        private class MeasuredLine(val inks: List<WordInk>, val top: Float, val bottom: Float)

        private fun measureAt(paint: TextPaint, words: List<String>, sizePx: Float): MeasuredLine {
            paint.textSize = sizePx
            val bounds = Rect()
            var top = 0f
            var bottom = 0f
            val inks = words.map { word ->
                val advance = paint.measureText(word)
                paint.getTextBounds(word, 0, word.length, bounds)
                if (bounds.isEmpty) WordInk(advance, advance / 2f, advance / 2f)
                else {
                    top = minOf(top, bounds.top.toFloat())
                    bottom = maxOf(bottom, bounds.bottom.toFloat())
                    WordInk(advance, bounds.left.toFloat(), bounds.right.toFloat())
                }
            }
            return MeasuredLine(inks, top, bottom)
        }

        private fun pageInkHeight(paint: TextPaint, lines: Map<Int, List<String>>, sizePx: Float): Float {
            val measured = lines.values.map { measureAt(paint, it, sizePx) }
            return (measured.maxOfOrNull { it.bottom } ?: 0f) - (measured.minOfOrNull { it.top } ?: 0f)
        }
    }

}
