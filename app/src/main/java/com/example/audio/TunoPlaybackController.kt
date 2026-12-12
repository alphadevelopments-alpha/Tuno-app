package com.example.audio

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-scoped holder sharing the single TunoAudioPlayer instance between
 * TunoViewModel (UI) and TunoPlaybackService (lockscreen + notification controls).
 */
object TunoPlaybackController {
    val audioPlayer: TunoAudioPlayer = TunoAudioPlayer()

    private val _openPlayerSignal = MutableStateFlow(0)
    val openPlayerSignal: StateFlow<Int> = _openPlayerSignal.asStateFlow()

    fun requestOpenFullPlayer() {
        _openPlayerSignal.value += 1
    }

    fun ensureServiceRunning(context: Context) {
        if (audioPlayer.state.value.currentSong == null) return
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, TunoPlaybackService::class.java).apply {
            action = TunoPlaybackService.ACTION_SYNC
        }
        try {
            ContextCompat.startForegroundService(appCtx, intent)
        } catch (_: Exception) {
            // Gracefully ignore background FGS start restrictions on strict OEMs
        }
    }

    fun stopService(context: Context) {
        val appCtx = context.applicationContext
        try {
            appCtx.stopService(Intent(appCtx, TunoPlaybackService::class.java))
        } catch (_: Exception) {
        }
    }
}
