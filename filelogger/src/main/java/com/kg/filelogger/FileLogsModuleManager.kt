package com.kg.filelogger

import android.util.Log
import androidx.annotation.Keep

@Keep
class FileLogsModuleManager {
    var dataProvider: AppFileLogsDataProvider? = null

    companion object {
        private var _instance: FileLogsModuleManager? = null
        private val TAG = "FileLogsModuleManager"

        fun initFileLogModuleManager(dataProviderImpl: AppFileLogsDataProvider) {
            Log.d(TAG,"initFileLogManagerModule")
            _instance = FileLogsModuleManager().apply {
                dataProvider = dataProviderImpl
                dataProviderImpl.getApplicationContext()?.let { ctx->
                    AppFileLogger.init(ctx)
                }
            }
        }

        fun getInstance() : FileLogsModuleManager?{
            return _instance
        }
    }

}