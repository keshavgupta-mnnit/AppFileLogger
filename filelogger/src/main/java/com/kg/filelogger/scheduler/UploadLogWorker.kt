package com.kg.filelogger.scheduler

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import com.kg.filelogger.AppFileLogger
import com.kg.filelogger.zipandemail.EmailShareUtil
import kotlinx.coroutines.tasks.await
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class UploadLogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val files = AppFileLogger.allLogFiles()
        if (files.isEmpty()) return Result.success()

        val storage = Firebase.storage
        var anyFailure = false

        for (file in files) {
            val remotePath = remotePathFor(file)
            val ref = storage.reference.child(remotePath)

            var fis: FileInputStream? = null
            try {
                fis = FileInputStream(file)
                ref.putStream(fis).await()    // Upload
                // Delete on success
                if (!file.delete()) {
                    // Not fatal; the upload succeeded. You can log this.
                }
            } catch (e: Exception) {
                anyFailure = true
                // Leave the file intact for a future retry
            } finally {
                try { fis?.close() } catch (_: Exception) {}
            }
        }

        return if (anyFailure) Result.retry() else Result.success()
    }

    private fun remotePathFor(file: File): String {
        // Filename pattern: <userId>_yyyyMMdd.log
        // Extract parts for path grouping: logs/<userId>/<yyyy>/<MM>/<fileName>
        return try {
            val name = file.name
            val userId = name.substringBefore("_")
            val token = name.substringAfter("_").substringBefore(".log")
            val yyyy = token.substring(0, 4)
            val mm = token.substring(4, 6)
            "logs/$userId/$yyyy/$mm/$name"
        } catch (_: Throwable) {
            // Fallback to current userId and current year/month
            val uid = runCatching { EmailShareUtil.getUserIdOrDeviceId() }.getOrElse { "unknown" }
            val sdfY = SimpleDateFormat("yyyy", Locale.US)
            val sdfM = SimpleDateFormat("MM", Locale.US)
            val now = Date()
            "logs/$uid/${sdfY.format(now)}/${sdfM.format(now)}/${file.name}"
        }
    }
}
