package com.wakelock.alarm.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.MissionDifficulty
import com.wakelock.alarm.data.MissionType
import com.wakelock.alarm.ui.theme.Bone
import com.wakelock.alarm.ui.theme.Charcoal
import com.wakelock.alarm.ui.theme.Crimson
import com.wakelock.alarm.ui.theme.Hairline
import com.wakelock.alarm.ui.theme.MutedSlate
import com.wakelock.alarm.ui.theme.Obsidian
import com.wakelock.alarm.ui.theme.SignalAmber
import kotlinx.coroutines.delay
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun MissionScreen(
    alarm: Alarm,
    onMissionCompleted: () -> Unit
) {
    BackHandler(enabled = true) { }

    when (alarm.missionType) {
        MissionType.MATH -> MathMission(
            difficulty = alarm.missionDifficulty,
            targetCount = alarm.missionCount.coerceAtLeast(1),
            onCompleted = onMissionCompleted
        )
        MissionType.SHAKE -> ShakeMission(
            difficulty = alarm.missionDifficulty,
            targetCount = alarm.missionCount.coerceAtLeast(5),
            onCompleted = onMissionCompleted
        )
        MissionType.TYPING -> TypingMission(
            difficulty = alarm.missionDifficulty,
            targetCount = alarm.missionCount.coerceAtLeast(1),
            onCompleted = onMissionCompleted
        )
        MissionType.NONE -> {
            LaunchedEffect(Unit) { onMissionCompleted() }
        }
    }
}

private data class MathProblem(val expression: String, val answer: Int)

private fun generateMathProblem(difficulty: MissionDifficulty): MathProblem {
    return when (difficulty) {
        MissionDifficulty.EASY -> {
            val a = Random.nextInt(12, 49)
            val b = Random.nextInt(11, 39)
            if (Random.nextBoolean()) {
                MathProblem("$a + $b", a + b)
            } else {
                val hi = maxOf(a, b)
                val lo = minOf(a, b)
                MathProblem("$hi - $lo", hi - lo)
            }
        }
        MissionDifficulty.MEDIUM -> {
            when (Random.nextInt(3)) {
                0 -> {
                    val a = Random.nextInt(25, 99)
                    val b = Random.nextInt(25, 99)
                    MathProblem("$a + $b", a + b)
                }
                1 -> {
                    val a = Random.nextInt(60, 140)
                    val b = Random.nextInt(21, 59)
                    MathProblem("$a - $b", a - b)
                }
                else -> {
                    val a = Random.nextInt(6, 13)
                    val b = Random.nextInt(4, 12)
                    MathProblem("$a × $b", a * b)
                }
            }
        }
        MissionDifficulty.HARD -> {
            val a = Random.nextInt(7, 16)
            val b = Random.nextInt(6, 14)
            val c = Random.nextInt(12, 45)
            if (Random.nextBoolean()) {
                MathProblem("($a × $b) + $c", (a * b) + c)
            } else {
                MathProblem("($a × $b) - $c", (a * b) - c)
            }
        }
    }
}

@Composable
private fun MathMission(
    difficulty: MissionDifficulty,
    targetCount: Int,
    onCompleted: () -> Unit
) {
    var solved by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(generateMathProblem(difficulty)) }
    var input by remember { mutableStateOf("") }
    var wrongFlash by remember { mutableStateOf(false) }

    LaunchedEffect(wrongFlash) {
        if (wrongFlash) {
            delay(360L)
            wrongFlash = false
        }
    }

    val shakeOffset by animateFloatAsState(
        targetValue = if (wrongFlash) 14f else 0f,
        label = "wrongShake"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (wrongFlash) Crimson.copy(alpha = 0.22f) else Obsidian)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Math Mission · ${difficulty.displayName}",
                color = SignalAmber,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Solved $solved of $targetCount",
                color = MutedSlate,
                fontSize = 14.sp
            )
        }

        Column(
            modifier = Modifier.offset(x = shakeOffset.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = problem.expression,
                color = Bone,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Charcoal,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, if (wrongFlash) Crimson else Hairline)
            ) {
                Text(
                    text = input.ifEmpty { "?" },
                    color = if (wrongFlash) Crimson else Bone,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            }
        }

        val rows = listOf(
            listOf("7", "8", "9"),
            listOf("4", "5", "6"),
            listOf("1", "2", "3"),
            listOf("C", "0", "OK")
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { key ->
                        val isSubmit = key == "OK"
                        Button(
                            onClick = {
                                when (key) {
                                    "C" -> input = ""
                                    "OK" -> {
                                        if (input.toIntOrNull() == problem.answer) {
                                            val nextSolved = solved + 1
                                            if (nextSolved >= targetCount) {
                                                onCompleted()
                                            } else {
                                                solved = nextSolved
                                                problem = generateMathProblem(difficulty)
                                                input = ""
                                            }
                                        } else {
                                            wrongFlash = true
                                            input = ""
                                        }
                                    }
                                    else -> if (input.length < 6) input += key
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSubmit) SignalAmber else Charcoal,
                                contentColor = if (isSubmit) Obsidian else Bone
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(key, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShakeMission(
    difficulty: MissionDifficulty,
    targetCount: Int,
    onCompleted: () -> Unit
) {
    val context = LocalContext.current
    var remaining by remember { mutableIntStateOf(targetCount) }
    var lastShakeMs by remember { mutableLongStateOf(0L) }

    val threshold = when (difficulty) {
        MissionDifficulty.EASY -> 13.5f
        MissionDifficulty.MEDIUM -> 17.5f
        MissionDifficulty.HARD -> 21.5f
    }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt(x * x + y * y + z * z)
                val now = System.currentTimeMillis()
                if (magnitude > threshold && now - lastShakeMs > 280L) {
                    lastShakeMs = now
                    remaining = (remaining - 1).coerceAtLeast(0)
                    if (remaining == 0) onCompleted()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (accelerometer != null) {
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val progress = ((targetCount - remaining).toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Shake Mission · ${difficulty.displayName}", color = SignalAmber, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Shake your phone firmly to dismiss", color = MutedSlate, fontSize = 15.sp)
        }

        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(220.dp),
                color = SignalAmber,
                trackColor = Charcoal,
                strokeWidth = 14.dp
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$remaining",
                    color = Bone,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("shakes left", color = MutedSlate, fontSize = 14.sp)
            }
        }

        Text(
            text = "Sensitivity threshold: ${threshold} m/s²",
            color = MutedSlate,
            fontSize = 13.sp
        )
    }
}

private val typingPhrases = mapOf(
    MissionDifficulty.EASY to listOf(
        "I am awake and ready to begin the day.",
        "Good morning, focus on what matters today.",
        "Stand up, drink water, and start moving."
    ),
    MissionDifficulty.MEDIUM to listOf(
        "Discipline beats motivation when the alarm rings.",
        "Five minutes of sleep is never worth losing the morning.",
        "Clear mind, steady focus, one deliberate step forward."
    ),
    MissionDifficulty.HARD to listOf(
        "Consistency compounds every quiet morning before the rest of the world wakes up.",
        "Do not negotiate with the snooze button; honor the promise you made last night.",
        "Take ownership of the first hour and the rest of the day follows your direction."
    )
)

private object NoOpTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun hide() = Unit
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit
}

@Composable
private fun TypingMission(
    difficulty: MissionDifficulty,
    targetCount: Int,
    onCompleted: () -> Unit
) {
    val pool = remember(difficulty) { typingPhrases[difficulty].orEmpty().shuffled() }
    var completed by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val currentPhrase = pool[completed % pool.size]
    val exactMatch = input == currentPhrase

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Spacer(modifier = Modifier.height(16.dp))
            Text("Typing Mission · ${difficulty.displayName}", color = SignalAmber, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Phrase ${completed + 1} of $targetCount · Copy/paste disabled", color = MutedSlate, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                color = Charcoal,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentPhrase,
                    color = Bone,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 28.sp,
                    modifier = Modifier.padding(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            CompositionLocalProvider(LocalTextToolbar provides NoOpTextToolbar) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { next ->
                        // Reject bulk paste spikes (> 4 characters at once)
                        if (next.length - input.length <= 4) {
                            input = next
                        }
                    },
                    label = { Text("Type the phrase exactly") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        }

        Button(
            onClick = {
                if (exactMatch) {
                    val nextCompleted = completed + 1
                    if (nextCompleted >= targetCount) {
                        onCompleted()
                    } else {
                        completed = nextCompleted
                        input = ""
                    }
                }
            },
            enabled = exactMatch,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = Obsidian),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = if (completed + 1 >= targetCount) "Complete Mission" else "Next Phrase",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}
