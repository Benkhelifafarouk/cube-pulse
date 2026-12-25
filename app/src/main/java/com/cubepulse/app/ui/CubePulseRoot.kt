package com.cubepulse.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cubepulse.app.CubePulseUiState
import com.cubepulse.app.CubePulseViewModel
import com.cubepulse.app.R
import com.cubepulse.app.UiEvent
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.AppSettings
import com.cubepulse.app.domain.CheckInResult
import com.cubepulse.app.domain.ExitLockPolicy
import com.cubepulse.app.domain.FocusSessionRules
import com.cubepulse.app.domain.TimerDuration
import com.cubepulse.app.ui.components.ThemeBackground
import com.cubepulse.app.ui.theme.CubePulseTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun CubePulseRoot(
    viewModel: CubePulseViewModel,
    onRecreate: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is UiEvent.GestureChanged -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val clockText = TimerDuration.formatClock(event.newMinutes * TimerDuration.MILLIS_PER_MINUTE)
                    val result = snackbarHostState.showSnackbar(
                        message = context.getString(R.string.duration_changed_undo, clockText),
                        actionLabel = context.getString(R.string.action_undo),
                        withDismissAction = false,
                        duration = SnackbarDuration.Long
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onUndoGesture()
                    }
                }

                is UiEvent.Message -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.resId),
                        duration = SnackbarDuration.Short
                    )
                }

                UiEvent.ExitApp -> activity?.finish()
            }
        }
    }

    CubePulseTheme(theme = settings.theme) {
        ThemeBackground(theme = settings.theme) {
            if (showSettings) {
                BackHandler { showSettings = false }
                SettingsScreen(
                    viewModel = viewModel,
                    ui = ui,
                    settings = settings,
                    snackbarHostState = snackbarHostState,
                    onBack = { showSettings = false },
                    onRecreate = onRecreate
                )
            } else {
                BackHandler(enabled = ui.timer.isExitLockActive) {
                    viewModel.requestExitLockDialog()
                }
                MainTimerScreen(
                    viewModel = viewModel,
                    ui = ui,
                    settings = settings,
                    snackbarHostState = snackbarHostState,
                    onOpenSettings = {
                        if (ui.timer.isExitLockActive) {
                            viewModel.requestExitLockDialog()
                        } else {
                            showSettings = true
                        }
                    }
                )
            }

            // Eye-comfort layers sit above the screens but never consume touches.
            if (settings.warmTintEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFFB74D).copy(alpha = 0.075f))
                )
            }
            if (settings.dimLevel > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(
                                alpha = settings.dimLevel.coerceIn(0f, AppSettings.MAX_DIM_LEVEL)
                            )
                        )
                )
            }

            // Screen-Flash completion alert: an in-app overlay only, never the camera LED.
            AnimatedVisibility(
                visible = ui.flashActive,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(420))
            ) {
                ScreenFlashOverlay(
                    pulse = ui.flashPulse,
                    onDismiss = viewModel::dismissFlash
                )
            }

            if (ui.showCompletion) {
                CompletionDialog(
                    ui = ui,
                    alertMode = settings.alertPreferences.mode,
                    onCheckIn = viewModel::onCheckIn,
                    onRepeat = viewModel::repeatFromCompletion,
                    onDone = viewModel::dismissCompletion,
                    onDismiss = viewModel::dismissCompletion
                )
            }

            if (ui.showExitLockDialog && ui.timer.isExitLockActive) {
                ExitLockDialog(
                    onCancel = viewModel::dismissExitLockDialog,
                    onExitConfirmed = viewModel::confirmExit
                )
            }
        }
    }
}

/**
 * Smooth screen-edge/background pulse for the Screen-Flash alert mode.
 * When [pulse] is false (photosensitivity / eye-comfort option) it renders a
 * calm static edge glow instead of animating.
 */
@Composable
private fun ScreenFlashOverlay(
    pulse: Boolean,
    onDismiss: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "screenFlash")
    val animatedStrength by transition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "screenFlashStrength"
    )
    val strength = if (pulse) animatedStrength else 0.34f
    val dismissLabel = stringResource(R.string.screen_flash_dismiss)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFB020).copy(alpha = strength * 0.10f))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onDismiss
            )
            .semantics { contentDescription = dismissLabel }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val warm = Color(0xFFFFC766)
            val mid = Color(0xFFFF9F1C)
            val verticalEdge = h * 0.22f
            val sideEdge = w * 0.18f

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(mid.copy(alpha = strength), Color.Transparent),
                    startY = 0f,
                    endY = verticalEdge
                ),
                topLeft = Offset.Zero,
                size = Size(w, verticalEdge)
            )
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, mid.copy(alpha = strength)),
                    startY = h - verticalEdge,
                    endY = h
                ),
                topLeft = Offset(0f, h - verticalEdge),
                size = Size(w, verticalEdge)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(warm.copy(alpha = strength * 0.82f), Color.Transparent),
                    startX = 0f,
                    endX = sideEdge
                ),
                topLeft = Offset.Zero,
                size = Size(sideEdge, h)
            )
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, warm.copy(alpha = strength * 0.82f)),
                    startX = w - sideEdge,
                    endX = w
                ),
                topLeft = Offset(w - sideEdge, 0f),
                size = Size(sideEdge, h)
            )
            drawRoundRect(
                color = warm.copy(alpha = strength * 0.55f),
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
                cornerRadius = CornerRadius(26.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp),
            shape = RoundedCornerShape(50),
            color = Color(0xCC120D06),
            border = BorderStroke(1.dp, Color(0xFFFFC766).copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.TouchApp,
                    contentDescription = null,
                    tint = Color(0xFFFFD28A),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = dismissLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFFFE3B3)
                )
            }
        }
    }
}

@Composable
private fun CompletionDialog(
    ui: CubePulseUiState,
    alertMode: AlertMode,
    onCheckIn: (CheckInResult) -> Unit,
    onRepeat: () -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit
) {
    val taskTitle = FocusSessionRules.displayTaskTitle(ui.taskTitle)
    val askCheckIn = FocusSessionRules.shouldAskCheckIn(ui.checkInEnabled, ui.taskTitle)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (taskTitle != null) {
                        stringResource(R.string.completion_title_task, taskTitle)
                    } else {
                        stringResource(R.string.completion_title)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        R.string.alert_mode_selected_desc,
                        stringResource(alertModeLabelRes(alertMode))
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(18.dp))

                if (askCheckIn) {
                    Text(
                        text = stringResource(R.string.completion_checkin_question),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    if (ui.checkInResult == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onCheckIn(CheckInResult.DONE) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.completion_checkin_yes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { onCheckIn(CheckInResult.NOT_YET) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.completion_checkin_no),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        val resultText = stringResource(
                            if (ui.checkInResult == CheckInResult.DONE) {
                                R.string.completion_checkin_yes_label
                            } else {
                                R.string.completion_checkin_no_label
                            }
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = resultText,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.completion_breakdown),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onRepeat,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.completion_repeat))
                }
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(stringResource(R.string.action_done))
                }
            }
        }
    }
}

@Composable
private fun ExitLockDialog(
    onCancel: () -> Unit,
    onExitConfirmed: () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.exit_lock_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.exit_lock_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(16.dp))
                HoldToExitButton(onExitConfirmed = onExitConfirmed)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.exit_lock_kiosk_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HoldToExitButton(onExitConfirmed: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    var holding by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val holdHint = stringResource(R.string.exit_lock_hold_hint)
    val holdingLabel = stringResource(R.string.exit_lock_holding)

    LaunchedEffect(holding) {
        if (holding) {
            val startedAt = SystemClock.elapsedRealtime()
            while (true) {
                val elapsed = SystemClock.elapsedRealtime() - startedAt
                progress = ExitLockPolicy.holdProgress(elapsed)
                if (ExitLockPolicy.isHoldComplete(elapsed)) {
                    holding = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onExitConfirmed()
                    break
                }
                delay(16L)
            }
        } else if (progress < 1f) {
            progress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            holding = false
                        }
                    }
                )
            }
            .semantics { contentDescription = holdHint },
        contentAlignment = Alignment.Center
    ) {
        val fillFraction = progress.coerceIn(0f, 1f)
        if (fillFraction > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth(fillFraction)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.38f))
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (holding) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (holding) holdingLabel else holdHint,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
