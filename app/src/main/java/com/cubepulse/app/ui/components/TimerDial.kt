package com.cubepulse.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cubepulse.app.R
import com.cubepulse.app.domain.AlertMode
import com.cubepulse.app.domain.RingProgress
import com.cubepulse.app.domain.RingThemeMath
import com.cubepulse.app.domain.VisualTheme
import com.cubepulse.app.ui.theme.CubePalette
import com.cubepulse.app.ui.theme.SpectrumSegmentColors
import kotlin.math.cos
import kotlin.math.sin

data class DialStatus(
    val alertMode: AlertMode = AlertMode.SOUND,
    val pocketModeEnabled: Boolean = false,
    val hasTask: Boolean = false
)

/**
 * The centerpiece timer dial for both visual themes.
 *
 * Spectrum Ring renders 16 multi-color segments plus an inner sweep ring.
 * Minimal Amber renders 60 amber ticks and a thick amber arc. In both cases
 * lit segments/ticks and arc length shrink monotonically with remaining time.
 */
@Composable
fun TimerDial(
    theme: VisualTheme,
    remainingMillis: Long,
    totalMillis: Long,
    timeText: String,
    badgeText: String,
    statusText: String,
    status: DialStatus,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAmber = theme == VisualTheme.AMBER
    val progress: RingProgress = remember(theme, remainingMillis, totalMillis) {
        if (isAmber) {
            RingThemeMath.amberProgress(remainingMillis, totalMillis)
        } else {
            RingThemeMath.spectrumProgress(remainingMillis, totalMillis)
        }
    }
    val dialDescription = stringResource(R.string.a11y_dial)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { currentOnDoubleTap() })
            }
            .semantics { contentDescription = dialDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            if (isAmber) {
                drawAmberDial(center, radius, progress)
            } else {
                drawSpectrumDial(center, radius, progress)
            }
        }

        // Scale the readout with the dial so 120:00 and long badges stay inside the inner disc.
        val compact = timeText.length >= 6
        val normalSizeSp = (maxWidth.value * 0.165f).coerceIn(40f, 52f)
        val timeFontSize = (if (compact) normalSizeSp * 0.77f else normalSizeSp).sp

        Column(
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isAmber) Color(0xFF15110B) else Color(0xFF111B2B),
                border = BorderStroke(
                    1.dp,
                    if (isAmber) Color(0xFF3B2B15) else Color(0xFF263852)
                )
            ) {
                Text(
                    text = badgeText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = TextStyle(
                        color = if (isAmber) CubePalette.Amber else CubePalette.SpectrumBlue,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.7.sp,
                        lineHeight = 13.sp,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = timeText,
                color = if (isAmber) CubePalette.AmberTextPrimary else CubePalette.TextPrimary,
                style = TextStyle(
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = timeFontSize,
                    lineHeight = (timeFontSize.value * 1.08f).sp,
                    letterSpacing = (-1).sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                softWrap = false,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(2.dp))

            Text(
                text = statusText,
                color = if (isAmber) CubePalette.AmberTextMuted else CubePalette.SpectrumTextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(8.dp))
            DialStatusIcons(status = status, amber = isAmber)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSpectrumDial(
    center: Offset,
    radius: Float,
    progress: RingProgress
) {
    // Ambient blue glow behind the segmented ring.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(CubePalette.SpectrumBlue.copy(alpha = 0.15f), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color(0xFF1B2A3F),
        radius = radius * 0.975f,
        center = center,
        style = Stroke(width = radius * 0.012f)
    )

    val totalSegments = progress.totalSegments
    val ringRadius = radius * 0.835f
    val stroke = radius * 0.132f
    val segmentSweep = RingThemeMath.segmentSweepDegrees(totalSegments, RingThemeMath.SPECTRUM_SEGMENT_GAP_DEGREES)
    val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
    val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

    for (index in 0 until totalSegments) {
        val color = SpectrumSegmentColors[index % SpectrumSegmentColors.size]
        val startAngle = RingThemeMath.segmentStartAngle(index, totalSegments)
        val active = index < progress.activeSegments
        if (active) {
            // Soft glow under each lit segment.
            drawArc(
                color = color.copy(alpha = 0.20f),
                startAngle = startAngle,
                sweepAngle = segmentSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke * 1.4f, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = segmentSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        } else {
            drawArc(
                color = CubePalette.SpectrumSegmentDim,
                startAngle = startAngle,
                sweepAngle = segmentSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
    }

    // Inner continuous sweep ring, aligned to twelve o'clock.
    val innerRadius = radius * 0.655f
    val innerStroke = radius * 0.018f
    drawCircle(
        color = Color(0xFF1D2B3E),
        radius = innerRadius,
        center = center,
        style = Stroke(width = innerStroke)
    )
    if (progress.remainingRatio > 0f) {
        rotate(degrees = -90f, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        CubePalette.SpectrumBlue,
                        CubePalette.SpectrumTeal,
                        CubePalette.SpectrumAmber,
                        CubePalette.SpectrumOrange,
                        CubePalette.SpectrumCoral,
                        CubePalette.SpectrumBlue
                    ),
                    center = center
                ),
                startAngle = 0f,
                sweepAngle = 360f * progress.remainingRatio,
                useCenter = false,
                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                size = Size(innerRadius * 2f, innerRadius * 2f),
                style = Stroke(width = innerStroke * 1.35f, cap = StrokeCap.Round)
            )
        }
    }

    // Inner disc for crisp text contrast.
    val discRadius = radius * 0.58f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0D1624), Color(0xFF05090F)),
            center = center,
            radius = discRadius
        ),
        radius = discRadius,
        center = center
    )
    drawCircle(
        color = Color(0xFF1C2A3D),
        radius = discRadius,
        center = center,
        style = Stroke(width = radius * 0.010f)
    )

    // Leading pulse dot at the end of the remaining arc.
    if (progress.remainingRatio > 0f) {
        val angle = Math.toRadians((-90.0 + 360.0 * progress.remainingRatio))
        val dot = Offset(
            center.x + ringRadius * cos(angle).toFloat(),
            center.y + ringRadius * sin(angle).toFloat()
        )
        drawCircle(color = Color.White.copy(alpha = 0.22f), radius = stroke * 0.46f, center = dot)
        drawCircle(color = Color.White, radius = stroke * 0.20f, center = dot)
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAmberDial(
    center: Offset,
    radius: Float,
    progress: RingProgress
) {
    // Pure black / charcoal dial with a faint warm center.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF100C08), Color(0xFF020202)),
            center = center,
            radius = radius
        ),
        radius = radius * 0.985f,
        center = center
    )
    drawCircle(
        color = Color(0xFF1E1710),
        radius = radius * 0.975f,
        center = center,
        style = Stroke(width = radius * 0.010f)
    )

    // 60 amber ticks, depleting clockwise from the top.
    val totalTicks = progress.totalTicks
    for (index in 0 until totalTicks) {
        val angle = Math.toRadians(RingThemeMath.tickAngle(index, totalTicks).toDouble())
        val active = index < progress.activeTicks
        val major = index % 5 == 0
        val inner = if (major) radius * 0.838f else radius * 0.862f
        val outer = if (major) radius * 0.910f else radius * 0.894f
        drawLine(
            color = if (active) {
                CubePalette.Amber.copy(alpha = if (major) 1f else 0.80f)
            } else {
                CubePalette.AmberTickDim
            },
            start = Offset(
                center.x + inner * cos(angle).toFloat(),
                center.y + inner * sin(angle).toFloat()
            ),
            end = Offset(
                center.x + outer * cos(angle).toFloat(),
                center.y + outer * sin(angle).toFloat()
            ),
            strokeWidth = if (major) radius * 0.018f else radius * 0.010f,
            cap = StrokeCap.Round
        )
    }

    // Main depleting amber arc.
    val arcRadius = radius * 0.745f
    val arcStroke = radius * 0.104f
    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
    drawCircle(
        color = CubePalette.AmberTrack,
        radius = arcRadius,
        center = center,
        style = Stroke(width = arcStroke, cap = StrokeCap.Round)
    )
    if (progress.remainingRatio > 0f) {
        drawArc(
            color = CubePalette.Amber.copy(alpha = 0.18f),
            startAngle = -90f,
            sweepAngle = 360f * progress.remainingRatio,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = arcStroke * 1.62f, cap = StrokeCap.Round)
        )
        drawArc(
            color = CubePalette.Amber,
            startAngle = -90f,
            sweepAngle = 360f * progress.remainingRatio,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
        )

        val angle = Math.toRadians((-90.0 + 360.0 * progress.remainingRatio))
        val dot = Offset(
            center.x + arcRadius * cos(angle).toFloat(),
            center.y + arcRadius * sin(angle).toFloat()
        )
        drawCircle(color = CubePalette.Amber.copy(alpha = 0.26f), radius = arcStroke * 0.56f, center = dot)
        drawCircle(color = CubePalette.AmberSoft, radius = arcStroke * 0.26f, center = dot)
    }

    // Inner charcoal disc and hairline ring.
    val discRadius = radius * 0.56f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF0D0A07), Color(0xFF000000)),
            center = center,
            radius = discRadius
        ),
        radius = discRadius,
        center = center
    )
    drawCircle(
        color = Color(0xFF2A2015),
        radius = discRadius,
        center = center,
        style = Stroke(width = radius * 0.010f)
    )
    drawCircle(
        color = Color(0xFF231B12),
        radius = radius * 0.622f,
        center = center,
        style = Stroke(width = radius * 0.008f)
    )
}

@Composable
private fun DialStatusIcons(status: DialStatus, amber: Boolean) {
    val tint = if (amber) CubePalette.Amber.copy(alpha = 0.85f) else CubePalette.SpectrumTextMuted
    val icons = buildList<ImageVector> {
        when (status.alertMode) {
            AlertMode.SOUND -> add(Icons.AutoMirrored.Rounded.VolumeUp)
            AlertMode.VIBRATION -> add(Icons.Rounded.Vibration)
            AlertMode.SCREEN_FLASH -> add(Icons.Rounded.FlashOn)
        }
        if (status.pocketModeEnabled) add(Icons.Rounded.Bedtime)
        if (status.hasTask) add(Icons.AutoMirrored.Rounded.Assignment)
    }
    if (icons.isEmpty()) {
        Spacer(Modifier.height(18.dp))
    } else {
        Row(
            modifier = Modifier.height(18.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icons.forEach { icon ->
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
