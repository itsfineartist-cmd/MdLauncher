package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.home.BorderContrastOption
import com.example.ui.home.LauncherUiState
import kotlin.math.roundToInt

@Immutable
data class LauncherThemeTokens(
    val accent: Color = NeonLime,
    val accentBadge: Color = NeonLimeBadge,
    val onAccent: Color = TextOnNeon,
    val screenBgTop: Color = ScreenBgTop,
    val screenBgMid: Color = ScreenBgMid,
    val screenBgBottom: Color = ScreenBgBottom,
    val cardFill: Color = ClockCardFill,
    val cardBorder: Color = ClockCardBorder,
    val datePillFill: Color = DatePillFill,
    val weatherCardFill: Color = WeatherCardFill,
    val weatherCardBorder: Color = WeatherCardBorder,
    val dayCardFill: Color = DayCardFill,
    val dayCardBorder: Color = DayCardBorder,
    val categoryCardFill: Color = CategoryCardFill,
    val categoryCardBorder: Color = CategoryCardBorder,
    val categoryIconTint: Color = CategoryIconTint,
    val zikrCardFill: Color = ZikrCardFill,
    val zikrCardBorder: Color = ZikrCardBorder,
    val mediaCardFill: Color = MediaCardFill,
    val mediaCardBorder: Color = MediaCardBorder,
    val mediaPauseBg: Color = MediaPauseBg,
    val dockTileBg: Color = DockTileBg,
    val dockTileBorder: Color = DockTileBorder,
    val drawerSheetTop: Color = DrawerSheetTopBg,
    val drawerSheetBottom: Color = DrawerSheetBottomBg,
    val drawerSheetBorder: Color = DrawerSheetBorder,
    val drawerAppTileBg: Color = DrawerAppTileBg,
    val drawerAppTileBorder: Color = DrawerAppTileBorder,
    val drawerIconLime: Color = DrawerIconLime,
    val workspaceContainerBg: Color = TasksContainerBg,
    val workspaceContainerBorder: Color = TasksContainerBorder,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
    val borderWidth: Dp = 1.dp,
    val cardCornerRadius: Dp = 16.dp,
    val tileCornerRadius: Dp = 16.dp,
    val innerCornerRadius: Dp = 10.dp,
    val blockCornerRadius: Dp = 3.dp,
    val fontFamily: FontFamily = InterFontFamily,
    val fontScale: Float = 1f,
    val isLight: Boolean = false,
    val inactiveTrack: Color = DayInactiveBlock,
    val divider: Color = DayDivider,
    val mediaButtonBg: Color = MediaButtonBg,
    val mediaButtonBorder: Color = MediaButtonBorder,
    val categoryCountBg: Color = CategoryCountBg,
    val weatherDivider: Color = WeatherDivider,
    val surfaceElevated: Color = WorkspaceActionBg,
    val surfaceBorder: Color = WorkspaceActionBorder,
    val chipBg: Color = FilterPillBg,
    val chipBorder: Color = FilterPillBorder,
    val rowDivider: Color = TaskRowDivider,
    val drawerHandle: Color = DrawerHandlePill,
    val drawerIconAlt: Color = DrawerIconWhite,
    val pendingSurface: Color = PendingCardBg,
    val pendingBorder: Color = PendingCardBorder,
    val pendingBadgeBg: Color = PendingBadgeBg,
    val pendingBadgeBorder: Color = PendingBadgeBorder,
    val pendingText: Color = PendingBadgeText,
    val waitingSurface: Color = WaitingCardBg,
    val waitingBorder: Color = WaitingCardBorder,
    val waitingBadgeBg: Color = WaitingBadgeBg,
    val waitingBadgeBorder: Color = WaitingBadgeBorder,
    val waitingText: Color = WaitingBadgeText,
    val completedSurface: Color = CompletedCardBg,
    val completedBorder: Color = CompletedCardBorder,
    val completedBadgeBg: Color = CompletedBadgeBg,
    val completedBadgeBorder: Color = CompletedBadgeBorder,
    val completedText: Color = CompletedBadgeText,
    val expenseAccent: Color = Color(0xFFD96B70),
    val onExpenseAccent: Color = Color(0xFFFFFFFF),
    val expenseSurface: Color = Color(0xFF231618),
    val expenseBorder: Color = Color(0xFF5D3A3E),
)

val LocalLauncherTheme = compositionLocalOf { LauncherThemeTokens() }
val LocalLauncherFontFamily = compositionLocalOf { InterFontFamily }

fun resolveLauncherThemeTokens(state: LauncherUiState): LauncherThemeTokens {
    val accent = Color(state.accentColorHex)
    val onAccent = if (accent.luminance() > 0.44f) Color(0xFF0B0E09) else Color(0xFFFFFFFF)
    val tone = state.backgroundTone
    val isLight = tone.isLight
    val bgTop = Color(tone.bgTopHex)
    val bgMid = Color(tone.bgMidHex)
    val bgBottom = Color(tone.bgBottomHex)
    val baseCardFill = Color(tone.cardFillHex)
    val baseCardBorder = Color(tone.cardBorderHex)
    val textPrim = if (isLight) Color(0xFF0F172A) else Color(state.textTone.primaryHex)
    val textSec = if (isLight) Color(0xFF475569) else Color(state.textTone.secondaryHex)
    val textMut = if (isLight) Color(0xFF64748B) else textSec.copy(alpha = 0.72f)

    val effectiveBorder = when (state.borderContrast) {
        BorderContrastOption.SUBTLE -> baseCardBorder.copy(alpha = if (isLight) 0.55f else 0.42f)
        BorderContrastOption.DEFAULT -> baseCardBorder
        BorderContrastOption.CRISP -> lerp(baseCardBorder, accent, 0.34f)
    }

    val radius = state.cornerRadiusDp.coerceIn(0, 28)
    val tileRadius = radius.coerceAtMost(24)
    val innerRadius = (radius * 0.62f).roundToInt().coerceIn(0, 18)
    val blockRadius = (radius * 0.22f).coerceIn(0f, 6f)

    return LauncherThemeTokens(
        accent = accent,
        accentBadge = if (isLight) lerp(accent, Color.Black, 0.08f) else lerp(accent, Color.Black, 0.05f),
        onAccent = onAccent,
        screenBgTop = bgTop,
        screenBgMid = bgMid,
        screenBgBottom = bgBottom,
        cardFill = baseCardFill,
        cardBorder = effectiveBorder,
        datePillFill = lerp(baseCardFill, accent, if (isLight) 0.14f else 0.22f),
        weatherCardFill = lerp(baseCardFill, accent, if (isLight) 0.08f else 0.11f),
        weatherCardBorder = lerp(effectiveBorder, accent, 0.32f),
        dayCardFill = if (isLight) baseCardFill else lerp(bgTop, baseCardFill, 0.45f),
        dayCardBorder = effectiveBorder,
        categoryCardFill = if (isLight) baseCardFill else lerp(bgTop, baseCardFill, 0.55f),
        categoryCardBorder = effectiveBorder,
        categoryIconTint = if (isLight) lerp(textPrim, accent, 0.65f) else lerp(textPrim, accent, 0.42f),
        zikrCardFill = if (isLight) baseCardFill else lerp(bgTop, baseCardFill, 0.7f),
        zikrCardBorder = effectiveBorder,
        mediaCardFill = if (isLight) baseCardFill else lerp(bgTop, baseCardFill, 0.55f),
        mediaCardBorder = effectiveBorder,
        mediaPauseBg = lerp(baseCardFill, accent, if (isLight) 0.16f else 0.15f),
        dockTileBg = if (isLight) baseCardFill else lerp(baseCardFill, textPrim, 0.04f),
        dockTileBorder = if (isLight) effectiveBorder.copy(alpha = 0.75f) else lerp(effectiveBorder, baseCardFill, 0.55f),
        drawerSheetTop = Color(tone.drawerTopHex),
        drawerSheetBottom = Color(tone.drawerBottomHex),
        drawerSheetBorder = effectiveBorder.copy(alpha = 0.7f),
        drawerAppTileBg = if (isLight) Color.White else lerp(Color(tone.drawerBottomHex), textPrim, 0.04f),
        drawerAppTileBorder = effectiveBorder.copy(alpha = if (isLight) 0.65f else 0.45f),
        drawerIconLime = if (isLight) lerp(textPrim, accent, 0.65f) else lerp(textPrim, accent, 0.50f),
        workspaceContainerBg = if (isLight) baseCardFill else lerp(bgTop, baseCardFill, 0.55f),
        workspaceContainerBorder = effectiveBorder.copy(alpha = if (isLight) 0.7f else 0.55f),
        textPrimary = textPrim,
        textSecondary = textSec,
        textMuted = textMut,
        borderWidth = state.borderContrast.widthDp.dp,
        cardCornerRadius = radius.dp,
        tileCornerRadius = tileRadius.dp,
        innerCornerRadius = innerRadius.dp,
        blockCornerRadius = blockRadius.dp,
        fontFamily = fontFamilyForOption(state.fontOption),
        fontScale = state.fontScale.multiplier,
        isLight = isLight,
        inactiveTrack = if (isLight) Color(0xFFD8DEE6) else DayInactiveBlock,
        divider = if (isLight) Color(0xFFCBD5E1) else DayDivider,
        mediaButtonBg = if (isLight) Color(0xFFEEF2F6) else MediaButtonBg,
        mediaButtonBorder = if (isLight) Color(0xFFCBD5E1) else MediaButtonBorder,
        categoryCountBg = if (isLight) {
            Color(0xFFEEF2F6)
        } else {
            lerp(baseCardFill, textPrim, 0.04f)
        },
        weatherDivider = if (isLight) Color(0xFF94A3B8) else WeatherDivider,
        surfaceElevated = if (isLight) Color(0xFFFFFFFF) else WorkspaceActionBg,
        surfaceBorder = if (isLight) Color(0xFFCBD5E1) else WorkspaceActionBorder,
        chipBg = if (isLight) Color(0xFFE9EEF4) else FilterPillBg,
        chipBorder = if (isLight) Color(0xFFCBD5E1) else FilterPillBorder,
        rowDivider = if (isLight) Color(0xFFDDE3EC) else TaskRowDivider,
        drawerHandle = if (isLight) Color(0xFF94A3B8) else DrawerHandlePill,
        drawerIconAlt = if (isLight) Color(0xFF1E293B) else DrawerIconWhite,
        pendingSurface = if (isLight) Color(0xFFFDECEF) else PendingCardBg,
        pendingBorder = if (isLight) Color(0xFFF3B7C0) else PendingCardBorder,
        pendingBadgeBg = if (isLight) Color(0xFFFBD5DC) else PendingBadgeBg,
        pendingBadgeBorder = if (isLight) Color(0xFFE11D48).copy(alpha = 0.45f) else PendingBadgeBorder,
        pendingText = if (isLight) Color(0xFFBE123C) else PendingBadgeText,
        waitingSurface = if (isLight) Color(0xFFFFF4E5) else WaitingCardBg,
        waitingBorder = if (isLight) Color(0xFFF5C78E) else WaitingCardBorder,
        waitingBadgeBg = if (isLight) Color(0xFFFDE7C6) else WaitingBadgeBg,
        waitingBadgeBorder = if (isLight) Color(0xFFD97706).copy(alpha = 0.48f) else WaitingBadgeBorder,
        waitingText = if (isLight) Color(0xFFB45309) else WaitingBadgeText,
        completedSurface = if (isLight) Color(0xFFEAF9EF) else CompletedCardBg,
        completedBorder = if (isLight) Color(0xFF8AD8A5) else CompletedCardBorder,
        completedBadgeBg = if (isLight) Color(0xFFD1F4DD) else CompletedBadgeBg,
        completedBadgeBorder = if (isLight) Color(0xFF16A34A).copy(alpha = 0.48f) else CompletedBadgeBorder,
        completedText = if (isLight) Color(0xFF15803D) else CompletedBadgeText,
        expenseAccent = if (isLight) Color(0xFFB84A52) else Color(0xFFD96B70),
        onExpenseAccent = Color(0xFFFFFFFF),
        expenseSurface = if (isLight) Color(0xFFFCF0F1) else lerp(baseCardFill, Color(0xFFD96B70), 0.11f),
        expenseBorder = if (isLight) Color(0xFFE6B8BC) else lerp(effectiveBorder, Color(0xFFD96B70), 0.34f),
    )
}

@Composable
fun NoorLauncherTheme(
    state: LauncherUiState = LauncherUiState(),
    content: @Composable () -> Unit,
) {
    val tokens = resolveLauncherThemeTokens(state)
    val dynamicColorScheme = if (tokens.isLight) {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            secondary = tokens.categoryIconTint,
            onSecondary = tokens.onAccent,
            background = tokens.screenBgMid,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.dockTileBg,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.cardBorder,
        )
    } else {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            secondary = tokens.categoryIconTint,
            onSecondary = tokens.onAccent,
            background = tokens.screenBgMid,
            onBackground = tokens.textPrimary,
            surface = tokens.cardFill,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.dockTileBg,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.cardBorder,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = tokens.isLight
            controller.isAppearanceLightNavigationBars = tokens.isLight
        }
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * tokens.fontScale,
    )
    val typography = buildLauncherTypography(tokens.fontFamily)

    CompositionLocalProvider(
        LocalLauncherTheme provides tokens,
        LocalLauncherFontFamily provides tokens.fontFamily,
        LocalDensity provides scaledDensity,
    ) {
        MaterialTheme(
            colorScheme = dynamicColorScheme,
            typography = typography,
            content = content,
        )
    }
}
