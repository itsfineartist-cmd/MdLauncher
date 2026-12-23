package com.example.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CompletedGray
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.TaskGreenAccent
import com.example.ui.theme.WaitingYellow
import com.example.ui.theme.WorkspaceLogoGreen
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WorkspaceLayersIcon(
    modifier: Modifier = Modifier,
    tint: Color = WorkspaceLogoGreen,
) {
    Canvas(modifier = modifier.size(28.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Top diamond
        val topDiamond = Path().apply {
            moveTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.88f, h * 0.34f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.12f, h * 0.34f)
            close()
        }
        drawPath(path = topDiamond, color = tint, style = stroke)

        // Middle layer chevron
        val midLayer = Path().apply {
            moveTo(w * 0.12f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.72f)
            lineTo(w * 0.88f, h * 0.52f)
        }
        drawPath(path = midLayer, color = tint, style = stroke)

        // Bottom layer chevron
        val botLayer = Path().apply {
            moveTo(w * 0.12f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.90f)
            lineTo(w * 0.88f, h * 0.70f)
        }
        drawPath(path = botLayer, color = tint, style = stroke)
    }
}

@Composable
fun ClipboardPendingIcon(
    modifier: Modifier = Modifier,
    tint: Color = TaskGreenAccent,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Clipboard outer body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.18f),
            size = Size(w * 0.64f, h * 0.72f),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
            style = stroke,
        )
        // Top clip tab
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.35f, h * 0.09f),
            size = Size(w * 0.30f, h * 0.14f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = stroke,
        )
        // Lines inside clipboard
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.44f),
            end = Offset(w * 0.68f, h * 0.44f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.60f),
            end = Offset(w * 0.68f, h * 0.60f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.32f, h * 0.74f),
            end = Offset(w * 0.56f, h * 0.74f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun QuickListTabIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(19.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = 1.8.dp.toPx()
        val dotR = 1.35.dp.toPx()
        val ys = listOf(h * 0.25f, h * 0.50f, h * 0.75f)
        ys.forEach { y ->
            drawCircle(
                color = tint,
                radius = dotR,
                center = Offset(w * 0.16f, y),
            )
            drawLine(
                color = tint,
                start = Offset(w * 0.34f, y),
                end = Offset(w * 0.88f, y),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun ClockWaitingIcon(
    modifier: Modifier = Modifier,
    tint: Color = WaitingYellow,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.40f
        drawCircle(color = tint, radius = radius, center = center, style = stroke)
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.55f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.48f, center.y + radius * 0.25f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun CheckCircleCompletedIcon(
    modifier: Modifier = Modifier,
    tint: Color = CompletedGray,
) {
    Canvas(modifier = modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.40f,
            center = Offset(w / 2f, h / 2f),
            style = stroke,
        )
        val check = Path().apply {
            moveTo(w * 0.33f, h * 0.51f)
            lineTo(w * 0.46f, h * 0.64f)
            lineTo(w * 0.68f, h * 0.38f)
        }
        drawPath(path = check, color = tint, style = stroke)
    }
}

@Composable
fun SmallBriefcaseIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 16.dp,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.28f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = stroke,
        )
        val handle = Path().apply {
            moveTo(w * 0.36f, h * 0.28f)
            lineTo(w * 0.36f, h * 0.17f)
            lineTo(w * 0.64f, h * 0.17f)
            lineTo(w * 0.64f, h * 0.28f)
        }
        drawPath(path = handle, color = tint, style = stroke)
        drawLine(
            color = tint,
            start = Offset(w * 0.10f, h * 0.53f),
            end = Offset(w * 0.90f, h * 0.53f),
            strokeWidth = 1.2.dp.toPx(),
        )
    }
}

@Composable
fun SmallHomeIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 16.dp,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val roof = Path().apply {
            moveTo(w * 0.10f, h * 0.48f)
            lineTo(w * 0.50f, h * 0.14f)
            lineTo(w * 0.90f, h * 0.48f)
        }
        drawPath(path = roof, color = tint, style = stroke)
        val body = Path().apply {
            moveTo(w * 0.21f, h * 0.42f)
            lineTo(w * 0.21f, h * 0.85f)
            lineTo(w * 0.41f, h * 0.85f)
            lineTo(w * 0.41f, h * 0.60f)
            lineTo(w * 0.59f, h * 0.60f)
            lineTo(w * 0.59f, h * 0.85f)
            lineTo(w * 0.79f, h * 0.85f)
            lineTo(w * 0.79f, h * 0.42f)
        }
        drawPath(path = body, color = tint, style = stroke)
    }
}

@Composable
fun CalendarTileIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(25.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.22f),
            size = Size(w * 0.72f, h * 0.64f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.42f),
            end = Offset(w * 0.86f, h * 0.42f),
            strokeWidth = 1.6.dp.toPx(),
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.34f, h * 0.12f),
            end = Offset(w * 0.34f, h * 0.28f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.66f, h * 0.12f),
            end = Offset(w * 0.66f, h * 0.28f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun GoalsTargetTileIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(25.dp)) {
        val stroke = Stroke(width = 1.8.dp.toPx())
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color = tint, radius = size.minDimension * 0.40f, center = center, style = stroke)
        drawCircle(color = tint, radius = size.minDimension * 0.22f, center = center, style = stroke)
        drawCircle(color = tint, radius = size.minDimension * 0.08f, center = center)
    }
}

@Composable
fun ReportsBarTileIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(25.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round)
        // Left short bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.50f),
            size = Size(w * 0.18f, h * 0.34f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = stroke,
        )
        // Middle tall bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.41f, h * 0.20f),
            size = Size(w * 0.18f, h * 0.64f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = stroke,
        )
        // Right medium bar
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.68f, h * 0.36f),
            size = Size(w * 0.18f, h * 0.48f),
            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
            style = stroke,
        )
    }
}

@Composable
fun SettingsGearTileIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.textPrimary,
) {
    Canvas(modifier = modifier.size(25.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val outerR = w * 0.42f
        val innerR = w * 0.30f
        val teeth = 8
        val path = Path()
        for (i in 0 until teeth) {
            val baseAngle = (i * 360.0 / teeth)
            val a1 = Math.toRadians(baseAngle - 11.0)
            val a2 = Math.toRadians(baseAngle - 6.0)
            val a3 = Math.toRadians(baseAngle + 6.0)
            val a4 = Math.toRadians(baseAngle + 11.0)

            val p1 = Offset(cx + (cos(a1) * innerR).toFloat(), cy + (sin(a1) * innerR).toFloat())
            val p2 = Offset(cx + (cos(a2) * outerR).toFloat(), cy + (sin(a2) * outerR).toFloat())
            val p3 = Offset(cx + (cos(a3) * outerR).toFloat(), cy + (sin(a3) * outerR).toFloat())
            val p4 = Offset(cx + (cos(a4) * innerR).toFloat(), cy + (sin(a4) * innerR).toFloat())

            if (i == 0) path.moveTo(p1.x, p1.y) else path.lineTo(p1.x, p1.y)
            path.lineTo(p2.x, p2.y)
            path.lineTo(p3.x, p3.y)
            path.lineTo(p4.x, p4.y)
        }
        path.close()
        drawPath(path = path, color = tint, style = stroke)
        drawCircle(color = tint, radius = w * 0.14f, center = Offset(cx, cy), style = stroke)
    }
}
