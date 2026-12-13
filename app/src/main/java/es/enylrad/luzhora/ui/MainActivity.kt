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
import androidx.core.content.ContextCompat
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.notifications.PriceForegroundService
import es.enylrad.luzhora.feature.home.HomeRoute
import es.enylrad.luzhora.feature.home.HomeViewModel

class MainActivity : AppCompatActivity() {

    private val homeViewModel by viewModels<HomeViewModel>()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            startPriceService()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuzhoraTheme {
                HomeRoute(homeViewModel)
            }
        }
        requestNotificationPermission()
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
        homeViewModel.startProcessCheckPrice()
    }

    override fun onPause() {
        super.onPause()
        homeViewModel.pauseProcessCheckPrice()
    }
}
