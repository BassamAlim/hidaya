package bassamalim.hidaya.features.quran.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import bassamalim.hidaya.R
import bassamalim.hidaya.core.ui.theme.quran_common
import bassamalim.hidaya.core.ui.theme.surah_names
import java.util.Locale

/*
 * The printed (KFGQPC Madinah) page around its words: the juz and sura above a gold double frame
 * and the page number below it. Sura headers come from KFGQPC's own glyphs and the basmalah from
 * its outlines. Glyph sizes are in ems, measured from the fonts.
 */

// "header" is 8.05em wide and 1em tall
private const val HEADER_WIDTH_EM = 8.05f
// R.drawable.qcf_basmalah's width over its height
private const val BASMALAH_ASPECT = 7.41f

@Composable
internal fun PrintedPageFrame(
    pageNum: Int,
    juzNum: Int,
    suraNum: Int,
    content: @Composable () -> Unit
) {
    val frameColor = MaterialTheme.colorScheme.tertiary
    val textColor = MaterialTheme.colorScheme.onSurface
    val labelSize = with(LocalDensity.current) { 20.dp.toSp() }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            // The reader's top bar would say the same, and ligature names would read as "juz001"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .padding(horizontal = 8.dp)
                    .clearAndSetSemantics {},
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Juz on the right, sura on the left, as printed
                Glyphs(
                    text = "juz%03d".format(Locale.US, juzNum),
                    fontFamily = quran_common,
                    color = textColor,
                    fontSize = labelSize
                )
                Glyphs(
                    text = suraNameGlyphs(suraNum),
                    fontFamily = surah_names,
                    color = textColor,
                    fontSize = labelSize
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .drawBehind {
                        // A thick rule, then a thin one inside it
                        val thick = 2.dp.toPx()
                        val thin = 0.8.dp.toPx()
                        drawRect(
                            color = frameColor,
                            topLeft = Offset(thick / 2, thick / 2),
                            size = Size(size.width - thick, size.height - thick),
                            style = Stroke(thick)
                        )
                        val inset = thick + 3.dp.toPx() + thin / 2
                        drawRect(
                            color = frameColor,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - 2 * inset, size.height - 2 * inset),
                            style = Stroke(thin)
                        )
                    }
                    // The rules take ~6dp, so this leaves ~8dp clear between them and the text
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                content()
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .clearAndSetSemantics {},
                contentAlignment = Alignment.Center
            ) {
                // Not the Hafs font, which rings digits in a verse-end ornament
                Glyphs(
                    text = arabicDigits(pageNum),
                    fontFamily = FontFamily.Default,
                    color = textColor,
                    fontSize = labelSize
                )
            }
        }
    }
}

/** A sura's header line: the ornate frame with "سورة" and the sura's name inside, as printed. */
@Composable
internal fun PrintedSuraHeader(
    suraNum: Int,
    suraName: String,
    height: Dp,
    isCurrentPage: Boolean,
    onGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clearAndSetSemantics { contentDescription = suraName }
            .onGloballyPositioned { onGloballyPositioned(suraNum, isCurrentPage, it) },
        contentAlignment = Alignment.Center
    ) {
        val em = minOf(maxHeight * 0.95f, maxWidth / HEADER_WIDTH_EM)
        val fontSize = with(LocalDensity.current) { em.toSp() }

        Glyphs(
            text = "header",
            fontFamily = quran_common,
            color = MaterialTheme.colorScheme.tertiary,
            fontSize = fontSize
        )
        // ponytail: name at 55% of the frame, eyeballed to sit inside its middle cartouche
        Glyphs(
            text = suraNameGlyphs(suraNum),
            fontFamily = surah_names,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = fontSize * 0.55f
        )
    }
}

/**
 * The basmalah line, drawn from the printed mushaf's own glyph outlines. As text, Android spaces
 * its three glyphs apart and breaks the long stroke of its first word.
 */
@Composable
internal fun PrintedBasmalah(height: Dp, contentDescription: String) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        contentAlignment = Alignment.Center
    ) {
        // As wide as about half the line, and never taller than the line allows
        val width = minOf(maxWidth * 0.55f, maxHeight * 0.75f * BASMALAH_ASPECT)

        Image(
            painter = painterResource(R.drawable.qcf_basmalah),
            contentDescription = contentDescription,
            modifier = Modifier.size(width = width, height = width / BASMALAH_ASPECT),
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
        )
    }
}

/** One run of ornament glyphs, never wrapped, since a ligature split in two draws as letters. */
@Composable
private fun Glyphs(text: String, fontFamily: FontFamily, color: Color, fontSize: TextUnit) {
    Text(
        text = text,
        style = TextStyle(fontFamily = fontFamily, color = color, fontSize = fontSize),
        softWrap = false,
        maxLines = 1
    )
}

/** "سورة" then the sura's name, as ligatures; the glyphs run left to right, so the name first. */
private fun suraNameGlyphs(suraNum: Int) = "surah%03d surah-icon".format(Locale.US, suraNum)

private fun arabicDigits(num: Int) = num.toString().map { '٠' + (it - '0') }.joinToString("")
