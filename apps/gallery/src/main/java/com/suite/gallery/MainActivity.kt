package com.suite.gallery

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
    private var mediaGranted by mutableStateOf(false)
    private var incomingUri by mutableStateOf<Uri?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        mediaGranted = hasMediaAccess()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mediaGranted = hasMediaAccess()
        incomingUri = intent?.data
        if (!mediaGranted) permissionLauncher.launch(neededPermissions())
        setContent {
            SuiteTheme {
                HomeScreen(
                    mediaGranted = mediaGranted,
                    incomingUri = incomingUri,
                    onIncomingConsumed = { incomingUri = null },
                    onRequestMedia = { permissionLauncher.launch(neededPermissions()) },
                    onOpenSettings = {
                        startActivity(
                            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(android.net.Uri.fromParts("package", packageName, null)),
                        )
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        incomingUri = intent.data
    }

    override fun onResume() {
        super.onResume()
        mediaGranted = hasMediaAccess()
    }

    private fun hasMediaAccess(): Boolean {
        if (Build.VERSION.SDK_INT <= 32) {
            return checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
        val images = checkSelfPermission(Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED
        val video = checkSelfPermission(Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
        if (images || video) return true
        if (Build.VERSION.SDK_INT >= 34) {
            return checkSelfPermission(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                PackageManager.PERMISSION_GRANTED
        }
        return false
    }

    private fun neededPermissions(): Array<String> {
        if (Build.VERSION.SDK_INT <= 32) {
            return arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        val permissions = mutableListOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        if (Build.VERSION.SDK_INT >= 34) {
            permissions += Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        }
        return permissions.toTypedArray()
    }
}
