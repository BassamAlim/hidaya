package bassamalim.hidaya.features.quran.reader

import androidx.compose.ui.text.AnnotatedString

/**
 * One printed mushaf line, its words in reading order, each tagged with its verse id. A centered
 * line is too short to fill the width, so the print centers it instead of spreading its words.
 */
data class MushafLineSection(
    val words: List<AnnotatedString>,
    val isCentered: Boolean = false
): Section()
