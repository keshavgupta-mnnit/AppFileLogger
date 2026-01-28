package com.kg.filelogger.zipandemail

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.kg.filelogger.AppFileLogger
import com.kg.filelogger.FileLogsModuleManager
import com.kg.filelogger.models.EmailDetailsModel
import com.kg.filelogger.utils.LogConstants
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File

object EmailShareUtil {

    private const val AUTHORITY_SUFFIX = ".provider"
    private const val ACTION_CHOSEN = "com.kg.filelogger.ACTION_CHOOSER_CHOSEN"
    private const val KEY_ZIP_PATH = "chosen_zip_path"

    private fun authority(context: Context): String =
        context.packageName + AUTHORITY_SUFFIX

    /**
     * Creates zip and launches chooser from a Fragment (DialogFragment ok).
     * Shows a confirmation dialog when the user picks an app; on positive confirmation
     * deletes the created zip and the original `logs` directory.
     */
    fun zipLogFolderAndSendEmailWithConfirmation(
        fragment: Fragment
    ): Boolean {
        val context = FileLogsModuleManager.getInstance()?.dataProvider?.getApplicationContext()
            ?: return false
        val emailDetails: EmailDetailsModel =
            FileLogsModuleManager.getInstance()?.dataProvider?.getEmailDetailsData()
                ?: EmailDetailsModel()
        val logRootDir = File(context.filesDir, LogConstants.LOG_ROOT_DIR)
        if (!logRootDir.exists() || !logRootDir.isDirectory) return false

        val zipName = (getUserIdOrDeviceId() ?: "attachments_${System.currentTimeMillis()}") + ".zip"
        val zipFile = File(context.cacheDir, zipName)
        if (zipFile.exists()) zipFile.delete()

        val password = emailDetails.zipEncryptionKey?.trim().orEmpty()
        val created = createZipFromFolderOptionalEncryption(folderToZip = logRootDir, outputZip = zipFile, password = password)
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

        // Grant URI permission to resolvers (best-effort)
        val resInfos = context.packageManager.queryIntentActivities(emailIntent, 0)
        if (resInfos.isNullOrEmpty()) return false
        for (info in resInfos) {
            try {
                context.grantUriPermission(
                    info.activityInfo.packageName,
                    zipUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
        }

        // Prepare PendingIntent broadcast to detect chooser selection
        val chosenIntent = Intent(ACTION_CHOSEN).apply {
            putExtra(KEY_ZIP_PATH, zipFile.absolutePath)
        }

        // base flags (keep existing behavior)
        val baseFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        // Try to include FLAG_RECEIVER_NOT_EXPORTED (preferred) if present on compile/runtime SDK.
        // Use reflection to avoid compile-time issues on older SDKs.
        var piFlags = baseFlags
        try {
            val fld = PendingIntent::class.java.getField("FLAG_RECEIVER_NOT_EXPORTED")
            val flagVal = fld.getInt(null)
            piFlags = baseFlags or flagVal
        } catch (_: Throwable) {
            // field not available; fall back to baseFlags
        }

        val pi = PendingIntent.getBroadcast(fragment.requireContext(), 0, chosenIntent, piFlags)

        // Short-lived receiver that prompts user confirmation and deletes on positive response
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                try {
                    // show confirmation dialog from fragment's activity
                    val activity = try { fragment.requireActivity() } catch (_: Exception) { null }
                    if (activity == null) {
                        try { fragment.requireContext().unregisterReceiver(this) } catch (_: Exception) {}
                        return
                    }

                    AlertDialog.Builder(activity)
                        .setTitle("Confirm")
                        .setMessage("Did you successfully send the email with logs, now can we delete it?")
                        .setPositiveButton("Yes") { _, _ ->
                            // delete logs and zip
                            AppFileLogger.deleteLogs(fragment.requireContext())
                            try { zipFile.delete() } catch (_: Exception) {}
                        }
                        .setNegativeButton("No") { _, _ -> /* keep files */ }
                        .setCancelable(true)
                        .show()
                } finally {
                    try {
                        fragment.requireContext().unregisterReceiver(this)
                    } catch (_: Exception) {
                    }
                }
            }
        }

        val filter = IntentFilter(ACTION_CHOSEN)
        try {
            ContextCompat.registerReceiver(
                fragment.requireContext(),
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        } catch (_: Exception) {
            // registration failed
        }

        val chooserIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            Intent.createChooser(emailIntent, "Send logs via email", pi.intentSender)
        } else {
            Intent.createChooser(emailIntent, "Send logs via email")
        }

        return try {
            fragment.startActivity(chooserIntent)
            true
        } catch (e: Exception) {
            try {
                fragment.requireContext().unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            false
        }
    }



    private fun createZipFromFolderOptionalEncryption(folderToZip: File, outputZip: File, password: String): Boolean {
        return try {
            if (password.isBlank()) {
                ZipFile(outputZip).addFolder(folderToZip)
            } else {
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

    fun getUserIdOrDeviceId(): String? {
        return FileLogsModuleManager.getInstance()?.dataProvider?.getUserId()
            ?: FileLogsModuleManager.getInstance()?.dataProvider?.getDeviceId()
    }
}