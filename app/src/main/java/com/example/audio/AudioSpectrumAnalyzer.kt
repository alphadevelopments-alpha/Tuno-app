package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Extracts a time-indexed 24-band spectral envelope directly from WAV or compressed (MP3/M4A/OGG)
 * audio files without needing RECORD_AUDIO permission, enabling crisp real-time beat-synced
 * 4-border equalizer visuals on every Android device and emulator.
 */
object AudioSpectrumAnalyzer {

    const val BAND_COUNT = 24
    const val FRAMES_PER_SECOND = 25

    data class SpectralTimeline(
        val framesPerSecond: Int,
        val frames: List<FloatArray>
    ) {
        fun sampleAt(positionMs: Long): List<Float> {
            if (frames.isEmpty()) return List(BAND_COUNT) { 0.12f }
            val exactFrame = ((positionMs / 1000.0) * framesPerSecond).toInt()
                .coerceIn(0, frames.lastIndex)
            return frames[exactFrame].toList()
        }
    }

    // Logarithmically spaced center frequencies from 55 Hz (sub-bass) to 8500 Hz (air/treble)
    private val bandFrequencies: DoubleArray = DoubleArray(BAND_COUNT) { idx ->
        val minF = 55.0
        val maxF = 8500.0
        minF * (maxF / minF).pow(idx.toDouble() / (BAND_COUNT - 1))
    }

    suspend fun analyzeAudioFile(path: String): SpectralTimeline? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists() || file.length() < 128L) return@withContext null

        return@withContext try {
            if (file.extension.equals("wav", ignoreCase = true)) {
                analyzeWavFile(file)
            } else {
                analyzeCompressedFile(file)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun analyzeWavFile(file: File): SpectralTimeline? {
        return RandomAccessFile(file, "r").use { raf ->
            if (raf.length() < 44) return null
            val header = ByteArray(44)
            raf.readFully(header)
            if (String(header, 0, 4) != "RIFF" || String(header, 8, 4) != "WAVE") return null

            val channels = ((header[23].toInt() and 0xFF) shl 8) or (header[22].toInt() and 0xFF)
            val sampleRate = ((header[27].toInt() and 0xFF) shl 24) or
                ((header[26].toInt() and 0xFF) shl 16) or
                ((header[25].toInt() and 0xFF) shl 8) or
                (header[24].toInt() and 0xFF)
            val bitsPerSample = ((header[35].toInt() and 0xFF) shl 8) or (header[34].toInt() and 0xFF)
            if (sampleRate <= 0 || channels <= 0 || bitsPerSample != 16) return null

            val bytesPerFrame = channels * 2
            val dataBytes = (raf.length() - 44).toInt().coerceAtLeast(0)
            val totalSamples = dataBytes / bytesPerFrame
            val samplesPerStep = (sampleRate / FRAMES_PER_SECOND).coerceAtLeast(128)
            val windowSize = 256
            val readBuf = ByteArray(windowSize * bytesPerFrame)
            val monoWindow = DoubleArray(windowSize)
            val hann = DoubleArray(windowSize) { i ->
                0.5 * (1.0 - cos(2.0 * PI * i / (windowSize - 1)))
            }

            val frames = ArrayList<FloatArray>((totalSamples / samplesPerStep) + 1)
            var sampleOffset = 0

            while (sampleOffset + windowSize <= totalSamples) {
                raf.seek(44L + sampleOffset.toLong() * bytesPerFrame)
                val read = raf.read(readBuf)
                if (read < readBuf.size) break

                for (i in 0 until windowSize) {
                    val bIdx = i * bytesPerFrame
                    val lo = readBuf[bIdx].toInt() and 0xFF
                    val hi = readBuf[bIdx + 1].toInt()
                    val sample = ((hi shl 8) or lo) / 32768.0
                    monoWindow[i] = sample * hann[i]
                }

                frames.add(computeGoertzelBands(monoWindow, sampleRate))
                sampleOffset += samplesPerStep
            }

            normalizeTimeline(frames)
        }
    }

    private fun analyzeCompressedFile(file: File): SpectralTimeline? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = if (trackFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            val channels = if (trackFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(trackFormat, null, null, 0)
                start()
            }

            val samplesPerStep = (sampleRate / FRAMES_PER_SECOND).coerceAtLeast(256)
            val windowSize = 256
            val monoWindow = DoubleArray(windowSize)
            val hann = DoubleArray(windowSize) { i ->
                0.5 * (1.0 - cos(2.0 * PI * i / (windowSize - 1)))
            }
            val frames = ArrayList<FloatArray>()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var accumulated = 0
            var windowFill = 0
            val maxFrames = FRAMES_PER_SECOND * 300 // Cap at 5 minutes of pre-analysis

            while (!outputDone && frames.size < maxFrames) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.asShortBuffer()
                        val stride = channels.coerceAtLeast(1)
                        var idx = 0
                        val limit = shortBuf.remaining()
                        while (idx < limit && frames.size < maxFrames) {
                            val mono = shortBuf.get(idx) / 32768.0
                            idx += stride
                            if (windowFill < windowSize) {
                                monoWindow[windowFill] = mono * hann[windowFill]
                                windowFill++
                            }
                            accumulated++
                            if (accumulated >= samplesPerStep) {
                                if (windowFill >= windowSize) {
                                    frames.add(computeGoertzelBands(monoWindow, sampleRate))
                                }
                                accumulated = 0
                                windowFill = 0
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            if (frames.isEmpty()) null else normalizeTimeline(frames)
        } catch (_: Exception) {
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    private fun computeGoertzelBands(samples: DoubleArray, sampleRate: Int): FloatArray {
        val result = FloatArray(BAND_COUNT)
        val n = samples.size
        for (b in 0 until BAND_COUNT) {
            val targetFreq = bandFrequencies[b].coerceAtMost(sampleRate * 0.45)
            val omega = 2.0 * PI * targetFreq / sampleRate
            val coeff = 2.0 * cos(omega)
            var s0: Double
            var s1 = 0.0
            var s2 = 0.0
            for (i in 0 until n) {
                s0 = samples[i] + coeff * s1 - s2
                s2 = s1
                s1 = s0
            }
            val power = (s1 * s1 + s2 * s2 - coeff * s1 * s2).coerceAtLeast(0.0)
            val magnitude = sqrt(power) / (n * 0.35)
            // Log compression for natural audio-reactive meter dynamics
            result[b] = ln(1.0 + magnitude * 8.5).toFloat()
        }
        return result
    }

    private fun normalizeTimeline(frames: List<FloatArray>): SpectralTimeline {
        var peak = 0.001f
        for (frame in frames) {
            for (v in frame) {
                if (v > peak) peak = v
            }
        }
        val scale = 1.0f / (peak * 0.92f)
        val normalized = frames.map { frame ->
            FloatArray(BAND_COUNT) { idx ->
                val boosted = (frame[idx] * scale).coerceIn(0.06f, 1.0f)
                boosted
            }
        }
        return SpectralTimeline(FRAMES_PER_SECOND, normalized)
    }
}
