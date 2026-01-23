package com.kg.appfilelogger

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import com.kg.filelogger.FileLogsModuleManager

class MyApplication : Application() {
    companion object{
        @SuppressLint("StaticFieldLeak")
        private var context: Context? = null
        fun getContext() = context
    }

    override fun onCreate() {
        super.onCreate()
        context = this
        FileLogsModuleManager.initFileLogModuleManager(AppFileLogsDataProviderImpl())
    }
}