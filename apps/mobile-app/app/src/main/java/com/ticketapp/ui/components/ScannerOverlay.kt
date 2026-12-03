package com.ticketapp.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ticketapp.ui.theme.BrandLight
import com.ticketapp.ui.theme.BrandPrimary

@Composable
fun ScannerOverlay(
    modifier: Modifier = Modifier,
    boxSizeDp: Float = 270f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "LaserScan")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "LaserProgress"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val boxPx = boxSizeDp.dp.toPx()
            val left = (size.width - boxPx) / 2
            val top = (size.height - boxPx) / 2
            val right = left + boxPx
            val bottom = top + boxPx
            val cornerRadiusPx = 20.dp.toPx()
            val bracketLengthPx = 32.dp.toPx()
            val strokeWidthPx = 4.dp.toPx()

            // 1. Dimmed camera background mask
            drawRect(color = Color.Black.copy(alpha = 0.65f))

            // 2. Clear transparent viewfinder cutout
            drawRoundRect(
                color = Color.Transparent,
                topLeft = Offset(left, top),
                size = Size(boxPx, boxPx),
                cornerRadius = CornerRadius(cornerRadiusPx),
                blendMode = BlendMode.Clear
            )

            // 3. Subtle viewfinder outline border
            drawRoundRect(
                color = Color.White.copy(alpha = 0.2f),
                topLeft = Offset(left, top),
                size = Size(boxPx, boxPx),
                cornerRadius = CornerRadius(cornerRadiusPx),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 4. Glowing Corner Brackets
            val cornerColor = BrandPrimary
            // Top-Left
            drawLine(cornerColor, Offset(left, top + bracketLengthPx), Offset(left, top + cornerRadiusPx), strokeWidthPx, StrokeCap.Round)
            drawArc(cornerColor, 180f, 90f, false, Offset(left, top), Size(cornerRadiusPx * 2, cornerRadiusPx * 2), style = Stroke(strokeWidthPx))
            drawLine(cornerColor, Offset(left + cornerRadiusPx, top), Offset(left + bracketLengthPx, top), strokeWidthPx, StrokeCap.Round)

            // Top-Right
            drawLine(cornerColor, Offset(right - bracketLengthPx, top), Offset(right - cornerRadiusPx, top), strokeWidthPx, StrokeCap.Round)
            drawArc(cornerColor, 270f, 90f, false, Offset(right - cornerRadiusPx * 2, top), Size(cornerRadiusPx * 2, cornerRadiusPx * 2), style = Stroke(strokeWidthPx))
            drawLine(cornerColor, Offset(right, top + cornerRadiusPx), Offset(right, top + bracketLengthPx), strokeWidthPx, StrokeCap.Round)

            // Bottom-Left
            drawLine(cornerColor, Offset(left, bottom - bracketLengthPx), Offset(left, bottom - cornerRadiusPx), strokeWidthPx, StrokeCap.Round)
            drawArc(cornerColor, 90f, 90f, false, Offset(left, bottom - cornerRadiusPx * 2), Size(cornerRadiusPx * 2, cornerRadiusPx * 2), style = Stroke(strokeWidthPx))
            drawLine(cornerColor, Offset(left + cornerRadiusPx, bottom), Offset(left + bracketLengthPx, bottom), strokeWidthPx, StrokeCap.Round)

            // Bottom-Right
            drawLine(cornerColor, Offset(right - bracketLengthPx, bottom), Offset(right - cornerRadiusPx, bottom), strokeWidthPx, StrokeCap.Round)
            drawArc(cornerColor, 0f, 90f, false, Offset(right - cornerRadiusPx * 2, bottom - cornerRadiusPx * 2), Size(cornerRadiusPx * 2, cornerRadiusPx * 2), style = Stroke(strokeWidthPx))
            drawLine(cornerColor, Offset(right, bottom - cornerRadiusPx), Offset(right, bottom - bracketLengthPx), strokeWidthPx, StrokeCap.Round)

            // 5. Animated Laser Scan Line
            val laserY = top + (boxPx * laserProgress)
            val laserBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    BrandLight.copy(alpha = 0.8f),
                    Color.White,
                    BrandLight.copy(alpha = 0.8f),
                    Color.Transparent
                ),
                startX = left + 10.dp.toPx(),
                endX = right - 10.dp.toPx()
            )
            drawLine(
                brush = laserBrush,
                start = Offset(left + 12.dp.toPx(), laserY),
                end = Offset(right - 12.dp.toPx(), laserY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // 6. Viewfinder Target Guide Text
        Text(
            text = "Căn mã QR vé vào trung tâm khung quét",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.85f),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = (boxSizeDp + 48f).dp)
        )
    }
}

