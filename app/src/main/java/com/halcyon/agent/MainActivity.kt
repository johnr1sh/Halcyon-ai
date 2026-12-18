package com.halcyon.agent

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.halcyon.agent.capture.ScreenCaptureService
import com.halcyon.agent.ui.HalcyonApp
import com.halcyon.agent.ui.HalcyonViewModel
import com.halcyon.agent.ui.theme.HalcyonTheme

class MainActivity : ComponentActivity() {
    private val viewModel: HalcyonViewModel by viewModels {
        HalcyonViewModel.Factory(application)
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            viewModel.setNotice("Notifications are disabled. You can still stop screen sharing from Halcyon's screen or Android's system controls.")
        }
        requestScreenShareConsent()
    }

    private val screenCaptureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        } else {
            viewModel.setNotice("Screen sharing was not started.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HalcyonTheme {
                HalcyonApp(
                    viewModel = viewModel,
                    onRequestScreenShare = ::requestScreenShare,
                    onStopScreenShare = ::stopScreenShare,
                )
            }
        }
    }

    private fun requestScreenShare() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.setNotice("Halcyon uses notifications only to show the ongoing screen-sharing status and Stop control.")
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            requestScreenShareConsent()
        }
    }

    private fun requestScreenShareConsent() {
        val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun stopScreenShare() {
        stopService(Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP
        })
        viewModel.setScreenSharing(false)
    }
}
