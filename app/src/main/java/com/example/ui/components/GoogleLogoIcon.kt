package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Renders the 4-color Google "G" mark inside a crisp white circular badge
 * for "Sign in with Google" buttons.
 */
@Composable
fun GoogleLogoIcon(
    modifier: Modifier = Modifier,
    badgeSize: Dp = 24.dp,
    withWhiteBadge: Boolean = true
) {
    val content: @Composable () -> Unit = {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (withWhiteBadge) 4.dp else 0.dp)
        ) {
            val w = size.width
            val h = size.height
            val strokeWidth = w * 0.21f
            val inset = strokeWidth / 2f
            val arcSize = Size(w - strokeWidth, h - strokeWidth)
            val topLeft = Offset(inset, inset)

            // Red top arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -145f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 145f,
                sweepAngle = 72f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 40f,
                sweepAngle = 108f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )
            // Blue lower-right arc
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -4f,
                sweepAngle = 48f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
            )

            // Blue horizontal crossbar of the "G"
            val barTop = h * 0.42f
            val barBottom = h * 0.60f
            val barPath = Path().apply {
                moveTo(w * 0.50f, barTop)
                lineTo(w * 0.96f, barTop)
                lineTo(w * 0.96f, barBottom)
                lineTo(w * 0.50f, barBottom)
                close()
            }
            drawPath(barPath, color = Color(0xFF4285F4))
        }
    }

    if (withWhiteBadge) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(badgeSize)
                .clip(CircleShape)
                .background(Color.White)
        ) {
            content()
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.size(badgeSize)
        ) {
            content()
        }
    }
}
