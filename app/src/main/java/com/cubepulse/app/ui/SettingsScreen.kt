package com.cubepulse.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepulse.app.CubePulseUiState
import com.cubepulse.app.CubePulseViewModel
import com.cubepulse.app.R
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.AppLanguage
import com.cubepulse.app.domain.AppSettings
import com.cubepulse.app.domain.GestureAction
import com.cubepulse.app.domain.GestureConfig
import com.cubepulse.app.domain.GestureType
import com.cubepulse.app.domain.ScreenAlertColor
import com.cubepulse.app.domain.ScreenAlertPattern
import com.cubepulse.app.domain.VisualTheme
import com.cubepulse.app.ui.components.CubeTimerWordmark
import com.cubepulse.app.ui.components.MiniThemePreview
import com.cubepulse.app.ui.components.SectionCard
import com.cubepulse.app.ui.components.SettingIconBox
import com.cubepulse.app.ui.components.SettingToggleRow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: CubePulseViewModel,
    ui: CubePulseUiState,
    settings: AppSettings,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onRecreate: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    actionColor = MaterialTheme.colorScheme.primary
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            AppearanceSection(viewModel = viewModel, settings = settings)

            Spacer(Modifier.height(14.dp))
            LanguageSection(
                selectedLanguage = ui.language,
                onLanguageSelected = { language ->
                    if (language != ui.language) {
                        viewModel.setLanguage(language)
                        onRecreate()
                    }
                }
            )

            Spacer(Modifier.height(14.dp))
            GesturesSection(viewModel = viewModel, settings = settings, ui = ui)

            Spacer(Modifier.height(14.dp))
            AlertsSection(viewModel = viewModel, settings = settings)

            Spacer(Modifier.height(14.dp))
            StatsSection(
                settings = settings,
                onResetStats = {
                    viewModel.resetStats()
                    scope.launch {
                        snackbarHostState.showSnackbar(context.getString(R.string.settings_stats_reset_done))
                    }
                }
            )

            Spacer(Modifier.height(14.dp))
            SectionCard(
                title = stringResource(R.string.settings_exit_lock_note),
                icon = Icons.Rounded.Lock
            ) {
                Text(
                    text = stringResource(R.string.exit_lock_kiosk_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp
                )
            }

            Spacer(Modifier.height(14.dp))
            AboutSection()

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun AppearanceSection(
    viewModel: CubePulseViewModel,
    settings: AppSettings
) {
    var dimDraft by remember(settings.dimLevel) { mutableFloatStateOf(settings.dimLevel) }
    SectionCard(
        title = stringResource(R.string.settings_appearance),
        icon = Icons.Rounded.Palette
    ) {
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        VisualTheme.entries.forEach { theme ->
            ThemeOptionCard(
                theme = theme,
                selected = settings.theme == theme,
                onClick = { viewModel.setTheme(theme) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_eye_comfort),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        SettingToggleRow(
            icon = Icons.Rounded.LightMode,
            title = stringResource(R.string.settings_warm_tint),
            description = stringResource(R.string.settings_warm_tint_desc),
            checked = settings.warmTintEnabled,
            onCheckedChange = viewModel::setWarmTint
        )

        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIconBox(
                icon = Icons.Rounded.Contrast,
                tint = if (dimDraft > 0f) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.settings_dim),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.settings_dim_value, (dimDraft * 100f).roundToInt()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(R.string.settings_dim_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }
        Slider(
            value = dimDraft,
            onValueChange = { dimDraft = it },
            onValueChangeFinished = { viewModel.setDimLevel(dimDraft) },
            valueRange = 0f..AppSettings.MAX_DIM_LEVEL,
            colors = appSliderColors(),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun ThemeOptionCard(
    theme: VisualTheme,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniThemePreview(theme = theme, modifier = Modifier.size(58.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        if (theme == VisualTheme.SPECTRUM) R.string.theme_spectrum else R.string.theme_amber
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        if (theme == VisualTheme.SPECTRUM) {
                            R.string.settings_theme_spectrum_desc
                        } else {
                            R.string.settings_theme_amber_desc
                        }
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun LanguageSection(
    selectedLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit
) {
    SectionCard(
        title = stringResource(R.string.settings_language),
        icon = Icons.Rounded.Translate
    ) {
        Text(
            text = stringResource(R.string.settings_language_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(12.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppLanguage.entries.forEachIndexed { index, language ->
                val selected = selectedLanguage == language
                SegmentedButton(
                    selected = selected,
                    onClick = { onLanguageSelected(language) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = AppLanguage.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    label = {
                        Text(
                            text = stringResource(languageLabelRes(language)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun GesturesSection(
    viewModel: CubePulseViewModel,
    settings: AppSettings,
    ui: CubePulseUiState
) {
    var debounceDraft by remember(settings.gestureSettings.debounceMs) {
        mutableFloatStateOf(settings.gestureSettings.debounceMs.toFloat())
    }
    SectionCard(
        title = stringResource(R.string.settings_gestures),
        icon = Icons.Rounded.TouchApp
    ) {
        GestureType.entries.forEachIndexed { index, type ->
            val config = settings.gestureSettings.configFor(type)
            GestureSettingBlock(
                type = type,
                config = config,
                onEnabledChange = { enabled ->
                    viewModel.setGestureConfig(type, config.copy(enabled = enabled))
                },
                onActionChange = { action ->
                    viewModel.setGestureConfig(type, config.copy(action = action))
                }
            )
            if (index < GestureType.entries.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        SettingToggleRow(
            icon = Icons.Rounded.Bedtime,
            title = stringResource(R.string.pocket_mode),
            description = stringResource(R.string.pocket_mode_desc),
            checked = settings.pocketModeEnabled,
            onCheckedChange = viewModel::setPocketModeEnabled
        )
        SettingToggleRow(
            icon = Icons.Rounded.Autorenew,
            title = stringResource(R.string.pocket_mode_auto),
            description = stringResource(R.string.pocket_mode_auto_desc),
            checked = settings.pocketAutoEnableOnStart,
            onCheckedChange = viewModel::setPocketAutoEnable
        )
        Row(
            modifier = Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = if (ui.hasProximitySensor) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(
                    if (ui.hasProximitySensor) R.string.pocket_sensor_available else R.string.pocket_sensor_missing
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (ui.hasProximitySensor) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
                lineHeight = 17.sp
            )
        }
        if (!ui.hasAccelerometer) {
            Text(
                text = stringResource(R.string.sensor_gestures_unavailable),
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 12.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.settings_debounce),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = stringResource(R.string.settings_debounce_value, debounceDraft.roundToInt()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.settings_debounce_desc, debounceDraft.roundToInt()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )
        Slider(
            value = debounceDraft,
            onValueChange = { debounceDraft = it },
            onValueChangeFinished = { viewModel.setDebounceMs(debounceDraft.roundToInt()) },
            valueRange = 400f..600f,
            steps = 3,
            colors = appSliderColors(),
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun GestureSettingBlock(
    type: GestureType,
    config: GestureConfig,
    onEnabledChange: (Boolean) -> Unit,
    onActionChange: (GestureAction) -> Unit
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingIconBox(
                icon = gestureIcon(type),
                tint = if (config.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(gestureLabelRes(type)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(gestureDescriptionRes(type)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = config.enabled, onCheckedChange = onEnabledChange)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GestureActionChip(
                label = stringResource(R.string.gesture_action_cycle),
                selected = config.action == GestureAction.CYCLE_PRESET,
                enabled = config.enabled,
                onClick = { onActionChange(GestureAction.CYCLE_PRESET) },
                modifier = Modifier.weight(1f)
            )
            GestureActionChip(
                label = stringResource(R.string.gesture_action_double),
                selected = config.action == GestureAction.DOUBLE_DURATION,
                enabled = config.enabled,
                onClick = { onActionChange(GestureAction.DOUBLE_DURATION) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GestureActionChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val alpha = if (enabled) 1f else 0.45f
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            }
        )
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = (if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }).copy(alpha = alpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AlertsSection(
    viewModel: CubePulseViewModel,
    settings: AppSettings
) {
    SectionCard(
        title = stringResource(R.string.settings_alerts),
        icon = Icons.Rounded.NotificationsActive
    ) {
        AlertMode.entries.forEach { mode ->
            AlertOptionRow(
                mode = mode,
                selected = settings.alertPreferences.mode == mode,
                onClick = { viewModel.setAlertMode(mode) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_photosensitivity_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SettingToggleRow(
            icon = Icons.Rounded.FlashOff,
            title = stringResource(R.string.settings_photosensitivity),
            description = stringResource(R.string.settings_photosensitivity_desc),
            checked = !settings.alertPreferences.pulseFlashAllowed,
            onCheckedChange = { reduceFlashing ->
                viewModel.setPulseFlashAllowed(!reduceFlashing)
            }
        )
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.settings_screen_alert_color),
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        ScreenAlertColor.entries.forEach { color ->
            Surface(
                selected = settings.alertPreferences.screenAlertColor == color,
                onClick = { viewModel.setScreenAlertColor(color) },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(when (color) {
                        ScreenAlertColor.AMBER -> R.string.screen_alert_color_amber
                        ScreenAlertColor.WARM_WHITE -> R.string.screen_alert_color_white
                        ScreenAlertColor.RED_BLUE -> R.string.screen_alert_color_red_blue
                    }), modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                    RadioButton(selected = settings.alertPreferences.screenAlertColor == color, onClick = null)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SettingToggleRow(
            icon = Icons.Rounded.LightMode,
            title = stringResource(R.string.settings_screen_alert_boost),
            description = stringResource(R.string.settings_screen_alert_boost_desc),
            checked = settings.alertPreferences.brightnessBoostEnabled,
            onCheckedChange = viewModel::setScreenAlertBrightnessBoost
        )
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.settings_screen_alert_timeout),
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScreenAlertPattern.timeoutOptions.forEach { seconds ->
                FilterChip(
                    selected = settings.alertPreferences.screenAlertTimeoutSeconds == seconds,
                    onClick = { viewModel.setScreenAlertTimeout(seconds) },
                    label = { Text(if (seconds == 0) stringResource(R.string.screen_alert_until_stopped)
                        else stringResource(R.string.screen_alert_timeout_value, seconds)) }
                )
            }
        }
        Text(
            text = stringResource(R.string.alert_flash_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = viewModel::previewScreenAlert, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.screen_alert_test), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun AlertOptionRow(
    mode: AlertMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
            }
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingIconBox(
                icon = alertModeIcon(mode),
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(alertModeLabelRes(mode)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(alertDescriptionRes(mode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
            }
            Spacer(Modifier.width(8.dp))
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun StatsSection(
    settings: AppSettings,
    onResetStats: () -> Unit
) {
    SectionCard(
        title = stringResource(R.string.settings_stats_section),
        icon = Icons.Rounded.TaskAlt
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatTile(
                value = settings.completedSessions.toString(),
                label = stringResource(R.string.stats_finished),
                modifier = Modifier.weight(1f)
            )
            StatTile(
                value = settings.checkedOffSessions.toString(),
                label = stringResource(R.string.stats_checked_off),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = onResetStats,
            enabled = settings.completedSessions > 0 || settings.checkedOffSessions > 0,
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.settings_reset_stats))
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun AboutSection() {
    SectionCard(
        title = stringResource(R.string.settings_about),
        icon = Icons.Rounded.Info
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = stringResource(R.string.brand_full),
                modifier = Modifier
                    .size(58.dp)
                    .graphicsLayer(scaleX = 1.22f, scaleY = 1.22f)
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                CubeTimerWordmark(fontSize = 18.sp)
                Text(
                    text = stringResource(
                        R.string.settings_about_version,
                        stringResource(R.string.version_label)
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.settings_about_license),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.settings_about_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_about_icon),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun appSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    activeTickColor = MaterialTheme.colorScheme.onPrimary,
    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
    inactiveTickColor = MaterialTheme.colorScheme.outline
)

private fun gestureDescriptionRes(type: GestureType): Int = when (type) {
    GestureType.FLIP -> R.string.gesture_flip_desc
    GestureType.SHAKE -> R.string.gesture_shake_desc
    GestureType.DOUBLE_TAP -> R.string.gesture_double_tap_desc
}

private fun languageLabelRes(language: AppLanguage): Int = when (language) {
    AppLanguage.ENGLISH -> R.string.language_english
    AppLanguage.GERMAN -> R.string.language_german
    AppLanguage.ARABIC -> R.string.language_arabic
}
