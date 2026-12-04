package bassamalim.hidaya.features.quran.reader

import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FirstBaseline
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import bassamalim.hidaya.R
import bassamalim.hidaya.core.enums.Language
import bassamalim.hidaya.core.enums.QuranViewType
import bassamalim.hidaya.core.models.Verse
import bassamalim.hidaya.core.ui.components.MyHorizontalDivider
import bassamalim.hidaya.core.ui.components.MyText
import bassamalim.hidaya.core.ui.theme.hafs_smart
import bassamalim.hidaya.core.ui.theme.uthmanic_hafs
import kotlin.math.roundToInt

@Composable
internal fun PageContent(
    viewType: QuranViewType,
    getPrintedPageFont: (Int) -> FontFamily?,
    getPageHeader: (Int) -> Pair<Int, Int>?,
    selectedVerse: Verse?,
    trackedVerseId: Int,
    textSize: Int,
    language: Language,
    pagerState: PagerState,
    scrollTo: Float,
    onScrolled: () -> Unit,
    scrollToVersePosition: Float?,
    onScrollToVerseConsumed: () -> Unit,
    onPageChange: (Int, Int) -> Unit,
    buildPage: (Int, Int?, Int, Color, Color, Color) -> List<Section>,
    buildListPage: (Int, Int?, Int, Color, Color, Color) -> List<Section>,
    buildMushafPage: (Int, Boolean, Int?, Int, Color, Color, Color) -> List<Section?>,
    onSuraHeaderGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onVerseGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit,
    onContentTap: () -> Unit
) {
    val defaultColor = MaterialTheme.colorScheme.onSurface
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val selectedVerseId = selectedVerse?.id

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize()
    ) { pageIdx ->
        val isCurrentPage = pageIdx == pagerState.currentPage
        val scrollState = rememberScrollState()

        LaunchedEffect(pagerState.currentPage) {
            onPageChange(pagerState.currentPage, pageIdx)
        }

        if (isCurrentPage) {
            LaunchedEffect(scrollToVersePosition) {
                scrollToVersePosition?.let { position ->
                    scrollState.animateScrollTo(position.toInt())
                    onScrollToVerseConsumed()
                }
            }
        }

        val columnModifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .pointerInput(Unit) { detectTapGestures { onContentTap() } }

        if (viewType == QuranViewType.MUSHAF || viewType == QuranViewType.PRINTED) {
            // A page whose font isn't downloaded falls back to the Hafs text
            // ponytail: loads the font file on the main thread, cached; move off it if swipes jank
            val printedFont = remember(pageIdx, viewType) {
                if (viewType == QuranViewType.PRINTED) getPrintedPageFont(pageIdx + 1) else null
            }
            val printed = printedFont != null
            val lines = remember(pageIdx, printed, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor) {
                buildMushafPage(pageIdx + 1, printed, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor)
            }

            val mushafPage = @Composable {
                MushafPage(
                    lines = lines,
                    fontFamily = printedFont ?: uthmanic_hafs,
                    printedStyle = viewType == QuranViewType.PRINTED,
                    isCurrentPage = isCurrentPage,
                    onVersePointerInput = onVersePointerInput,
                    onSuraHeaderGloballyPositioned = onSuraHeaderGloballyPositioned,
                    onContentTap = onContentTap
                )
            }

            val header = remember(pageIdx) { getPageHeader(pageIdx + 1) }
            if (viewType == QuranViewType.PRINTED && header != null) {
                PrintedPageFrame(
                    pageNum = pageIdx + 1,
                    juzNum = header.first,
                    suraNum = header.second,
                    content = mushafPage
                )
            }
            else mushafPage()
        }
        else Column(
            modifier = columnModifier,
            verticalArrangement =
                if (pageIdx == 0 || pageIdx == 1) Arrangement.Top
                else Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (viewType) {
                QuranViewType.PAGE -> {
                    val pageContent = remember(pageIdx, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor) {
                        buildPage(pageIdx + 1, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor)
                    }

                    PageItems(
                        sections = pageContent,
                        isCurrentPage = isCurrentPage,
                        textSize = textSize,
                        onVersePointerInput = onVersePointerInput,
                        onSuraHeaderGloballyPositioned = onSuraHeaderGloballyPositioned
                    )
                }
                QuranViewType.LIST -> {
                    val pageContent = remember(pageIdx, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor) {
                        buildListPage(pageIdx + 1, selectedVerseId, trackedVerseId, defaultColor, primaryColor, tertiaryColor)
                    }

                    ListItems(
                        sections = pageContent,
                        isCurrentPage = isCurrentPage,
                        selectedVerse = selectedVerse,
                        trackedVerseId = trackedVerseId,
                        textSize = textSize,
                        language = language,
                        onSuraHeaderGloballyPositioned = onSuraHeaderGloballyPositioned,
                        onVerseGloballyPositioned = onVerseGloballyPositioned,
                        onVersePointerInput = onVersePointerInput
                    )
                }
                // Drawn by MushafPage above
                QuranViewType.MUSHAF, QuranViewType.PRINTED -> {}
            }

            if (isCurrentPage && scrollTo > 0f) {
                LaunchedEffect(scrollTo) {
                    scrollState.animateScrollTo(scrollTo.toInt())
                    onScrolled()
                }
            }
        }
    }
}

@Composable
private fun PageItems(
    sections: List<Section>,
    isCurrentPage: Boolean,
    textSize: Int,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit,
    onSuraHeaderGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit
) {
    for (section in sections) {
        when (section) {
            is SuraHeaderSection -> {
                SuraHeader(
                    suraNum = section.suraNum,
                    suraName = section.suraName,
                    isCurrentPage = isCurrentPage,
                    textSize = textSize,
                    onGloballyPositioned = onSuraHeaderGloballyPositioned
                )
            }
            is BasmalahSection -> {
                Basmalah(textSize)
            }
            is VersesSection -> {
                PageViewScreen(
                    annotatedString = section.annotatedString,
                    textSize = textSize,
                    onVersePointerInput = onVersePointerInput
                )
            }
        }
    }
}

@Composable
private fun ListItems(
    sections: List<Section>,
    isCurrentPage: Boolean,
    selectedVerse: Verse?,
    trackedVerseId: Int,
    textSize: Int,
    language: Language,
    onSuraHeaderGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onVerseGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit
) {
    for (section in sections) {
        when (section) {
            is SuraHeaderSection -> {
                SuraHeader(
                    suraNum = section.suraNum,
                    suraName = section.suraName,
                    isCurrentPage = isCurrentPage,
                    textSize = textSize,
                    onGloballyPositioned = onSuraHeaderGloballyPositioned
                )
            }
            is BasmalahSection -> {
                Basmalah(textSize)
            }
            is ListVerse -> {
                ListViewScreen(
                    verseId = section.id,
                    annotatedString = section.text,
                    isCurrentPage = isCurrentPage,
                    textSize = textSize,
                    selectedVerse = selectedVerse,
                    trackedVerseId = trackedVerseId,
                    onVerseGloballyPositioned = onVerseGloballyPositioned,
                    onVersePointerInput = onVersePointerInput
                )

                if (language != Language.ARABIC && !section.translation.isNullOrEmpty()) {
                    MyText(
                        text = section.translation,
                        modifier = Modifier.padding(6.dp),
                        fontSize = (textSize - 5).sp
                    )
                }

                if (section != sections.last()) {
                    MyHorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun PageViewScreen(
    annotatedString: AnnotatedString,
    textSize: Int,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = annotatedString,
        modifier = Modifier
            .padding(vertical = 4.dp, horizontal = 6.dp)
            .pointerInput(Unit) {
                onVersePointerInput(this, layoutResult, annotatedString)
            },
        onTextLayout = { textLayoutResult ->
            layoutResult = textLayoutResult
        },
        style = TextStyle(
            fontFamily = hafs_smart,
            fontSize = textSize.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    )
}

/**
 * The page as printed: fixed line slots sharing the height, one font size for the page (the
 * largest at which no two words' ink can meet, see [MushafPageLayout]), and each line's words
 * spread across the full width.
 */
@Composable
private fun MushafPage(
    lines: List<Section?>,
    fontFamily: FontFamily,
    printedStyle: Boolean,
    isCurrentPage: Boolean,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit,
    onSuraHeaderGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onContentTap: () -> Unit
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    // Some QCF page fonts carry broken TrueType hinting that tears glyphs apart (page 5's
    // "لهم" draws as a blob). Linear text, which is what Animated turns on, draws them unhinted.
    val textMotion = if (printedStyle) TextMotion.Animated else TextMotion.Static

    // The page fits its lines to the screen, so the system font size has no say. It would also
    // scale sp non-linearly, so pixel sizes measured at one size would be off at another.
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                // The printed page's padding already holds the lines off the edges
                .padding(horizontal = if (printedStyle) 0.dp else 8.dp)
                .pointerInput(Unit) { detectTapGestures { onContentTap() } },
            contentAlignment = Alignment.Center
        ) {
            val lineHeight = maxHeight / QuranPageBuilder.MUSHAF_LINES
            val fontFamilyResolver = LocalFontFamilyResolver.current
            val layout = remember(lines, fontFamily, printedStyle, constraints, density) {
                MushafPageLayout.measure(
                    lines = lines,
                    typeface = fontFamilyResolver.resolve(fontFamily).value as? Typeface
                        ?: Typeface.DEFAULT,
                    linearText = printedStyle,
                    widthPx = constraints.maxWidth.toFloat(),
                    lineHeightPx = constraints.maxHeight.toFloat() / QuranPageBuilder.MUSHAF_LINES
                )
            }
            // With the font scale at 1, an sp is a dp
            val fontSize = (layout.fontSizePx / density.density).sp
            val wordStyle = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSize,
                color = textColor,
                textMotion = textMotion
            )

            // Mushaf lines read right to left whatever the app language
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    lines.forEachIndexed { lineIdx, line ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(lineHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            when (line) {
                                is MushafLineSection -> MushafLine(
                                    words = line.words,
                                    inks = layout.lineInks.getValue(lineIdx),
                                    gap = if (line.isCentered) layout.centeredGap else null,
                                    baseline = layout.baseline,
                                    style = wordStyle,
                                    onVersePointerInput = onVersePointerInput
                                )
                                is SuraHeaderSection ->
                                    if (printedStyle) PrintedSuraHeader(
                                        suraNum = line.suraNum,
                                        suraName = line.suraName,
                                        height = lineHeight,
                                        isCurrentPage = isCurrentPage,
                                        onGloballyPositioned = onSuraHeaderGloballyPositioned
                                    )
                                    else SuraHeader(
                                        suraNum = line.suraNum,
                                        suraName = line.suraName,
                                        isCurrentPage = isCurrentPage,
                                        textSize = fontSize.value.toInt(),
                                        height = lineHeight,
                                        onGloballyPositioned = onSuraHeaderGloballyPositioned
                                    )
                                is BasmalahSection ->
                                    if (printedStyle) PrintedBasmalah(
                                        height = lineHeight,
                                        contentDescription = stringResource(R.string.basmalah)
                                    )
                                    else Basmalah(
                                        textSize = fontSize.value.toInt(),
                                        height = lineHeight
                                    )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One line's words, placed by their ink: justified lines spread the space left between the words'
 * ink evenly, which [MushafPageLayout] leaves at least its least gap; centered ones take [gap].
 */
@Composable
private fun MushafLine(
    words: List<AnnotatedString>,
    inks: List<WordInk>,
    gap: Float?,
    baseline: Float,
    style: TextStyle,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit
) {
    Layout(
        content = {
            for (word in words) {
                MushafWord(
                    word = word,
                    style = style,
                    onVersePointerInput = onVersePointerInput
                )
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { measurables, constraints ->
        // Unconstrained, so no word is ever squeezed into less than its own width
        val placeables = measurables.map { it.measure(Constraints()) }
        val width = constraints.maxWidth.toFloat()
        val inkWidth = inks.sumOf { it.width.toDouble() }.toFloat()
        val gaps = (inks.size - 1).coerceAtLeast(1)
        val wordGap = minOf(gap ?: Float.MAX_VALUE, (width - inkWidth) / gaps)
        val lineWidth = inkWidth + wordGap * (inks.size - 1)

        layout(constraints.maxWidth, constraints.maxHeight) {
            // Reading order runs right to left; place() takes these as they are, not mirrored
            var inkEnd = width - (width - lineWidth) / 2f
            placeables.forEachIndexed { i, placeable ->
                val ink = inks[i]
                // A box can be a pixel wider than its word's advance, and which side the word
                // sits on depends on the font's text direction, so it is taken as centered
                val origin = (placeable.width - ink.advance) / 2f
                val x = inkEnd - origin - ink.right
                placeable.place(
                    x = x.roundToInt(),
                    y = (baseline - placeable[FirstBaseline]).roundToInt()
                )
                inkEnd = x + origin + ink.left - wordGap
            }
        }
    }
}

@Composable
private fun MushafWord(
    word: AnnotatedString,
    style: TextStyle,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = word,
        modifier = Modifier.pointerInput(Unit) {
            onVersePointerInput(this, layoutResult, word)
        },
        onTextLayout = { textLayoutResult ->
            layoutResult = textLayoutResult
        },
        style = style,
        softWrap = false,
        maxLines = 1
    )
}

@Composable
private fun ListViewScreen(
    verseId: Int,
    annotatedString: AnnotatedString,
    isCurrentPage: Boolean,
    selectedVerse: Verse?,
    trackedVerseId: Int,
    textSize: Int,
    onVerseGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit,
    onVersePointerInput: (PointerInputScope, TextLayoutResult?, AnnotatedString) -> Unit
) {
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    Text(
        text = annotatedString,
        modifier = Modifier
            .padding(vertical = 4.dp, horizontal = 6.dp)
            .onGloballyPositioned { layoutCoordinates ->
                onVerseGloballyPositioned(verseId, isCurrentPage, layoutCoordinates)
            }
            .pointerInput(Unit) {
                onVersePointerInput(this, layoutResult, annotatedString)
            },
        onTextLayout = { textLayoutResult ->
            layoutResult = textLayoutResult
        },
        style = TextStyle(
            fontFamily = hafs_smart,
            fontSize = textSize.sp,
            color =
                if (selectedVerse?.id == verseId) MaterialTheme.colorScheme.primary
                else if (trackedVerseId == verseId) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    )
}

@Composable
private fun SuraHeader(
    suraNum: Int,
    suraName: String,
    isCurrentPage: Boolean,
    textSize: Int,
    height: Dp? = null,
    onGloballyPositioned: (Int, Boolean, LayoutCoordinates) -> Unit
) {
// TODO: Implement revelation icon
//                        Icon(
//                            painter = painterResource(
//                                if (item.revelation == 0) R.drawable.ic_kaaba
//                                else R.drawable.ic_madina
//                            ),
//                            contentDescription = stringResource(R.string.revelation_view_description),
//                            modifier = Modifier.size(30.dp),
//                            tint = MaterialTheme.colorScheme.outlineVariant
//                        )

    Box(
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .height(height ?: (textSize * 1.6).dp)
            .onGloballyPositioned { layoutCoordinates ->
                onGloballyPositioned(suraNum, isCurrentPage, layoutCoordinates)
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.sura_header),
            contentDescription = suraName,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 5.dp, horizontal = 5.dp),
            contentScale = ContentScale.FillBounds,
            // Gold frame, as in printed mushafs
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.tertiary)
        )

        MyText(
            text = "${stringResource(R.string.sura)} $suraName",
            fontSize = (textSize * 0.9).sp,
            color = MaterialTheme.colorScheme.onSurface,
            fontFamily = uthmanic_hafs
        )
    }
}

@Composable
private fun Basmalah(textSize: Int, height: Dp? = null) {
    Image(
        painter = painterResource(R.drawable.basmala),
        contentDescription = stringResource(R.string.basmalah),
        modifier = Modifier
            .fillMaxWidth(0.75f)
            .height(height ?: (textSize * 1.6).dp),
        contentScale = ContentScale.FillBounds,
        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
    )
}
