package es.enylrad.luzhora.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import es.enylrad.luzhora.BuildConfig
import es.enylrad.luzhora.R
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.notifications.PriceForegroundService
import es.enylrad.luzhora.core.notifications.hasNotificationPermission
import es.enylrad.luzhora.core.preferences.ThemeMode
import es.enylrad.luzhora.core.preferences.UserPreferences
import es.enylrad.luzhora.core.preferences.UserPreferencesRepository
import es.enylrad.luzhora.core.prices.PriceHistoryRepository
import es.enylrad.luzhora.core.prices.PriceRepository
import es.enylrad.luzhora.feature.history.HistoryRoute
import es.enylrad.luzhora.feature.history.HistoryViewModel
import es.enylrad.luzhora.feature.home.HomeRoute
import es.enylrad.luzhora.feature.home.HomeViewModel
import es.enylrad.luzhora.feature.settings.SettingsScreen
import kotlinx.coroutines.launch

private enum class MainTab {
    TODAY,
    HISTORY,
}

class MainActivity : AppCompatActivity() {

    private val preferencesRepository by lazy { UserPreferencesRepository(this) }
    private val priceRepository by lazy { PriceRepository(this) }
    private val historyRepository by lazy { PriceHistoryRepository(this) }

    private val homeViewModel by viewModels<HomeViewModel> {
        HomeViewModel.factory(priceRepository, preferencesRepository)
    }

    private val historyViewModel by viewModels<HistoryViewModel> {
        HistoryViewModel.factory(historyRepository, priceRepository, preferencesRepository)
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        lifecycleScope.launch {
            preferencesRepository.setNotificationsEnabled(isGranted)
            if (isGranted) {
                PriceForegroundService.start(this@MainActivity)
            } else {
                PriceForegroundService.stop(this@MainActivity)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences by preferencesRepository.preferences.collectAsState(initial = UserPreferences())
            var selectedTab by rememberSaveable { mutableStateOf(MainTab.TODAY) }
            var showSettings by rememberSaveable { mutableStateOf(false) }

            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            LuzhoraTheme(darkTheme = darkTheme) {
                AnimatedContent(
                    targetState = showSettings,
                    transitionSpec = {
                        if (targetState) {
                            (
                                slideInHorizontally(tween(SCREEN_TRANSITION_MS)) { it / SLIDE_DIVISOR } +
                                    fadeIn(tween(SCREEN_TRANSITION_MS))
                                ) togetherWith (
                                slideOutHorizontally(tween(SCREEN_TRANSITION_MS)) { -it / SLIDE_DIVISOR } +
                                    fadeOut(tween(FADE_OUT_MS))
                                )
                        } else {
                            (
                                slideInHorizontally(tween(SCREEN_TRANSITION_MS)) { -it / SLIDE_DIVISOR } +
                                    fadeIn(tween(SCREEN_TRANSITION_MS))
                                ) togetherWith (
                                slideOutHorizontally(tween(SCREEN_TRANSITION_MS)) { it / SLIDE_DIVISOR } +
                                    fadeOut(tween(FADE_OUT_MS))
                                )
                        }
                    },
                    label = "settingsNavigation",
                ) { isSettingsVisible ->
                    if (isSettingsVisible) {
                        BackHandler { showSettings = false }
                        SettingsScreen(
                            preferences = preferences,
                            appVersion = BuildConfig.VERSION_NAME,
                            onBackClick = { showSettings = false },
                            onNotificationsChanged = ::handleNotificationsToggle,
                            onTariffZoneChanged = { zone ->
                                lifecycleScope.launch {
                                    preferencesRepository.setTariffZone(zone)
                                    if (preferences.notificationsEnabled && hasNotificationPermission()) {
                                        PriceForegroundService.start(this@MainActivity)
                                    }
                                }
                            },
                            onThemeModeChanged = { mode ->
                                lifecycleScope.launch { preferencesRepository.setThemeMode(mode) }
                            },
                            onLanguageClick = ::openAppLanguageSettings,
                        )
                    } else {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .systemBarsPadding(),
                            bottomBar = {
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = selectedTab == MainTab.TODAY,
                                        onClick = { selectedTab = MainTab.TODAY },
                                        icon = { Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null) },
                                        label = { Text(text = stringResource(R.string.nav_today)) },
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == MainTab.HISTORY,
                                        onClick = { selectedTab = MainTab.HISTORY },
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.BarChart,
                                                contentDescription = null,
                                            )
                                        },
                                        label = { Text(text = stringResource(R.string.nav_history)) },
                                    )
                                }
                            },
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
                                        (
                                            slideInHorizontally(tween(TAB_TRANSITION_MS)) {
                                                direction * (it / TAB_SLIDE_DIVISOR)
                                            } + fadeIn(tween(TAB_TRANSITION_MS))
                                            ) togetherWith (
                                            slideOutHorizontally(tween(TAB_TRANSITION_MS)) {
                                                -direction * (it / TAB_SLIDE_DIVISOR)
                                            } + fadeOut(tween(FADE_OUT_MS))
                                            )
                                    },
                                    label = "mainTabTransition",
                                ) { tab ->
                                    when (tab) {
                                        MainTab.TODAY -> HomeRoute(
                                            viewModel = homeViewModel,
                                            onOpenSettings = { showSettings = true },
                                        )

                                        MainTab.HISTORY -> HistoryRoute(
                                            viewModel = historyViewModel,
                                            onOpenSettings = { showSettings = true },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        syncNotificationServiceOnLaunch()
    }

    private fun syncNotificationServiceOnLaunch() {
        lifecycleScope.launch {
            if (!preferencesRepository.isNotificationsEnabled()) return@launch
            if (hasNotificationPermission()) {
                PriceForegroundService.start(this@MainActivity)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleNotificationsToggle(enabled: Boolean) {
        if (!enabled) {
            lifecycleScope.launch {
                preferencesRepository.setNotificationsEnabled(false)
                PriceForegroundService.stop(this@MainActivity)
            }
            return
        }
        if (hasNotificationPermission()) {
            lifecycleScope.launch {
                preferencesRepository.setNotificationsEnabled(true)
                PriceForegroundService.start(this@MainActivity)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openAppLanguageSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val intent = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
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

private const val SCREEN_TRANSITION_MS = 280
private const val TAB_TRANSITION_MS = 240
private const val FADE_OUT_MS = 160
private const val SLIDE_DIVISOR = 4
private const val TAB_SLIDE_DIVISOR = 6
