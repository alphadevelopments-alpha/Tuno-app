package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState as PlatformPlaybackState
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.MainActivity
import com.example.R
import com.example.data.PosterCacheManager
import com.example.data.local.SongEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

class TunoPlaybackService : Service() {

    companion object {
        const val CHANNEL_ID = "tuno_playback_channel"
        const val NOTIFICATION_ID = 4109

        const val ACTION_SYNC = "com.example.tuno.action.SYNC"
        const val ACTION_PREVIOUS = "com.example.tuno.action.PREVIOUS"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.example.tuno.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.tuno.action.NEXT"
        const val ACTION_DISMISS = "com.example.tuno.action.DISMISS"

        const val EXTRA_OPEN_PLAYER = "com.example.tuno.extra.OPEN_PLAYER"

        private const val SUPPORTED_ACTIONS =
            PlatformPlaybackState.ACTION_PLAY or
                PlatformPlaybackState.ACTION_PAUSE or
                PlatformPlaybackState.ACTION_PLAY_PAUSE or
                PlatformPlaybackState.ACTION_SKIP_TO_NEXT or
                PlatformPlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlatformPlaybackState.ACTION_SEEK_TO or
                PlatformPlaybackState.ACTION_STOP
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var notificationManager: NotificationManager
    private lateinit var mediaSession: MediaSession
    private lateinit var imageLoader: ImageLoader

    private var isInForeground = false
    private var artworkJob: Job? = null
    private var loadedArtworkUri: String? = null
    private var loadedArtworkBitmap: Bitmap? = null

    // Track last published visual/session snapshots so 33ms UI ticks never flood notifications
    private var lastVisualKey: String? = null
    private var lastSessionSongId: Long? = null
    private var lastSessionPlaying: Boolean? = null
    private var lastSessionBuffering: Boolean? = null
    private var lastSessionDurationMs: Long = -1L
    private var lastSessionPositionMs: Long = -1L
    private var lastSessionUpdateElapsedMs: Long = 0L

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                TunoPlaybackController.audioPlayer.pause()
            }
        }
    }
    private var noisyReceiverRegistered = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NotificationManager::class.java)
        imageLoader = ImageLoader(applicationContext)
        createNotificationChannel()
        initMediaSession()
        registerNoisyReceiver()
        observePlaybackState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = TunoPlaybackController.audioPlayer
        when (intent?.action) {
            ACTION_PREVIOUS -> player.previousTrack()
            ACTION_TOGGLE_PLAY_PAUSE -> player.togglePlayPause()
            ACTION_NEXT -> player.nextTrack()
            ACTION_DISMISS -> {
                player.pause()
                stopForegroundCompat(removeNotification = true)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val currentState = player.state.value
        val currentSong = currentState.currentSong
        if (currentSong == null) {
            // Must still satisfy startForeground contract briefly if launched via startForegroundService
            if (!isInForeground) {
                val placeholder = buildEmptyStoppingNotification()
                promoteToForeground(placeholder)
            }
            stopForegroundCompat(removeNotification = true)
            stopSelf()
            return START_NOT_STICKY
        }

        // Immediately enter foreground on startForegroundService to comply with Android 12+ timing rules
        val notification = buildMediaNotification(currentSong, currentState, loadedArtworkBitmap)
        if (currentState.isPlaying || currentState.isBuffering || !isInForeground) {
            promoteToForeground(notification)
        } else {
            notificationManager.notify(NOTIFICATION_ID, notification)
        }

        syncMediaSessionAndNotification(currentState, force = true)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val cur = TunoPlaybackController.audioPlayer.state.value
        if (!cur.isPlaying && !cur.isBuffering) {
            stopForegroundCompat(removeNotification = true)
            stopSelf()
        }
    }

    override fun onDestroy() {
        artworkJob?.cancel()
        serviceScope.cancel()
        if (noisyReceiverRegistered) {
            try {
                unregisterReceiver(becomingNoisyReceiver)
            } catch (_: Exception) {
            }
            noisyReceiverRegistered = false
        }
        try {
            mediaSession.isActive = false
            mediaSession.release()
        } catch (_: Exception) {
        }
        stopForegroundCompat(removeNotification = true)
        super.onDestroy()
    }

    private fun initMediaSession() {
        val sessionActivityIntent = createOpenPlayerPendingIntent()
        mediaSession = MediaSession(this, "TunoMediaSession").apply {
            setSessionActivity(sessionActivityIntent)
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    TunoPlaybackController.audioPlayer.play()
                }

                override fun onPause() {
                    TunoPlaybackController.audioPlayer.pause()
                }

                override fun onSkipToNext() {
                    TunoPlaybackController.audioPlayer.nextTrack()
                }

                override fun onSkipToPrevious() {
                    TunoPlaybackController.audioPlayer.previousTrack()
                }

                override fun onSeekTo(pos: Long) {
                    TunoPlaybackController.audioPlayer.seekTo(pos)
                }

                override fun onStop() {
                    TunoPlaybackController.audioPlayer.pause()
                    stopForegroundCompat(removeNotification = true)
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    private fun registerNoisyReceiver() {
        try {
            val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(becomingNoisyReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(becomingNoisyReceiver, filter)
            }
            noisyReceiverRegistered = true
        } catch (_: Exception) {
        }
    }

    private fun observePlaybackState() {
        serviceScope.launch {
            TunoPlaybackController.audioPlayer.state.collect { playbackState ->
                if (playbackState.currentSong == null) {
                    if (isInForeground) {
                        stopForegroundCompat(removeNotification = true)
                    } else {
                        notificationManager.cancel(NOTIFICATION_ID)
                    }
                    stopSelf()
                } else {
                    syncMediaSessionAndNotification(playbackState, force = false)
                }
            }
        }
    }

    private fun syncMediaSessionAndNotification(
        playbackState: PlaybackState,
        force: Boolean
    ) {
        val song = playbackState.currentSong ?: return
        val nowElapsed = SystemClock.elapsedRealtime()

        // 1. Update MediaSession PlaybackState when state changes OR position jumped (user sought)
        val expectedPos = if (lastSessionPlaying == true && lastSessionPositionMs >= 0L) {
            lastSessionPositionMs + (nowElapsed - lastSessionUpdateElapsedMs)
        } else {
            lastSessionPositionMs
        }
        val positionJumped = lastSessionPositionMs < 0L || abs(playbackState.positionMs - expectedPos) > 1500L
        val sessionStateChanged = force ||
            lastSessionSongId != song.id ||
            lastSessionPlaying != playbackState.isPlaying ||
            lastSessionBuffering != playbackState.isBuffering ||
            lastSessionDurationMs != playbackState.durationMs ||
            positionJumped

        if (sessionStateChanged) {
            val platformStateCode = when {
                playbackState.isBuffering -> PlatformPlaybackState.STATE_BUFFERING
                playbackState.isPlaying -> PlatformPlaybackState.STATE_PLAYING
                else -> PlatformPlaybackState.STATE_PAUSED
            }
            val speed = if (playbackState.isPlaying && !playbackState.isBuffering) 1.0f else 0.0f
            val platformPlaybackState = PlatformPlaybackState.Builder()
                .setActions(SUPPORTED_ACTIONS)
                .setState(platformStateCode, playbackState.positionMs, speed, nowElapsed)
                .build()
            mediaSession.setPlaybackState(platformPlaybackState)

            lastSessionSongId = song.id
            lastSessionPlaying = playbackState.isPlaying
            lastSessionBuffering = playbackState.isBuffering
            lastSessionDurationMs = playbackState.durationMs
            lastSessionPositionMs = playbackState.positionMs
            lastSessionUpdateElapsedMs = nowElapsed
        }

        // 2. Load artwork if track poster changed
        if (loadedArtworkUri != song.posterUri) {
            loadedArtworkUri = song.posterUri
            loadedArtworkBitmap = null
            loadArtworkAsync(song)
        }

        // 3. Rebuild MediaMetadata + Notification only when visual metadata or play state changes
        val visualKey = "${song.id}|${song.songTitle}|${song.singerName}|${song.movieTitle}|" +
            "${song.albumTitle}|${song.posterUri}|${playbackState.durationMs}|" +
            "${playbackState.isPlaying}|${playbackState.isBuffering}|${loadedArtworkBitmap != null}"

        if (force || visualKey != lastVisualKey) {
            lastVisualKey = visualKey
            publishMetadata(song, playbackState.durationMs, loadedArtworkBitmap)
            val notification = buildMediaNotification(song, playbackState, loadedArtworkBitmap)

            if (playbackState.isPlaying || playbackState.isBuffering) {
                promoteToForeground(notification)
            } else {
                if (isInForeground) {
                    stopForegroundCompat(removeNotification = false)
                }
                notificationManager.notify(NOTIFICATION_ID, notification)
            }
        }
    }

    private fun publishMetadata(song: SongEntity, durationMs: Long, artwork: Bitmap?) {
        val subtitle = song.singerName.ifBlank { song.movieTitle.ifBlank { "Tuno Music" } }
        val builder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, song.id.toString())
            .putString(MediaMetadata.METADATA_KEY_TITLE, song.songTitle)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, subtitle)
            .putString(
                MediaMetadata.METADATA_KEY_ALBUM,
                song.albumTitle.ifBlank { song.movieTitle }
            )
            .putLong(MediaMetadata.METADATA_KEY_DURATION, durationMs.coerceAtLeast(1000L))

        if (artwork != null) {
            builder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, artwork)
            builder.putBitmap(MediaMetadata.METADATA_KEY_ART, artwork)
        }
        mediaSession.setMetadata(builder.build())
    }

    private fun loadArtworkAsync(song: SongEntity) {
        artworkJob?.cancel()
        val targetUri = song.posterUri
        artworkJob = serviceScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                decodePosterBitmap(targetUri)
            }
            if (loadedArtworkUri == targetUri && bitmap != null) {
                loadedArtworkBitmap = bitmap
                val latestState = TunoPlaybackController.audioPlayer.state.value
                if (latestState.currentSong?.posterUri == targetUri) {
                    syncMediaSessionAndNotification(latestState, force = true)
                }
            }
        }
    }

    private suspend fun decodePosterBitmap(posterUri: String): Bitmap? {
        val dataModel: Any = when {
            posterUri == "res://img_poster_midnight_monsoon" -> R.drawable.img_poster_midnight_monsoon_1796745102024
            posterUri == "res://img_poster_solar_eclipse" -> R.drawable.img_poster_solar_eclipse_1796745099214
            posterUri == "res://img_poster_velvet_horizon" -> R.drawable.img_poster_velvet_horizon_1796745101864
            posterUri == "res://img_poster_crimson_raga" -> R.drawable.img_poster_crimson_raga_1796745103485
            PosterCacheManager.isRemoteUrl(posterUri) -> {
                PosterCacheManager.getCachedFile(applicationContext, posterUri)
                    ?: PosterCacheManager.ensureCachedFromUrl(applicationContext, posterUri)
                    ?: posterUri
            }
            posterUri.isNotBlank() && File(posterUri).exists() -> File(posterUri)
            else -> return null
        }

        return try {
            val request = ImageRequest.Builder(applicationContext)
                .data(dataModel)
                .size(512, 512)
                .allowHardware(false)
                .build()
            val result = imageLoader.execute(request)
            val drawable = (result as? SuccessResult)?.drawable
            (drawable as? BitmapDrawable)?.bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun buildMediaNotification(
        song: SongEntity,
        playbackState: PlaybackState,
        artwork: Bitmap?
    ): Notification {
        val subtitle = song.singerName.ifBlank { song.movieTitle.ifBlank { "Tuno" } }
        val playPauseIconRes = if (playbackState.isPlaying) {
            R.drawable.ic_notif_pause
        } else {
            R.drawable.ic_notif_play
        }
        val playPauseTitle = if (playbackState.isPlaying) "Pause" else "Play"

        val prevAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notif_previous),
            "Previous",
            createServicePendingIntent(ACTION_PREVIOUS, 101)
        ).build()

        val playPauseAction = Notification.Action.Builder(
            Icon.createWithResource(this, playPauseIconRes),
            playPauseTitle,
            createServicePendingIntent(ACTION_TOGGLE_PLAY_PAUSE, 102)
        ).build()

        val nextAction = Notification.Action.Builder(
            Icon.createWithResource(this, R.drawable.ic_notif_next),
            "Next",
            createServicePendingIntent(ACTION_NEXT, 103)
        ).build()

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setSmallIcon(R.drawable.ic_tuno_notification)
            .setContentTitle(song.songTitle)
            .setContentText(subtitle)
            .setSubText(song.albumTitle.ifBlank { song.movieTitle }.takeIf { it.isNotBlank() })
            .setContentIntent(createOpenPlayerPendingIntent())
            .setDeleteIntent(createServicePendingIntent(ACTION_DISMISS, 104))
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(playbackState.isPlaying || playbackState.isBuffering)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .setStyle(mediaStyle)

        if (artwork != null) {
            builder.setLargeIcon(artwork)
        }

        return builder.build()
    }

    private fun buildEmptyStoppingNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setSmallIcon(R.drawable.ic_tuno_notification)
            .setContentTitle("Tuno")
            .setContentText("Preparing playback")
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createServicePendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, TunoPlaybackService::class.java).apply {
            this.action = action
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getService(this, requestCode, intent, flags)
    }

    private fun createOpenPlayerPendingIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(this, 200, intent, flags)
    }

    private fun promoteToForeground(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isInForeground = true
        } catch (_: Exception) {
            // Fall back to regular notification if foreground promotion is restricted
            try {
                notificationManager.notify(NOTIFICATION_ID, notification)
            } catch (_: Exception) {
            }
        }
    }

    private fun stopForegroundCompat(removeNotification: Boolean) {
        try {
            val flag = if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH
            stopForeground(flag)
            if (removeNotification) {
                notificationManager.cancel(NOTIFICATION_ID)
            }
        } catch (_: Exception) {
        }
        isInForeground = false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Now Playing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows the currently playing track and playback controls on the lockscreen and notification shade."
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }
}
