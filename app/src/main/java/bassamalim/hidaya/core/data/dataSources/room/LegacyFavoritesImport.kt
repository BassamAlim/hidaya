package bassamalim.hidaya.core.data.dataSources.room

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import bassamalim.hidaya.core.Globals
import bassamalim.hidaya.core.data.dataSources.preferences.dataSources.QuranPreferencesDataSource
import bassamalim.hidaya.core.data.dataSources.preferences.dataSources.RecitationsPreferencesDataSource
import bassamalim.hidaya.core.data.dataSources.preferences.dataSources.RemembrancePreferencesDataSource
import bassamalim.hidaya.core.utils.report
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.runBlocking

/**
 * Up to 2.9.0, favorites lived in the bundled DB (Room version 1). This copies them into the
 * preferences, which are now their only home, before Room replaces that file with the new asset.
 * The old preference "backups" aren't used: the suras one was keyed off by one.
 *
 * ponytail: blocks the first DB open once per legacy install; delete when 2.9.0 is out of use.
 */
object LegacyFavoritesImport {

    fun run(
        context: Context,
        quranPreferences: QuranPreferencesDataSource,
        recitationsPreferences: RecitationsPreferencesDataSource,
        remembrancePreferences: RemembrancePreferencesDataSource
    ) {
        val file = context.getDatabasePath(Globals.DB_NAME)
        if (!file.exists()) return

        try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                if (db.version > 1) return  // already an asset-versioned DB

                val suras = db.favorites("suras")
                val reciters = db.favorites("sura_reciters")
                val remembrances = db.favorites("remembrances")
                runBlocking {
                    quranPreferences.updateSuraFavorites(suras)
                    recitationsPreferences.updateReciterFavorites(reciters)
                    remembrancePreferences.updateFavorites(remembrances)
                }
            }
        } catch (e: Exception) {
            e.report()
        }
    }

    private fun SQLiteDatabase.favorites(table: String) =
        rawQuery("SELECT id FROM $table WHERE is_favorite = 1", null).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), true) }
        }.toPersistentMap()

}
