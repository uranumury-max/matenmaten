package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.AmbientPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline procedural ambient soundscape engine using Android AudioTrack.
 * Generates soothing, loop-free acoustic textures for reading and writing.
 */
class AmbientSoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private var currentPreset: AmbientPreset = AmbientPreset.SILENCE

    @Volatile
    private var volumeGain: Float = 0.35f

    fun setVolume(gain: Float) {
        volumeGain = gain.coerceIn(0.05f, 0.85f)
    }

    fun updatePlayback(preset: AmbientPreset, playing: Boolean) {
        if (!playing || preset == AmbientPreset.SILENCE) {
            stop()
            return
        }
        if (playbackJob?.isActive == true && currentPreset == preset) return

        stop()
        currentPreset = preset
        playbackJob = scope.launch {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val buffer = ShortArray(minBuffer / 2)
            var lp1 = 0f
            var lp2 = 0f
            var phase = 0.0

            try {
                track.play()
                while (isActive) {
                    val gain = volumeGain
                    for (i in buffer.indices) {
                        val white = Random.nextFloat() * 2f - 1f
                        val sample = when (preset) {
                            AmbientPreset.RAIN -> {
                                // Filtered pink-like rain hiss + gentle droplets
                                lp1 = 0.88f * lp1 + 0.12f * white
                                val droplet = if (Random.nextFloat() < 0.0007f) 0.45f else 0f
                                (lp1 * 0.45f + droplet) * gain
                            }
                            AmbientPreset.FIREPLACE -> {
                                // Deep warm rumble + occasional soft crackle
                                lp1 = 0.96f * lp1 + 0.04f * white
                                lp2 = 0.90f * lp2 + 0.10f * lp1
                                val crackle = if (Random.nextFloat() < 0.0014f) (Random.nextFloat() - 0.5f) * 0.65f else 0f
                                (lp2 * 0.7f + crackle) * gain
                            }
                            AmbientPreset.DESERT_WIND -> {
                                // Slow modulating harmonic breeze
                                phase += 2.0 * PI * 0.18 / sampleRate
                                val swell = (0.55f + 0.45f * sin(phase).toFloat())
                                lp1 = 0.95f * lp1 + 0.05f * white
                                lp1 * swell * 0.55f * gain
                            }
                            AmbientPreset.QUILL_WHISPER -> {
                                // Rhythmic soft parchment strokes
                                phase += 2.0 * PI * 1.4 / sampleRate
                                val cadence = (0.35f + 0.65f * kotlin.math.abs(sin(phase).toFloat()))
                                lp1 = 0.78f * lp1 + 0.22f * white
                                lp1 * cadence * 0.28f * gain
                            }
                            AmbientPreset.SILENCE -> 0f
                        }
                        val pcm = (sample.coerceIn(-0.95f, 0.95f) * Short.MAX_VALUE).toInt().toShort()
                        buffer[i] = pcm
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Ignore audio hardware interruptions gracefully
            } finally {
                runCatching {
                    track.pause()
                    track.flush()
                    track.release()
                }
            }
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
    }
}
