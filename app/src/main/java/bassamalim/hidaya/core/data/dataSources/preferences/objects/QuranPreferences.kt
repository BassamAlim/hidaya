package bassamalim.hidaya.core.data.dataSources.preferences.objects

import bassamalim.hidaya.core.data.dataSources.preferences.serializers.customSerializers.IntBooleanPersistentMapSerializer
import bassamalim.hidaya.core.models.QuranBookmarks
import bassamalim.hidaya.core.enums.QuranViewType
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.serialization.Serializable

@Serializable
data class QuranPreferences(
    @Serializable(with = IntBooleanPersistentMapSerializer::class)
    val suraFavorites: PersistentMap<Int, Boolean> = persistentMapOf(),
    val viewType: QuranViewType = QuranViewType.MUSHAF,
    val textSize: Float = 30f,
    val keepScreenOn: Boolean = false,
    val bookmarks: QuranBookmarks = QuranBookmarks(),
    val shouldShowReaderTutorial: Boolean = true,
    val shouldShowSurasMenuTutorial: Boolean = true,
    val werdPageNum: Int = 25,
    val isWerdDone: Boolean = false,
)