package bassamalim.hidaya.features.quran.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bassamalim.hidaya.R
import bassamalim.hidaya.core.data.repositories.QuranFontsRepository
import bassamalim.hidaya.core.enums.VerseRepeatMode
import bassamalim.hidaya.core.ui.components.FullScreenDialog
import bassamalim.hidaya.core.ui.components.HorizontalRadioGroup
import bassamalim.hidaya.core.ui.components.MyCheckbox
import bassamalim.hidaya.core.ui.components.MyHorizontalDivider
import bassamalim.hidaya.core.ui.components.MyRow
import bassamalim.hidaya.core.ui.components.MySquareButton
import bassamalim.hidaya.core.ui.components.MyText
import bassamalim.hidaya.core.ui.components.MyTextButton
import bassamalim.hidaya.core.enums.QuranViewType
import bassamalim.hidaya.features.settings.CategoryTitle
import bassamalim.hidaya.features.settings.MenuSetting
import bassamalim.hidaya.features.settings.PreferenceTitle
import bassamalim.hidaya.features.settings.SliderPref

@Composable
fun QuranSettingsDialog(viewModel: QuranSettingsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) return

    FullScreenDialog(
        shown = true,
        onDismiss = viewModel::onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                CategoryTitle(stringResource(R.string.page_preferences))

                MyText(
                    text = stringResource(R.string.display_method),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Printed is the page mode in the printed fonts, so it's a switch under the page
                // option rather than an option of its own
                val viewTypes = listOf(QuranViewType.MUSHAF, QuranViewType.PAGE, QuranViewType.LIST)
                val isPrinted = state.viewType == QuranViewType.PRINTED
                val shownViewType = if (isPrinted) QuranViewType.MUSHAF else state.viewType
                HorizontalRadioGroup(
                    selection = shownViewType,
                    items = viewTypes,
                    entries = stringArrayResource(R.array.quran_view_type_entries),
                    // Tapping page again would otherwise turn printed off
                    onSelect = { if (it != shownViewType) viewModel.onViewTypeChange(it) }
                )

                MyText(
                    text = stringArrayResource(R.array.quran_view_type_descriptions)[
                        viewTypes.indexOf(shownViewType)
                    ],
                    modifier = Modifier.padding(horizontal = 16.dp),
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (shownViewType == QuranViewType.MUSHAF) {
                    SwitchSetting(
                        title = stringResource(R.string.printed_mushaf),
                        isOn = isPrinted,
                        onSwitch = { isOn ->
                            viewModel.onViewTypeChange(
                                if (isOn) QuranViewType.PRINTED else QuranViewType.MUSHAF
                            )
                        }
                    )

                    MyText(
                        text = stringResource(R.string.printed_mushaf_description),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isPrinted) {
                    PrintedMushafDownload(
                        downloadedPages = state.fontPagesDownloaded,
                        isDownloading = state.isFontsDownloading,
                        formatNumber = viewModel::formatSliderValue,
                        onDownload = viewModel::onDownloadFontsClick,
                        onCancel = viewModel::onCancelFontsDownloadClick,
                        onDelete = viewModel::onDeleteFontsClick
                    )
                }

                SliderPref(
                    value = state.textSize,
                    title = stringResource(R.string.text_size_title),
                    valueRange = 20F..50F,
                    valueFormatter = viewModel::formatSliderValue,
                    // The mushaf modes size their text to fit the page
                    enabled = state.viewType == QuranViewType.LIST ||
                            state.viewType == QuranViewType.PAGE,
                    onValueChange = viewModel::onTextSizeChange
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MyCheckbox(
                        isChecked = state.keepScreenOn,
                        onCheckedChange = viewModel::onKeepScreenOnChange
                    )

                    MyText(
                        text = stringResource(R.string.keep_screen_on),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                MyHorizontalDivider()
                CategoryTitle(stringResource(R.string.recitation_settings))

                MenuSetting(
                    selection = state.reciterId,
                    items = viewModel.reciterIds,
                    entries = viewModel.reciterNames.toTypedArray(),
                    title = stringResource(R.string.reciter),
                    onSelection = viewModel::onReciterChange
                )

                PreferenceTitle(
                    title = stringResource(R.string.verse_repeat),
                    modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 10.dp)
                )

                RepeatRadioGroup(
                    selection = state.repeatMode,
                    items = VerseRepeatMode.entries,
                    entries = stringArrayResource(R.array.quran_repeat_mode_entries),
                    onSelect = viewModel::onRepeatModeChange
                )

                SwitchSetting(
                    title = stringResource(R.string.stop_on_sura_end),
                    isOn = state.shouldStopOnSuraEnd,
                    onSwitch = viewModel::onShouldStopOnSuraEndChange
                )

                SwitchSetting(
                    title = stringResource(R.string.stop_on_page_end),
                    isOn = state.shouldStopOnPageEnd,
                    onSwitch = viewModel::onShouldStopOnPageEndChange
                )
            }

            BottomBar(onCancel = viewModel::onDismiss, onSave = viewModel::onSave)
        }
    }
}

@Composable
private fun RepeatRadioGroup(
    selection: VerseRepeatMode,
    items: List<VerseRepeatMode>,
    entries: Array<String>,
    onSelect: (VerseRepeatMode) -> Unit
) {
    Column(Modifier.padding(bottom = 10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 1 until entries.lastIndex) {
                MySquareButton(
                    text = entries[i],
                    fontSize = 18.sp,
                    textColor =
                        if (items[i] == selection) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1F),
                    isSelected = items[i] == selection,
                    padding = PaddingValues(horizontal = 5.dp),
                    onClick = { onSelect(items[i]) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // No repeat
            MySquareButton(
                text = entries[0],
                fontSize = 20.sp,
                textColor =
                    if (items[0] == selection) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1F),
                isSelected = items[0] == selection,
                padding = PaddingValues(horizontal = 5.dp),
                onClick = { onSelect(items[0]) }
            )

            // Infinite repeat
            MySquareButton(
                text = entries.last(),
                fontSize = 18.sp,
                textColor =
                    if (items.last() == selection) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1F),
                isSelected = items.last() == selection,
                padding = PaddingValues(horizontal = 5.dp),
                onClick = { onSelect(items.last()) }
            )
        }


    }
}

@Composable
private fun PrintedMushafDownload(
    downloadedPages: Int,
    isDownloading: Boolean,
    formatNumber: (String) -> String,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            isDownloading -> {
                MyText(
                    text = stringResource(
                        R.string.printed_mushaf_progress,
                        formatNumber(downloadedPages.toString()),
                        formatNumber(QuranFontsRepository.PAGES.toString())
                    ),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                LinearProgressIndicator(
                    progress = { downloadedPages.toFloat() / QuranFontsRepository.PAGES },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                )

                MyTextButton(text = stringResource(R.string.cancel), onClick = onCancel)
            }
            downloadedPages < QuranFontsRepository.PAGES -> {
                MyTextButton(
                    text = stringResource(R.string.printed_mushaf_download),
                    onClick = onDownload
                )
            }
            else -> {
                MyTextButton(
                    text = stringResource(R.string.delete),
                    onClick = onDelete,
                    textColor = MaterialTheme.colorScheme.error
                )
            }
        }

        // The fonts are KFGQPC's, so credit them
        MyText(
            text = stringResource(R.string.printed_mushaf_credit),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SwitchSetting(title: String, isOn: Boolean, onSwitch: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PreferenceTitle(title = title, modifier = Modifier.padding(end = 40.dp))

        Switch(checked = isOn, onCheckedChange = onSwitch)
    }
}

@Composable
private fun BottomBar(onCancel: () -> Unit, onSave: () -> Unit) {
    MyRow(Modifier.padding(top = 10.dp)) {
        MySquareButton(
            text = stringResource(R.string.cancel),
            modifier = Modifier.weight(1f),
            onClick = onCancel
        )

        MySquareButton(
            text = stringResource(R.string.save),
            modifier = Modifier.weight(1f),
            onClick = onSave
        )
    }
}