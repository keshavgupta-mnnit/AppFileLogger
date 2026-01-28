package com.kg.appfilelogger

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.kg.appfilelogger.databinding.ActivityMainBinding
import com.kg.filelogger.FileLogsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(LayoutInflater.from(this))
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btAddLog.setOnClickListener {
            val msg = binding.etLogMsg.text.toString().trim()
            if(msg.isEmpty().not()) {
                FileLogsManager.log("AppLog", 'D', msg)
                Toast.makeText(this, "Log added into file", Toast.LENGTH_LONG).show()
            }
            binding.etLogMsg.text.clear()
        }

        binding.btShowDialog.setOnClickListener {
            FileLogsManager.showFileLoggerDialog(this)
        }

        binding.btMultipleLog.setOnClickListener {
            CoroutineScope(Dispatchers.IO).launch {
                for (i in 0..1000000L) {
                    FileLogsManager.log("Keshav", 'D', "Generating Logs $i")
                }
            }
        }

    }
}