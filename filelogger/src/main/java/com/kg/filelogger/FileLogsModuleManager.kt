package com.kg.filelogger

import android.util.Log
import androidx.annotation.Keep

@Keep
class FileLogsModuleManager {
    var dataProvider: AppFileLogsDataProvider? = null

    @Keep
    companion object {
        private var _instance: FileLogsModuleManager? = null
        private val TAG = "FileLogsModuleManager"

        fun initFileLogModuleManager(dataProviderImpl: AppFileLogsDataProvider) {
            Log.d(TAG,"initFileLogManagerModule")
            _instance = FileLogsModuleManager().apply {
                dataProvider = dataProviderImpl
            }
        }

        fun getInstance() : FileLogsModuleManager?{
            return _instance
        }
    }

}