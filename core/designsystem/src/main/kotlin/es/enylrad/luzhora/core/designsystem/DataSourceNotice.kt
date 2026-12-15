package es.enylrad.luzhora.core.designsystem

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme

/**
 * States that the app is independent and links the public sources of its prices and tariff periods.
 *
 * Google Play requires both from any app that shows government information.
 */
@Composable
fun DataSourceNotice(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.notice_independent_app),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ExternalLink(text = stringResource(R.string.notice_price_source), url = PRICE_SOURCE_URL)
        ExternalLink(text = stringResource(R.string.notice_tariff_source), url = TARIFF_SOURCE_URL)
    }
}

@PreviewLightDark
@Composable
private fun DataSourceNoticePreview() {
    LuzhoraTheme(dynamicColor = false) {
        Surface {
            DataSourceNotice()
        }
    }
}

private const val PRICE_SOURCE_URL = "https://www.esios.ree.es/es/pvpc"

/** CNMC Circular 3/2020, which sets the peak, standard and off-peak hours. */
private const val TARIFF_SOURCE_URL = "https://www.boe.es/buscar/act.php?id=BOE-A-2020-1066"
