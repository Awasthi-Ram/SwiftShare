package com.swiftshare.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.swiftshare.core.ui.theme.AccentGreen
import com.swiftshare.core.ui.theme.PrimaryCyan
import com.swiftshare.core.ui.theme.SecondaryPurple
import com.swiftshare.core.ui.theme.SpeedFast
import com.swiftshare.core.ui.theme.SpeedMedium
import com.swiftshare.core.ui.theme.SpeedSlow
import com.swiftshare.core.ui.theme.SpeedUltra

/**
 * Speed Gauge showing real-time transfer throughput (0 - 150 MB/s)
 */
@Composable
fun SpeedGauge(
    speedMBps: Double,
    modifier: Modifier = Modifier,
    maxSpeedMBps: Double = 150.0
) {
    val sweepFraction by animateFloatAsState(
        targetValue = (speedMBps / maxSpeedMBps).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "SpeedGaugeSweep"
    )

    val speedColor = when {
        speedMBps >= 80.0 -> SpeedUltra
        speedMBps >= 40.0 -> SpeedFast
        speedMBps >= 15.0 -> SpeedMedium
        else -> SpeedSlow
    }

    Box(
        modifier = modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(170.dp)) {
            val strokeWidth = 14.dp.toPx()
            val arcSize = size.width - strokeWidth
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

            // Background Track Arc (240 degrees)
            drawArc(
                color = Color(0xFF1E2A42),
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = Size(arcSize, arcSize),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active Speed Arc
            if (sweepFraction > 0.01f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            SecondaryPurple,
                            PrimaryCyan,
                            AccentGreen
                        )
                    ),
                    startAngle = 150f,
                    sweepAngle = 240f * sweepFraction,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "%.1f".format(speedMBps),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = speedColor
            )
            Text(
                text = "MB/s",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (speedMBps >= 80.0) "⚡ Turbo 5GHz" else "Zero-Copy P2P",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = PrimaryCyan
            )
        }
    }
}
