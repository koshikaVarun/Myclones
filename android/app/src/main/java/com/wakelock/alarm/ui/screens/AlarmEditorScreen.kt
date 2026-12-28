package com.wakelock.alarm.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wakelock.alarm.data.Alarm
import com.wakelock.alarm.data.MissionDifficulty
import com.wakelock.alarm.data.MissionType
import com.wakelock.alarm.data.SoundType
import com.wakelock.alarm.ui.theme.Bone
import com.wakelock.alarm.ui.theme.Charcoal
import com.wakelock.alarm.ui.theme.Graphite
import com.wakelock.alarm.ui.theme.Hairline
import com.wakelock.alarm.ui.theme.MutedSlate
import com.wakelock.alarm.ui.theme.Obsidian
import com.wakelock.alarm.ui.theme.SignalAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(
    initialAlarm: Alarm,
    isNew: Boolean,
    onSave: (Alarm) -> Unit,
    onDelete: (() -> Unit)?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var draft by remember(initialAlarm.id) { mutableStateOf(initialAlarm) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            draft = draft.copy(
                soundType = SoundType.CUSTOM_URI,
                customSoundUri = uri.toString(),
                customSoundName = uri.lastPathSegment?.substringAfterLast('/') ?: "Selected Audio"
            )
        }
    }

    Scaffold(
        containerColor = Obsidian,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Obsidian),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Bone)
                    }
                },
                title = { Text(if (isNew) "New Alarm" else "Edit Alarm", color = Bone, fontWeight = FontWeight.SemiBold) },
                actions = {
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time steppers
            Surface(
                color = Charcoal,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Hairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp, horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeStepper(
                        value = draft.hour,
                        label = "Hour",
                        onDecrement = { draft = draft.copy(hour = (draft.hour + 23) % 24) },
                        onIncrement = { draft = draft.copy(hour = (draft.hour + 1) % 24) }
                    )
                    Text(":", color = MutedSlate, fontSize = 42.sp, modifier = Modifier.padding(horizontal = 16.dp))
                    TimeStepper(
                        value = draft.minute,
                        label = "Minute",
                        onDecrement = { draft = draft.copy(minute = (draft.minute + 59) % 60) },
                        onIncrement = { draft = draft.copy(minute = (draft.minute + 1) % 60) }
                    )
                }
            }

            // Label & Repeat Days
            EditorSection(title = "Label & Repeat") {
                OutlinedTextField(
                    value = draft.label,
                    onValueChange = { draft = draft.copy(label = it) },
                    label = { Text("Alarm label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Alarm.DAY_SHORT.forEachIndexed { idx, letter ->
                        val active = draft.isDayEnabled(idx)
                        Surface(
                            modifier = Modifier.weight(1f),
                            onClick = { draft = draft.toggleDay(idx) },
                            color = if (active) SignalAmber else Graphite,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = letter,
                                color = if (active) Obsidian else MutedSlate,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Sound & Volume
            EditorSection(title = "Audio & Vibration") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(SoundType.DEFAULT_ALARM, SoundType.SYNTH_SIREN, SoundType.SYNTH_CHIME).forEach { sound ->
                        val selected = draft.soundType == sound
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { draft = draft.copy(soundType = sound) },
                            border = BorderStroke(1.dp, if (selected) SignalAmber else Hairline),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = when (sound) {
                                    SoundType.DEFAULT_ALARM -> "Default"
                                    SoundType.SYNTH_SIREN -> "Siren"
                                    else -> "Chime"
                                },
                                color = if (selected) SignalAmber else Bone,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, if (draft.soundType == SoundType.CUSTOM_URI) SignalAmber else Hairline),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.AudioFile, contentDescription = null, tint = Bone)
                    Spacer(modifier = Modifier.padding(4.dp))
                    Text(
                        text = if (draft.soundType == SoundType.CUSTOM_URI && draft.customSoundName != null) {
                            "Custom: ${draft.customSoundName}"
                        } else {
                            "Pick Local Audio File"
                        },
                        color = Bone
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Alarm Volume: ${draft.volumePercent}%", color = Bone, fontSize = 14.sp)
                Slider(
                    value = draft.volumePercent.toFloat(),
                    onValueChange = { draft = draft.copy(volumePercent = it.toInt()) },
                    valueRange = 20f..100f,
                    colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber)
                )
                Text("Gradual Volume Ramp: ${draft.gradualVolumeSeconds}s", color = Bone, fontSize = 14.sp)
                Slider(
                    value = draft.gradualVolumeSeconds.toFloat(),
                    onValueChange = { draft = draft.copy(gradualVolumeSeconds = it.toInt()) },
                    valueRange = 0f..60f,
                    colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber)
                )
                ToggleRow("Vibrate while ringing", draft.vibrate) {
                    draft = draft.copy(vibrate = it)
                }
            }

            // Mission Settings
            EditorSection(title = "Wake-Up Mission") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MissionType.entries.forEach { type ->
                        val selected = draft.missionType == type
                        Surface(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                draft = draft.copy(
                                    missionType = type,
                                    missionCount = Alarm.defaultMissionCount(type, draft.missionDifficulty)
                                )
                            },
                            color = if (selected) SignalAmber else Graphite,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = type.displayName,
                                color = if (selected) Obsidian else Bone,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(vertical = 10.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
                if (draft.missionType != MissionType.NONE) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MissionDifficulty.entries.forEach { diff ->
                            val selected = draft.missionDifficulty == diff
                            OutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    draft = draft.copy(
                                        missionDifficulty = diff,
                                        missionCount = Alarm.defaultMissionCount(draft.missionType, diff)
                                    )
                                },
                                border = BorderStroke(1.dp, if (selected) SignalAmber else Hairline),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(diff.displayName, color = if (selected) SignalAmber else Bone)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (draft.missionType) {
                            MissionType.SHAKE -> "Required shakes: ${draft.missionCount}"
                            MissionType.TYPING -> "Required phrases: ${draft.missionCount}"
                            else -> "Required problems: ${draft.missionCount}"
                        },
                        color = Bone,
                        fontSize = 14.sp
                    )
                    val maxRange = if (draft.missionType == MissionType.SHAKE) 80f else 8f
                    Slider(
                        value = draft.missionCount.toFloat().coerceIn(1f, maxRange),
                        onValueChange = { draft = draft.copy(missionCount = it.toInt()) },
                        valueRange = 1f..maxRange,
                        colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber)
                    )
                }
            }

            // Snooze & Wake-up Check
            EditorSection(title = "Snooze & Wake-Up Check") {
                ToggleRow("Allow snooze", draft.snoozeEnabled) {
                    draft = draft.copy(snoozeEnabled = it)
                }
                if (draft.snoozeEnabled) {
                    Text(
                        text = "${draft.snoozeDurationMinutes} min · Max ${draft.maxSnoozeCount} snoozes",
                        color = MutedSlate,
                        fontSize = 13.sp
                    )
                    Slider(
                        value = draft.maxSnoozeCount.toFloat(),
                        onValueChange = { draft = draft.copy(maxSnoozeCount = it.toInt()) },
                        valueRange = 1f..5f,
                        steps = 3,
                        colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber)
                    )
                }
                ToggleRow("Wake-Up Check after dismiss", draft.wakeUpCheckEnabled) {
                    draft = draft.copy(wakeUpCheckEnabled = it)
                }
                if (draft.wakeUpCheckEnabled) {
                    Text(
                        text = "Re-check after ${draft.wakeUpCheckDelayMinutes} min (60s to confirm)",
                        color = MutedSlate,
                        fontSize = 13.sp
                    )
                }
            }

            Button(
                onClick = { onSave(draft.copy(enabled = true)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SignalAmber, contentColor = Obsidian),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Save Alarm", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TimeStepper(
    value: Int,
    label: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedButton(onClick = onIncrement, border = BorderStroke(1.dp, Hairline)) {
            Text("+", color = Bone, fontSize = 20.sp)
        }
        Text(
            text = String.format("%02d", value),
            color = Bone,
            fontSize = 48.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        OutlinedButton(onClick = onDecrement, border = BorderStroke(1.dp, Hairline)) {
            Text("-", color = Bone, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, color = MutedSlate, fontSize = 12.sp)
    }
}

@Composable
private fun EditorSection(title: String, content: @Composable () -> Unit) {
    Surface(
        color = Charcoal,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Hairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = SignalAmber, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Bone, fontSize = 15.sp)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Obsidian, checkedTrackColor = SignalAmber)
        )
    }
}
