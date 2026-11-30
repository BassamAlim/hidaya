package bassamalim.hidaya.core.data.repositories

import bassamalim.hidaya.core.data.dataSources.preferences.dataSources.RemembrancePreferencesDataSource
import bassamalim.hidaya.core.data.dataSources.room.daos.RemembranceCategoriesDao
import bassamalim.hidaya.core.data.dataSources.room.daos.RemembrancePassagesDao
import bassamalim.hidaya.core.data.dataSources.room.daos.RemembrancesDao
import bassamalim.hidaya.core.di.ApplicationScope
import bassamalim.hidaya.core.di.DefaultDispatcher
import bassamalim.hidaya.core.enums.Language
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

class RemembrancesRepository @Inject constructor(
    private val remembrancePreferencesDataSource: RemembrancePreferencesDataSource,
    private val remembranceCategoriesDao: RemembranceCategoriesDao,
    private val remembrancesDao: RemembrancesDao,
    private val remembrancePassagesDao: RemembrancePassagesDao,
    @DefaultDispatcher private val dispatcher: CoroutineDispatcher,
    @ApplicationScope private val scope: CoroutineScope
) {

    suspend fun getRemembranceCategoryName(id: Int, language: Language) = withContext(dispatcher) {
        when (language) {
            Language.ARABIC -> remembranceCategoriesDao.getNameAr(id)
            Language.ENGLISH -> remembranceCategoriesDao.getNameEn(id)
        }
    }

    fun observeAllRemembrances() = remembrancesDao.observeAll()

    fun observeFavorites() = remembrancePreferencesDataSource.getFavorites()

    fun observeCategoryRemembrances(categoryId: Int) =
        remembrancesDao.observeCategoryRemembrances(categoryId)

    fun setFavorite(id: Int, value: Boolean) {
        scope.launch {
            remembrancePreferencesDataSource.updateFavorite(id, value)
        }
    }

    suspend fun getRemembranceName(id: Int, language: Language) = withContext(dispatcher) {
        when (language) {
            Language.ARABIC -> remembrancesDao.getNameAr(id)
            Language.ENGLISH -> remembrancesDao.getNameEn(id)
        }
    }

    suspend fun getRemembrancePassages(remembranceId: Int) = withContext(dispatcher) {
        remembrancePassagesDao.getRemembrancePassages(remembranceId)
    }

    /** Today's counted repetitions by passage id; earlier days' counts are dropped */
    suspend fun getTodayRepetitions(): Map<Int, Int> {
        val (repetitions, epochDay) = remembrancePreferencesDataSource.getRepetitions().first()
        return if (epochDay == LocalDate.now().toEpochDay()) repetitions else emptyMap()
    }

    fun setRepetition(passageId: Int, count: Int) {
        val epochDay = LocalDate.now().toEpochDay()
        scope.launch {
            remembrancePreferencesDataSource.updateRepetition(passageId, count, epochDay)
        }
    }

    fun getTextSize() = remembrancePreferencesDataSource.getTextSize()

    suspend fun setTextSize(textSize: Float) {
        remembrancePreferencesDataSource.updateTextSize(textSize)
    }

}