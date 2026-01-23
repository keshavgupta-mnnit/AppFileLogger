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
import kotlin.toString

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(LayoutInflater.from(this))
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btAddLog.setOnClickListener {
            val msg = binding.etLogMsg.text.toString().trim()
            FileLogsManager.log("AppLog",'D',msg)
            Toast.makeText(this,"Log added into file", Toast.LENGTH_LONG).show()
            binding.etLogMsg.text.clear()
        }

        binding.btShowDialog.setOnClickListener {
            FileLogsManager.showFileLoggerDialog(this)
        }
    }
}