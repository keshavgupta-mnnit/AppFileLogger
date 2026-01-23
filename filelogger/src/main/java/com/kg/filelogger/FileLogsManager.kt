package com.kg.filelogger

import androidx.annotation.Keep
import androidx.appcompat.app.AppCompatActivity
import com.kg.filelogger.ui.FileLoggerMenuDialog
import com.kg.filelogger.utils.FileLogPrintUtil
import com.kg.filelogger.zipandemail.EmailShareUtil

@Keep
object FileLogsManager {
    fun log(tag: String, level: Char, msg: String, tr: Throwable? = null) {
        FileLogsModuleManager.getInstance()?.dataProvider?.enableLogs()?.let { logsEnable->
            if(logsEnable) AppFileLogger.appendLine(tag, level, msg, tr)
        }
    }

    fun printAllLogFiles() {
        FileLogPrintUtil.printFromAllLogFiles()
    }

    fun emailAllFileLogs(){
        EmailShareUtil.zipLogFolderAndSendEmail()
    }

    fun clearAllLogs(){
        val files = AppFileLogger.allLogFiles()
        for(file in files){
            file.delete()
        }
    }

    fun showFileLoggerDialog(activity: AppCompatActivity){
        FileLoggerMenuDialog.showFileLoggerFragment(activity)
    }
}