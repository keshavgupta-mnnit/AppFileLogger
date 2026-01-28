package com.kg.filelogger.ui

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.drawable.toDrawable
import androidx.fragment.app.DialogFragment
import com.kg.filelogger.FileLogsManager
import com.kg.filelogger.AppFileLogger
import com.kg.filelogger.databinding.FragmentFileLoggerBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class FileLoggerMenuDialog : DialogFragment() {
    lateinit var binding: FragmentFileLoggerBinding
    companion object {
        val TAG = "FileLoggerMenuDialog"
        fun showFileLoggerFragment(activity: AppCompatActivity) {
            CoroutineScope(Dispatchers.Main).launch {
                val fm = activity.supportFragmentManager
                val existing = fm.findFragmentByTag(TAG)
                if (existing == null) {
                    FileLoggerMenuDialog().show(fm, TAG)
                }
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        super.onCreateDialog(savedInstanceState)
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentFileLoggerBinding.inflate(inflater, container, false)
        setupUI()
        return binding.root
    }

    private fun setupUI() {
        binding.apply {
            button1.setOnClickListener {
                tvResult.text = "Total Files: ${AppFileLogger.allLogFiles().size}"
            }
            button2.setOnClickListener {
                FileLogsManager.emailAllFileLogs(this@FileLoggerMenuDialog)
                tvResult.text = ""
            }
            button3.setOnClickListener {
                FileLogsManager.clearAllLogs()
                tvResult.text = "Total Files: ${AppFileLogger.allLogFiles().size}"
            }
            button4.setOnClickListener {
                FileLogsManager.printAllLogFiles()
                tvResult.text = ""
            }
        }
    }
}