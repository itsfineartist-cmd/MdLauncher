package com.example.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.WeatherSunYellow
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AlarmClockOutlineIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val center = Offset(w * 0.5f, h * 0.55f)
        val radius = w * 0.34f

        // Clock body
        drawCircle(color = tint, radius = radius, center = center, style = stroke)

        // Hands (12 o'clock and ~2 o'clock)
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.58f),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y + radius * 0.25f),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Top alarm ears
        drawArc(
            color = tint,
            startAngle = 200f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.08f),
            size = Size(w * 0.26f, h * 0.26f),
            style = stroke,
        )
        drawArc(
            color = tint,
            startAngle = 240f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.08f),
            size = Size(w * 0.26f, h * 0.26f),
            style = stroke,
        )

        // Bottom feet
        drawLine(
            color = tint,
            start = Offset(center.x - radius * 0.55f, center.y + radius * 0.78f),
            end = Offset(center.x - radius * 0.85f, center.y + radius * 1.05f),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(center.x + radius * 0.55f, center.y + radius * 0.78f),
            end = Offset(center.x + radius * 0.85f, center.y + radius * 1.05f),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun WeatherSunCloudIcon(
    modifier: Modifier = Modifier,
    widthDp: Dp = 36.dp,
    heightDp: Dp = 30.dp,
) {
    Canvas(modifier = modifier.size(width = widthDp, height = heightDp)) {
        val w = size.width
        val h = size.height

        // Sun circle on upper left
        val sunCenter = Offset(w * 0.34f, h * 0.38f)
        val sunRadius = w * 0.16f
        drawCircle(color = WeatherSunYellow, radius = sunRadius, center = sunCenter)

        // Sun rays
        val rayInner = sunRadius * 1.30f
        val rayOuter = sunRadius * 1.72f
        val angles = listOf(-150f, -110f, -70f, -30f, 180f, 140f)
        for (deg in angles) {
            val rad = Math.toRadians(deg.toDouble())
            val sx = sunCenter.x + (cos(rad) * rayInner).toFloat()
            val sy = sunCenter.y + (sin(rad) * rayInner).toFloat()
            val ex = sunCenter.x + (cos(rad) * rayOuter).toFloat()
            val ey = sunCenter.y + (sin(rad) * rayOuter).toFloat()
            drawLine(
                color = WeatherSunYellow,
                start = Offset(sx, sy),
                end = Offset(ex, ey),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // White fluffy cloud overlapping sun bottom-right
        val cloudPath = Path().apply {
            moveTo(w * 0.28f, h * 0.86f)
            lineTo(w * 0.78f, h * 0.86f)
            cubicTo(
                w * 0.94f, h * 0.86f,
                w * 0.94f, h * 0.56f,
                w * 0.76f, h * 0.55f,
            )
            cubicTo(
                w * 0.76f, h * 0.33f,
                w * 0.48f, h * 0.29f,
                w * 0.40f, h * 0.48f,
            )
            cubicTo(
                w * 0.24f, h * 0.45f,
                w * 0.14f, h * 0.62f,
                w * 0.18f, h * 0.76f,
            )
            cubicTo(
                w * 0.20f, h * 0.83f,
                w * 0.24f, h * 0.86f,
                w * 0.28f, h * 0.86f,
            )
            close()
        }
        drawPath(path = cloudPath, color = Color.White, style = Fill)
    }
}

@Composable
fun WindArrowIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
    rotationDegrees: Float = 45f,
    sizeDp: Dp = 11.dp,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        rotate(
            degrees = rotationDegrees,
            pivot = Offset(w * 0.5f, h * 0.5f),
        ) {
            val path = Path().apply {
                moveTo(w * 0.50f, h * 0.08f)
                lineTo(w * 0.14f, h * 0.86f)
                lineTo(w * 0.50f, h * 0.68f)
                lineTo(w * 0.86f, h * 0.86f)
                close()
            }
            drawPath(
                path = path,
                color = tint,
                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
fun BellOutlineIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bell = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            cubicTo(w * 0.30f, h * 0.14f, w * 0.24f, h * 0.32f, w * 0.24f, h * 0.52f)
            lineTo(w * 0.16f, h * 0.72f)
            lineTo(w * 0.84f, h * 0.72f)
            lineTo(w * 0.76f, h * 0.52f)
            cubicTo(w * 0.76f, h * 0.32f, w * 0.70f, h * 0.14f, w * 0.50f, h * 0.14f)
            close()
        }
        drawPath(path = bell, color = tint, style = stroke)
        drawArc(
            color = tint,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.39f, h * 0.72f),
            size = Size(w * 0.22f, h * 0.16f),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.08f),
            end = Offset(w * 0.50f, h * 0.14f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun MailOutlineIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = stroke,
        )
        val flap = Path().apply {
            moveTo(w * 0.13f, h * 0.26f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.87f, h * 0.26f)
        }
        drawPath(path = flap, color = tint, style = stroke)
    }
}

@Composable
fun WhatsAppOutlineIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Speech bubble circle with tail at bottom-left
        val bubble = Path().apply {
            addArc(
                oval = Rect(w * 0.12f, h * 0.12f, w * 0.88f, h * 0.88f),
                startAngleDegrees = 148f,
                sweepAngleDegrees = 315f,
            )
            lineTo(w * 0.12f, h * 0.88f)
            close()
        }
        drawPath(path = bubble, color = tint, style = stroke)

        // Small phone receiver inside
        val receiver = Path().apply {
            moveTo(w * 0.36f, h * 0.36f)
            cubicTo(w * 0.32f, h * 0.44f, w * 0.44f, h * 0.64f, w * 0.62f, h * 0.64f)
            lineTo(w * 0.67f, h * 0.59f)
            lineTo(w * 0.58f, h * 0.53f)
            lineTo(w * 0.54f, h * 0.56f)
            cubicTo(w * 0.48f, h * 0.53f, w * 0.45f, h * 0.48f, w * 0.44f, h * 0.43f)
            lineTo(w * 0.47f, h * 0.39f)
            lineTo(w * 0.41f, h * 0.32f)
            close()
        }
        drawPath(path = receiver, color = tint, style = Fill)
    }
}

@Composable
fun BriefcaseMintIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.categoryIconTint,
    fillProgress: Float = 0f,
) {
    val fillAlpha = fillProgress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Subtle filled body when pulsing
        if (fillAlpha > 0.01f) {
            drawRoundRect(
                color = tint.copy(alpha = fillAlpha * 0.92f),
                topLeft = Offset(w * 0.10f, h * 0.28f),
                size = Size(w * 0.80f, h * 0.56f),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                style = Fill,
            )
        }
        // Main body outline
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.28f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        // Top handle
        val handle = Path().apply {
            moveTo(w * 0.36f, h * 0.28f)
            lineTo(w * 0.36f, h * 0.17f)
            lineTo(w * 0.64f, h * 0.17f)
            lineTo(w * 0.64f, h * 0.28f)
        }
        drawPath(path = handle, color = tint, style = stroke)
        // Mid strap and latch (contrast cutout when filled)
        val detailColor = if (fillAlpha > 0.35f) Color.Black.copy(alpha = fillAlpha * 0.42f) else tint
        drawLine(
            color = detailColor,
            start = Offset(w * 0.10f, h * 0.52f),
            end = Offset(w * 0.90f, h * 0.52f),
            strokeWidth = 1.8.dp.toPx(),
        )
        drawRect(
            color = detailColor,
            topLeft = Offset(w * 0.45f, h * 0.47f),
            size = Size(w * 0.10f, h * 0.10f),
        )
    }
}

@Composable
fun HomeMintIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.categoryIconTint,
    fillProgress: Float = 0f,
) {
    val fillAlpha = fillProgress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(32.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Subtle filled house silhouette when pulsing
        if (fillAlpha > 0.01f) {
            val fillHouse = Path().apply {
                moveTo(w * 0.50f, h * 0.14f)
                lineTo(w * 0.86f, h * 0.45f)
                lineTo(w * 0.79f, h * 0.45f)
                lineTo(w * 0.79f, h * 0.85f)
                lineTo(w * 0.60f, h * 0.85f)
                lineTo(w * 0.60f, h * 0.60f)
                lineTo(w * 0.40f, h * 0.60f)
                lineTo(w * 0.40f, h * 0.85f)
                lineTo(w * 0.21f, h * 0.85f)
                lineTo(w * 0.21f, h * 0.45f)
                lineTo(w * 0.14f, h * 0.45f)
                close()
            }
            drawPath(path = fillHouse, color = tint.copy(alpha = fillAlpha * 0.92f), style = Fill)
        }
        // Roof
        val roof = Path().apply {
            moveTo(w * 0.10f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.90f, h * 0.48f)
        }
        drawPath(path = roof, color = tint, style = stroke)
        // House walls + door opening
        val body = Path().apply {
            moveTo(w * 0.21f, h * 0.42f)
            lineTo(w * 0.21f, h * 0.85f)
            lineTo(w * 0.40f, h * 0.85f)
            lineTo(w * 0.40f, h * 0.60f)
            lineTo(w * 0.60f, h * 0.60f)
            lineTo(w * 0.60f, h * 0.85f)
            lineTo(w * 0.79f, h * 0.85f)
            lineTo(w * 0.79f, h * 0.42f)
        }
        drawPath(path = body, color = tint, style = stroke)
    }
}

@Composable
fun TargetMintIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.categoryIconTint,
    fillProgress: Float = 0f,
) {
    val fillAlpha = fillProgress.coerceIn(0f, 1f)
    Canvas(modifier = modifier.size(31.dp)) {
        val strokeOuter = Stroke(width = 2.4.dp.toPx())
        val strokeInner = Stroke(width = 2.2.dp.toPx())
        val center = Offset(size.width / 2f, size.height / 2f)
        if (fillAlpha > 0.01f) {
            drawCircle(
                color = tint.copy(alpha = fillAlpha * 0.34f),
                radius = size.minDimension * 0.41f,
                center = center,
                style = Fill,
            )
            drawCircle(
                color = tint.copy(alpha = fillAlpha * 0.96f),
                radius = size.minDimension * 0.18f,
                center = center,
                style = Fill,
            )
        }
        drawCircle(color = tint, radius = size.minDimension * 0.41f, center = center, style = strokeOuter)
        drawCircle(color = tint, radius = size.minDimension * 0.18f, center = center, style = strokeInner)
    }
}

@Composable
fun MediaNoteIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.accent,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Two beamed stems
        drawLine(
            color = tint,
            start = Offset(w * 0.36f, h * 0.24f),
            end = Offset(w * 0.36f, h * 0.72f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.78f, h * 0.16f),
            end = Offset(w * 0.78f, h * 0.64f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
        val beam = Path().apply {
            moveTo(w * 0.36f, h * 0.24f)
            lineTo(w * 0.78f, h * 0.16f)
        }
        drawPath(path = beam, color = tint, style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round))
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.16f, h * 0.63f),
            size = Size(w * 0.22f, h * 0.18f),
        )
        drawOval(
            color = tint,
            topLeft = Offset(w * 0.58f, h * 0.55f),
            size = Size(w * 0.22f, h * 0.18f),
        )
    }
}

@Composable
fun MediaPrevIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Left vertical bar
        drawLine(
            color = tint,
            start = Offset(w * 0.22f, h * 0.22f),
            end = Offset(w * 0.22f, h * 0.78f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Left-pointing triangle
        val tri = Path().apply {
            moveTo(w * 0.76f, h * 0.22f)
            lineTo(w * 0.36f, h * 0.50f)
            lineTo(w * 0.76f, h * 0.78f)
            close()
        }
        drawPath(path = tri, color = tint, style = stroke)
    }
}

@Composable
fun MediaPauseIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val barW = 2.2.dp.toPx()
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.30f, h * 0.22f),
            size = Size(barW, h * 0.56f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.70f - barW, h * 0.22f),
            size = Size(barW, h * 0.56f),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
        )
    }
}

@Composable
fun MediaPlayIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.30f, h * 0.22f)
            lineTo(w * 0.78f, h * 0.50f)
            lineTo(w * 0.30f, h * 0.78f)
            close()
        }
        drawPath(path = tri, color = tint, style = Fill)
    }
}

@Composable
fun MediaNextIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val tri = Path().apply {
            moveTo(w * 0.24f, h * 0.22f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.78f)
            close()
        }
        drawPath(path = tri, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.78f, h * 0.22f),
            end = Offset(w * 0.78f, h * 0.78f),
            strokeWidth = 2.0.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun DockPhoneIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.22f, h * 0.16f)
            lineTo(w * 0.36f, h * 0.16f)
            lineTo(w * 0.42f, h * 0.34f)
            lineTo(w * 0.34f, h * 0.42f)
            cubicTo(w * 0.40f, h * 0.54f, w * 0.46f, h * 0.60f, w * 0.58f, h * 0.66f)
            lineTo(w * 0.66f, h * 0.58f)
            lineTo(w * 0.84f, h * 0.64f)
            lineTo(w * 0.84f, h * 0.78f)
            cubicTo(w * 0.84f, h * 0.84f, w * 0.78f, h * 0.86f, w * 0.72f, h * 0.84f)
            cubicTo(w * 0.40f, h * 0.78f, w * 0.22f, h * 0.60f, w * 0.16f, h * 0.28f)
            cubicTo(w * 0.14f, h * 0.22f, w * 0.16f, h * 0.16f, w * 0.22f, h * 0.16f)
            close()
        }
        drawPath(path = path, color = tint, style = Fill)
    }
}

@Composable
fun DockMessagesIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bubble = Path().apply {
            moveTo(w * 0.14f, h * 0.26f)
            quadraticTo(w * 0.14f, h * 0.16f, w * 0.24f, h * 0.16f)
            lineTo(w * 0.76f, h * 0.16f)
            quadraticTo(w * 0.86f, h * 0.16f, w * 0.86f, h * 0.26f)
            lineTo(w * 0.86f, h * 0.64f)
            quadraticTo(w * 0.86f, h * 0.74f, w * 0.76f, h * 0.74f)
            lineTo(w * 0.38f, h * 0.74f)
            lineTo(w * 0.20f, h * 0.86f)
            lineTo(w * 0.22f, h * 0.74f)
            quadraticTo(w * 0.14f, h * 0.72f, w * 0.14f, h * 0.64f)
            close()
        }
        drawPath(path = bubble, color = tint, style = stroke)

        val dotR = 1.6.dp.toPx()
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.34f, h * 0.45f))
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.50f, h * 0.45f))
        drawCircle(color = tint, radius = dotR, center = Offset(w * 0.66f, h * 0.45f))
    }
}

@Composable
fun DockBrowserIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val center = Offset(w * 0.5f, h * 0.5f)
        drawCircle(color = tint, radius = w * 0.39f, center = center, style = stroke)

        // Compass needle diamond
        val needle = Path().apply {
            moveTo(w * 0.67f, h * 0.33f)
            lineTo(w * 0.55f, h * 0.55f)
            lineTo(w * 0.33f, h * 0.67f)
            lineTo(w * 0.45f, h * 0.45f)
            close()
        }
        drawPath(path = needle, color = tint, style = Stroke(width = 1.8.dp.toPx(), join = StrokeJoin.Round))
        drawCircle(color = tint, radius = 1.5.dp.toPx(), center = center)
    }
}

@Composable
fun DockCameraIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val body = Path().apply {
            moveTo(w * 0.14f, h * 0.34f)
            quadraticTo(w * 0.14f, h * 0.27f, w * 0.22f, h * 0.27f)
            lineTo(w * 0.33f, h * 0.27f)
            lineTo(w * 0.39f, h * 0.18f)
            lineTo(w * 0.61f, h * 0.18f)
            lineTo(w * 0.67f, h * 0.27f)
            lineTo(w * 0.78f, h * 0.27f)
            quadraticTo(w * 0.86f, h * 0.27f, w * 0.86f, h * 0.34f)
            lineTo(w * 0.86f, h * 0.75f)
            quadraticTo(w * 0.86f, h * 0.82f, w * 0.78f, h * 0.82f)
            lineTo(w * 0.22f, h * 0.82f)
            quadraticTo(w * 0.14f, h * 0.82f, w * 0.14f, h * 0.75f)
            close()
        }
        drawPath(path = body, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = w * 0.16f,
            center = Offset(w * 0.50f, h * 0.54f),
            style = stroke,
        )
    }
}

@Composable
fun DockSearchIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(31.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(
            color = tint,
            radius = w * 0.28f,
            center = Offset(w * 0.43f, h * 0.43f),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.64f),
            end = Offset(w * 0.85f, h * 0.85f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
