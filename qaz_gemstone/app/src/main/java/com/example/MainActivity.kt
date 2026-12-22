package com.example

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.qaz.core.QazBootRecoveryManager
import com.example.qaz.ui.QazDesktopRoot
import com.example.qaz.viewmodel.QazDesktopViewModel
import com.example.ui.theme.QazCyberdeckThemeStore
import com.example.ui.theme.QazGemstoneTheme

class MainActivity : ComponentActivity() {
    private var pendingInboundIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingInboundIntent = intent
        QazBootRecoveryManager.installUncaughtExceptionHandler(applicationContext)
        QazCyberdeckThemeStore.hydrate(applicationContext)

        // Eliminate white cold-start flash and enable smooth GPU compositing
        window.setBackgroundDrawable(ColorDrawable(0xFF050711.toInt()))
        window.addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            QazGemstoneTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val vm: QazDesktopViewModel = viewModel()
                    LaunchedEffect(pendingInboundIntent) {
                        val current = pendingInboundIntent
                        if (current != null) {
                            vm.handleInboundIntent(current)
                            pendingInboundIntent = null
                        }
                    }
                    QazDesktopRoot(viewModel = vm)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingInboundIntent = intent
    }
}


