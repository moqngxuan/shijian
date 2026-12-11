package com.example.shijian

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.shijian.ui.AppRoot
import com.example.shijian.ui.CrashReportScreen
import com.example.shijian.ui.MainViewModel
import com.example.shijian.ui.theme.ShijianTheme

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* granted or not; overlay still works without notification in most cases */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 启动时读取上次崩溃日志（若有）
        val crashTrace = try {
            val f = java.io.File(filesDir, ShijianApp.CRASH_LOG_FILE)
            if (f.exists()) f.readText(Charsets.UTF_8) else null
        } catch (t: Throwable) {
            null
        }

        setContent {
            ShijianTheme {
                var showCrash by remember { mutableStateOf(crashTrace != null) }
                if (showCrash && crashTrace != null) {
                    CrashReportScreen(
                        stackTrace = crashTrace,
                        onDismiss = {
                            runCatching { java.io.File(filesDir, ShijianApp.CRASH_LOG_FILE).delete() }
                            showCrash = false
                        }
                    )
                } else {
                    AppRoot(viewModel = viewModel())
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
