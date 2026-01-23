package com.kg.filelogger.utils

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.kg.filelogger.FileLogsModuleManager
import com.kg.filelogger.models.EmailDetailsModel
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object EmailShareUtil {

    private const val AUTHORITY_SUFFIX = ".provider"

    private fun authority(context: Context): String =
        context.packageName + AUTHORITY_SUFFIX

    /**
     * Zips a directory recursively while preserving structure
     * and launches email app with ZIP attached.
     */
    fun zipLogFolderAndSendEmail(
        emailDetails: EmailDetailsModel = FileLogsModuleManager.getInstance()?.dataProvider?.getEmailDetailsData() ?: EmailDetailsModel()
    ): Boolean {
        return FileLogsModuleManager.getInstance()?.dataProvider?.getApplicationContext()
            ?.let { context ->
                val logRootDir = File(context.filesDir, "logs")
                if (!logRootDir.exists() || !logRootDir.isDirectory) return false

                val zipName =
                    (getUserIdOrDeviceId() ?: "attachments_${System.currentTimeMillis()}") + ".zip"

                val zipFile = File(
                    context.cacheDir,
                    zipName
                )

                if (!zipDirectoryPreservingStructure(logRootDir, zipFile)) return false

                val zipUri =
                    FileProvider.getUriForFile(context, authority(context), zipFile)

                val emailIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"
                    putExtra(Intent.EXTRA_EMAIL, emailDetails.emailId)
                    putExtra(Intent.EXTRA_SUBJECT, emailDetails.emailSubject)
                    putExtra(Intent.EXTRA_TEXT, emailDetails.emailBody)
                    putExtra(Intent.EXTRA_STREAM, zipUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    clipData = ClipData.newRawUri(zipFile.name, zipUri)
                }

                grantUriPermissions(context, emailIntent, zipUri)

                val chooser = Intent.createChooser(
                    emailIntent,
                    "Send logs via email"
                ).apply {
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }

                try {
                    context.startActivity(chooser)
                    true
                } catch (e: Exception) {
                    false
                }
            } ?: false
    }

    // ---------------- ZIP IMPLEMENTATION ----------------

    private fun zipDirectoryPreservingStructure(
        rootDir: File,
        zipFile: File
    ): Boolean {
        return try {
            ZipOutputStream(BufferedOutputStream(FileOutputStream(zipFile))).use { zos ->
                zipRecursive(rootDir, rootDir, zos)
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun zipRecursive(
        rootDir: File,
        source: File,
        zos: ZipOutputStream
    ) {
        if (source.isDirectory) {
            source.listFiles()?.forEach {
                zipRecursive(rootDir, it, zos)
            }
        } else {
            val relativePath = source.relativeTo(rootDir).path
            val entry = ZipEntry(relativePath)

            FileInputStream(source).use { fis ->
                zos.putNextEntry(entry)
                fis.copyTo(zos, 8 * 1024)
                zos.closeEntry()
            }
        }
    }

    // ---------------- PERMISSION HANDLING ----------------

    private fun grantUriPermissions(
        context: Context,
        intent: Intent,
        uri: Uri
    ) {
        val resInfos =
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)

        for (info in resInfos) {
            context.grantUriPermission(
                info.activityInfo.packageName,
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun getUserIdOrDeviceId(): String? {
        return FileLogsModuleManager.getInstance()?.dataProvider?.getUserId()
            ?: FileLogsModuleManager.getInstance()?.dataProvider?.getDeviceId()
    }
}