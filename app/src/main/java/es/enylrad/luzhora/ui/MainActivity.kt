package es.enylrad.luzhora.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.common.service.PriceForegroundService
import es.enylrad.luzhora.ui.screen.MainBody
import es.enylrad.luzhora.ui.theme.LuzhoraTheme

class MainActivity : AppCompatActivity() {

    val luzhoraViewModel by viewModels<LuzhoraViewModel>()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ -> startPriceService() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        initApp()
        requestNotificationPermission()
    }

    private fun initApp() {
        setContent {
            LuzhoraTheme {
                LuzhoraApp(luzhoraViewModel)
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED -> startPriceService()

                else -> requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            startPriceService()
        }
    }

    private fun startPriceService() {
        Intent(this, PriceForegroundService::class.java).also { intent ->
            ContextCompat.startForegroundService(this, intent)
        }
    }

    override fun onResume() {
        super.onResume()
        luzhoraViewModel.startProcessCheckPrice()
    }

    override fun onPause() {
        super.onPause()
        luzhoraViewModel.pauseProcessCheckPrice()
    }
}

@Composable
private fun LuzhoraApp(luzhoraViewModel: LuzhoraViewModel) {
    val price = luzhoraViewModel.currentPrice.value
    MainBody(price)
}
