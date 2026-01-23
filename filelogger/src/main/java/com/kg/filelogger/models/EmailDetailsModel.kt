package com.kg.filelogger.models

import androidx.annotation.Keep

@Keep
data class EmailDetailsModel(
    val emailId: Array<String> = emptyArray(),
    val emailSubject: String = "User App File Logs",
    val emailBody: String = "Please Find the Attached Files",
    val zipEncryptionKey: String? = null
)