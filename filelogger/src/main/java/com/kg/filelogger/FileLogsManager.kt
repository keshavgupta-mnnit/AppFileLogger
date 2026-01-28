package com.kg.filelogger

import androidx.annotation.Keep
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.kg.filelogger.ui.FileLoggerMenuDialog
import com.kg.filelogger.utils.FileLogPrintUtil
import com.kg.filelogger.zipandemail.EmailShareUtil

@Keep
object FileLogsManager {
    fun log(tag: String, level: Char, msg: String, tr: Throwable? = null) {
        FileLogsModuleManager.getInstance()?.dataProvider?.enableLogs()?.let { logsEnable ->
            if (logsEnable) AppFileLogger.appendLine(tag, level, msg, tr)
        }
    }

    fun printAllLogFiles() {
        FileLogPrintUtil.printFromAllLogFiles()
    }

    fun emailAllFileLogs(fragment: Fragment){
        EmailShareUtil.zipLogFolderAndSendEmailWithConfirmation(fragment)
    }

    fun clearAllLogs() {
        FileLogsModuleManager.getInstance()?.dataProvider?.getApplicationContext()?.let {
            AppFileLogger.deleteLogs(it)
        }
    }

    fun showFileLoggerDialog(activity: AppCompatActivity) {
        FileLoggerMenuDialog.showFileLoggerFragment(activity)
    }
}