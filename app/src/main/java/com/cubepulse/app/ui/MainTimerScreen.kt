package com.cubepulse.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepulse.app.CubePulseUiState
import com.cubepulse.app.CubePulseViewModel
import com.cubepulse.app.R
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.AppSettings
import com.cubepulse.app.domain.GestureAction
import com.cubepulse.app.domain.GestureConfig
import com.cubepulse.app.domain.GestureType
import com.cubepulse.app.domain.TimerDuration
import com.cubepulse.app.domain.TimerStatus
import com.cubepulse.app.domain.VisualTheme
import com.cubepulse.app.ui.components.DialStatus
import com.cubepulse.app.ui.components.SectionCard
import com.cubepulse.app.ui.components.SettingIconBox
import com.cubepulse.app.ui.components.SettingToggleRow
import com.cubepulse.app.ui.components.TimerDial

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainTimerScreen(
    viewModel: CubePulseViewModel,
    ui: CubePulseUiState,
    settings: AppSettings,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit
) {
    val timer = ui.timer
    val status = timer.status
    val focusManager = LocalFocusManager.current

    SensorGestureEffects(
        enabled = !ui.showCompletion && !ui.showExitLockDialog,
        hasAccelerometer = ui.hasAccelerometer,
        hasProximitySensor = ui.hasProximitySensor,
        onGesture = viewModel::onGestureTriggered,
        onProximityChanged = viewModel::onProximityChanged
    )

    val statusText = stringResource(
        when (status) {
            TimerStatus.IDLE -> R.string.timer_status_idle
            TimerStatus.RUNNING -> R.string.timer_status_running
            TimerStatus.PAUSED -> R.string.timer_status_paused
            TimerStatus.COMPLETED -> R.string.timer_status_completed
        }
    )
    val hintText = stringResource(
        when (status) {
            TimerStatus.IDLE -> R.string.timer_ready_hint
            TimerStatus.RUNNING -> R.string.timer_focusing_hint
            TimerStatus.PAUSED -> R.string.timer_paused_hint
            TimerStatus.COMPLETED -> R.string.timer_completed_hint
        }
    )
    val badgeText = when {
        TimerDuration.isPreset(timer.durationMinutes) -> stringResource(R.string.badge_preset, timer.durationMinutes)
        timer.durationMinutes > TimerDuration.presets.last() -> stringResource(R.string.badge_double, timer.durationMinutes)
        else -> stringResource(R.string.badge_custom, timer.durationMinutes)
    }
    val primaryLabel = stringResource(
        when (status) {
            TimerStatus.IDLE -> R.string.action_start
            TimerStatus.RUNNING -> R.string.action_pause
            TimerStatus.PAUSED -> R.string.action_resume
            TimerStatus.COMPLETED -> R.string.action_start
        }
    )
    val restartDescription = stringResource(
        if (status == TimerStatus.COMPLETED) R.string.action_repeat else R.string.action_restart
    )
    val doubleDescription = stringResource(R.string.double_chip_desc)
    val canReset = status != TimerStatus.IDLE || timer.remainingMillis != timer.totalMillis || timer.exitLockEnabled
    val pocketOn = settings.pocketModeEnabled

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
            // Header: brand + settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer(scaleX = 1.22f, scaleY = 1.22f)
                )
                Spacer(Modifier.width(2.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.action_open_settings),
                        tint = if (timer.isExitLockActive) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }

            // Live Theme Switcher
            val themeSwitcherLabel = stringResource(R.string.theme_switcher_label)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .semantics { contentDescription = themeSwitcherLabel }
            ) {
                VisualTheme.entries.forEachIndexed { index, theme ->
                    val selected = settings.theme == theme
                    SegmentedButton(
                        selected = selected,
                        onClick = { viewModel.setTheme(theme) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = VisualTheme.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                            activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            activeBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                            inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        icon = {
                            Icon(
                                imageVector = if (theme == VisualTheme.SPECTRUM) Icons.Rounded.Palette else Icons.Rounded.DarkMode,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(
                                    if (theme == VisualTheme.SPECTRUM) R.string.theme_spectrum_short else R.string.theme_amber_short
                                ),
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            // Centerpiece dial
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val dialSize = (maxWidth - 24.dp).coerceIn(236.dp, 316.dp)
                TimerDial(
                    theme = settings.theme,
                    remainingMillis = timer.remainingMillis,
                    totalMillis = timer.totalMillis,
                    timeText = TimerDuration.formatClock(timer.remainingMillis),
                    badgeText = badgeText,
                    statusText = statusText,
                    status = DialStatus(
                        alertMode = settings.alertPreferences.mode,
                        pocketModeEnabled = pocketOn,
                        hasTask = ui.taskTitle.isNotBlank()
                    ),
                    onDoubleTap = { viewModel.onGestureTriggered(GestureType.DOUBLE_TAP) },
                    modifier = Modifier.size(dialSize)
                )
            }

            // Pending gesture confirmation chip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                PendingGestureChip(pendingGesture = ui.pendingGesture)
            }

            Text(
                text = hintText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 8.dp, end = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            // Primary controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = viewModel::onStartPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (status == TimerStatus.RUNNING) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text = primaryLabel, style = MaterialTheme.typography.titleMedium)
                }
                FilledTonalIconButton(
                    onClick = viewModel::onRestart,
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = restartDescription
                    )
                }
                OutlinedIconButton(
                    onClick = viewModel::onResetRequested,
                    modifier = Modifier.size(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    enabled = canReset
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = stringResource(R.string.action_reset)
                    )
                }
            }

            // Presets + x2
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimerDuration.presets.forEach { minutes ->
                    DurationChip(
                        label = stringResource(R.string.preset_chip_label, minutes),
                        selected = timer.durationMinutes == minutes,
                        onClick = { viewModel.onSelectDuration(minutes) },
                        modifier = Modifier.weight(1f)
                    )
                }
                DurationChip(
                    label = stringResource(R.string.double_chip),
                    selected = !TimerDuration.isPreset(timer.durationMinutes),
                    onClick = viewModel::onDoubleDuration,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = doubleDescription },
                    accent = true
                )
            }

            // Pocket Mode quick toggle
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (pocketOn) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = pocketOn,
                            role = Role.Switch,
                            onValueChange = viewModel::setPocketModeEnabled
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingIconBox(
                        icon = Icons.Rounded.Bedtime,
                        tint = if (pocketOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.pocket_mode),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val pocketStatus = when {
                            !pocketOn -> stringResource(R.string.pocket_mode_desc)
                            !ui.hasProximitySensor -> stringResource(R.string.pocket_sensor_missing)
                            ui.proximityNear -> stringResource(R.string.pocket_covered)
                            else -> stringResource(R.string.pocket_sensor_available)
                        }
                        Text(
                            text = pocketStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pocketOn && ui.proximityNear) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            lineHeight = 17.sp
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = pocketOn, onCheckedChange = null)
                }
            }

            // Gesture legend
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.gestures_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.gestures_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GestureType.entries.forEach { type ->
                    GestureLegendCard(
                        type = type,
                        config = settings.gestureSettings.configFor(type),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (!ui.hasAccelerometer) {
                Text(
                    text = stringResource(R.string.sensor_gestures_unavailable),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Focus session card
            SectionCard(
                modifier = Modifier.padding(top = 18.dp),
                title = stringResource(R.string.focus_section_title),
                icon = Icons.Rounded.Timer
            ) {
                OutlinedTextField(
                    value = ui.taskTitle,
                    onValueChange = viewModel::setTaskTitle,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.focus_task_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.focus_task_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.AutoMirrored.Rounded.Assignment, contentDescription = null)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        cursorColor = MaterialTheme.colorScheme.primary,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        focusedLeadingIconColor = MaterialTheme.colorScheme.primary,
                        unfocusedLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )

                Spacer(Modifier.height(8.dp))

                SettingToggleRow(
                    icon = Icons.Rounded.TaskAlt,
                    title = stringResource(R.string.focus_check_in),
                    description = stringResource(R.string.focus_check_in_desc),
                    checked = ui.checkInEnabled,
                    onCheckedChange = viewModel::setCheckInEnabled
                )

                SettingToggleRow(
                    icon = if (timer.isExitLockActive) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    title = stringResource(R.string.focus_exit_lock),
                    description = stringResource(
                        if (timer.isExitLockActive) R.string.focus_exit_lock_on else R.string.focus_exit_lock_desc
                    ),
                    checked = timer.exitLockEnabled,
                    onCheckedChange = viewModel::setExitLockEnabled
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )

                Text(
                    text = stringResource(R.string.alert_mode_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlertMode.entries.forEach { mode ->
                        AlertModeCard(
                            mode = mode,
                            selected = settings.alertPreferences.mode == mode,
                            onClick = { viewModel.setAlertMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(alertDescriptionRes(settings.alertPreferences.mode)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 17.sp
                )
                if (settings.alertPreferences.mode == AlertMode.SCREEN_FLASH) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.alert_flash_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.focus_stats,
                            settings.completedSessions,
                            settings.checkedOffSessions
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun PendingGestureChip(pendingGesture: GestureType?) {
    AnimatedVisibility(visible = pendingGesture != null) {
        if (pendingGesture != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${stringResource(gestureLabelRes(pendingGesture))} · ${stringResource(R.string.gesture_pending)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun DurationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    val containerColor = when {
        selected && accent -> MaterialTheme.colorScheme.tertiaryContainer
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = when {
        selected && accent -> MaterialTheme.colorScheme.onTertiaryContainer
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GestureLegendCard(
    type: GestureType,
    config: GestureConfig,
    modifier: Modifier = Modifier
) {
    val enabled = config.enabled
    Surface(
        modifier = modifier.height(118.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = gestureIcon(type),
                contentDescription = null,
                tint = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                },
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(gestureLabelRes(type)),
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (!enabled) {
                    stringResource(R.string.gesture_disabled)
                } else {
                    stringResource(
                        if (config.action == GestureAction.CYCLE_PRESET) {
                            R.string.gesture_action_cycle
                        } else {
                            R.string.gesture_action_double
                        }
                    )
                },
                style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium),
                color = if (enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                },
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AlertModeCard(
    mode: AlertMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.height(80.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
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
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = alertModeIcon(mode),
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(alertModeLabelRes(mode)),
                style = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 2,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun gestureLabelRes(type: GestureType): Int = when (type) {
    GestureType.FLIP -> R.string.gesture_flip
    GestureType.SHAKE -> R.string.gesture_shake
    GestureType.DOUBLE_TAP -> R.string.gesture_double_tap
}

internal fun gestureIcon(type: GestureType): ImageVector = when (type) {
    GestureType.FLIP -> Icons.Rounded.FlipCameraAndroid
    GestureType.SHAKE -> Icons.Rounded.Waves
    GestureType.DOUBLE_TAP -> Icons.Rounded.TouchApp
}

internal fun alertModeLabelRes(mode: AlertMode): Int = when (mode) {
    AlertMode.SOUND -> R.string.alert_sound
    AlertMode.VIBRATION -> R.string.alert_vibration
    AlertMode.SCREEN_FLASH -> R.string.alert_flash
}

internal fun alertDescriptionRes(mode: AlertMode): Int = when (mode) {
    AlertMode.SOUND -> R.string.alert_sound_desc
    AlertMode.VIBRATION -> R.string.alert_vibration_desc
    AlertMode.SCREEN_FLASH -> R.string.alert_flash_desc
}

internal fun alertModeIcon(mode: AlertMode): ImageVector = when (mode) {
    AlertMode.SOUND -> Icons.AutoMirrored.Rounded.VolumeUp
    AlertMode.VIBRATION -> Icons.Rounded.Vibration
    AlertMode.SCREEN_FLASH -> Icons.Rounded.FlashOn
}
