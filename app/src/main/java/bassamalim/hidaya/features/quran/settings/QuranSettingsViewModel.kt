package bassamalim.hidaya.features.quran.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bassamalim.hidaya.core.enums.Language
import bassamalim.hidaya.core.enums.VerseRepeatMode
import bassamalim.hidaya.core.nav.Navigator
import bassamalim.hidaya.core.utils.LangUtils
import bassamalim.hidaya.core.enums.QuranViewType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QuranSettingsViewModel @Inject constructor(
    private val domain: QuranSettingsDomain,
    private val navigator: Navigator
): ViewModel() {

    private lateinit var numeralsLanguage: Language
    lateinit var reciterNames: List<String>
    lateinit var reciterIds: Array<Int>

    private val _uiState = MutableStateFlow(QuranSettingsUiState())
    val uiState = _uiState.onStart {
        initializeData()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Companion.WhileSubscribed(stopTimeoutMillis = 5000),
        initialValue = QuranSettingsUiState()
    )

    private fun initializeData() {
        viewModelScope.launch {
            numeralsLanguage = domain.getNumeralsLanguage()

            reciterNames = domain.getReciterNames()
            reciterIds = Array(size = reciterNames.size) { idx -> idx }

            _uiState.update { it.copy(
                isLoading = false,
                viewType = domain.getViewType().first(),
                fontPagesDownloaded = domain.getDownloadedFontPages(),
                textSize = domain.getTextSize().first(),
                keepScreenOn = domain.getKeepScreenOn().first(),
                reciterId = domain.getReciterId().first(),
                repeatMode = domain.getRepeatMode().first(),
                shouldStopOnSuraEnd = domain.getShouldStopOnSuraEnd().first(),
                shouldStopOnPageEnd = domain.getShouldStopOnPageEnd().first()
            )}

            observeFontsDownload()
        }
    }

    private suspend fun observeFontsDownload() {
        combine(
            domain.observeIsFontsDownloading(),
            domain.observeFontsProgress()
        ) { isDownloading, progress -> isDownloading to progress }
            .collect { (isDownloading, progress) ->
                // Pages download in order, so the page reached is also the count on disk
                val downloaded = progress ?: domain.getDownloadedFontPages()
                _uiState.update { it.copy(
                    isFontsDownloading = isDownloading,
                    fontPagesDownloaded = downloaded
                )}
            }
    }

    fun onViewTypeChange(viewType: QuranViewType) {
        _uiState.update { it.copy(
            viewType = viewType
        )}
    }

    fun onDownloadFontsClick() {
        domain.downloadFonts()
    }

    fun onCancelFontsDownloadClick() {
        domain.cancelFontsDownload()
    }

    fun onDeleteFontsClick() {
        viewModelScope.launch {
            domain.deleteFonts()
            _uiState.update { it.copy(fontPagesDownloaded = domain.getDownloadedFontPages()) }
        }
    }

    fun onTextSizeChange(size: Float) {
        _uiState.update { it.copy(
            textSize = size
        )}
    }

    fun onKeepScreenOnChange(keepScreenOn: Boolean) {
        _uiState.update { it.copy(
            keepScreenOn = keepScreenOn
        )}
    }

    fun onReciterChange(reciterId: Int) {
        _uiState.update { it.copy(
            reciterId = reciterId
        )}
    }

    fun onRepeatModeChange(repeatMode: VerseRepeatMode) {
        _uiState.update { it.copy(
            repeatMode = repeatMode
        )}
    }

    fun onShouldStopOnSuraEndChange(shouldStop: Boolean) {
        _uiState.update { it.copy(
            shouldStopOnSuraEnd = shouldStop
        )}
    }

    fun onShouldStopOnPageEndChange(shouldStop: Boolean) {
        _uiState.update { it.copy(
            shouldStopOnPageEnd = shouldStop
        )}
    }

    fun onDismiss() {
        navigator.popBackStack()
    }

    fun onSave() {
        viewModelScope.launch {
            domain.setViewType(uiState.value.viewType)
            domain.setTextSize(uiState.value.textSize)
            domain.setKeepScreenOn(uiState.value.keepScreenOn)
            domain.setReciterId(uiState.value.reciterId)
            domain.setRepeatMode(uiState.value.repeatMode)
            domain.setShouldStopOnSuraEnd(uiState.value.shouldStopOnSuraEnd)
            domain.setShouldStopOnPageEnd(uiState.value.shouldStopOnPageEnd)

            navigator.popBackStack()
        }
    }

    fun formatSliderValue(value: String): String {
        return LangUtils.translateNums(
            string = value,
            numeralsLanguage = numeralsLanguage
        )
    }

}