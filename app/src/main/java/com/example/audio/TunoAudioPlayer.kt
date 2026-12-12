package com.example.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.data.local.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class RepeatMode {
    OFF, ALL, ONE
}

data class PlaybackState(
    val currentSong: SongEntity? = null,
    val queue: List<SongEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val spectrumBars: List<Float> = List(AudioSpectrumAnalyzer.BAND_COUNT) { 0.08f },
    val errorMessage: String? = null
)

class TunoAudioPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var analysisJob: Job? = null

    private var activeTimeline: AudioSpectrumAnalyzer.SpectralTimeline? = null
    private val smoothedBars = FloatArray(AudioSpectrumAnalyzer.BAND_COUNT) { 0.08f }

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun syncSongMetadata(songs: List<SongEntity>) {
        val byId = songs.associateBy { it.id }
        _state.update { cur ->
            val updatedCurrent = cur.currentSong?.let { byId[it.id] ?: it }
            val updatedQueue = cur.queue.mapNotNull { byId[it.id] }
            cur.copy(
                currentSong = updatedCurrent,
                queue = if (updatedQueue.isNotEmpty()) updatedQueue else songs
            )
        }
    }

    fun playSong(song: SongEntity, queue: List<SongEntity>) {
        val effectiveQueue = if (queue.any { it.id == song.id }) queue else listOf(song) + queue
        _state.update {
            it.copy(
                currentSong = song,
                queue = effectiveQueue,
                positionMs = 0L,
                durationMs = song.durationMs.coerceAtLeast(1000L),
                errorMessage = null
            )
        }
        prepareAndStart(song)
    }

    private fun prepareAndStart(song: SongEntity) {
        releasePlayer()
        activeTimeline = null
        analysisJob?.cancel()

        val isRemoteUrl = song.audioPath.startsWith("https://", ignoreCase = true) ||
            song.audioPath.startsWith("http://", ignoreCase = true)

        if (!isRemoteUrl && !File(song.audioPath).exists()) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Audio file not found for ${song.songTitle}."
                )
            }
            return
        }

        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = isRemoteUrl,
                errorMessage = null
            )
        }

        // Launch asynchronous spectral extraction only for local audio files
        if (!isRemoteUrl) {
            analysisJob = scope.launch {
                val timeline = AudioSpectrumAnalyzer.analyzeAudioFile(song.audioPath)
                if (_state.value.currentSong?.id == song.id) {
                    activeTimeline = timeline
                }
            }
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(song.audioPath)
                setOnPreparedListener { player ->
                    val realDuration = player.duration.toLong().coerceAtLeast(song.durationMs)
                    player.start()
                    _state.update {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = realDuration,
                            positionMs = 0L,
                            errorMessage = null
                        )
                    }
                    startTicker()
                }
                setOnInfoListener { _, what, _ ->
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            _state.update { it.copy(isBuffering = true) }
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            _state.update { it.copy(isBuffering = false) }
                        }
                    }
                    false
                }
                setOnCompletionListener {
                    handleTrackCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Unable to stream or decode audio track."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.localizedMessage ?: "Audio playback error"
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val cur = _state.value
        if (mp == null) {
            cur.currentSong?.let { playSong(it, cur.queue) }
            return
        }
        try {
            if (mp.isPlaying) {
                pause()
            } else {
                play()
            }
        } catch (_: IllegalStateException) {
            cur.currentSong?.let { playSong(it, cur.queue) }
        }
    }

    fun play() {
        val mp = mediaPlayer
        val cur = _state.value
        if (mp == null) {
            cur.currentSong?.let { playSong(it, cur.queue) }
            return
        }
        try {
            if (!mp.isPlaying) {
                mp.start()
                _state.update { it.copy(isPlaying = true) }
                startTicker()
            }
        } catch (_: IllegalStateException) {
            cur.currentSong?.let { playSong(it, cur.queue) }
        }
    }

    fun pause() {
        val mp = mediaPlayer ?: return
        try {
            if (mp.isPlaying) {
                mp.pause()
                _state.update { it.copy(isPlaying = false) }
            }
        } catch (_: IllegalStateException) {
            _state.update { it.copy(isPlaying = false) }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        try {
            mediaPlayer?.seekTo(clamped.toInt())
        } catch (_: Exception) {
        }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun nextTrack() {
        val cur = _state.value
        val list = cur.queue
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == cur.currentSong?.id }
        val nextSong = if (cur.shuffleEnabled && list.size > 1) {
            val candidates = list.filterIndexed { index, _ -> index != currentIdx }
            candidates[Random.nextInt(candidates.size)]
        } else {
            val nextIdx = if (currentIdx < 0) 0 else (currentIdx + 1) % list.size
            list[nextIdx]
        }
        playSong(nextSong, list)
    }

    fun previousTrack() {
        val cur = _state.value
        if (cur.positionMs > 3000L) {
            seekTo(0L)
            return
        }
        val list = cur.queue
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == cur.currentSong?.id }
        val prevIdx = when {
            currentIdx <= 0 -> list.lastIndex
            else -> currentIdx - 1
        }
        playSong(list[prevIdx], list)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update { cur ->
            val next = when (cur.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            cur.copy(repeatMode = next)
        }
    }

    fun stopAndClear() {
        tickerJob?.cancel()
        analysisJob?.cancel()
        releasePlayer()
        activeTimeline = null
        for (i in smoothedBars.indices) smoothedBars[i] = 0.08f
        _state.value = PlaybackState()
    }

    private fun handleTrackCompletion() {
        val cur = _state.value
        when (cur.repeatMode) {
            RepeatMode.ONE -> {
                cur.currentSong?.let { playSong(it, cur.queue) }
            }
            RepeatMode.ALL -> {
                nextTrack()
            }
            RepeatMode.OFF -> {
                val idx = cur.queue.indexOfFirst { it.id == cur.currentSong?.id }
                if (idx >= 0 && idx < cur.queue.lastIndex) {
                    nextTrack()
                } else {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            positionMs = it.durationMs,
                            spectrumBars = List(AudioSpectrumAnalyzer.BAND_COUNT) { 0.08f }
                        )
                    }
                }
            }
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                val playing = try {
                    mp?.isPlaying == true
                } catch (_: Exception) {
                    false
                }

                val pos = try {
                    mp?.currentPosition?.toLong() ?: _state.value.positionMs
                } catch (_: Exception) {
                    _state.value.positionMs
                }

                val targetBars = if (playing) {
                    activeTimeline?.sampleAt(pos) ?: synthesizeFallbackSpectrum(pos)
                } else {
                    List(AudioSpectrumAnalyzer.BAND_COUNT) { 0.08f }
                }

                // Fast attack, smooth decay interpolation for liquid equalizer motion
                for (i in smoothedBars.indices) {
                    val target = targetBars[i]
                    val prev = smoothedBars[i]
                    val alpha = if (target > prev) 0.55f else 0.24f
                    smoothedBars[i] = prev + (target - prev) * alpha
                }

                _state.update { cur ->
                    cur.copy(
                        isPlaying = playing,
                        positionMs = pos.coerceIn(0L, cur.durationMs.coerceAtLeast(1L)),
                        spectrumBars = smoothedBars.toList()
                    )
                }

                if (!playing && smoothedBars.all { it < 0.095f }) {
                    break
                }
                delay(33L)
            }
        }
    }

    private fun synthesizeFallbackSpectrum(positionMs: Long): List<Float> {
        val t = positionMs / 1000.0
        return List(AudioSpectrumAnalyzer.BAND_COUNT) { idx ->
            val phase = idx * 0.42
            val beat = abs(sin(PI * t * 1.85)).toFloat()
            val wave = (0.5f + 0.5f * sin(t * (3.2 + idx * 0.25) + phase).toFloat())
            val bassWeight = if (idx < 6) 0.35f * beat else 0.15f * beat
            (0.14f + wave * 0.58f + bassWeight).coerceIn(0.10f, 0.98f)
        }
    }

    private fun releasePlayer() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }
}
