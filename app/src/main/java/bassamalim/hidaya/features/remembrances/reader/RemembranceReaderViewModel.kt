package bassamalim.hidaya.features.remembrances.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bassamalim.hidaya.core.enums.Language
import bassamalim.hidaya.core.utils.LangUtils.translateNums
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.navigation.toRoute
import bassamalim.hidaya.core.nav.Screen

@HiltViewModel
class RemembranceReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val domain: RemembranceReaderDomain
): ViewModel() {

    private val id = savedStateHandle.toRoute<Screen.RemembranceReader>().id

    private lateinit var language: Language
    private lateinit var numeralsLanguage: Language

    private val _uiState = MutableStateFlow(RemembranceReaderUiState())
    val uiState = combine(
        _uiState.asStateFlow(),
        domain.getTextSize()
    ) { state, textSize -> state.copy(
        textSize = textSize,
    )}.onStart {
        initializeData()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5000),
        initialValue = RemembranceReaderUiState()
    )

    private fun initializeData() {
        viewModelScope.launch {
            language = domain.getLanguage()
            numeralsLanguage = domain.getNumeralsLanguage()

            _uiState.update { it.copy(
                title = domain.getTitle(id, language),
                items = getItems()
            )}
        }
    }

    private suspend fun getItems(): List<RemembrancePassage> {
        val remembrancePassages = domain.getRemembrancePassages(id)
        val repetitions = domain.getTodayRepetitions()
        return remembrancePassages.map { passage ->
            // Passages with no English (Dorar's text is Arabic only) are shown in Arabic
            when (if (passage.textEn.isNullOrEmpty()) Language.ARABIC else language) {
                Language.ARABIC -> {
                    val total = passage.repetitionAr.toIntOrNull()
                    val current = total?.let { (repetitions[passage.id] ?: 0).coerceAtMost(it) }

                    RemembrancePassage(
                        id = passage.id,
                        title = passage.titleAr,
                        text = passage.textAr!!,
                        virtue = passage.virtueAr,
                        reference = passage.referenceAr,
                        sourceUrl = passage.sourceUrl,
                        repetitionText = translateNums(
                            string =
                                if (total != null) "$current/$total"
                                else passage.repetitionAr,
                            numeralsLanguage = numeralsLanguage
                        ),
                        repetitionTotal = total,
                        repetitionCurrent = current,
                        isTitleAvailable = isTitleAvailable(passage.titleAr),
                        isTranslationAvailable = false,
                        isVirtueAvailable = isVirtueAvailable(passage.virtueAr),
                        isReferenceAvailable = isReferenceAvailable(passage.referenceAr)
                    )
                }
                Language.ENGLISH -> {
                    val total = passage.repetitionEn.toIntOrNull()
                    val current = total?.let { (repetitions[passage.id] ?: 0).coerceAtMost(it) }

                    RemembrancePassage(
                        id = passage.id,
                        title = passage.titleEn,
                        text = passage.textEn!!,
                        translation = passage.textEnTranslation,
                        virtue = passage.virtueEn,
                        reference = passage.referenceEn,
                        sourceUrl = passage.sourceUrl,
                        repetitionText = translateNums(
                            string =
                                if (total != null) "$current/$total"
                                else passage.repetitionEn,
                            numeralsLanguage = numeralsLanguage
                        ),
                        repetitionTotal = total,
                        repetitionCurrent = current,
                        isTitleAvailable = isTitleAvailable(passage.titleEn),
                        isTranslationAvailable = isTranslationAvailable(passage.textEnTranslation),
                        isVirtueAvailable = isVirtueAvailable(passage.virtueEn),
                        isReferenceAvailable = isReferenceAvailable(passage.referenceEn)
                    )
                }
            }
        }
    }

    fun onTextSizeSliderChange(textSize: Float) {
        viewModelScope.launch {
            domain.setTextSize(textSize)
        }
    }

    fun onRepetitionClick(passageId: Int): RepetitionResult {
        val passage = _uiState.value.items.first { it.id == passageId }
        val total = passage.repetitionTotal ?: return RepetitionResult.IGNORED
        if (passage.isRepetitionComplete) return RepetitionResult.IGNORED

        val newCurrent = (passage.repetitionCurrent ?: 0) + 1
        domain.setRepetition(passageId, newCurrent)
        _uiState.update { it.copy(
            items = it.items.map { item ->
                if (item.id == passageId) item.copy(
                    repetitionCurrent = newCurrent,
                    repetitionText = translateNums(
                        string = "$newCurrent/$total",
                        numeralsLanguage = numeralsLanguage
                    )
                )
                else item
            }
        )}

        return if (newCurrent == total) RepetitionResult.COMPLETED else RepetitionResult.COUNTED
    }

    private fun isTitleAvailable(title: String?) = !title.isNullOrEmpty()

    private fun isTranslationAvailable(translation: String?) =
        language != Language.ARABIC && !translation.isNullOrEmpty()

    private fun isVirtueAvailable(virtue: String?) = !virtue.isNullOrEmpty()

    private fun isReferenceAvailable(reference: String?) = !reference.isNullOrEmpty()

}