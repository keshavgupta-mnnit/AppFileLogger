package com.kg.filelogger.zipandemail

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.kg.filelogger.FileLogsModuleManager
import com.kg.filelogger.models.EmailDetailsModel
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File

object EmailShareUtil {

    private const val AUTHORITY_SUFFIX = ".provider"

    private fun authority(context: Context): String =
        context.packageName + AUTHORITY_SUFFIX

    /**
     * Zips the logs directory preserving structure.
     * If emailDetails.zipPassword is not blank => AES-256 encrypted zip
     * else => normal zip (no encryption)
     */
    fun zipLogFolderAndSendEmail(
        emailDetails: EmailDetailsModel =
            FileLogsModuleManager.getInstance()?.dataProvider?.getEmailDetailsData()
                ?: EmailDetailsModel()
    ): Boolean {
        val context = FileLogsModuleManager.getInstance()?.dataProvider?.getApplicationContext()
            ?: return false

        val logRootDir = File(context.filesDir, "logs")
        if (!logRootDir.exists() || !logRootDir.isDirectory) return false

        val zipName = (getUserIdOrDeviceId() ?: "attachments_${System.currentTimeMillis()}") + ".zip"

        val zipFile = File(context.cacheDir, zipName)
        if (zipFile.exists()) zipFile.delete()

        // ✅ Create zip with optional encryption
        val password = emailDetails.zipEncryptionKey?.trim().orEmpty()
        val created = createZipFromFolderOptionalEncryption(
            folderToZip = logRootDir,
            outputZip = zipFile,
            password = password
        )
        if (!created) return false

        val zipUri = FileProvider.getUriForFile(context, authority(context), zipFile)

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

        val chooser = Intent.createChooser(emailIntent, "Send logs via email").apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Creates:
     * - AES-256 encrypted zip if password is not blank (7-Zip compatible)
     * - otherwise creates a normal zip (no encryption)
     *
     * Folder structure is preserved automatically.
     */
    private fun createZipFromFolderOptionalEncryption(
        folderToZip: File,
        outputZip: File,
        password: String
    ): Boolean {
        return try {
            if (password.isBlank()) {
                // ✅ No encryption
                ZipFile(outputZip).addFolder(folderToZip)
            } else {
                // ✅ AES-256 encryption
                val params = ZipParameters().apply {
                    isEncryptFiles = true
                    encryptionMethod = EncryptionMethod.AES
                    aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
                }
                ZipFile(outputZip, password.toCharArray()).addFolder(folderToZip, params)
            }
            true
        } catch (e: Exception) {
            false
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
