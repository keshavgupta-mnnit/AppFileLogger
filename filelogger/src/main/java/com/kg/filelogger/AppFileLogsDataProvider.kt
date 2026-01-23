package com.kg.filelogger

import android.content.Context
import androidx.annotation.Keep
import com.kg.filelogger.models.EmailDetailsModel

@Keep
interface AppFileLogsDataProvider {
    fun getApplicationContext(): Context?
    fun enableLogs(): Boolean
    fun getDeviceId(): String?
    fun getUserId(): String?
    fun getEmailDetailsData(): EmailDetailsModel
    fun getFileSizeLimit(): Long
    fun getOverallSizeLimit(): Long
}