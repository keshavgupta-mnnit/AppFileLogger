package com.kg.filelogger.zipandemail

import android.content.Context
import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.io.File

object EncryptedZipCreator {

    /**
     * Creates AES-256 encrypted zip from a folder (preserves folder structure).
     * Output is placed in cacheDir so you can share it via FileProvider.
     */
    fun createAesEncryptedZipFromFolder(
        context: Context,
        folderToZip: File,
        password: CharArray,
        zipName: String = "logs_${System.currentTimeMillis()}.zip"
    ): File {
        require(folderToZip.exists() && folderToZip.isDirectory) {
            "folderToZip must exist and be a directory"
        }

        val outZip = File(context.cacheDir, zipName)
        if (outZip.exists()) outZip.delete()

        val zipParameters = ZipParameters().apply {
            isEncryptFiles = true
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
        }

        // Preserves structure by default
        ZipFile(outZip, password).addFolder(folderToZip, zipParameters)
        return outZip
    }
}