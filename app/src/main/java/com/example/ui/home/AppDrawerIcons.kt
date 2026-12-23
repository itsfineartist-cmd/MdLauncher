package com.example.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.apps.InstalledAppsLoader
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DrawerGridLogoIcon(
    modifier: Modifier = Modifier,
    tint: Color = LocalLauncherTheme.current.drawerIconLime,
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val cell = w * 0.34f
        val r = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.10f), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(w * 0.56f, h * 0.10f), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(w * 0.10f, h * 0.56f), Size(cell, cell), r, style = stroke)
        drawRoundRect(tint, Offset(w * 0.56f, h * 0.56f), Size(cell, cell), r, style = stroke)
    }
}

@Composable
fun SmallWrenchIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 15.dp,
    tint: Color = LocalLauncherTheme.current.drawerIconAlt,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Diagonal wrench shaft
        drawLine(
            color = tint,
            start = Offset(w * 0.22f, h * 0.78f),
            end = Offset(w * 0.64f, h * 0.36f),
            strokeWidth = 1.8.dp.toPx(),
            cap = StrokeCap.Round,
        )
        // Open jaw top-right
        drawArc(
            color = tint,
            startAngle = 35f,
            sweepAngle = 240f,
            useCenter = false,
            topLeft = Offset(w * 0.52f, h * 0.12f),
            size = Size(w * 0.36f, h * 0.36f),
            style = stroke,
        )
    }
}

@Composable
fun AppTileIconView(
    app: DrawerAppItem,
    iconSizeDp: Dp = 28.dp,
    forceWhiteTint: Boolean = false,
    preferRealIcon: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val iconId = app.id
    val pkg = app.resolvedPackage

    if (preferRealIcon && pkg != null && iconId != AppIconId.MD_SETTINGS) {
        val context = LocalContext.current
        val cachedBmp = remember(pkg) { InstalledAppsLoader.getCachedIconBitmap(pkg)?.asImageBitmap() }
        val bitmapState = produceState<ImageBitmap?>(initialValue = cachedBmp, pkg) {
            if (value == null) {
                value = withContext(Dispatchers.IO) {
                    InstalledAppsLoader.loadAppIconBitmap(context, pkg)?.asImageBitmap()
                }
            }
        }
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .size(iconSizeDp + 6.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            return
        }
    }

    if (iconId != null) {
        DrawerAppIcon(
            iconId = iconId,
            isLime = if (forceWhiteTint) false else app.isLimeAccent,
            sizeDp = iconSizeDp,
            modifier = modifier,
        )
    } else {
        val context = LocalContext.current
        val cachedBmp = remember(pkg) {
            pkg?.let { InstalledAppsLoader.getCachedIconBitmap(it)?.asImageBitmap() }
        }
        val bitmapState = produceState<ImageBitmap?>(initialValue = cachedBmp, pkg) {
            if (value == null && pkg != null) {
                value = withContext(Dispatchers.IO) {
                    InstalledAppsLoader.loadAppIconBitmap(context, pkg)?.asImageBitmap()
                }
            }
        }
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .size(iconSizeDp + 6.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Box(
                modifier = modifier
                    .size(iconSizeDp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = app.name.firstOrNull()?.uppercase() ?: "A",
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.drawerIconLime,
                )
            }
        }
    }
}

@Composable
fun DrawerAppIcon(
    iconId: AppIconId,
    isLime: Boolean,
    sizeDp: Dp = 27.dp,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val tint = if (isLime) theme.drawerIconLime else theme.textPrimary
    when (iconId) {
        AppIconId.BROWSER -> DockBrowserIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CALCULATOR -> CalculatorAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CALENDAR -> Calendar17AppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CAMERA -> DockCameraIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CHROME -> ChromeAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CLOCK -> ClockAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.CONTACTS -> ContactsAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.DRIVE -> DriveAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.FILES -> FilesAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.GMAIL -> GmailAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.KEEP -> KeepAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.MAPS -> MapsAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.MD_SETTINGS -> SettingsGearTileIcon(tint = theme.accent, modifier = modifier.size(sizeDp))
        AppIconId.MESSAGES -> DockMessagesIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.PHONE -> DockPhoneIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.PHOTOS -> PhotosAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.PLAY_STORE -> PlayStoreAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.SEARCH -> DockSearchIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.SETTINGS -> SettingsGearTileIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.SPOTIFY -> SpotifyAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.TELEGRAM -> TelegramAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.WHATSAPP -> WhatsAppAppIcon(tint = tint, modifier = modifier.size(sizeDp))
        AppIconId.YOUTUBE -> YouTubeAppIcon(tint = tint, modifier = modifier.size(sizeDp))
    }
}

@Composable
private fun CalculatorAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.12f),
            size = Size(w * 0.72f, h * 0.76f),
            cornerRadius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx()),
            style = stroke,
        )
        drawLine(tint, Offset(w * 0.50f, h * 0.14f), Offset(w * 0.50f, h * 0.86f), 1.4.dp.toPx())
        drawLine(tint, Offset(w * 0.16f, h * 0.50f), Offset(w * 0.84f, h * 0.50f), 1.4.dp.toPx())
        // + (top-left)
        drawLine(tint, Offset(w * 0.25f, h * 0.32f), Offset(w * 0.41f, h * 0.32f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.33f, h * 0.24f), Offset(w * 0.33f, h * 0.40f), 1.5.dp.toPx(), StrokeCap.Round)
        // - (top-right)
        drawLine(tint, Offset(w * 0.59f, h * 0.32f), Offset(w * 0.75f, h * 0.32f), 1.5.dp.toPx(), StrokeCap.Round)
        // x (bottom-left)
        drawLine(tint, Offset(w * 0.27f, h * 0.62f), Offset(w * 0.39f, h * 0.74f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.39f, h * 0.62f), Offset(w * 0.27f, h * 0.74f), 1.5.dp.toPx(), StrokeCap.Round)
        // = (bottom-right)
        drawLine(tint, Offset(w * 0.59f, h * 0.64f), Offset(w * 0.75f, h * 0.64f), 1.5.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.59f, h * 0.73f), Offset(w * 0.75f, h * 0.73f), 1.5.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun Calendar17AppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.20f),
            size = Size(w * 0.72f, h * 0.68f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        drawLine(tint, Offset(w * 0.14f, h * 0.37f), Offset(w * 0.86f, h * 0.37f), 1.5.dp.toPx())
        drawLine(tint, Offset(w * 0.34f, h * 0.10f), Offset(w * 0.34f, h * 0.25f), 1.9.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.10f), Offset(w * 0.66f, h * 0.25f), 1.9.dp.toPx(), StrokeCap.Round)
        // "1"
        drawLine(tint, Offset(w * 0.37f, h * 0.50f), Offset(w * 0.37f, h * 0.74f), 1.8.dp.toPx(), StrokeCap.Round)
        drawLine(tint, Offset(w * 0.32f, h * 0.55f), Offset(w * 0.37f, h * 0.50f), 1.6.dp.toPx(), StrokeCap.Round)
        // "7"
        val seven = Path().apply {
            moveTo(w * 0.49f, h * 0.50f)
            lineTo(w * 0.67f, h * 0.50f)
            lineTo(w * 0.55f, h * 0.74f)
        }
        drawPath(seven, tint, style = stroke)
    }
}

@Composable
private fun ChromeAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val outerR = w * 0.40f
        val innerR = w * 0.16f
        // Filled outer ring look with 3 cutouts
        drawCircle(color = tint, radius = outerR, center = c)
        drawCircle(color = tileBg, radius = innerR + 1.8.dp.toPx(), center = c)
        drawCircle(color = tint, radius = innerR - 0.5.dp.toPx(), center = c)
        // 3 radial tangent spokes creating the classic Chrome segments
        val angles = listOf(-30f, 90f, 210f)
        for (deg in angles) {
            rotate(degrees = deg, pivot = c) {
                drawLine(
                    color = tileBg,
                    start = Offset(c.x, c.y - innerR - 0.8.dp.toPx()),
                    end = Offset(c.x + outerR * 0.85f, c.y - innerR - 0.8.dp.toPx()),
                    strokeWidth = 2.0.dp.toPx(),
                )
            }
        }
    }
}

@Composable
private fun ClockAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.39f
        drawCircle(color = tint, radius = r, center = c, style = stroke)
        drawLine(tint, c, Offset(c.x, c.y - r * 0.55f), 2.0.dp.toPx(), StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + r * 0.45f, c.y + r * 0.25f), 2.0.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun ContactsAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawCircle(color = tint, radius = w * 0.16f, center = Offset(w * 0.50f, h * 0.36f), style = stroke)
        val shoulders = Path().apply {
            moveTo(w * 0.20f, h * 0.82f)
            cubicTo(w * 0.22f, h * 0.60f, w * 0.78f, h * 0.60f, w * 0.80f, h * 0.82f)
        }
        drawPath(shoulders, tint, style = stroke)
        drawLine(tint, Offset(w * 0.20f, h * 0.82f), Offset(w * 0.80f, h * 0.82f), 1.8.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun DriveAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        // Classic Drive triangle formed by 3 thick ribbons
        val outer = Path().apply {
            moveTo(w * 0.38f, h * 0.16f)
            lineTo(w * 0.62f, h * 0.16f)
            lineTo(w * 0.90f, h * 0.64f)
            lineTo(w * 0.76f, h * 0.84f)
            lineTo(w * 0.24f, h * 0.84f)
            lineTo(w * 0.10f, h * 0.64f)
            close()
        }
        drawPath(outer, tint, style = Fill)
        val innerHole = Path().apply {
            moveTo(w * 0.50f, h * 0.38f)
            lineTo(w * 0.65f, h * 0.64f)
            lineTo(w * 0.35f, h * 0.64f)
            close()
        }
        drawPath(innerHole, tileBg, style = Fill)
        // Subtle segment gaps
        drawLine(tileBg, Offset(w * 0.50f, h * 0.38f), Offset(w * 0.35f, h * 0.15f), 1.5.dp.toPx())
        drawLine(tileBg, Offset(w * 0.65f, h * 0.64f), Offset(w * 0.91f, h * 0.64f), 1.5.dp.toPx())
        drawLine(tileBg, Offset(w * 0.35f, h * 0.64f), Offset(w * 0.23f, h * 0.86f), 1.5.dp.toPx())
    }
}

@Composable
private fun FilesAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val folder = Path().apply {
            moveTo(w * 0.12f, h * 0.26f)
            quadraticTo(w * 0.12f, h * 0.20f, w * 0.18f, h * 0.20f)
            lineTo(w * 0.38f, h * 0.20f)
            lineTo(w * 0.46f, h * 0.30f)
            lineTo(w * 0.82f, h * 0.30f)
            quadraticTo(w * 0.88f, h * 0.30f, w * 0.88f, h * 0.36f)
            lineTo(w * 0.88f, h * 0.74f)
            quadraticTo(w * 0.88f, h * 0.80f, w * 0.82f, h * 0.80f)
            lineTo(w * 0.18f, h * 0.80f)
            quadraticTo(w * 0.12f, h * 0.80f, w * 0.12f, h * 0.74f)
            close()
        }
        drawPath(folder, tint, style = stroke)
    }
}

@Composable
private fun GmailAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.12f, h * 0.22f),
            size = Size(w * 0.76f, h * 0.56f),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = stroke,
        )
        val mPath = Path().apply {
            moveTo(w * 0.14f, h * 0.26f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.86f, h * 0.26f)
        }
        drawPath(mPath, tint, style = stroke)
    }
}

@Composable
private fun KeepAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.14f)
            lineTo(w * 0.76f, h * 0.66f)
            lineTo(w * 0.58f, h * 0.86f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        drawPath(body, tint, style = Fill)
        // Small fold triangle at bottom-right
        val fold = Path().apply {
            moveTo(w * 0.58f, h * 0.66f)
            lineTo(w * 0.76f, h * 0.66f)
            lineTo(w * 0.58f, h * 0.86f)
            close()
        }
        drawPath(fold, tileBg, style = Fill)
    }
}

@Composable
private fun MapsAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val pin = Path().apply {
            moveTo(w * 0.50f, h * 0.88f)
            cubicTo(w * 0.24f, h * 0.62f, w * 0.20f, h * 0.44f, w * 0.20f, h * 0.36f)
            cubicTo(w * 0.20f, h * 0.18f, w * 0.34f, h * 0.12f, w * 0.50f, h * 0.12f)
            cubicTo(w * 0.66f, h * 0.12f, w * 0.80f, h * 0.18f, w * 0.80f, h * 0.36f)
            cubicTo(w * 0.80f, h * 0.44f, w * 0.76f, h * 0.62f, w * 0.50f, h * 0.88f)
            close()
        }
        drawPath(pin, tint, style = stroke)
        drawCircle(tint, radius = w * 0.11f, center = Offset(w * 0.50f, h * 0.38f), style = stroke)
    }
}

@Composable
private fun PhotosAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = Offset(cx, cy)) {
                val petal = Path().apply {
                    moveTo(cx, cy)
                    lineTo(cx, cy - h * 0.36f)
                    cubicTo(cx + w * 0.26f, cy - h * 0.36f, cx + w * 0.26f, cy, cx, cy)
                    close()
                }
                drawPath(petal, tint, style = Fill)
            }
        }
        drawCircle(tileBg, radius = 1.6.dp.toPx(), center = Offset(cx, cy))
    }
}

@Composable
private fun PlayStoreAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val tri = Path().apply {
            moveTo(w * 0.20f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.20f, h * 0.86f)
            close()
        }
        drawPath(tri, tint, style = Fill)
        // Internal crossing lines like Play Store prism
        drawLine(tileBg, Offset(w * 0.20f, h * 0.14f), Offset(w * 0.64f, h * 0.62f), 1.6.dp.toPx())
        drawLine(tileBg, Offset(w * 0.20f, h * 0.86f), Offset(w * 0.64f, h * 0.38f), 1.6.dp.toPx())
    }
}

@Composable
private fun SpotifyAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        drawCircle(color = tint, radius = w * 0.40f, center = c)
        val waveStroke = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round)
        // 3 sound wave arcs
        drawArc(
            color = tileBg,
            startAngle = 215f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.32f),
            size = Size(w * 0.52f, h * 0.24f),
            style = waveStroke,
        )
        drawArc(
            color = tileBg,
            startAngle = 215f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.28f, h * 0.46f),
            size = Size(w * 0.44f, h * 0.20f),
            style = waveStroke,
        )
        drawArc(
            color = tileBg,
            startAngle = 215f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(w * 0.32f, h * 0.59f),
            size = Size(w * 0.36f, h * 0.16f),
            style = waveStroke,
        )
    }
}

@Composable
private fun TelegramAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val plane = Path().apply {
            moveTo(w * 0.86f, h * 0.18f)
            lineTo(w * 0.12f, h * 0.48f)
            lineTo(w * 0.40f, h * 0.58f)
            lineTo(w * 0.48f, h * 0.82f)
            lineTo(w * 0.60f, h * 0.66f)
            lineTo(w * 0.76f, h * 0.80f)
            close()
        }
        drawPath(plane, tint, style = Fill)
        drawLine(tileBg, Offset(w * 0.84f, h * 0.20f), Offset(w * 0.40f, h * 0.58f), 1.5.dp.toPx())
    }
}

@Composable
private fun WhatsAppAppIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val bubble = Path().apply {
            addArc(
                oval = Rect(w * 0.12f, h * 0.12f, w * 0.88f, h * 0.88f),
                startAngleDegrees = 148f,
                sweepAngleDegrees = 315f,
            )
            lineTo(w * 0.12f, h * 0.88f)
            close()
        }
        drawPath(bubble, tint, style = stroke)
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
        drawPath(receiver, tint, style = Fill)
    }
}

@Composable
private fun YouTubeAppIcon(tint: Color, modifier: Modifier = Modifier) {
    val tileBg = LocalLauncherTheme.current.drawerAppTileBg
    Canvas(modifier = modifier.size(27.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
        )
        val play = Path().apply {
            moveTo(w * 0.42f, h * 0.37f)
            lineTo(w * 0.64f, h * 0.50f)
            lineTo(w * 0.42f, h * 0.63f)
            close()
        }
        drawPath(play, tileBg, style = Fill)
    }
}
