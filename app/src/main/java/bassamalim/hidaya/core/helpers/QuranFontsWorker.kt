package bassamalim.hidaya.core.helpers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import bassamalim.hidaya.core.data.repositories.QuranFontsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the printed mushaf's page fonts that aren't on disk yet. Each lands under a temporary
 * name first, so a file under its real name is always complete. Stopping it (by the system or
 * no network) loses at most the page in flight, and the next run carries on from there.
 */
class QuranFontsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        QuranFontsRepository.dir(applicationContext).mkdirs()

        for (pageNum in 1..QuranFontsRepository.PAGES) {
            ensureActive()

            val file = QuranFontsRepository.pageFile(applicationContext, pageNum)
            if (!file.exists()) {
                try {
                    download(pageNum, file)
                } catch (_: IOException) {
                    return@withContext Result.retry()
                }
            }

            setProgress(workDataOf(PROGRESS to pageNum))
        }

        Result.success()
    }

    private fun download(pageNum: Int, file: File) {
        val temp = File(file.path + ".part")
        val connection =
            URL("${QuranFontsRepository.BASE_URL}p$pageNum.ttf").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK)
                throw IOException("HTTP ${connection.responseCode} for page $pageNum")

            connection.inputStream.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            }
            if (!temp.renameTo(file)) throw IOException("Couldn't save page $pageNum")
        } finally {
            connection.disconnect()
            temp.delete()
        }
    }

    companion object {
        const val PROGRESS = "progress"
    }

}
