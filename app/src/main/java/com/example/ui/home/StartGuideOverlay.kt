package com.example.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme

@Composable
fun StartGuideOverlay(
    onFinish: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var currentStep by remember { mutableIntStateOf(0) } // 0, 1, 2
    val totalSteps = 3

    BackHandler {
        if (currentStep > 0) {
            currentStep -= 1
        } else {
            onFinish()
        }
    }

    val backdropBrush = remember(theme.screenBgTop, theme.screenBgBottom) {
        Brush.verticalGradient(
            colors = listOf(
                theme.screenBgTop.copy(alpha = 0.96f),
                theme.screenBgBottom.copy(alpha = 0.98f),
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backdropBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag("start_guide_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        val cardShape = RoundedCornerShape(theme.cardCornerRadius)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(cardShape)
                .background(theme.workspaceContainerBg)
                .border(theme.borderWidth, theme.workspaceContainerBorder, cardShape)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar: Step dots + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(totalSteps) { index ->
                        val active = index == currentStep
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 8.dp,
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            label = "guide_step_dot",
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(pillWidth)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        active -> theme.accent
                                        index < currentStep -> theme.accent.copy(alpha = 0.45f)
                                        else -> theme.dockTileBg
                                    },
                                ),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${currentStep + 1} / $totalSteps",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textMuted,
                    )
                }

                if (currentStep < totalSteps - 1) {
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("start_guide_skip_button"),
                    ) {
                        Text(
                            text = "Skip",
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textSecondary,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }

            // Animated step body
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
                        if (forward) w / 4 else -w / 4
                    } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w ->
                            if (forward) -w / 4 else w / 4
                        } + fadeOut(tween(160)))
                },
                label = "start_guide_step",
                modifier = Modifier.fillMaxWidth(),
            ) { step ->
                when (step) {
                    0 -> StartGuideWelcomeStep()
                    1 -> StartGuideHomeStep()
                    else -> StartGuideWorkspaceStep()
                }
            }

            // Footer: Back | Next / Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (currentStep > 0) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(theme.innerCornerRadius))
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder, RoundedCornerShape(theme.innerCornerRadius))
                            .clickable { currentStep -= 1 }
                            .testTag("start_guide_back_button")
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Back",
                            fontFamily = fontFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary,
                        )
                    }
                }

                Button(
                    onClick = {
                        if (currentStep < totalSteps - 1) {
                            currentStep += 1
                        } else {
                            onFinish()
                        }
                    },
                    shape = RoundedCornerShape(theme.innerCornerRadius),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = theme.onAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .border(1.5.dp, Color.Black.copy(alpha = 0.45f), RoundedCornerShape(theme.innerCornerRadius))
                        .testTag(if (currentStep < totalSteps - 1) "start_guide_next_button" else "start_guide_done_button"),
                ) {
                    Text(
                        text = if (currentStep < totalSteps - 1) "Next" else "Done",
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (currentStep == totalSteps - 1) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StartGuideWelcomeStep() {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(theme.accent.copy(alpha = 0.16f))
                .border(1.5.dp, theme.accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            WorkspaceLayersIcon(
                tint = theme.accent,
                modifier = Modifier.size(30.dp),
            )
        }

        Text(
            text = "MD Productivity\nLauncher",
            fontFamily = fontFamily,
            fontSize = 24.sp,
            lineHeight = 29.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
            textAlign = TextAlign.Center,
        )

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(theme.accent.copy(alpha = 0.14f))
                .border(1.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = "Made by mdzain",
                fontFamily = fontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = theme.accent,
            )
        }

        Text(
            text = "Built for people who want to stay focused, calm, and productive every single day.",
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = theme.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )

        Text(
            text = "Quick 3-step guide \u2022 takes 10 seconds",
            fontFamily = fontFamily,
            fontSize = 11.sp,
            color = theme.textMuted,
        )
    }
}

@Composable
private fun StartGuideHomeStep() {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Home Screen & Settings",
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Text(
            text = "Everything important is one swipe away.",
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            color = theme.textSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        GuideTipCard(
            badge = "1",
            title = "Swipe to Navigate",
            detail = "Swipe right for Workspace. Swipe up for App Drawer (swipe right inside Drawer to return Home).",
        )
        GuideTipCard(
            badge = "2",
            title = "Daily Snapshot",
            detail = "Live clock, day progress, weather, compass, 99 Tasbeeh counter & media control right on Home.",
        )
        GuideTipCard(
            badge = "3",
            title = "Launcher Settings",
            detail = "Tap the gear icon on Home (or inside Workspace Settings) to change themes, fonts, gestures, widgets & backups.",
        )
    }
}

@Composable
private fun StartGuideWorkspaceStep() {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Workspace & Goals",
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Text(
            text = "Plan tasks, build habits, and stay consistent.",
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            color = theme.textSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        GuideTipCard(
            badge = "1",
            title = "Work, Personal, Goals & List",
            detail = "Work shows your completion %. List is a simple local grocery/quick checklist with no backups or reports.",
        )
        GuideTipCard(
            badge = "2",
            title = "Task Gestures",
            detail = "Tap a task title for remark history, remark icon to add a note, and press & hold to edit or delete.",
        )
        GuideTipCard(
            badge = "3",
            title = "Goals & Focus",
            detail = "Pick presets like 5 Namaz, Tasbeeh, Dua, Water, Running, Quit Habits & Focus audio player with live reverse timers.",
        )
    }
}

@Composable
private fun GuideTipCard(
    badge: String,
    title: String,
    detail: String,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.cardFill)
            .border(1.dp, theme.cardBorder, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(theme.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.accent,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontFamily = fontFamily,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
            )
            Text(
                text = detail,
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = theme.textSecondary,
            )
        }
    }
}
