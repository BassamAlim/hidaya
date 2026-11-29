package bassamalim.hidaya.features.misbaha

import bassamalim.hidaya.core.data.repositories.AppSettingsRepository
import bassamalim.hidaya.core.data.repositories.AppStateRepository
import javax.inject.Inject

class MisbahaDomain @Inject constructor(
    val appSettingsRepository: AppSettingsRepository,
    val appStateRepository: AppStateRepository
) {

    fun getNumeralsLanguage() = appSettingsRepository.getNumeralsLanguage()

    fun getCount() = appStateRepository.getMisbahaCount()

    fun getTarget() = appStateRepository.getMisbahaTarget()

    fun saveState(count: Int, target: Int?) {
        appStateRepository.setMisbaha(count, target)
    }

}