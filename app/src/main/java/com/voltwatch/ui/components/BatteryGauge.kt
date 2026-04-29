package com.voltwatch.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltwatch.ui.theme.*

/**
 * Custom animated circular battery gauge with gradient coloring.
 *
 * Visual behavior:
 * - Green gradient when level >= 60%
 * - Yellow/amber gradient when 20% <= level < 60%
 * - Red gradient when level < 20%
 *
 * Features smooth animation when the battery level changes.
 */
@Composable
fun BatteryGauge(
    percentage: Int,
    isCharging: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 220.dp,
    strokeWidth: Dp = 16.dp,
    precisePercentage: Float? = null
) {
    val displayPercentage = precisePercentage ?: percentage.toFloat()
    
    val animatedPercentage by animateFloatAsState(
        targetValue = displayPercentage,
        animationSpec = if (precisePercentage != null) 
            tween(durationMillis = 200) 
        else 
            tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "gauge_animation"
    )

    val sweepAngle = (animatedPercentage / 100f) * 270f

    val (startColor, endColor) = when {
        percentage >= 60 -> VoltPrimary to VoltGreen
        percentage >= 20 -> VoltYellow to VoltPrimary
        else -> VoltRed to VoltYellow
    }

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val canvasSize = this.size.minDimension
            val stroke = strokeWidth.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(canvasSize - stroke, canvasSize - stroke)

            // Background track
            drawArc(
                color = VoltBackground,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Gradient foreground arc
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(startColor, endColor),
                    start = Offset(0f, 0f),
                    end = Offset(canvasSize, canvasSize)
                ),
                startAngle = 135f,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        // Center text
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val textValue = if (precisePercentage != null) {
                "%.2f%%".format(animatedPercentage)
            } else {
                "${animatedPercentage.toInt()}%"
            }
            
            Text(
                text = textValue,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = if (precisePercentage != null) 36.sp else 42.sp
                ),
                color = VoltOnSurface
            )
            Text(
                text = if (isCharging) "Charging" else "On Battery",
                style = MaterialTheme.typography.labelMedium,
                color = if (isCharging) VoltAccent else VoltOnSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
