package com.example.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Generates rich, distinct royalty-free stereo 16-bit PCM WAV files for pre-populated demo tracks
 * directly on device so playback and real-time audio-reactive waveforms work immediately offline.
 */
object DemoAudioGenerator {

    private const val SAMPLE_RATE = 22050
    private const val CHANNELS = 2
    private const val BITS_PER_SAMPLE = 16

    data class TrackRecipe(
        val fileName: String,
        val durationSec: Int,
        val bpm: Double,
        val baseMidi: Int,
        val chordProgression: List<List<Int>>,
        val melodyOffsets: List<Int>,
        val style: SynthStyle
    )

    enum class SynthStyle {
        MONSOON_LOFI,
        DREAM_ARPEGGIO,
        EPIC_PERCUSSION,
        SYNTHWAVE_DRIVE,
        SITAR_FUSION,
        AMBIENT_BELLS
    }

    private val recipes = listOf(
        TrackRecipe(
            fileName = "baarish_ki_dhun.wav",
            durationSec = 32,
            bpm = 96.0,
            baseMidi = 57, // A3 minor
            chordProgression = listOf(
                listOf(0, 3, 7, 10),
                listOf(-4, 0, 3, 7),
                listOf(-2, 2, 5, 10),
                listOf(-5, -2, 2, 7)
            ),
            melodyOffsets = listOf(12, 15, 14, 12, 10, 12, 15, 19, 17, 15, 14, 12, 10, 7, 10, 12),
            style = SynthStyle.MONSOON_LOFI
        ),
        TrackRecipe(
            fileName = "neela_aasmaan.wav",
            durationSec = 30,
            bpm = 112.0,
            baseMidi = 60, // C4 major
            chordProgression = listOf(
                listOf(0, 4, 7, 11),
                listOf(-3, 0, 4, 7),
                listOf(5, 9, 12, 16),
                listOf(7, 11, 14, 17)
            ),
            melodyOffsets = listOf(12, 16, 19, 24, 23, 19, 16, 14, 12, 16, 19, 21, 19, 16, 14, 12),
            style = SynthStyle.DREAM_ARPEGGIO
        ),
        TrackRecipe(
            fileName = "surya_tandav.wav",
            durationSec = 30,
            bpm = 126.0,
            baseMidi = 50, // D3 epic modal
            chordProgression = listOf(
                listOf(0, 7, 12, 15),
                listOf(-2, 5, 10, 14),
                listOf(-4, 3, 7, 12),
                listOf(-1, 5, 7, 12)
            ),
            melodyOffsets = listOf(12, 12, 15, 19, 17, 15, 14, 12, 19, 19, 22, 19, 17, 15, 14, 12),
            style = SynthStyle.EPIC_PERCUSSION
        ),
        TrackRecipe(
            fileName = "neon_mirage.wav",
            durationSec = 32,
            bpm = 118.0,
            baseMidi = 53, // F3 synthwave
            chordProgression = listOf(
                listOf(0, 3, 7, 12),
                listOf(-4, 0, 3, 8),
                listOf(-2, 2, 5, 10),
                listOf(-5, -1, 2, 7)
            ),
            melodyOffsets = listOf(12, 15, 19, 15, 20, 19, 15, 14, 12, 17, 19, 22, 20, 19, 15, 12),
            style = SynthStyle.SYNTHWAVE_DRIVE
        ),
        TrackRecipe(
            fileName = "raga_stardust.wav",
            durationSec = 30,
            bpm = 100.0,
            baseMidi = 55, // G3 Bhairav-inspired fusion
            chordProgression = listOf(
                listOf(0, 7, 12, 16),
                listOf(0, 7, 13, 19),
                listOf(0, 5, 12, 17),
                listOf(0, 7, 12, 19)
            ),
            melodyOffsets = listOf(12, 13, 16, 17, 19, 20, 23, 24, 23, 20, 19, 17, 16, 13, 12, 7),
            style = SynthStyle.SITAR_FUSION
        ),
        TrackRecipe(
            fileName = "echoes_of_dawn.wav",
            durationSec = 28,
            bpm = 90.0,
            baseMidi = 58, // Bb3 ambient
            chordProgression = listOf(
                listOf(0, 4, 7, 14),
                listOf(-3, 0, 4, 11),
                listOf(-5, -1, 2, 9),
                listOf(-7, -3, 0, 7)
            ),
            melodyOffsets = listOf(14, 19, 17, 14, 12, 14, 19, 21, 19, 17, 14, 12, 10, 12, 14, 19),
            style = SynthStyle.AMBIENT_BELLS
        )
    )

    suspend fun ensureDemoTracksGenerated(context: Context): Map<String, File> =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "demo_audio").apply { mkdirs() }
            val result = mutableMapOf<String, File>()
            for (recipe in recipes) {
                val outFile = File(dir, recipe.fileName)
                if (!outFile.exists() || outFile.length() < 4096L) {
                    writeWav(outFile, recipe)
                }
                result[recipe.fileName] = outFile
            }
            result
        }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun writeWav(outFile: File, recipe: TrackRecipe) {
        val totalSamples = recipe.durationSec * SAMPLE_RATE
        val dataByteSize = totalSamples * CHANNELS * (BITS_PER_SAMPLE / 8)
        val beatDuration = 60.0 / recipe.bpm
        val barDuration = beatDuration * 4.0
        val stepDuration = beatDuration / 2.0

        val chordFreqs = recipe.chordProgression.map { chord ->
            chord.map { midiToHz(recipe.baseMidi + it) }
        }
        val bassFreqs = recipe.chordProgression.map { chord ->
            midiToHz(recipe.baseMidi - 12 + chord.first())
        }
        val melodyFreqs = recipe.melodyOffsets.map { midiToHz(recipe.baseMidi + it) }

        val buffer = ByteArray(8192)
        var bufIdx = 0

        BufferedOutputStream(FileOutputStream(outFile), 16384).use { out ->
            // Write standard 44-byte WAV RIFF header
            out.write(buildWavHeader(dataByteSize))

            var noiseSeed = 1337 + recipe.baseMidi * 31

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE
                val barIdx = ((t / barDuration).toInt()) % chordFreqs.size
                val beatPos = (t % beatDuration) / beatDuration
                val stepIdx = ((t / stepDuration).toInt()) % melodyFreqs.size
                val stepT = t % stepDuration
                val barT = t % barDuration

                // Smooth fade in & fade out to prevent clicks
                val edgeEnv = when {
                    t < 0.8 -> t / 0.8
                    t > recipe.durationSec - 1.2 -> ((recipe.durationSec - t) / 1.2).coerceAtLeast(0.0)
                    else -> 1.0
                }

                // Warm chord pad with subtle stereo detune
                val chord = chordFreqs[barIdx]
                var padL = 0.0
                var padR = 0.0
                val padPulse = 0.72 + 0.28 * sin(2.0 * PI * t / barDuration)
                for (n in chord.indices) {
                    val f = chord[n]
                    val phase = 2.0 * PI * f * t
                    val detune = 2.0 * PI * (f * 1.0035) * t
                    padL += sin(phase) * 0.65 + sin(phase * 2.0) * 0.14
                    padR += sin(detune) * 0.65 + sin(detune * 2.0) * 0.14
                }
                padL = (padL / chord.size) * 0.30 * padPulse
                padR = (padR / chord.size) * 0.30 * padPulse

                // Deep sub-bass groove
                val bassF = bassFreqs[barIdx]
                val bassEnv = when (recipe.style) {
                    SynthStyle.SYNTHWAVE_DRIVE -> exp(-((t % (beatDuration / 2.0)) * 5.5))
                    SynthStyle.EPIC_PERCUSSION -> exp(-(beatPos * 2.8))
                    else -> 0.55 + 0.45 * exp(-(beatPos * 3.5))
                }
                val bassWave = (sin(2.0 * PI * bassF * t) * 0.78 +
                    sin(4.0 * PI * bassF * t) * 0.22) * bassEnv * 0.34

                // Lead melody / plucked instrument per style
                val melF = melodyFreqs[stepIdx]
                val melDecay = when (recipe.style) {
                    SynthStyle.SITAR_FUSION -> exp(-stepT * 5.2)
                    SynthStyle.AMBIENT_BELLS -> exp(-stepT * 3.4)
                    SynthStyle.DREAM_ARPEGGIO -> exp(-stepT * 6.5)
                    else -> exp(-stepT * 4.5)
                }
                val melHarmonic = when (recipe.style) {
                    SynthStyle.SITAR_FUSION -> {
                        // Bright resonant sitar-like overtone shimmer
                        val bend = 1.0 + 0.012 * sin(2.0 * PI * 5.5 * t) * melDecay
                        val p = 2.0 * PI * melF * bend * t
                        (sin(p) * 0.50 + sin(p * 2.0) * 0.30 + sin(p * 3.0) * 0.22 + sin(p * 5.0) * 0.12)
                    }
                    SynthStyle.SYNTHWAVE_DRIVE -> {
                        val p = 2.0 * PI * melF * t
                        (sin(p) * 0.55 + sin(p * 2.0) * 0.28 + sin(p * 3.0) * 0.18)
                    }
                    SynthStyle.AMBIENT_BELLS -> {
                        val p = 2.0 * PI * melF * t
                        (sin(p) * 0.70 + sin(p * 2.76) * 0.22 + sin(p * 5.40) * 0.08)
                    }
                    else -> {
                        val p = 2.0 * PI * melF * t
                        (sin(p) * 0.72 + sin(p * 2.0) * 0.20 + sin(p * 3.0) * 0.08)
                    }
                } * melDecay * 0.30

                val melPanL = 0.5 + 0.35 * sin(2.0 * PI * t * 0.35)
                val melPanR = 1.0 - melPanL

                // Kick drum (pitch-drop sine) on beats
                val kickT = t % beatDuration
                val kickActive = when (recipe.style) {
                    SynthStyle.AMBIENT_BELLS -> (barT < beatDuration) || (barT >= beatDuration * 2.0 && barT < beatDuration * 3.0)
                    else -> true
                }
                val kick = if (kickActive && kickT < 0.16) {
                    val kFreq = 46.0 + 115.0 * exp(-kickT * 28.0)
                    val kEnv = exp(-kickT * 18.0)
                    val gain = if (recipe.style == SynthStyle.EPIC_PERCUSSION) 0.52 else 0.36
                    sin(2.0 * PI * kFreq * kickT) * kEnv * gain
                } else 0.0

                // Crisp hi-hat / shaker transient on eighth-notes (LFSR pseudo-noise)
                noiseSeed = (noiseSeed * 1103515245 + 12345) and 0x7fffffff
                val white = (noiseSeed.toDouble() / 0x7fffffff) * 2.0 - 1.0
                val hatT = t % (beatDuration / 2.0)
                val hat = if (hatT < 0.045) {
                    val hatGain = if (recipe.style == SynthStyle.AMBIENT_BELLS) 0.04 else 0.11
                    white * exp(-hatT * 75.0) * hatGain
                } else 0.0

                // Snare / clap accent on beats 2 & 4
                val beatInBar = ((t / beatDuration).toInt()) % 4
                val snare = if ((beatInBar == 1 || beatInBar == 3) && kickT < 0.11 &&
                    recipe.style != SynthStyle.AMBIENT_BELLS
                ) {
                    val sGain = if (recipe.style == SynthStyle.EPIC_PERCUSSION) 0.26 else 0.16
                    (white * 0.75 + sin(2.0 * PI * 195.0 * kickT) * 0.25) * exp(-kickT * 26.0) * sGain
                } else 0.0

                // Soft-clipping mastering warmth
                val rawL = (padL + bassWave + melHarmonic * melPanL + kick + hat + snare) * edgeEnv
                val rawR = (padR + bassWave + melHarmonic * melPanR + kick + hat * 0.9 + snare) * edgeEnv
                val sampleL = (tanh(rawL * 1.15) * 30500.0).toInt().coerceIn(-32767, 32767)
                val sampleR = (tanh(rawR * 1.15) * 30500.0).toInt().coerceIn(-32767, 32767)

                buffer[bufIdx++] = (sampleL and 0xFF).toByte()
                buffer[bufIdx++] = ((sampleL shr 8) and 0xFF).toByte()
                buffer[bufIdx++] = (sampleR and 0xFF).toByte()
                buffer[bufIdx++] = ((sampleR shr 8) and 0xFF).toByte()

                if (bufIdx >= buffer.size) {
                    out.write(buffer, 0, bufIdx)
                    bufIdx = 0
                }
            }

            if (bufIdx > 0) {
                out.write(buffer, 0, bufIdx)
            }
        }
    }

    private fun buildWavHeader(dataSize: Int): ByteArray {
        val totalSize = dataSize + 36
        val byteRate = SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8)
        val blockAlign = CHANNELS * (BITS_PER_SAMPLE / 8)
        val header = ByteArray(44)

        fun writeString(offset: Int, text: String) {
            for (i in text.indices) header[offset + i] = text[i].code.toByte()
        }

        fun writeIntLE(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
            header[offset + 2] = ((value shr 16) and 0xFF).toByte()
            header[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }

        fun writeShortLE(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }

        writeString(0, "RIFF")
        writeIntLE(4, totalSize)
        writeString(8, "WAVE")
        writeString(12, "fmt ")
        writeIntLE(16, 16) // PCM chunk size
        writeShortLE(20, 1) // AudioFormat = PCM
        writeShortLE(22, CHANNELS)
        writeIntLE(24, SAMPLE_RATE)
        writeIntLE(28, byteRate)
        writeShortLE(32, blockAlign)
        writeShortLE(34, BITS_PER_SAMPLE)
        writeString(36, "data")
        writeIntLE(40, dataSize)
        return header
    }
}
