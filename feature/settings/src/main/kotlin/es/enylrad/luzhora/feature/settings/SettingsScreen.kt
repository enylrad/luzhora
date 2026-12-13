package es.enylrad.luzhora.feature.settings

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import es.enylrad.luzhora.core.designsystem.theme.LuzhoraTheme
import es.enylrad.luzhora.core.preferences.TariffZone
import es.enylrad.luzhora.core.preferences.ThemeMode
import es.enylrad.luzhora.core.preferences.UserPreferences

@OptIn(ExperimentalMaterial3Api::class)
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
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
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
                    horizontalArrangement = Arrangement.spacedBy(IconTextSpacing),
                ) {
                    SettingIconBadge(icon = Icons.Rounded.NotificationsActive)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_persistent_notification),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.settings_persistent_notification_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = onNotificationsChanged,
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_tariff_zone)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SelectableListPadding),
                    verticalArrangement = Arrangement.spacedBy(SelectableItemSpacing),
                ) {
                    SelectableZoneTile(
                        title = stringResource(R.string.settings_zone_pcb),
                        selected = preferences.tariffZone == TariffZone.PCB,
                        onClick = { onTariffZoneChanged(TariffZone.PCB) },
                    )
                    SelectableZoneTile(
                        title = stringResource(R.string.settings_zone_cym),
                        selected = preferences.tariffZone == TariffZone.CYM,
                        onClick = { onTariffZoneChanged(TariffZone.CYM) },
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_appearance)) {
                val themeOptions = listOf(
                    ThemeMode.SYSTEM to R.string.settings_theme_system,
                    ThemeMode.LIGHT to R.string.settings_theme_light,
                    ThemeMode.DARK to R.string.settings_theme_dark,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ItemPadding),
                ) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { index, (mode, labelRes) ->
                            SegmentedButton(
                                selected = preferences.themeMode == mode,
                                onClick = { onThemeModeChanged(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = themeOptions.size,
                                ),
                                label = {
                                    Text(
                                        text = stringResource(labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
                if (showLanguageOption) {
                    HorizontalDivider(modifier = Modifier.padding(horizontal = ItemPadding))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onLanguageClick)
                            .padding(ItemPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(IconTextSpacing),
                    ) {
                        SettingIconBadge(icon = Icons.Rounded.Language)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.settings_language_summary),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.settings_section_about)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(ItemPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(IconTextSpacing),
                ) {
                    SettingIconBadge(icon = Icons.Rounded.Info)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(AboutSpacing),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_version, appVersion),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(R.string.settings_data_source),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = SectionTitleHorizontalPadding),
        )
        Spacer(modifier = Modifier.height(SectionTitleSpacing))
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = CardElevation),
            shape = RoundedCornerShape(CardCornerRadius),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(IconBadgeSize)
            .clip(RoundedCornerShape(IconBadgeCorner))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(IconSize),
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun SelectableZoneTile(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(SELECTION_ANIM_MS),
        label = "zoneTileBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(SELECTION_ANIM_MS),
        label = "zoneTileText",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SelectableItemCorner))
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = SelectableHorizontalPadding, vertical = SelectableVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IconTextSpacing),
    ) {
        Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            modifier = Modifier.size(IconSize),
            tint = contentColor,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = contentColor,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(IconSize),
                tint = contentColor,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    LuzhoraTheme(dynamicColor = false) {
        SettingsScreen(
            preferences = UserPreferences(),
            appVersion = "2.0.0",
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
private val IconTextSpacing = 12.dp
private val IconBadgeSize = 40.dp
private val IconBadgeCorner = 12.dp
private val IconSize = 20.dp
private val SelectableListPadding = 12.dp
private val SelectableItemSpacing = 8.dp
private val SelectableItemCorner = 12.dp
private val SelectableHorizontalPadding = 14.dp
private val SelectableVerticalPadding = 12.dp
private val AboutSpacing = 4.dp
private val CardCornerRadius = 16.dp
private val CardElevation = 2.dp
private const val SELECTION_ANIM_MS = 180
