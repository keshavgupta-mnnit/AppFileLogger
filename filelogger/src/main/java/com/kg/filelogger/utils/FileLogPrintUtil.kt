package com.kg.filelogger.utils

import android.util.Log
import com.kg.filelogger.AppFileLogger
import java.io.File
import java.text.DecimalFormat

object FileLogPrintUtil {

    private const val TAG = "LogPrinter"

    /**
     * Prints a tree view with sizes using only LogFileManager.allLogFiles().
     *
     * Structure assumed:
     *   logs/<userId>/<yyyyMMdd>/<HH>.log
     *
     * @param context used only to print root path for clarity
     * @param limitContentLinesPerFile limit file content lines printed (null = all)
     * @param onlyUserId optional filter for a specific userId
     * @param onlyDay optional filter for a specific day folder name (e.g., "20260112")
     */
    fun printFromAllLogFiles(
        limitContentLinesPerFile: Int? = null,
        onlyUserId: String? = null,
        onlyDay: String? = null
    ) {
        // Get all files from your existing API
        val allFiles: List<File> = AppFileLogger.allLogFiles()

        if (allFiles.isEmpty()) {
            Log.d(TAG, "Logs root (no files)")
            return
        }

        // Filter by user and/or day if provided
        val filteredFiles = allFiles.filter { file ->
            val parts = relativePartsAfterLogs(file)
            val userId = parts?.getOrNull(0)
            val day = parts?.getOrNull(1)
            (onlyUserId == null || userId == onlyUserId) &&
                    (onlyDay == null || day == onlyDay)
        }.sortedWith(compareBy<File> {
            relativePartsAfterLogs(it)?.getOrNull(0) ?: "~"
        }.thenBy {
            relativePartsAfterLogs(it)?.getOrNull(1) ?: "~"
        }.thenBy { it.name })

        if (filteredFiles.isEmpty()) {
            Log.d(TAG, "No files matched filters user=$onlyUserId day=$onlyDay")
            return
        }

        // Aggregate sizes
        val totalSize = filteredFiles.sumOf { it.length() }
        Log.d(TAG, "=== Logs Tree (from allLogFiles)===")
        Log.d(TAG, "Root (logs/) — Size = ${formatSize(totalSize)} | files = ${filteredFiles.size}")

        // Group by user -> day -> files
        val byUser = filteredFiles.groupBy { relativePartsAfterLogs(it)?.getOrNull(0) ?: "unknown" }

        byUser.keys.sorted().forEach { userId ->
            val userFiles = byUser[userId] ?: emptyList()
            val userSize = userFiles.sumOf { it.length() }
            Log.d(TAG, "- $userId/ — ${formatSize(userSize)}")

            val byDay = userFiles.groupBy { relativePartsAfterLogs(it)?.getOrNull(1) ?: "unknown_day" }
            byDay.keys.sorted().forEach { day ->
                val dayFiles = byDay[day] ?: emptyList()
                val daySize = dayFiles.sumOf { it.length() }
                Log.d(TAG, "    - $day/ — ${formatSize(daySize)}")

                dayFiles.sortedBy { it.name }.forEach { file ->
                    val fileSize = file.length()
                    Log.d(TAG, "        - ${file.name} — ${formatSize(fileSize)}")
                    printFileContent(
                        file = file,
                        indent = "            ",
                        limitLines = limitContentLinesPerFile
                    )
                }
            }
        }

        Log.d(TAG, "=== End Logs Tree ===")
    }

    /**
     * Extracts the path parts after the "logs" directory.
     * For .../files/logs/<userId>/<yyyyMMdd>/<HH>.log, returns [<userId>, <yyyyMMdd>, <HH>.log]
     */
    private fun relativePartsAfterLogs(file: File): List<String>? {
        // Normalize separators
        val path = file.absolutePath
        val sep = File.separator
        val parts = path.split(sep)
        val idx = parts.lastIndexOf(LogConstants.LOG_ROOT_DIR)
        if (idx < 0 || idx + 1 >= parts.size) return null
        return parts.subList(idx + 1, parts.size)
    }

    /** Prints the file content with a given indent and optional line limit. */
    private fun printFileContent(file: File, indent: String, limitLines: Int?) {
        var printed = 0
        try {
            file.bufferedReader().useLines { lines ->
                lines.forEach { line ->
                    if (limitLines != null && printed >= limitLines) return
                    Log.d(TAG, "$indent$line")
                    printed++
                }
            }
            if (limitLines != null && printed >= limitLines) {
                Log.d(TAG, "$indent... (truncated after $printed lines)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "$indent Error reading ${file.name}", e)
        }
    }

    /** Human-friendly size formatter. */
    private fun formatSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble() / 1024.0
        var u = 0
        while (value >= 1024 && u < units.lastIndex) {
            value /= 1024.0
            u++
        }
        val df = DecimalFormat("#,##0.##")
        return "${df.format(value)} ${units[u]}"
    }
}