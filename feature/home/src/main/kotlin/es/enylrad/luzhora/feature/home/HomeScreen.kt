package es.enylrad.luzhora.feature.home

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import es.enylrad.luzhora.core.designsystem.labelRes
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.tariff.TariffPeriod

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenSettings: () -> Unit = {},
) {
    HomeScreen(
        period = viewModel.currentPeriod.value,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
fun HomeScreen(
    period: TariffPeriod,
    onOpenSettings: () -> Unit = {},
) {
    Scaffold(
        modifier = Modifier.systemBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.home_title)) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.home_open_settings),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(all = ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(period.labelRes()),
                style = TextStyle(fontSize = TitleFontSize),
            )
            TariffAnimation(period)
            Text(
                text = stringResource(id = R.string.animated_by_s, ANIMATION_AUTHOR),
                style = TextStyle(fontSize = AttributionFontSize, fontStyle = FontStyle.Italic),
            )
        }
    }
}

@Composable
private fun TariffAnimation(period: TariffPeriod) {
    val composition by rememberLottieComposition(spec = LottieCompositionSpec.RawRes(period.lottieRes()))
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = LottieConstants.IterateForever,
    )
    LottieAnimation(
        composition = composition,
        modifier = Modifier.size(AnimationSize),
        progress = { progress },
    )
}

@RawRes
private fun TariffPeriod.lottieRes(): Int = when (this) {
    TariffPeriod.HIGH -> R.raw.lottie_high
    TariffPeriod.MEDIUM -> R.raw.lottie_medium
    TariffPeriod.LOW -> R.raw.lottie_low
}

@PreviewLightDark
@Composable
private fun HomeScreenPreview() {
    LuzhoraTheme {
        HomeScreen(TariffPeriod.LOW)
    }
}

private const val ANIMATION_AUTHOR = "Waalled Hasmi"
private val ScreenPadding = 20.dp
private val AnimationSize = 300.dp
private val TitleFontSize = 25.sp
private val AttributionFontSize = 12.sp
