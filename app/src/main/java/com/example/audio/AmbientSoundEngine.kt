package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class AmbientTrack(val label: String, val subtitle: String) {
    OFF("Off", "Silence"),
    BROWN_NOISE("Brown Noise", "Warm deep rumble"),
    SOFT_RAIN("Rain", "Gentle window patter"),
    LOFI_DRONE("Lo-Fi Pad", "Calm harmonic chord"),
    WHITE_NOISE("White Noise", "Crisp focus mask"),
}

/**
 * Lightweight procedural ambient audio generator using AudioTrack.
 * Works completely offline with zero bundled MP3 assets.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null
    private var currentTrack: AmbientTrack = AmbientTrack.OFF
    @Volatile
    private var volume: Float = 0.45f

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
    }

    fun selectTrack(track: AmbientTrack) {
        if (track == currentTrack && playJob?.isActive == true) return
        stop()
        currentTrack = track
        if (track == AmbientTrack.OFF) return

        playJob = scope.launch {
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                return@launch
            }

            val samples = ShortArray(minBuf / 2)
            var brownState = 0.0
            var rainLp = 0.0
            var phase1 = 0.0
            var phase2 = 0.0
            var phase3 = 0.0
            var lfoPhase = 0.0

            try {
                audioTrack.play()
                while (isActive) {
                    val v = volume
                    for (i in samples.indices) {
                        val raw = when (track) {
                            AmbientTrack.OFF -> 0.0
                            AmbientTrack.WHITE_NOISE -> (Random.nextDouble() * 2.0 - 1.0) * 0.22
                            AmbientTrack.BROWN_NOISE -> {
                                val white = Random.nextDouble() * 2.0 - 1.0
                                brownState = (brownState + 0.025 * white) / 1.025
                                (brownState * 3.2).coerceIn(-1.0, 1.0) * 0.55
                            }
                            AmbientTrack.SOFT_RAIN -> {
                                val white = Random.nextDouble() * 2.0 - 1.0
                                rainLp = rainLp * 0.88 + white * 0.12
                                val drop = if (Random.nextInt(1800) == 0) (Random.nextDouble() - 0.5) * 0.4 else 0.0
                                (rainLp * 0.85 + drop).coerceIn(-1.0, 1.0) * 0.45
                            }
                            AmbientTrack.LOFI_DRONE -> {
                                // Warm Fmaj7 ambient chord pad with slow breathing LFO
                                phase1 += 2.0 * PI * 174.61 / sampleRate
                                phase2 += 2.0 * PI * 220.00 / sampleRate
                                phase3 += 2.0 * PI * 261.63 / sampleRate
                                lfoPhase += 2.0 * PI * 0.18 / sampleRate
                                val breath = 0.72 + 0.28 * sin(lfoPhase)
                                val chord = (sin(phase1) * 0.45 + sin(phase2) * 0.30 + sin(phase3) * 0.25) * breath
                                val vinylCrackle = if (Random.nextInt(9000) == 0) 0.08 else 0.0
                                (chord * 0.22 + vinylCrackle).coerceIn(-1.0, 1.0)
                            }
                        }
                        samples[i] = (raw * v * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                    }
                    audioTrack.write(samples, 0, samples.size)
                }
            } catch (_: Exception) {
                // Safe stop on audio device changes
            } finally {
                try {
                    audioTrack.stop()
                    audioTrack.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        currentTrack = AmbientTrack.OFF
    }
}
