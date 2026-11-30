package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight offline procedural sound effect generator for kid-friendly tactile feedback.
 * Synthesizes crisp short PCM chimes on a background thread without requiring external audio assets.
 */
class SoundEffectsManager(
    private val scope: CoroutineScope
) {
    @Volatile
    var isEnabled: Boolean = true

    private val sampleRate = 22050

    fun playCard() = playToneSequence(
        notes = listOf(ToneNote(520.0, 45, 0.35), ToneNote(680.0, 55, 0.30))
    )

    fun playDraw() = playToneSequence(
        notes = listOf(ToneNote(390.0, 55, 0.25))
    )

    fun playSpecial() = playToneSequence(
        notes = listOf(
            ToneNote(587.3, 60, 0.32),
            ToneNote(784.0, 80, 0.35)
        )
    )

    fun playFlip(toDark: Boolean) = playToneSequence(
        notes = if (toDark) {
            listOf(
                ToneNote(660.0, 75, 0.35),
                ToneNote(523.2, 75, 0.35),
                ToneNote(392.0, 120, 0.40)
            )
        } else {
            listOf(
                ToneNote(392.0, 75, 0.35),
                ToneNote(523.2, 75, 0.35),
                ToneNote(784.0, 120, 0.40)
            )
        }
    )

    fun playUnoShout() = playToneSequence(
        notes = listOf(
            ToneNote(659.2, 80, 0.42),
            ToneNote(880.0, 150, 0.45)
        )
    )

    fun playPenalty() = playToneSequence(
        notes = listOf(
            ToneNote(330.0, 90, 0.38),
            ToneNote(246.9, 140, 0.38)
        )
    )

    fun playWinFanfare() = playToneSequence(
        notes = listOf(
            ToneNote(523.2, 95, 0.38),
            ToneNote(659.2, 95, 0.38),
            ToneNote(784.0, 95, 0.40),
            ToneNote(1046.5, 220, 0.45)
        )
    )

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val volume: Double
    )

    private fun playToneSequence(notes: List<ToneNote>) {
        if (!isEnabled) return
        scope.launch(Dispatchers.Default) {
            runCatching {
                val totalSamples = notes.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@runCatching
                val buffer = ShortArray(totalSamples)
                var offset = 0
                for (note in notes) {
                    val count = (sampleRate * note.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val progress = i.toDouble() / count
                        // Smooth attack + exponential decay envelope to prevent clicks
                        val attack = (progress * 15.0).coerceAtMost(1.0)
                        val decay = exp(-3.5 * progress)
                        val env = attack * decay
                        val wave = sin(2.0 * PI * note.freqHz * t) +
                            0.25 * sin(4.0 * PI * note.freqHz * t)
                        val sample = (wave * env * note.volume * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[offset + i] = sample.toShort()
                    }
                    offset += count
                }

                val byteSize = buffer.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(byteSize)

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(buffer, 0, buffer.size)
                track.play()
                val sleepMs = (totalSamples * 1000L / sampleRate) + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.stop()
                track.release()
            }
        }
    }
}
