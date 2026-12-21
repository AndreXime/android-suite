package com.suite.tube

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.suite.design.SuiteTheme

class MainActivity : ComponentActivity() {
    private var sharedUrl by mutableStateOf("")

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        askNotificationPermission()
        sharedUrl = urlFrom(intent).orEmpty()
        setContent {
            SuiteTheme {
                HomeScreen(
                    initialUrl = sharedUrl,
                    onSharedConsumed = { sharedUrl = "" },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedUrl = urlFrom(intent).orEmpty()
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun urlFrom(intent: Intent?): String? {
        if (intent == null) return null
        val extra = intent.getStringExtra(Intent.EXTRA_TEXT)
        val data = intent.dataString
        return extractMediaUrl(extra.orEmpty()).orEmpty().ifBlank { extractMediaUrl(data.orEmpty()) }
    }
}
