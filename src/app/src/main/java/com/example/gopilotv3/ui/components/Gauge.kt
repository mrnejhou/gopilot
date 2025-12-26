package com.example.gopilotv3.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CircularGauge(
    value: Float,
    min: Float,
    max: Float,
    title: String,
    unit: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    // Smoothing the needle movement
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "GaugeAnimation"
    )

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)) {
            
            val diameter = size.minDimension
            val radius = diameter / 2
            val center = center
            
            // Configuration
            val startAngle = 135f
            val sweepAngle = 270f
            val strokeWidth = 15f
            
            // Draw Background Arc
            drawArc(
                color = Color.DarkGray.copy(alpha = 0.3f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Draw Active Arc (Gradient)
            val normalizedValue = ((animatedValue - min) / (max - min)).coerceIn(0f, 1f)
            val activeSweep = sweepAngle * normalizedValue
            
            drawArc(
                brush = Brush.sweepGradient(
                    0.0f to accentColor.copy(alpha = 0.5f),
                    0.5f to accentColor,
                    1.0f to Color.Red,
                    center = center
                ),
                startAngle = startAngle,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(diameter, diameter),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Draw Ticks
            val tickCount = 10 // Major ticks
            for (i in 0..tickCount) {
                val tickProgress = i.toFloat() / tickCount
                val angle = startAngle + (sweepAngle * tickProgress)
                val rad = Math.toRadians(angle.toDouble())
                
                val startDist = radius - 25f
                val endDist = radius - 5f
                
                val startX = center.x + cos(rad).toFloat() * startDist
                val startY = center.y + sin(rad).toFloat() * startDist
                val endX = center.x + cos(rad).toFloat() * endDist
                val endY = center.y + sin(rad).toFloat() * endDist
                
                drawLine(
                    color = Color.LightGray,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }

            // Draw Needle
            val needleAngle = startAngle + (sweepAngle * normalizedValue)
            rotate(degrees = needleAngle + 90f, pivot = center) {
                drawLine(
                    color = Color.Red,
                    start = center,
                    end = Offset(center.x, center.y - (radius - 30f)),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
            }
            
            // Center Pivot
            drawCircle(
                color = Color.DarkGray,
                radius = 15f,
                center = center
            )
        }

        // Text Info
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 32.dp)
        ) {
            Text(
                text = title,
                color = Color.Gray,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = String.format("%.1f", animatedValue),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = unit,
                color = Color.Gray,
                fontSize = 12.sp
            )
        }
    }
}