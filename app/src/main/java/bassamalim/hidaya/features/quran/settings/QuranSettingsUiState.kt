package bassamalim.hidaya.features.quran.settings

import bassamalim.hidaya.core.enums.VerseRepeatMode
import bassamalim.hidaya.core.enums.QuranViewType

data class QuranSettingsUiState(
    val isLoading: Boolean = true,
    val viewType: QuranViewType = QuranViewType.PAGE,
    val fontPagesDownloaded: Int = 0,
    val isFontsDownloading: Boolean = false,
    val textSize: Float = 20f,
    val keepScreenOn: Boolean = false,
    val reciterId: Int = 0,
    val repeatMode: VerseRepeatMode = VerseRepeatMode.NO_REPEAT,
    val shouldStopOnSuraEnd: Boolean = false,
    val shouldStopOnPageEnd: Boolean = false
)
