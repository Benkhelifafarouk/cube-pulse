package com.cubepulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepulse.app.domain.RingThemeMath
import com.cubepulse.app.domain.VisualTheme
import com.cubepulse.app.ui.theme.CubePalette
import com.cubepulse.app.ui.theme.SpectrumSegmentColors
import kotlin.math.cos
import kotlin.math.sin

/** Theme-aware low-glare gradient backdrop used behind both screens. */
@Composable
fun ThemeBackground(
    theme: VisualTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = if (theme == VisualTheme.AMBER) {
        listOf(Color(0xFF0D0A06), Color(0xFF030303), Color(0xFF000000))
    } else {
        listOf(Color(0xFF091423), Color(0xFF05070B), Color(0xFF030509))
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(colors))
    ) {
        content()
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    icon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    trailing?.invoke()
                }
                Spacer(Modifier.height(14.dp))
            }
            content()
        }
    }
}

@Composable
fun SettingIconBox(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

/** Whole-row toggle: tapping anywhere on the row flips the switch. */
@Composable
fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconBox(
            icon = icon,
            tint = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Small static ring preview used in Settings theme cards. */
@Composable
fun MiniThemePreview(
    theme: VisualTheme,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f
        val ratio = 0.68f
        if (theme == VisualTheme.AMBER) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF17120C), Color(0xFF020202)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0xFF2A2015),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.035f)
            )
            for (index in 0 until 24) {
                val angle = Math.toRadians((-90.0 + index * 15.0))
                val active = index < (24 * ratio).toInt()
                val inner = radius * 0.80f
                val outer = radius * 0.91f
                drawLine(
                    color = if (active) CubePalette.Amber else CubePalette.AmberTickDim,
                    start = Offset(center.x + inner * cos(angle).toFloat(), center.y + inner * sin(angle).toFloat()),
                    end = Offset(center.x + outer * cos(angle).toFloat(), center.y + outer * sin(angle).toFloat()),
                    strokeWidth = radius * 0.035f,
                    cap = StrokeCap.Round
                )
            }
            val arcRadius = radius * 0.64f
            drawCircle(
                color = CubePalette.AmberTrack,
                radius = arcRadius,
                center = center,
                style = Stroke(width = radius * 0.16f)
            )
            drawArc(
                color = CubePalette.Amber,
                startAngle = -90f,
                sweepAngle = 360f * ratio,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = radius * 0.16f, cap = StrokeCap.Round)
            )
            drawCircle(color = Color.Black, radius = radius * 0.45f, center = center)
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF13233A), Color(0xFF05080E)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            drawCircle(
                color = Color(0xFF24364F),
                radius = radius * 0.96f,
                center = center,
                style = Stroke(width = radius * 0.035f)
            )
            val progress = RingThemeMath.spectrumProgress((ratio * 1_000f).toLong(), 1_000L)
            val ringRadius = radius * 0.72f
            val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
            val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
            val sweep = RingThemeMath.segmentSweepDegrees(progress.totalSegments, RingThemeMath.SPECTRUM_SEGMENT_GAP_DEGREES)
            for (index in 0 until progress.totalSegments) {
                val color = if (index < progress.activeSegments) {
                    SpectrumSegmentColors[index % SpectrumSegmentColors.size]
                } else {
                    CubePalette.SpectrumSegmentDim
                }
                drawArc(
                    color = color,
                    startAngle = RingThemeMath.segmentStartAngle(index, progress.totalSegments),
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = radius * 0.19f, cap = StrokeCap.Round)
                )
            }
            drawCircle(color = Color(0xFF060A10), radius = radius * 0.47f, center = center)
        }
    }
}
