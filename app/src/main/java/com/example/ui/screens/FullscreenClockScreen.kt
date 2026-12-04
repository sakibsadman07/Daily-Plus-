package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.AppSettings
import com.example.data.ClockStyle
import com.example.ui.theme.clockFontFamilyFor
import com.example.util.DateTimeUtils
import com.example.util.LocalStrings
import com.example.viewmodel.PomodoroState

@Composable
fun FullscreenClockScreen(
    settings: AppSettings,
    pomodoro: PomodoroState,
    nowMillis: Long,
    currentTaskName: String?,
    onToggleRun: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    var showControls by remember { mutableStateOf(true) }

    BackHandler(onBack = onExit)

    // Enable immersive fullscreen, keep screen awake, and force landscape orientation
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val window = activity?.window
        val prevOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = prevOrientation
        }
    }

    val digitColor = remember(settings.clockDigitColorHex) {
        DateTimeUtils.parseColorSafe(settings.clockDigitColorHex, Color(0xFFF8FAFC))
    }
    val accentColor = remember(settings.accentColorHex) {
        DateTimeUtils.parseColorSafe(settings.accentColorHex, Color(0xFF10B981))
    }
    val fontFamily = remember(settings.clockFont) { clockFontFamilyFor(settings.clockFont) }

    val timerText = DateTimeUtils.formatTimerMmSs(pomodoro.remainingSeconds, settings.language)
    val (liveTimeMain, livePeriod) = DateTimeUtils.formatLiveClock(
        nowMillis = nowMillis,
        is24Hour = settings.is24Hour,
        showSeconds = settings.clockShowSeconds,
        lang = settings.language
    )
    val dayName = DateTimeUtils.fullWeekday(DateTimeUtils.todayIsoDayOfWeek(nowMillis), settings.language)
    val fullDate = DateTimeUtils.formatDateFull(nowMillis, settings.language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .safeDrawingPadding()
            .testTag("fullscreen_clock_root")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            val isWide = maxWidth >= maxHeight
            val timerFontSize = if (isWide) {
                (maxWidth.value * 0.145f).coerceIn(58f, 138f).sp
            } else {
                (maxWidth.value * 0.22f).coerceIn(54f, 110f).sp
            }
            val liveClockSize = if (isWide) {
                val factor = if (settings.clockShowSeconds) 0.056f else 0.072f
                (maxWidth.value * factor).coerceIn(28f, 58f).sp
            } else {
                34.sp
            }

            if (isWide) {
                // Big Landscape Split Layout: Large Timer (Left) | Live Clock + Date + Task (Right)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    // LEFT: Huge Pomodoro Timer
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        TimerBlock(
                            style = settings.clockStyle,
                            phaseLabel = strings.phaseLabel(pomodoro.phase),
                            timerText = timerText,
                            timerFontSize = timerFontSize,
                            progress = pomodoro.progress,
                            digitColor = digitColor,
                            accentColor = accentColor,
                            fontFamily = fontFamily,
                            isRunning = pomodoro.isRunning
                        )
                    }

                    // Subtle vertical hairline divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight(0.62f)
                            .background(Color.White.copy(alpha = 0.14f))
                    )

                    // RIGHT: Live current time (with seconds), today's date & day name, current task
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Live time
                        Column {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = liveTimeMain,
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = liveClockSize,
                                    color = digitColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.testTag("fullscreen_live_clock")
                                )
                                if (livePeriod != null) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = livePeriod,
                                        fontFamily = fontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (liveClockSize.value * 0.36f).sp,
                                        color = accentColor,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            }
                        }

                        // Date & day name
                        if (settings.clockShowDate) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = dayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accentColor,
                                    maxLines = 1
                                )
                                Text(
                                    text = fullDate,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1
                                )
                            }
                        }

                        // Current Task
                        if (settings.clockShowTask && !currentTaskName.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(
                                        text = strings.currentTaskLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentColor,
                                        letterSpacing = 1.4.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = currentTaskName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Fallback stacked layout while rotating
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    TimerBlock(
                        style = settings.clockStyle,
                        phaseLabel = strings.phaseLabel(pomodoro.phase),
                        timerText = timerText,
                        timerFontSize = timerFontSize,
                        progress = pomodoro.progress,
                        digitColor = digitColor,
                        accentColor = accentColor,
                        fontFamily = fontFamily,
                        isRunning = pomodoro.isRunning
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (livePeriod != null) "$liveTimeMain $livePeriod" else liveTimeMain,
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = liveClockSize,
                            color = digitColor
                        )
                        if (settings.clockShowDate) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "$dayName • $fullDate",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        if (settings.clockShowTask && !currentTaskName.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = currentTaskName,
                                style = MaterialTheme.typography.titleLarge,
                                color = accentColor
                            )
                        }
                    }
                }
            }
        }

        // Top-right exit & subtle bottom control bar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.12f)
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.testTag("exit_fullscreen_clock_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.FullscreenExit,
                        contentDescription = strings.exitFullscreen,
                        tint = Color.White
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onReset) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.reset, tint = Color.White)
                    }
                    Surface(
                        onClick = onToggleRun,
                        shape = CircleShape,
                        color = accentColor,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (pomodoro.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (pomodoro.isRunning) strings.pause else strings.start,
                                tint = Color.Black
                            )
                        }
                    }
                    IconButton(onClick = onSkip) {
                        Icon(Icons.Default.SkipNext, contentDescription = strings.skip, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerBlock(
    style: ClockStyle,
    phaseLabel: String,
    timerText: String,
    timerFontSize: androidx.compose.ui.unit.TextUnit,
    progress: Float,
    digitColor: Color,
    accentColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    isRunning: Boolean
) {
    val content: @Composable () -> Unit = {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isRunning) accentColor else Color.White.copy(alpha = 0.35f))
                )
                Text(
                    text = phaseLabel.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor,
                    letterSpacing = 2.2.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = timerText,
                fontFamily = fontFamily,
                fontWeight = if (style == ClockStyle.MINIMAL) FontWeight.Medium else FontWeight.Bold,
                fontSize = timerFontSize,
                color = digitColor,
                maxLines = 1,
                softWrap = false,
                letterSpacing = if (style == ClockStyle.DIGITAL) 2.sp else (-1).sp
            )

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(if (style == ClockStyle.MINIMAL) 3.dp else 6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accentColor,
                trackColor = Color.White.copy(alpha = 0.14f),
                strokeCap = StrokeCap.Round
            )
        }
    }

    if (style == ClockStyle.DIGITAL) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF0A0C10),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                content()
            }
        }
    } else {
        content()
    }
}
