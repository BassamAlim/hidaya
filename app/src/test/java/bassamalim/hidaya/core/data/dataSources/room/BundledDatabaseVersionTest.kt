package bassamalim.hidaya.core.data.dataSources.room

import bassamalim.hidaya.core.Globals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.io.RandomAccessFile

/**
 * Room copies the asset only when the on-disk version differs, then opens the copy at the asset's
 * own version. A stale stamp gets the fresh copy wiped by the destructive fallback.
 * Fix with: sqlite3 app/src/main/assets/databases/HidayaDB.db "PRAGMA user_version = <DB_VERSION>"
 */
class BundledDatabaseVersionTest {

    @Test
    fun `bundled database is stamped with the Room version`() {
        val userVersion = RandomAccessFile(File("src/main/assets/databases/HidayaDB.db"), "r").use {
            it.seek(60)  // SQLite header: user_version is a big-endian int at offset 60
            it.readInt()
        }
        assertEquals(Globals.DB_VERSION, userVersion)
    }

}
