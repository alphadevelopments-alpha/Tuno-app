package com.example.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import com.example.audio.DemoAudioGenerator
import com.example.data.local.AlbumEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.SongEntity
import com.example.data.local.TunoDao
import com.example.data.local.TunoMetadataOptions
import com.example.data.remote.SupabaseCloudService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

data class PickedMediaInfo(
    val storedPath: String,
    val displayName: String,
    val durationMs: Long = 0L,
    val formattedDuration: String = ""
)

data class NewSongDraft(
    val movieTitle: String,
    val songTitle: String,
    val actorName: String,
    val actressName: String,
    val musicDirector: String,
    val singerName: String,
    val language: String = "",
    val genre: String = "",
    val releaseYear: String = "",
    val trackType: String = TunoMetadataOptions.TYPE_NORMAL_SONG,
    val durationText: String,
    val durationMs: Long,
    val audioPath: String,
    val posterUri: String
)

class TunoRepository(
    private val context: Context,
    private val dao: TunoDao,
    private val cloudService: SupabaseCloudService = SupabaseCloudService()
) {
    val isCloudConfigured: Boolean
        get() = cloudService.isConfigured

    val allSongs: Flow<List<SongEntity>> = dao.observeAllSongs()
    val likedSongs: Flow<List<SongEntity>> = dao.observeLikedSongs()
    val downloadedSongs: Flow<List<SongEntity>> = dao.observeDownloadedSongs()
    val allAlbums: Flow<List<AlbumEntity>> = dao.observeAllAlbums()
    val allPlaylists: Flow<List<PlaylistEntity>> = dao.observeAllPlaylists()
    val allPlaylistCrossRefs: Flow<List<PlaylistSongCrossRef>> = dao.observeAllPlaylistCrossRefs()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val demoFiles = DemoAudioGenerator.ensureDemoTracksGenerated(context)
        if (dao.getSongCount() > 0) return@withContext

        val now = System.currentTimeMillis()
        val monsoonAlbumId = dao.insertAlbum(
            AlbumEntity(
                title = "Midnight Monsoon (Original Motion Picture Soundtrack)",
                coverUri = "res://img_poster_midnight_monsoon",
                movieTitle = "Midnight Monsoon",
                musicDirector = "A. R. Rahman",
                isAdminUpload = false,
                createdAt = now - 6000L
            )
        )
        val horizonAlbumId = dao.insertAlbum(
            AlbumEntity(
                title = "Velvet Horizon: Neon Sessions",
                coverUri = "res://img_poster_velvet_horizon",
                movieTitle = "Velvet Horizon",
                musicDirector = "Anirudh Ravichander",
                isAdminUpload = false,
                createdAt = now - 5000L
            )
        )

        val seedSongs = listOf(
            SongEntity(
                albumId = monsoonAlbumId,
                albumTitle = "Midnight Monsoon (OST)",
                movieTitle = "Midnight Monsoon",
                songTitle = "Baarish Ki Dhun",
                actorName = "Ranbir Kapoor",
                actressName = "Triptii Dimri",
                musicDirector = "A. R. Rahman",
                singerName = "Arijit Singh & Shreya Ghoshal",
                language = "Hindi",
                genre = "Love / Romantic",
                releaseYear = "2024",
                trackType = TunoMetadataOptions.TYPE_NORMAL_SONG,
                durationText = "00:32",
                durationMs = 32_000L,
                audioPath = demoFiles["baarish_ki_dhun.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_midnight_monsoon",
                isLiked = true,
                createdAt = now - 1000L
            ),
            SongEntity(
                albumId = monsoonAlbumId,
                albumTitle = "Midnight Monsoon (OST)",
                movieTitle = "Midnight Monsoon",
                songTitle = "Neela Aasmaan",
                actorName = "Ranbir Kapoor",
                actressName = "Triptii Dimri",
                musicDirector = "A. R. Rahman",
                singerName = "Jubin Nautiyal",
                language = "Hindi",
                genre = "Melody",
                releaseYear = "2024",
                trackType = TunoMetadataOptions.TYPE_NORMAL_SONG,
                durationText = "00:30",
                durationMs = 30_000L,
                audioPath = demoFiles["neela_aasmaan.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_midnight_monsoon",
                isLiked = false,
                createdAt = now - 2000L
            ),
            SongEntity(
                albumId = null,
                albumTitle = "Surya Grahan",
                movieTitle = "Surya Grahan",
                songTitle = "Surya Tandav",
                actorName = "Prabhas",
                actressName = "Deepika Padukone",
                musicDirector = "M. M. Keeravani",
                singerName = "Kaala Bhairava & Siddharth",
                language = "Telugu",
                genre = "Mass / Hero Elevation",
                releaseYear = "2025",
                trackType = TunoMetadataOptions.TYPE_BGM_RINGTONE,
                durationText = "00:30",
                durationMs = 30_000L,
                audioPath = demoFiles["surya_tandav.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_solar_eclipse",
                isLiked = true,
                createdAt = now - 3000L
            ),
            SongEntity(
                albumId = horizonAlbumId,
                albumTitle = "Velvet Horizon: Neon Sessions",
                movieTitle = "Velvet Horizon",
                songTitle = "Neon Mirage",
                actorName = "Hrithik Roshan",
                actressName = "Kiara Advani",
                musicDirector = "Anirudh Ravichander",
                singerName = "Jonita Gandhi & The Weeknd",
                language = "Tamil",
                genre = "Dance / Party",
                releaseYear = "2025",
                trackType = TunoMetadataOptions.TYPE_NORMAL_SONG,
                durationText = "00:32",
                durationMs = 32_000L,
                audioPath = demoFiles["neon_mirage.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_velvet_horizon",
                isLiked = false,
                createdAt = now - 4000L
            ),
            SongEntity(
                albumId = null,
                albumTitle = "Royal Darbar",
                movieTitle = "Royal Darbar",
                songTitle = "Raga Stardust",
                actorName = "Vicky Kaushal",
                actressName = "Alia Bhatt",
                musicDirector = "Pritam",
                singerName = "Sonu Nigam & Shilpa Rao",
                language = "Kannada",
                genre = "Devotional",
                releaseYear = "2023",
                trackType = TunoMetadataOptions.TYPE_NORMAL_SONG,
                durationText = "00:30",
                durationMs = 30_000L,
                audioPath = demoFiles["raga_stardust.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_crimson_raga",
                isLiked = false,
                createdAt = now - 5000L
            ),
            SongEntity(
                albumId = horizonAlbumId,
                albumTitle = "Velvet Horizon: Neon Sessions",
                movieTitle = "Velvet Horizon",
                songTitle = "Echoes of Dawn",
                actorName = "Hrithik Roshan",
                actressName = "Kiara Advani",
                musicDirector = "Anirudh Ravichander",
                singerName = "Armaan Malik",
                language = "Malayalam",
                genre = "Smooth",
                releaseYear = "2025",
                trackType = TunoMetadataOptions.TYPE_BGM_RINGTONE,
                durationText = "00:28",
                durationMs = 28_000L,
                audioPath = demoFiles["echoes_of_dawn.wav"]?.absolutePath.orEmpty(),
                posterUri = "res://img_poster_velvet_horizon",
                isLiked = false,
                createdAt = now - 6000L
            )
        )

        val ids = dao.insertSongs(seedSongs)
        val playlistId = dao.insertPlaylist(
            PlaylistEntity(name = "Late Night Drives", createdAt = now - 500L)
        )
        if (ids.size >= 4) {
            dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, ids[0], now - 400L))
            dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, ids[3], now - 300L))
        }
    }

    /**
     * Pulls all cloud albums and songs from Supabase and merges them into Room
     * while preserving local Likes and custom playlists.
     */
    suspend fun syncFromCloud(): Result<Int> = withContext(Dispatchers.IO) {
        if (!cloudService.isConfigured) {
            return@withContext Result.success(0)
        }
        try {
            val remoteAlbums = cloudService.fetchAllAlbums()
            val remoteSongs = cloudService.fetchAllSongs()

            val albumLocalIdByCloudId = mutableMapOf<String, Long>()
            for (album in remoteAlbums) {
                val existing = dao.getAlbumByCloudId(album.id)
                val localId = if (existing != null) {
                    dao.updateAlbum(
                        existing.copy(
                            title = album.title,
                            coverUri = album.coverUrl.ifBlank { existing.coverUri },
                            movieTitle = album.movieTitle,
                            musicDirector = album.musicDirector
                        )
                    )
                    existing.id
                } else {
                    dao.insertAlbum(
                        AlbumEntity(
                            cloudId = album.id,
                            title = album.title,
                            coverUri = album.coverUrl,
                            movieTitle = album.movieTitle,
                            musicDirector = album.musicDirector,
                            isAdminUpload = true,
                            createdAt = album.createdAt
                        )
                    )
                }
                albumLocalIdByCloudId[album.id] = localId
            }

            // Remove locally cached cloud albums that admin deleted from cloud
            val activeRemoteAlbumIds = remoteAlbums.map { it.id }.toSet()
            val cachedCloudAlbums = dao.getAllCloudAlbums()
            for (cachedAlbum in cachedCloudAlbums) {
                if (cachedAlbum.cloudId != null && cachedAlbum.cloudId !in activeRemoteAlbumIds) {
                    dao.deleteSongsByAlbumId(cachedAlbum.id)
                    dao.deleteAlbumById(cachedAlbum.id)
                }
            }

            val activeRemoteSongIds = remoteSongs.map { it.id }.toSet()
            for (song in remoteSongs) {
                val mappedAlbumId = song.albumCloudId?.let { albumLocalIdByCloudId[it] }
                val existing = dao.getSongByCloudId(song.id)
                if (existing != null) {
                    dao.updateSong(
                        existing.copy(
                            albumId = mappedAlbumId,
                            albumTitle = song.albumTitle,
                            movieTitle = song.movieTitle,
                            songTitle = song.songTitle,
                            actorName = song.actorName,
                            actressName = song.actressName,
                            musicDirector = song.musicDirector,
                            singerName = song.singerName,
                            language = song.language,
                            genre = song.genre,
                            releaseYear = song.releaseYear,
                            trackType = song.trackType,
                            durationText = song.durationText,
                            durationMs = song.durationMs,
                            audioPath = song.audioUrl,
                            posterUri = song.posterUrl.ifBlank { existing.posterUri }
                        )
                    )
                } else {
                    dao.insertSong(
                        SongEntity(
                            cloudId = song.id,
                            albumId = mappedAlbumId,
                            albumTitle = song.albumTitle,
                            movieTitle = song.movieTitle,
                            songTitle = song.songTitle,
                            actorName = song.actorName,
                            actressName = song.actressName,
                            musicDirector = song.musicDirector,
                            singerName = song.singerName,
                            language = song.language,
                            genre = song.genre,
                            releaseYear = song.releaseYear,
                            trackType = song.trackType,
                            durationText = song.durationText,
                            durationMs = song.durationMs,
                            audioPath = song.audioUrl,
                            posterUri = song.posterUrl,
                            isLiked = false,
                            isAdminUpload = true,
                            createdAt = song.createdAt
                        )
                    )
                }
            }

            // Remove locally cached cloud songs that admin deleted from cloud
            val cachedCloudSongs = dao.getAllCloudSongs()
            for (cached in cachedCloudSongs) {
                if (cached.cloudId != null && cached.cloudId !in activeRemoteSongIds) {
                    dao.deleteSongById(cached.id)
                }
            }

            // Permanently cache all remote posters locally so they remain visible when offline
            val posterUrls = buildSet {
                remoteAlbums.forEach { if (PosterCacheManager.isRemoteUrl(it.coverUrl)) add(it.coverUrl) }
                remoteSongs.forEach { if (PosterCacheManager.isRemoteUrl(it.posterUrl)) add(it.posterUrl) }
            }
            for (url in posterUrls) {
                PosterCacheManager.ensureCachedFromUrl(context, url)
            }

            Result.success(remoteSongs.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleLike(songId: Long, currentlyLiked: Boolean) {
        dao.updateSongLiked(songId, !currentlyLiked)
    }

    suspend fun uploadSingleSong(
        draft: NewSongDraft,
        onStatus: (String) -> Unit = {}
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val durationMs = parseDurationToMs(draft.durationText).takeIf { it > 0L }
                ?: draft.durationMs.takeIf { it > 0L }
                ?: 180_000L
            val formatted = draft.durationText.ifBlank { formatDurationMs(durationMs) }
            val now = System.currentTimeMillis()

            if (cloudService.isConfigured) {
                onStatus("Uploading audio to cloud…")
                val audioUrl = cloudService.uploadMediaFile(
                    file = File(draft.audioPath),
                    folder = "audio",
                    isAudio = true
                )
                val posterUrl = if (draft.posterUri.isNotBlank() && File(draft.posterUri).exists()) {
                    onStatus("Uploading song poster…")
                    val localPosterFile = File(draft.posterUri)
                    val uploadedUrl = cloudService.uploadMediaFile(
                        file = localPosterFile,
                        folder = "posters",
                        isAudio = false
                    )
                    PosterCacheManager.cacheLocalFileForUrl(context, localPosterFile, uploadedUrl)
                    uploadedUrl
                } else {
                    ""
                }
                onStatus("Publishing song to all devices…")
                val created = cloudService.insertSong(
                    albumCloudId = null,
                    albumTitle = draft.movieTitle.trim(),
                    movieTitle = draft.movieTitle.trim(),
                    songTitle = draft.songTitle.trim(),
                    actorName = draft.actorName.trim(),
                    actressName = draft.actressName.trim(),
                    musicDirector = draft.musicDirector.trim(),
                    singerName = draft.singerName.trim(),
                    language = draft.language.trim(),
                    genre = draft.genre.trim(),
                    releaseYear = draft.releaseYear.trim(),
                    trackType = draft.trackType.trim().ifBlank { TunoMetadataOptions.TYPE_NORMAL_SONG },
                    durationText = formatted,
                    durationMs = durationMs,
                    audioUrl = audioUrl,
                    posterUrl = posterUrl,
                    createdAt = now
                )

                val localId = dao.insertSong(
                    SongEntity(
                        cloudId = created.id,
                        albumId = null,
                        albumTitle = created.albumTitle,
                        movieTitle = created.movieTitle,
                        songTitle = created.songTitle,
                        actorName = created.actorName,
                        actressName = created.actressName,
                        musicDirector = created.musicDirector,
                        singerName = created.singerName,
                        language = created.language,
                        genre = created.genre,
                        releaseYear = created.releaseYear,
                        trackType = created.trackType,
                        durationText = created.durationText,
                        durationMs = created.durationMs,
                        audioPath = created.audioUrl,
                        posterUri = created.posterUrl,
                        isLiked = false,
                        isAdminUpload = true,
                        createdAt = created.createdAt
                    )
                )
                Result.success(localId)
            } else {
                val localId = dao.insertSong(
                    SongEntity(
                        albumId = null,
                        albumTitle = draft.movieTitle,
                        movieTitle = draft.movieTitle.trim(),
                        songTitle = draft.songTitle.trim(),
                        actorName = draft.actorName.trim(),
                        actressName = draft.actressName.trim(),
                        musicDirector = draft.musicDirector.trim(),
                        singerName = draft.singerName.trim(),
                        language = draft.language.trim(),
                        genre = draft.genre.trim(),
                        releaseYear = draft.releaseYear.trim(),
                        trackType = draft.trackType.trim().ifBlank { TunoMetadataOptions.TYPE_NORMAL_SONG },
                        durationText = formatted,
                        durationMs = durationMs,
                        audioPath = draft.audioPath,
                        posterUri = draft.posterUri.ifBlank { "res://img_poster_velvet_horizon" },
                        isLiked = false,
                        isAdminUpload = true,
                        createdAt = now
                    )
                )
                Result.success(localId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadAlbum(
        albumTitle: String,
        coverUri: String,
        tracks: List<NewSongDraft>,
        onStatus: (String) -> Unit = {}
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val firstMovie = tracks.firstOrNull()?.movieTitle.orEmpty()
            val firstDirector = tracks.firstOrNull()?.musicDirector.orEmpty()

            if (cloudService.isConfigured) {
                val uploadedCoverUrl = if (coverUri.isNotBlank() && File(coverUri).exists()) {
                    onStatus("Uploading album cover photo…")
                    val localCoverFile = File(coverUri)
                    val url = cloudService.uploadMediaFile(localCoverFile, folder = "posters", isAudio = false)
                    PosterCacheManager.cacheLocalFileForUrl(context, localCoverFile, url)
                    url
                } else {
                    ""
                }

                onStatus("Creating cloud album…")
                val cloudAlbum = cloudService.insertAlbum(
                    title = albumTitle.trim(),
                    coverUrl = uploadedCoverUrl,
                    movieTitle = firstMovie,
                    musicDirector = firstDirector,
                    createdAt = now
                )

                val localAlbumId = dao.insertAlbum(
                    AlbumEntity(
                        cloudId = cloudAlbum.id,
                        title = cloudAlbum.title,
                        coverUri = cloudAlbum.coverUrl,
                        movieTitle = cloudAlbum.movieTitle,
                        musicDirector = cloudAlbum.musicDirector,
                        isAdminUpload = true,
                        createdAt = cloudAlbum.createdAt
                    )
                )

                val localSongs = mutableListOf<SongEntity>()
                tracks.forEachIndexed { idx, draft ->
                    val trackNum = idx + 1
                    onStatus("Uploading track $trackNum of ${tracks.size}: ${draft.songTitle}…")
                    val audioUrl = cloudService.uploadMediaFile(
                        file = File(draft.audioPath),
                        folder = "audio",
                        isAudio = true
                    )
                    val trackPosterUrl = if (
                        draft.posterUri.isNotBlank() &&
                        draft.posterUri != coverUri &&
                        File(draft.posterUri).exists()
                    ) {
                        val localTrackPoster = File(draft.posterUri)
                        val url = cloudService.uploadMediaFile(
                            file = localTrackPoster,
                            folder = "posters",
                            isAudio = false
                        )
                        PosterCacheManager.cacheLocalFileForUrl(context, localTrackPoster, url)
                        url
                    } else {
                        uploadedCoverUrl
                    }

                    val durationMs = parseDurationToMs(draft.durationText).takeIf { it > 0L }
                        ?: draft.durationMs.takeIf { it > 0L }
                        ?: 180_000L
                    val formatted = draft.durationText.ifBlank { formatDurationMs(durationMs) }

                    val cloudSong = cloudService.insertSong(
                        albumCloudId = cloudAlbum.id,
                        albumTitle = albumTitle.trim(),
                        movieTitle = draft.movieTitle.trim().ifBlank { albumTitle.trim() },
                        songTitle = draft.songTitle.trim(),
                        actorName = draft.actorName.trim(),
                        actressName = draft.actressName.trim(),
                        musicDirector = draft.musicDirector.trim(),
                        singerName = draft.singerName.trim(),
                        language = draft.language.trim(),
                        genre = draft.genre.trim(),
                        releaseYear = draft.releaseYear.trim(),
                        trackType = draft.trackType.trim().ifBlank { TunoMetadataOptions.TYPE_NORMAL_SONG },
                        durationText = formatted,
                        durationMs = durationMs,
                        audioUrl = audioUrl,
                        posterUrl = trackPosterUrl,
                        createdAt = now + idx
                    )

                    localSongs.add(
                        SongEntity(
                            cloudId = cloudSong.id,
                            albumId = localAlbumId,
                            albumTitle = cloudSong.albumTitle,
                            movieTitle = cloudSong.movieTitle,
                            songTitle = cloudSong.songTitle,
                            actorName = cloudSong.actorName,
                            actressName = cloudSong.actressName,
                            musicDirector = cloudSong.musicDirector,
                            singerName = cloudSong.singerName,
                            language = cloudSong.language,
                            genre = cloudSong.genre,
                            releaseYear = cloudSong.releaseYear,
                            trackType = cloudSong.trackType,
                            durationText = cloudSong.durationText,
                            durationMs = cloudSong.durationMs,
                            audioPath = cloudSong.audioUrl,
                            posterUri = cloudSong.posterUrl,
                            isLiked = false,
                            isAdminUpload = true,
                            createdAt = cloudSong.createdAt
                        )
                    )
                }
                dao.insertSongs(localSongs)
                Result.success(localAlbumId)
            } else {
                val effectiveCover = coverUri.ifBlank { "res://img_poster_midnight_monsoon" }
                val albumId = dao.insertAlbum(
                    AlbumEntity(
                        title = albumTitle.trim(),
                        coverUri = effectiveCover,
                        movieTitle = firstMovie,
                        musicDirector = firstDirector,
                        isAdminUpload = true,
                        createdAt = now
                    )
                )

                val entities = tracks.mapIndexed { idx, draft ->
                    val durationMs = parseDurationToMs(draft.durationText).takeIf { it > 0L }
                        ?: draft.durationMs.takeIf { it > 0L }
                        ?: 180_000L
                    val formatted = draft.durationText.ifBlank { formatDurationMs(durationMs) }
                    SongEntity(
                        albumId = albumId,
                        albumTitle = albumTitle.trim(),
                        movieTitle = draft.movieTitle.trim().ifBlank { albumTitle.trim() },
                        songTitle = draft.songTitle.trim(),
                        actorName = draft.actorName.trim(),
                        actressName = draft.actressName.trim(),
                        musicDirector = draft.musicDirector.trim(),
                        singerName = draft.singerName.trim(),
                        language = draft.language.trim(),
                        genre = draft.genre.trim(),
                        releaseYear = draft.releaseYear.trim(),
                        trackType = draft.trackType.trim().ifBlank { TunoMetadataOptions.TYPE_NORMAL_SONG },
                        durationText = formatted,
                        durationMs = durationMs,
                        audioPath = draft.audioPath,
                        posterUri = draft.posterUri.ifBlank { effectiveCover },
                        isLiked = false,
                        isAdminUpload = true,
                        createdAt = now + idx
                    )
                }
                dao.insertSongs(entities)
                Result.success(albumId)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSong(song: SongEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (cloudService.isConfigured && !song.cloudId.isNullOrBlank()) {
                cloudService.deleteSong(song.cloudId)
            }
            dao.deleteSongById(song.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAlbum(album: AlbumEntity): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (cloudService.isConfigured && !album.cloudId.isNullOrBlank()) {
                cloudService.deleteAlbum(album.cloudId)
            }
            dao.deleteSongsByAlbumId(album.id)
            dao.deleteAlbumById(album.id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Downloads a song directly to the user's device storage (Music/Tuno via MediaStore on
     * Android 10+, zero runtime storage permissions required) for both cloud and local tracks.
     */
    suspend fun downloadSongToDevice(song: SongEntity): Result<String> = withContext(Dispatchers.IO) {
        try {
            val isRemote = song.audioPath.startsWith("https://", ignoreCase = true) ||
                song.audioPath.startsWith("http://", ignoreCase = true)

            val rawExt = song.audioPath
                .substringBefore('?')
                .substringAfterLast('.', "mp3")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .takeIf { it in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac") }
                ?: "mp3"

            val mimeType = when (rawExt) {
                "wav" -> "audio/wav"
                "m4a", "aac" -> "audio/mp4"
                "ogg" -> "audio/ogg"
                "flac" -> "audio/flac"
                else -> "audio/mpeg"
            }

            val sanitizedTitle = song.songTitle
                .replace(Regex("[^a-zA-Z0-9 _\\-]"), "")
                .trim()
                .take(64)
                .ifBlank { "Tuno_Track_${song.id}" }
            val displayFileName = "$sanitizedTitle.$rawExt"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val isRingtone = song.trackType.equals(TunoMetadataOptions.TYPE_BGM_RINGTONE, ignoreCase = true)
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, displayFileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                    put(MediaStore.Audio.Media.TITLE, song.songTitle)
                    if (song.singerName.isNotBlank()) {
                        put(MediaStore.Audio.Media.ARTIST, song.singerName)
                    }
                    if (song.albumTitle.isNotBlank() || song.movieTitle.isNotBlank()) {
                        put(MediaStore.Audio.Media.ALBUM, song.albumTitle.ifBlank { song.movieTitle })
                    }
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                    put(MediaStore.Audio.Media.IS_RINGTONE, if (isRingtone) 1 else 0)
                    put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Tuno")
                    put(MediaStore.Audio.Media.IS_PENDING, 1)
                }

                val targetUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IOException("Unable to create audio file in device Music folder.")

                try {
                    resolver.openOutputStream(targetUri)?.use { out ->
                        if (isRemote) {
                            cloudService.downloadFileToStream(song.audioPath, out)
                        } else {
                            val localFile = File(song.audioPath)
                            if (!localFile.exists()) {
                                throw IOException("Source audio file is unavailable.")
                            }
                            FileInputStream(localFile).use { input ->
                                input.copyTo(out)
                            }
                        }
                    } ?: throw IOException("Could not open device storage stream.")

                    val completeValues = ContentValues().apply {
                        put(MediaStore.Audio.Media.IS_PENDING, 0)
                    }
                    resolver.update(targetUri, completeValues, null, null)
                    dao.updateSongDownloaded(song.id, true)
                    Result.success("Music/Tuno/$displayFileName")
                } catch (e: Exception) {
                    try { resolver.delete(targetUri, null, null) } catch (_: Exception) {}
                    throw e
                }
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
                val tunoDir = File(baseDir, "Tuno").apply { mkdirs() }
                val destFile = File(tunoDir, displayFileName)
                FileOutputStream(destFile).use { out ->
                    if (isRemote) {
                        cloudService.downloadFileToStream(song.audioPath, out)
                    } else {
                        val localFile = File(song.audioPath)
                        if (!localFile.exists()) {
                            throw IOException("Source audio file is unavailable.")
                        }
                        FileInputStream(localFile).use { input ->
                            input.copyTo(out)
                        }
                    }
                }
                dao.updateSongDownloaded(song.id, true)
                Result.success("Music/Tuno/$displayFileName")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createPlaylist(name: String): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylistById(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId = playlistId, songId = songId))
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        dao.removeSongFromPlaylist(playlistId = playlistId, songId = songId)
    }

    suspend fun copyPickedAudioToStorage(uri: Uri): PickedMediaInfo? = withContext(Dispatchers.IO) {
        try {
            val displayName = queryDisplayName(uri) ?: "track_${System.currentTimeMillis()}.mp3"
            val ext = displayName.substringAfterLast('.', "mp3")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .ifBlank { "mp3" }
            val dir = File(context.filesDir, "uploads/audio").apply { mkdirs() }
            val destFile = File(dir, "audio_${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            var detectedMs = 0L
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(destFile.absolutePath)
                detectedMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
            } catch (_: Exception) {
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }

            PickedMediaInfo(
                storedPath = destFile.absolutePath,
                displayName = displayName,
                durationMs = detectedMs,
                formattedDuration = if (detectedMs > 0L) formatDurationMs(detectedMs) else ""
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun copyPickedImageToStorage(uri: Uri): PickedMediaInfo? = withContext(Dispatchers.IO) {
        try {
            val displayName = queryDisplayName(uri) ?: "poster_${System.currentTimeMillis()}.jpg"
            val ext = displayName.substringAfterLast('.', "jpg")
                .lowercase()
                .filter { it.isLetterOrDigit() }
                .ifBlank { "jpg" }
            val dir = File(context.filesDir, "uploads/posters").apply { mkdirs() }
            val destFile = File(dir, "poster_${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            PickedMediaInfo(
                storedPath = destFile.absolutePath,
                displayName = displayName
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun parseDurationToMs(text: String): Long {
            val cleaned = text.trim()
            val parts = cleaned.split(":")
            return when (parts.size) {
                2 -> {
                    val m = parts[0].toLongOrNull() ?: return 0L
                    val s = parts[1].toLongOrNull() ?: return 0L
                    (m * 60L + s) * 1000L
                }
                3 -> {
                    val h = parts[0].toLongOrNull() ?: return 0L
                    val m = parts[1].toLongOrNull() ?: return 0L
                    val s = parts[2].toLongOrNull() ?: return 0L
                    (h * 3600L + m * 60L + s) * 1000L
                }
                else -> 0L
            }
        }

        fun formatDurationMs(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%02d:%02d".format(minutes, seconds)
        }
    }
}
