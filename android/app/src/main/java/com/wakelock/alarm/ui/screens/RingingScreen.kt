package com.wakelock.alarm.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.MissionType
import com.wakelock.alarm.ui.theme.Bone
import com.wakelock.alarm.ui.theme.Hairline
import com.wakelock.alarm.ui.theme.MutedSlate
import com.wakelock.alarm.ui.theme.Obsidian
import com.wakelock.alarm.ui.theme.SignalAmber
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RingingScreen(
    alarm: Alarm,
    snoozesRemaining: Int,
    isTest: Boolean,
    onSnooze: () -> Unit,
    onStartMissionOrDismiss: () -> Unit
) {
    // Prevent accidental dismissal via system Back button
    BackHandler(enabled = true) { }

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "ringPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isTest) "Test Alarm Ringing" else "Alarm Ringing",
                color = SignalAmber,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = timeFormat.format(Date(nowMillis)),
                color = Bone,
                fontSize = 76.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = alarm.label.ifBlank { "Wake Up" },
                color = MutedSlate,
                fontSize = 20.sp
            )
        }

        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(pulseScale)
                .background(SignalAmber.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .background(SignalAmber, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = "Ringing",
                    tint = Obsidian,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (alarm.snoozeEnabled && snoozesRemaining > 0) {
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    border = BorderStroke(1.dp, Hairline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Snooze ${alarm.snoozeDurationMinutes}m ($snoozesRemaining left)",
                        color = Bone,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Button(
                onClick = onStartMissionOrDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = Obsidian),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (alarm.missionType == MissionType.NONE) {
                        "Dismiss Alarm"
                    } else {
                        "Start ${alarm.missionType.displayName} Mission"
                    },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
