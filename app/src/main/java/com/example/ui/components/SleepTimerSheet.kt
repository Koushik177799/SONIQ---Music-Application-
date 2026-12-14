package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnimationPerformanceMode
import com.example.ui.theme.LocalAnimationPerformanceMode
import com.example.ui.theme.neoBrutal
import com.example.ui.viewmodel.SoniqViewModel
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    viewModel: SoniqViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isDark: Boolean = false,
    accentColor: Color = MaterialTheme.neoBrutal.cyan
) {
    BackHandler { onDismiss() }

    val neo = MaterialTheme.neoBrutal
    val animMode = LocalAnimationPerformanceMode.current
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val isTimerActive = playbackState.sleepTimerRemainingSeconds > 0
    val isEndOfTrack = playbackState.isSleepTimerEndOfTrack
    val currentTrack = playbackState.currentTrack

    var customMinutes by remember { mutableIntStateOf(20) }
    val presetDurations = remember { listOf(5, 10, 15, 30, 45, 60, 90) }

    val pulseScale = if (isTimerActive && animMode == AnimationPerformanceMode.FULL) {
        val infiniteTransition = rememberInfiniteTransition(label = "sleep_glow")
        val animScale by infiniteTransition.animateFloat(
            initialValue = 0.95f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
        animScale
    } else 1f

    // Modal Background Scrim
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sheetShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .clip(sheetShape)
                .background(neo.background)
                .border(2.5.dp, neo.border, sheetShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(neo.yellow)
                                .border(2.dp, neo.border, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = "Sleep Timer",
                                tint = neo.onYellow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Sleep Timer",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp
                                    ),
                                    color = neo.textPrimary
                                )
                                if (isTimerActive) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    NeoBrutalPillBadge(
                                        text = "ACTIVE",
                                        backgroundColor = neo.buttonBg,
                                        textColor = neo.onButtonBg,
                                        fontSize = 10,
                                        cornerRadius = 4.dp,
                                        horizontalPadding = 8.dp,
                                        verticalPadding = 3.dp
                                    )
                                }
                            }
                            Text(
                                text = "Pauses playback and gently fades out",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                color = neo.textSecondary
                            )
                        }
                    }

                    NeoBrutalIconButton(
                        onClick = onDismiss,
                        backgroundColor = neo.card,
                        size = 48.dp,
                        cornerRadius = 5.dp,
                        modifier = Modifier.testTag("close_sleep_timer_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = neo.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    // Active Countdown Hero Card
                    if (isTimerActive) {
                        item {
                            NeoBrutalCard(
                                modifier = Modifier.fillMaxWidth(),
                                backgroundColor = neo.card,
                                borderColor = neo.buttonBg,
                                cornerRadius = 5.dp,
                                borderWidth = 2.4.dp
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .scale(pulseScale)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(neo.yellow)
                                            .border(2.dp, neo.border, RoundedCornerShape(5.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Timer,
                                            contentDescription = null,
                                            tint = neo.onYellow,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    val remainingSeconds = playbackState.sleepTimerRemainingSeconds
                                    Text(
                                        text = formatTimerTime(remainingSeconds),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 36.sp,
                                            letterSpacing = 1.sp
                                        ),
                                        color = neo.textPrimary
                                    )

                                    Text(
                                        text = if (isEndOfTrack) {
                                            "Pausing at the end of current track"
                                        } else {
                                            "Music fades smoothly over the final 15s"
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        color = neo.textSecondary
                                    )

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NeoBrutalCard(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                            backgroundColor = neo.yellow,
                                            cornerRadius = 14.dp,
                                            onClick = { viewModel.addSleepTimerMinutes(5) }
                                        ) {
                                            Text(
                                                text = "+5 Min",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = neo.onYellow,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                        }

                                        NeoBrutalCard(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp),
                                            backgroundColor = neo.cyan,
                                            cornerRadius = 14.dp,
                                            onClick = { viewModel.addSleepTimerMinutes(15) }
                                        ) {
                                            Text(
                                                text = "+15 Min",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = neo.onCyan,
                                                modifier = Modifier.align(Alignment.Center)
                                            )
                                        }

                                        NeoBrutalCard(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("cancel_sleep_timer_btn"),
                                            backgroundColor = neo.pink,
                                            cornerRadius = 14.dp,
                                            onClick = { viewModel.cancelSleepTimer() }
                                        ) {
                                            Row(
                                                modifier = Modifier.align(Alignment.Center),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.TimerOff,
                                                    contentDescription = "Stop",
                                                    tint = neo.onPink,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Stop",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = neo.onPink
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Track Based Timer
                    if (currentTrack != null) {
                        item {
                            Text(
                                text = "TRACK BASED TIMER",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = neo.textSecondary
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            NeoBrutalCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("timer_end_of_track_btn"),
                                backgroundColor = if (isEndOfTrack) neo.yellow.copy(alpha = 0.3f) else neo.card,
                                borderColor = if (isEndOfTrack) neo.pink else neo.border,
                                cornerRadius = 16.dp,
                                onClick = {
                                    viewModel.setSleepTimerEndOfTrack()
                                    onDismiss()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(neo.cyan)
                                                .border(1.8.dp, neo.border, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = neo.onCyan,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "End of Current Track",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold
                                                ),
                                                color = neo.textPrimary
                                            )
                                            Text(
                                                text = "${currentTrack.title} • ${currentTrack.artist}",
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                                color = neo.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    NeoBrutalPillBadge(
                                        text = if (isEndOfTrack) "ACTIVE" else "SELECT",
                                        backgroundColor = if (isEndOfTrack) neo.pink else neo.yellow,
                                        textColor = if (isEndOfTrack) neo.onPink else neo.onYellow,
                                        fontSize = 11,
                                        cornerRadius = 10.dp,
                                        horizontalPadding = 10.dp,
                                        verticalPadding = 5.dp
                                    )
                                }
                            }
                        }
                    }

                    // Quick Presets
                    item {
                        Text(
                            text = "QUICK PRESETS",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = neo.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            presetDurations.forEach { minutes ->
                                val isSelected = isTimerActive && !isEndOfTrack &&
                                    (playbackState.sleepTimerRemainingSeconds in (minutes * 60 - 55)..(minutes * 60))

                                NeoBrutalFilterChip(
                                    label = "$minutes min",
                                    isSelected = isSelected,
                                    selectedBackgroundColor = neo.pink,
                                    selectedTextColor = neo.onPink,
                                    onClick = {
                                        viewModel.setSleepTimer(minutes)
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("preset_timer_${minutes}m")
                                )
                            }
                        }
                    }

                    // Custom Duration Slider & Stepper
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "CUSTOM DURATION",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = neo.textSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        NeoBrutalCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = neo.card,
                            cornerRadius = 18.dp
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$customMinutes minutes",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 19.sp
                                        ),
                                        color = neo.pink
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        NeoBrutalIconButton(
                                            onClick = { if (customMinutes > 5) customMinutes -= 5 },
                                            backgroundColor = neo.background,
                                            size = 48.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Remove,
                                                contentDescription = "Decrease minutes",
                                                tint = neo.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }

                                        NeoBrutalIconButton(
                                            onClick = { if (customMinutes < 180) customMinutes += 5 },
                                            backgroundColor = neo.background,
                                            size = 48.dp
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Increase minutes",
                                                tint = neo.textPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Slider(
                                    value = customMinutes.toFloat(),
                                    onValueChange = { customMinutes = it.toInt() },
                                    valueRange = 1f..120f,
                                    steps = 118,
                                    colors = SliderDefaults.colors(
                                        thumbColor = neo.pink,
                                        activeTrackColor = neo.pink,
                                        inactiveTrackColor = neo.seekTrack.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                NeoBrutalCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("start_custom_sleep_timer_btn"),
                                    backgroundColor = neo.cyan,
                                    cornerRadius = 16.dp,
                                    onClick = {
                                        viewModel.setSleepTimer(customMinutes)
                                        onDismiss()
                                    }
                                ) {
                                    Text(
                                        text = "Set Timer for $customMinutes min",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = neo.onCyan,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimerTime(totalSeconds: Int): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
