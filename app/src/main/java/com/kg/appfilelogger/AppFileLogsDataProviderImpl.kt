package com.kg.appfilelogger

import android.content.Context
import com.kg.filelogger.AppFileLogsDataProvider
import com.kg.filelogger.models.EmailDetailsModel

class AppFileLogsDataProviderImpl: AppFileLogsDataProvider {
    override fun getApplicationContext(): Context? {
        return MyApplication.getContext()
    }

    override fun enableLogs(): Boolean {
        return true
    }

    override fun getDeviceId(): String? {
        return "z1sad23"
    }

    override fun getUserId(): String?{
        return "123312"
    }

    override fun getEmailDetailsData(): EmailDetailsModel {
        return EmailDetailsModel(
            arrayOf("keshav985@gmail.com"),
            "Bank User App File Logs",
            "Please Find the Attached Files, and don't share it with any other mail id other than paytmbank.com",
            "za312csa"
        )
    }

    override fun getFileSizeLimit(): Long {
        return 5L
    }

    override fun getOverallSizeLimit(): Long {
        return 50L
    }
}