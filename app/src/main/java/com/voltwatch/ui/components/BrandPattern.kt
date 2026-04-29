package com.voltwatch.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp

@Composable
fun BrandPattern() {
    val infiniteTransition = rememberInfiniteTransition(label = "pattern")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val patternSize = 80.dp.toPx()
        val spacing = 40.dp.toPx()
        
        for (x in -2..10) {
            for (y in -2..20) {
                val posX = x * (patternSize + spacing) + (offset % (patternSize + spacing))
                val posY = y * (patternSize + spacing)
                
                withTransform({
                    rotate(45f, Offset(posX, posY))
                }) {
                    drawRect(
                        color = Color.Black.copy(alpha = 0.03f),
                        topLeft = Offset(posX, posY),
                        size = androidx.compose.ui.geometry.Size(patternSize, patternSize / 4)
                    )
                }
            }
        }
    }
}
