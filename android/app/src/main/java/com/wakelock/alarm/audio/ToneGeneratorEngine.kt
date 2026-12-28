package com.wakelock.alarm.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.wakelock.alarm.data.SoundType
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Generates loud, zero-asset looping alarm audio directly via AudioTrack
 * on USAGE_ALARM so the app rings reliably offline without bundled MP3s.
 */
class ToneGeneratorEngine {

    @Volatile
    private var playing = false
    private var workerThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    fun start(
        soundType: SoundType,
        targetVolume: Float,
        gradualRampSeconds: Int
    ) {
        stop()
        playing = true
        val sampleRate = 22_050
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(sampleRate / 2)

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()

        val track = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setBufferSizeInBytes(minBufBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        track.play()

        val chunkSamples = sampleRate / 20 // 50ms chunks
        val buffer = ShortArray(chunkSamples)
        val startTime = System.currentTimeMillis()

        workerThread = thread(start = true, name = "WakeLockToneThread") {
            var sampleIndex = 0L
            while (playing) {
                val elapsedSec = (System.currentTimeMillis() - startTime) / 1000f
                val rampFactor = if (gradualRampSeconds <= 0) {
                    1f
                } else {
                    (elapsedSec / gradualRampSeconds).coerceIn(0.12f, 1f)
                }
                val gain = (targetVolume.coerceIn(0.1f, 1f)) * rampFactor

                for (i in 0 until chunkSamples) {
                    val t = sampleIndex.toDouble() / sampleRate
                    val wave = when (soundType) {
                        SoundType.SYNTH_PULSE -> {
                            val cycle = t % 0.6
                            if (cycle < 0.32) {
                                if (sin(2.0 * PI * 980.0 * t) >= 0) 0.9 else -0.9
                            } else 0.0
                        }
                        SoundType.SYNTH_CHIME -> {
                            val note = ((t * 2.0).toInt()) % 3
                            val freq = when (note) {
                                0 -> 587.33 // D5
                                1 -> 783.99 // G5
                                else -> 1046.50 // C6
                            }
                            val env = 1.0 - ((t * 2.0) % 1.0) * 0.7
                            sin(2.0 * PI * freq * t) * env
                        }
                        else -> {
                            // High-urgency dual-frequency siren sweep
                            val sweep = (t % 0.8) / 0.8
                            val freq = 720.0 + 760.0 * sweep
                            val pulse = if ((t % 0.8) < 0.68) 1.0 else 0.25
                            (0.75 * sin(2.0 * PI * freq * t) + 0.25 * sin(2.0 * PI * freq * 2.0 * t)) * pulse
                        }
                    }
                    buffer[i] = (wave * gain * Short.MAX_VALUE * 0.85).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    sampleIndex++
                }

                try {
                    track.write(buffer, 0, buffer.size)
                } catch (_: Exception) {
                    break
                }
            }
        }
    }

    fun stop() {
        playing = false
        workerThread?.interrupt()
        workerThread = null
        audioTrack?.run {
            try {
                pause()
                flush()
                stop()
            } catch (_: Exception) {
            } finally {
                release()
            }
        }
        audioTrack = null
    }
}
