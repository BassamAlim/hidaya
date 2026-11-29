package bassamalim.hidaya.core.data.repositories

import android.app.Application
import android.content.Context
import android.util.LruCache
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Typeface
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import bassamalim.hidaya.core.helpers.QuranFontsWorker
import bassamalim.hidaya.core.utils.report
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The printed mushaf's fonts: KFGQPC QCF V2, one font per page, each word a single glyph as
 * printed in the 1423H Madinah mushaf. Downloaded all at once by [QuranFontsWorker].
 */
@Singleton
class QuranFontsRepository @Inject constructor(private val app: Application) {

    private val workManager get() = WorkManager.getInstance(app)
    // ponytail: ~10 pages of typefaces held, enough for the pager's neighbours
    private val cache = LruCache<Int, FontFamily>(10)

    fun downloadedCount() = dir(app).list()?.count { it.endsWith(".ttf") } ?: 0

    fun isDownloaded() = downloadedCount() == PAGES

    /** The page's font, or null if it isn't downloaded yet (or the file is broken). */
    fun getPageFont(pageNum: Int): FontFamily? {
        cache[pageNum]?.let { return it }

        val file = pageFile(app, pageNum)
        if (!file.exists()) return null

        return try {
            FontFamily(Typeface(android.graphics.Typeface.createFromFile(file)))
                .also { cache.put(pageNum, it) }
        } catch (e: RuntimeException) {
            // A broken file would never be replaced, so drop it for the next download to refetch
            e.report()
            file.delete()
            null
        }
    }

    /** Downloads the missing pages; does nothing if a download is already running. */
    fun download() {
        workManager.enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<QuranFontsWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
                )
                .build()
        )
    }

    fun cancelDownload() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    fun delete() {
        cancelDownload()
        cache.evictAll()
        dir(app).deleteRecursively()
    }

    /** Whether the download is queued or running. */
    fun observeIsDownloading(): Flow<Boolean> =
        workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).map { infos ->
            infos.any { !it.state.isFinished }
        }

    /** The number of downloaded pages, while a download runs. */
    fun observeProgress(): Flow<Int?> =
        workManager.getWorkInfosForUniqueWorkFlow(WORK_NAME).map { infos ->
            infos.firstOrNull { it.state == WorkInfo.State.RUNNING }
                ?.progress?.getInt(QuranFontsWorker.PROGRESS, -1)
                ?.takeIf { it >= 0 }
        }

    companion object {
        const val PAGES = 604
        private const val WORK_NAME = "quran_fonts_download"
        // ponytail: quran.com's own copy of the KFGQPC fonts, swap if it ever moves
        const val BASE_URL = "https://quran.com/fonts/quran/hafs/v2/ttf/"

        fun dir(context: Context) = File(context.filesDir, "quran_fonts/qcf_v2")

        fun pageFile(context: Context, pageNum: Int) = File(dir(context), "p$pageNum.ttf")
    }

}
