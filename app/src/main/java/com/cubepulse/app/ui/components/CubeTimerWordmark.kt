package com.cubepulse.app.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cubepulse.app.R
import com.cubepulse.app.ui.theme.CubePalette

/**
 * The CUBE TIMER brand lockup.
 *
 * `CUBE` is rendered in the on-surface colour (near-white in the dark
 * theme) and `TIMER` in the brand cyan, matching the v0.1.3 launcher
 * artwork. Both halves come from string resources, so the lockup stays
 * locale-parity safe and never needs manual concatenation.
 */
@Composable
fun CubeTimerWordmark(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 20.sp,
    cubeColor: Color = MaterialTheme.colorScheme.onSurface,
    timerColor: Color = CubePalette.BrandCyan,
    style: TextStyle = TextStyle(fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp),
) {
    Row(modifier = modifier) {
        Text(
            text = stringResource(R.string.brand_cube),
            style = style.copy(fontSize = fontSize, color = cubeColor)
        )
        Text(
            text = stringResource(R.string.brand_timer),
            style = style.copy(fontSize = fontSize, color = timerColor)
        )
    }
}
