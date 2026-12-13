package es.enylrad.luzhora.feature.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Switch
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.preferences.TariffZone
import es.enylrad.luzhora.core.preferences.ThemeMode
import es.enylrad.luzhora.core.preferences.UserPreferences

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    appVersion: String,
    showLanguageOption: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    onBackClick: () -> Unit,
    onNotificationsChanged: (Boolean) -> Unit,
    onTariffZoneChanged: (TariffZone) -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onLanguageClick: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.systemBarsPadding(),
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back),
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
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            SettingsSection(title = stringResource(R.string.settings_section_notifications)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNotificationsChanged(!preferences.notificationsEnabled) }
                        .padding(ItemPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = TextEndPadding)) {
                        Text(
                            text = stringResource(R.string.settings_persistent_notification),
                            style = MaterialTheme.typography.subtitle1,
                        )
                        Text(
                            text = stringResource(R.string.settings_persistent_notification_summary),
                            style = MaterialTheme.typography.caption,
                        )
                    }
                    Switch(
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = onNotificationsChanged,
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_tariff_zone)) {
                ZoneOptionRow(
                    title = stringResource(R.string.settings_zone_pcb),
                    selected = preferences.tariffZone == TariffZone.PCB,
                    onClick = { onTariffZoneChanged(TariffZone.PCB) },
                )
                Divider()
                ZoneOptionRow(
                    title = stringResource(R.string.settings_zone_cym),
                    selected = preferences.tariffZone == TariffZone.CYM,
                    onClick = { onTariffZoneChanged(TariffZone.CYM) },
                )
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                ThemeOptionRow(
                    title = stringResource(R.string.settings_theme_system),
                    selected = preferences.themeMode == ThemeMode.SYSTEM,
                    onClick = { onThemeModeChanged(ThemeMode.SYSTEM) },
                )
                Divider()
                ThemeOptionRow(
                    title = stringResource(R.string.settings_theme_light),
                    selected = preferences.themeMode == ThemeMode.LIGHT,
                    onClick = { onThemeModeChanged(ThemeMode.LIGHT) },
                )
                Divider()
                ThemeOptionRow(
                    title = stringResource(R.string.settings_theme_dark),
                    selected = preferences.themeMode == ThemeMode.DARK,
                    onClick = { onThemeModeChanged(ThemeMode.DARK) },
                )
                if (showLanguageOption) {
                    Divider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onLanguageClick)
                            .padding(ItemPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.subtitle1,
                            )
                            Text(
                                text = stringResource(R.string.settings_language_summary),
                                style = MaterialTheme.typography.caption,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ItemPadding),
                    verticalArrangement = Arrangement.spacedBy(AboutSpacing),
                ) {
                    Text(
                        text = stringResource(R.string.settings_version, appVersion),
                        style = MaterialTheme.typography.subtitle1,
                    )
                    Text(
                        text = stringResource(R.string.settings_data_source),
                        style = MaterialTheme.typography.caption,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.subtitle2.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colors.primary,
            modifier = Modifier.padding(horizontal = SectionTitleHorizontalPadding),
        )
        Spacer(modifier = Modifier.height(SectionTitleSpacing))
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardElevation,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun ZoneOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OptionRow(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun ThemeOptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    OptionRow(title = title, selected = selected, onClick = onClick)
}

@Composable
private fun OptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(ItemPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(
            text = title,
            style = MaterialTheme.typography.body1,
            modifier = Modifier.padding(start = RadioTextSpacing),
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    LuzhoraTheme {
        SettingsScreen(
            preferences = UserPreferences(),
            appVersion = "1.1.0",
            showLanguageOption = true,
            onBackClick = {},
            onNotificationsChanged = {},
            onTariffZoneChanged = {},
            onThemeModeChanged = {},
            onLanguageClick = {},
        )
    }
}

private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp
private val SectionTitleHorizontalPadding = 4.dp
private val SectionTitleSpacing = 8.dp
private val ItemPadding = 16.dp
private val TextEndPadding = 12.dp
private val RadioTextSpacing = 12.dp
private val AboutSpacing = 4.dp
private val CardElevation = 2.dp
