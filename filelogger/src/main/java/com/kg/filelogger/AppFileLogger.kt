package com.kg.filelogger

import android.content.Context
import com.kg.filelogger.utils.LogConstants
import com.kg.filelogger.zipandemail.EmailShareUtil
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

object AppFileLogger {

    private val ioExecutor = Executors.newSingleThreadExecutor()

    // NOTE: SimpleDateFormat is not thread-safe, but we only use it on ioExecutor.
    private val dayFormat = SimpleDateFormat("yyyy_MM_dd", Locale.US)
    private val hourFormat = SimpleDateFormat("HH", Locale.US)
    private val tsFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    /** Per-file rotation limit (5 MB) */
    @Volatile
    var maxSingleLogFileSizeBytes: Long = (FileLogsModuleManager.getInstance()?.dataProvider?.getFileSizeLimit() ?: 5L) * 1024L * 1024L

    /** Overall logs folder cap (50 MB) */
    @Volatile
    var maxLogsFolderSizeBytes: Long = (FileLogsModuleManager.getInstance()?.dataProvider?.getOverallSizeLimit() ?: 50L) * 1024L * 1024L

    /** Avoid deleting currently-active file if possible */
    @Volatile
    var protectActiveFile: Boolean = true

    /**
     * Instead of keeping appContext, we fetch it from provider.
     * Returns null when provider/context isn't ready.
     */
    private fun providerContextOrNull(): Context? {
        return FileLogsModuleManager.getInstance()
            ?.dataProvider
            ?.getApplicationContext()
            ?.applicationContext
    }

    /** Base logs dir: <filesDir>/logs */
    private fun baseLogsDir(context: Context): File =
        File(context.filesDir, LogConstants.LOG_ROOT_DIR).apply { if (!exists()) mkdirs() }

    /** Path: logs/<userId>/<yyyy_MM_dd> */
    private fun dayDir(context: Context, date: Date = Date()): File {
        val uid = EmailShareUtil.getUserIdOrDeviceId() ?: "Unknown"
        return File(File(baseLogsDir(context), uid), dayFormat.format(date))
            .apply { if (!exists()) mkdirs() }
    }

    /**
     * Return the active log file for this hour with segmenting:
     * HH_00.log, HH_01.log, ...
     */
    private fun activeHourlySegmentFile(context: Context, date: Date = Date()): File {
        val hour = hourFormat.format(date) // e.g. "16"
        val dir = dayDir(context, date)

        // Get all files for this hour: 16_00.log, 16_01.log ...
        val candidates = dir.listFiles { f ->
            f.isFile && f.name.matches(Regex("""${hour}_\d{2}\.log"""))
        }?.toList().orEmpty()

        if (candidates.isEmpty()) {
            return File(dir, "${hour}_00.log")
        }

        // Sort by segment index, pick latest
        val latest = candidates.maxByOrNull { segmentIndex(it.name) }!!
        return if (latest.length() < maxSingleLogFileSizeBytes) {
            latest
        } else {
            // rotate: create next segment
            val nextIdx = segmentIndex(latest.name) + 1
            File(dir, "${hour}_${nextIdx.toString().padStart(2, '0')}.log")
        }
    }

    /** Extract segment index from "HH_XX.log" */
    private fun segmentIndex(name: String): Int {
        return runCatching {
            name.substringAfter("_").substringBefore(".").toInt()
        }.getOrDefault(0)
    }

    /**
     * Append one line (and optional stacktrace) in background.
     * If provider context is null, we safely drop the log (or you can buffer if you want).
     */
    fun appendLine(tag: String, level: Char, message: String, throwable: Throwable? = null) {
        ioExecutor.execute {
            val context = providerContextOrNull() ?: return@execute
            try {
                // Decide the file first
                val activeFile = activeHourlySegmentFile(context, Date())

                // Enforce folder cap while trying not to delete the active file
                enforceFolderSizeLimit(
                    context = context,
                    protectedPath = activeFile.absolutePath
                )

                // Ensure parent exists
                activeFile.parentFile?.mkdirs()

                FileWriter(activeFile, /* append */ true).use { fw ->
                    val ts = tsFormat.format(Date())
                    fw.appendLine("$ts | $level | $tag | $message")
                    if (throwable != null) {
                        fw.appendLine("$ts | $level | $tag | ${throwable.stackTraceToString()}")
                    }
                }
            } catch (_: Throwable) {
                // swallow or route to crash reporting
            }
        }
    }

    /** List all .log files under logs/ (returns empty list if context is null) */
    fun allLogFiles(): List<File> {
        val context = providerContextOrNull() ?: return emptyList()
        val base = baseLogsDir(context)
        return base.walkTopDown()
            .filter { it.isFile && it.extension == "log" }
            .toList()
    }

    fun deleteLogs(context: Context) {
        val logRootDir = File(context.filesDir, LogConstants.LOG_ROOT_DIR)
        try {
            if (logRootDir.exists()) {
                logRootDir.deleteRecursively()
            }
        } catch (_: Exception) {
        }
        if (!logRootDir.exists()) {
            try { logRootDir.mkdirs() } catch (_: Exception) {}
        }
    }

    /**
     * Enforce a hard cap on the entire logs folder size.
     * Deletes oldest files first. Tries to avoid deleting the protected file.
     */
    private fun enforceFolderSizeLimit(context: Context, protectedPath: String? = null) {
        val base = baseLogsDir(context)
        val files = base.walkTopDown().filter { it.isFile }.toList()

        var total = files.sumOf { it.length() }
        if (total <= maxLogsFolderSizeBytes) return

        // Sort oldest first
        val sorted = files.sortedBy { it.lastModified() }

        // Pass 1: delete excluding protected file (if enabled)
        if (protectActiveFile && !protectedPath.isNullOrBlank()) {
            for (f in sorted) {
                if (total <= maxLogsFolderSizeBytes) break
                if (f.absolutePath == protectedPath) continue

                val len = f.length()
                if (f.delete()) {
                    total -= len
                    pruneEmptyParents(context, f.parentFile)
                }
            }
        }

        // Pass 2: if still above cap, delete oldest including protected
        if (total > maxLogsFolderSizeBytes) {
            for (f in sorted) {
                if (total <= maxLogsFolderSizeBytes) break

                val len = f.length()
                if (f.exists() && f.delete()) {
                    total -= len
                    pruneEmptyParents(context, f.parentFile)
                }
            }
        }
    }

    /** Clean up empty directories going up until 'logs' root */
    private fun pruneEmptyParents(context: Context, start: File?) {
        var dir = start
        val logsRoot = baseLogsDir(context).absolutePath

        while (dir != null && dir.absolutePath.startsWith(logsRoot)) {
            val list = dir.list()
            if (!list.isNullOrEmpty()) break
            dir.delete()
            dir = dir.parentFile
        }
    }
}