package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackState
import com.example.audio.TunoPlaybackController
import com.example.data.LoginResult
import com.example.data.NewSongDraft
import com.example.data.PickedMediaInfo
import com.example.data.SessionManager
import com.example.data.TunoRepository
import com.example.data.UserSession
import com.example.data.local.AlbumEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.data.local.SongEntity
import com.example.data.local.TunoDatabase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ConsumerTab {
    HOME,
    SEARCH,
    LIKED,
    PLAYLISTS,
    PROFILE
}

enum class AppScreen {
    CONSUMER,
    ADMIN_DASHBOARD,
    ADMIN_UPLOAD_SINGLE,
    ADMIN_UPLOAD_ALBUM
}

data class PlaylistWithSongs(
    val playlist: PlaylistEntity,
    val songs: List<SongEntity>
)

data class SearchResultItem(
    val song: SongEntity,
    val matchedFields: List<String>
)

data class TunoUiState(
    val session: UserSession = UserSession(),
    val currentScreen: AppScreen = AppScreen.CONSUMER,
    val activeTab: ConsumerTab = ConsumerTab.HOME,
    val isFullPlayerOpen: Boolean = false,
    val searchQuery: String = "",
    val selectedAlbumId: Long? = null,
    val selectedPlaylistId: Long? = null,
    val isDownloadsOpen: Boolean = false,
    val songForPlaylistSheet: SongEntity? = null,
    val showUploadChoiceSheet: Boolean = false,
    val loginError: String? = null,
    val isAuthenticating: Boolean = false,
    val isCloudConfigured: Boolean = false,
    val isSyncingCloud: Boolean = false,
    val isUploading: Boolean = false,
    val uploadStatusText: String? = null,
    val downloadingSongIds: Set<Long> = emptySet(),
    val toastMessage: String? = null,
    val allSongs: List<SongEntity> = emptyList(),
    val likedSongs: List<SongEntity> = emptyList(),
    val downloadedSongs: List<SongEntity> = emptyList(),
    val albums: List<AlbumEntity> = emptyList(),
    val playlists: List<PlaylistWithSongs> = emptyList()
) {
    val searchResults: List<SearchResultItem>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return emptyList()
            return allSongs.mapNotNull { song ->
                val matches = buildList {
                    if (song.songTitle.contains(q, ignoreCase = true)) add("Song")
                    if (song.albumTitle.contains(q, ignoreCase = true)) add("Album")
                    if (song.movieTitle.contains(q, ignoreCase = true)) add("Movie")
                    if (song.actorName.contains(q, ignoreCase = true)) add("Actor")
                    if (song.actressName.contains(q, ignoreCase = true)) add("Actress")
                    if (song.musicDirector.contains(q, ignoreCase = true)) add("Music Director")
                    if (song.singerName.contains(q, ignoreCase = true)) add("Singer")
                    if (song.language.contains(q, ignoreCase = true)) add(song.language)
                    if (song.genre.contains(q, ignoreCase = true)) add(song.genre)
                    if (song.releaseYear.contains(q, ignoreCase = true)) add(song.releaseYear)
                    if (song.trackType.contains(q, ignoreCase = true)) add(song.trackType)
                }
                if (matches.isNotEmpty()) SearchResultItem(song, matches) else null
            }
        }
}

class TunoViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val database = TunoDatabase.getInstance(application)
    private val repository = TunoRepository(application, database.tunoDao())
    private val audioPlayer = TunoPlaybackController.audioPlayer

    val playbackState: StateFlow<PlaybackState> = audioPlayer.state

    private val _navState = MutableStateFlow(NavState())
    private var toastJob: Job? = null

    private data class NavState(
        val currentScreen: AppScreen = AppScreen.CONSUMER,
        val activeTab: ConsumerTab = ConsumerTab.HOME,
        val isFullPlayerOpen: Boolean = false,
        val searchQuery: String = "",
        val selectedAlbumId: Long? = null,
        val selectedPlaylistId: Long? = null,
        val isDownloadsOpen: Boolean = false,
        val songForPlaylistSheet: SongEntity? = null,
        val showUploadChoiceSheet: Boolean = false,
        val loginError: String? = null,
        val isAuthenticating: Boolean = false,
        val isSyncingCloud: Boolean = false,
        val isUploading: Boolean = false,
        val uploadStatusText: String? = null,
        val downloadingSongIds: Set<Long> = emptySet(),
        val toastMessage: String? = null
    )

    private val songCollectionsFlow = combine(
        repository.allSongs,
        repository.likedSongs,
        repository.downloadedSongs
    ) { songs, liked, downloaded ->
        Triple(songs, liked, downloaded)
    }

    private val catalogFlow = combine(
        songCollectionsFlow,
        repository.allAlbums,
        repository.allPlaylists,
        repository.allPlaylistCrossRefs
    ) { (songs, liked, downloaded), albums, playlists, crossRefs ->
        CatalogBundle(songs, liked, downloaded, albums, playlists, crossRefs)
    }

    private data class CatalogBundle(
        val songs: List<SongEntity>,
        val liked: List<SongEntity>,
        val downloaded: List<SongEntity>,
        val albums: List<AlbumEntity>,
        val playlists: List<PlaylistEntity>,
        val crossRefs: List<PlaylistSongCrossRef>
    )

    val uiState: StateFlow<TunoUiState> = combine(
        sessionManager.sessionFlow,
        _navState,
        catalogFlow
    ) { session, nav, catalog ->
        val songsById = catalog.songs.associateBy { it.id }
        val playlistsWithSongs = catalog.playlists.map { pl ->
            val plSongs = catalog.crossRefs
                .filter { it.playlistId == pl.id }
                .mapNotNull { songsById[it.songId] }
            PlaylistWithSongs(pl, plSongs)
        }

        // Enforce strict admin gating: non-admin can NEVER access admin screens
        val safeScreen = if (!session.isAdmin && nav.currentScreen != AppScreen.CONSUMER) {
            AppScreen.CONSUMER
        } else {
            nav.currentScreen
        }

        TunoUiState(
            session = session,
            currentScreen = safeScreen,
            activeTab = nav.activeTab,
            isFullPlayerOpen = nav.isFullPlayerOpen,
            searchQuery = nav.searchQuery,
            selectedAlbumId = nav.selectedAlbumId,
            selectedPlaylistId = nav.selectedPlaylistId,
            isDownloadsOpen = nav.isDownloadsOpen,
            songForPlaylistSheet = nav.songForPlaylistSheet,
            showUploadChoiceSheet = nav.showUploadChoiceSheet,
            loginError = nav.loginError,
            isAuthenticating = nav.isAuthenticating,
            isCloudConfigured = repository.isCloudConfigured,
            isSyncingCloud = nav.isSyncingCloud,
            isUploading = nav.isUploading,
            uploadStatusText = nav.uploadStatusText,
            downloadingSongIds = nav.downloadingSongIds,
            toastMessage = nav.toastMessage,
            allSongs = catalog.songs,
            likedSongs = catalog.liked,
            downloadedSongs = catalog.downloaded,
            albums = catalog.albums,
            playlists = playlistsWithSongs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TunoUiState(isCloudConfigured = repository.isCloudConfigured)
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            if (repository.isCloudConfigured) {
                refreshCloudCatalog(silent = true)
            }
        }
        viewModelScope.launch {
            repository.allSongs.collect { songs ->
                audioPlayer.syncSongMetadata(songs)
            }
        }
        viewModelScope.launch {
            TunoPlaybackController.openPlayerSignal.drop(1).collect {
                if (playbackState.value.currentSong != null) {
                    _navState.update { it.copy(isFullPlayerOpen = true) }
                }
            }
        }
    }

    fun refreshCloudCatalog(silent: Boolean = false) {
        if (!repository.isCloudConfigured) {
            if (!silent) {
                showToast("Cloud not connected yet — running in Local Mode")
            }
            return
        }
        if (_navState.value.isSyncingCloud) return
        viewModelScope.launch {
            _navState.update { it.copy(isSyncingCloud = true) }
            val result = repository.syncFromCloud()
            _navState.update { it.copy(isSyncingCloud = false) }
            result.onSuccess { count ->
                if (!silent) {
                    showToast("Synced $count cloud track${if (count == 1) "" else "s"}")
                }
            }.onFailure { err ->
                if (!silent) {
                    showToast(err.localizedMessage ?: "Cloud sync failed — check connection")
                }
            }
        }
    }

    // --- Authentication ---
    fun login(email: String, password: String) {
        viewModelScope.launch {
            _navState.update { it.copy(isAuthenticating = true, loginError = null) }
            when (val result = sessionManager.login(email, password)) {
                is LoginResult.Success -> {
                    _navState.update {
                        it.copy(
                            isAuthenticating = false,
                            loginError = null,
                            currentScreen = AppScreen.CONSUMER,
                            activeTab = ConsumerTab.HOME
                        )
                    }
                    showToast(
                        if (result.session.isAdmin) {
                            "Welcome back, Tuno Admin"
                        } else {
                            "Welcome to Tuno, ${result.session.displayName}"
                        }
                    )
                }
                is LoginResult.Error -> {
                    _navState.update {
                        it.copy(isAuthenticating = false, loginError = result.message)
                    }
                }
            }
        }
    }

    fun clearLoginError() {
        _navState.update { it.copy(loginError = null) }
    }

    fun logout() {
        viewModelScope.launch {
            audioPlayer.stopAndClear()
            TunoPlaybackController.stopService(getApplication())
            sessionManager.logout()
            _navState.value = NavState()
            showToast("Signed out of Tuno")
        }
    }

    // --- Navigation ---
    fun selectTab(tab: ConsumerTab) {
        _navState.update {
            it.copy(
                currentScreen = AppScreen.CONSUMER,
                activeTab = tab,
                selectedAlbumId = null,
                selectedPlaylistId = null,
                isDownloadsOpen = false
            )
        }
    }

    fun openHomeFromAdmin() {
        _navState.update {
            it.copy(
                currentScreen = AppScreen.CONSUMER,
                activeTab = ConsumerTab.HOME,
                selectedAlbumId = null,
                selectedPlaylistId = null,
                isDownloadsOpen = false,
                showUploadChoiceSheet = false
            )
        }
    }

    fun openDownloads() {
        _navState.update {
            it.copy(
                currentScreen = AppScreen.CONSUMER,
                activeTab = ConsumerTab.PROFILE,
                isDownloadsOpen = true
            )
        }
    }

    fun closeDownloads() {
        _navState.update { it.copy(isDownloadsOpen = false) }
    }

    fun openAdminDashboard() {
        if (!uiState.value.session.isAdmin) return
        _navState.update {
            it.copy(
                currentScreen = AppScreen.ADMIN_DASHBOARD,
                isFullPlayerOpen = false,
                showUploadChoiceSheet = false
            )
        }
    }

    fun setUploadChoiceSheetVisible(visible: Boolean) {
        if (!uiState.value.session.isAdmin) return
        _navState.update { it.copy(showUploadChoiceSheet = visible) }
    }

    fun openSingleSongUpload() {
        if (!uiState.value.session.isAdmin) return
        _navState.update {
            it.copy(
                showUploadChoiceSheet = false,
                currentScreen = AppScreen.ADMIN_UPLOAD_SINGLE
            )
        }
    }

    fun openAlbumUpload() {
        if (!uiState.value.session.isAdmin) return
        _navState.update {
            it.copy(
                showUploadChoiceSheet = false,
                currentScreen = AppScreen.ADMIN_UPLOAD_ALBUM
            )
        }
    }

    fun openAlbumDetail(albumId: Long) {
        _navState.update { it.copy(selectedAlbumId = albumId) }
    }

    fun closeAlbumDetail() {
        _navState.update { it.copy(selectedAlbumId = null) }
    }

    fun openPlaylistDetail(playlistId: Long) {
        _navState.update { it.copy(selectedPlaylistId = playlistId) }
    }

    fun closePlaylistDetail() {
        _navState.update { it.copy(selectedPlaylistId = null) }
    }

    fun openFullPlayer() {
        if (playbackState.value.currentSong != null) {
            _navState.update { it.copy(isFullPlayerOpen = true) }
        }
    }

    fun closeFullPlayer() {
        _navState.update { it.copy(isFullPlayerOpen = false) }
    }

    fun updateSearchQuery(query: String) {
        _navState.update { it.copy(searchQuery = query) }
    }

    // --- Playback Controls ---
    fun playSong(song: SongEntity, queue: List<SongEntity> = uiState.value.allSongs, openPlayer: Boolean = true) {
        audioPlayer.playSong(song, queue.ifEmpty { listOf(song) })
        TunoPlaybackController.ensureServiceRunning(getApplication())
        if (openPlayer) {
            _navState.update { it.copy(isFullPlayerOpen = true) }
        }
    }

    fun togglePlayPause() {
        audioPlayer.togglePlayPause()
        TunoPlaybackController.ensureServiceRunning(getApplication())
    }

    fun pauseForAd() {
        if (playbackState.value.isPlaying) {
            audioPlayer.pause()
        }
    }

    fun resumeAfterAd() {
        val state = playbackState.value
        if (!state.isPlaying && state.currentSong != null) {
            audioPlayer.togglePlayPause()
            TunoPlaybackController.ensureServiceRunning(getApplication())
        }
    }

    fun notifyToast(message: String) {
        showToast(message)
    }

    fun seekTo(ms: Long) = audioPlayer.seekTo(ms)

    fun nextTrack() {
        audioPlayer.nextTrack()
        TunoPlaybackController.ensureServiceRunning(getApplication())
    }

    fun previousTrack() {
        audioPlayer.previousTrack()
        TunoPlaybackController.ensureServiceRunning(getApplication())
    }

    fun toggleShuffle() = audioPlayer.toggleShuffle()
    fun cycleRepeatMode() = audioPlayer.cycleRepeatMode()

    // --- Likes, Share & Playlists ---
    fun toggleLike(song: SongEntity) {
        viewModelScope.launch {
            repository.toggleLike(song.id, song.isLiked)
            showToast(
                if (!song.isLiked) "Added \"${song.songTitle}\" to Liked"
                else "Removed \"${song.songTitle}\" from Liked"
            )
        }
    }

    fun shareSong(context: Context, song: SongEntity) {
        val shareLink = "https://tuno.music/track/${song.id}"
        val shareText = buildString {
            append("Listening to \"${song.songTitle}\"")
            if (song.singerName.isNotBlank()) append(" by ${song.singerName}")
            if (song.movieTitle.isNotBlank()) append(" from ${song.movieTitle}")
            append(" on Tuno 🎵\n$shareLink")
        }

        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Tuno Song", shareText))
        showToast("Link copied to clipboard — ready to share!")

        try {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${song.songTitle} — Tuno")
                putExtra(Intent.EXTRA_TEXT, shareText)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(sendIntent, "Share \"${song.songTitle}\"").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            // Clipboard toast already confirms copy
        }
    }

    fun downloadSong(song: SongEntity) {
        if (song.id in _navState.value.downloadingSongIds) return
        viewModelScope.launch {
            _navState.update { it.copy(downloadingSongIds = it.downloadingSongIds + song.id) }
            showToast("Downloading \"${song.songTitle}\"…")
            val result = repository.downloadSongToDevice(song)
            _navState.update { it.copy(downloadingSongIds = it.downloadingSongIds - song.id) }
            result.onSuccess { savedPath ->
                showToast("Saved to $savedPath")
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Download failed. Please try again.")
            }
        }
    }

    fun openAddToPlaylistSheet(song: SongEntity) {
        _navState.update { it.copy(songForPlaylistSheet = song) }
    }

    fun dismissAddToPlaylistSheet() {
        _navState.update { it.copy(songForPlaylistSheet = null) }
    }

    fun createPlaylist(name: String, initialSong: SongEntity? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val playlistId = repository.createPlaylist(trimmed)
            if (initialSong != null) {
                repository.addSongToPlaylist(playlistId, initialSong.id)
                showToast("Created \"$trimmed\" & added \"${initialSong.songTitle}\"")
                _navState.update { it.copy(songForPlaylistSheet = null) }
            } else {
                showToast("Playlist \"$trimmed\" created")
            }
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            if (_navState.value.selectedPlaylistId == playlist.id) {
                _navState.update { it.copy(selectedPlaylistId = null) }
            }
            showToast("Deleted playlist \"${playlist.name}\"")
        }
    }

    fun addSongToPlaylist(playlist: PlaylistEntity, song: SongEntity) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlist.id, song.id)
            _navState.update { it.copy(songForPlaylistSheet = null) }
            showToast("Added \"${song.songTitle}\" to ${playlist.name}")
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, song: SongEntity) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, song.id)
            showToast("Removed \"${song.songTitle}\" from playlist")
        }
    }

    // --- Admin Uploads & Media Picking ---
    suspend fun importAudioUri(uri: Uri): PickedMediaInfo? = repository.copyPickedAudioToStorage(uri)

    suspend fun importImageUri(uri: Uri): PickedMediaInfo? = repository.copyPickedImageToStorage(uri)

    fun publishSingleSong(draft: NewSongDraft, onComplete: () -> Unit) {
        if (_navState.value.isUploading) return
        viewModelScope.launch {
            _navState.update {
                it.copy(
                    isUploading = true,
                    uploadStatusText = if (repository.isCloudConfigured) "Preparing cloud upload…" else "Saving track…"
                )
            }
            val result = repository.uploadSingleSong(draft) { status ->
                _navState.update { it.copy(uploadStatusText = status) }
            }
            result.onSuccess {
                _navState.update {
                    it.copy(
                        isUploading = false,
                        uploadStatusText = null,
                        currentScreen = AppScreen.ADMIN_DASHBOARD
                    )
                }
                showToast(
                    if (repository.isCloudConfigured) {
                        "\"${draft.songTitle}\" uploaded to cloud & live everywhere!"
                    } else {
                        "\"${draft.songTitle}\" saved locally & live on Home!"
                    }
                )
                onComplete()
            }.onFailure { err ->
                _navState.update { it.copy(isUploading = false, uploadStatusText = null) }
                showToast(err.localizedMessage ?: "Upload failed. Please try again.")
            }
        }
    }

    fun publishAlbum(
        albumTitle: String,
        coverUri: String,
        tracks: List<NewSongDraft>,
        onComplete: () -> Unit
    ) {
        if (_navState.value.isUploading) return
        viewModelScope.launch {
            _navState.update {
                it.copy(
                    isUploading = true,
                    uploadStatusText = if (repository.isCloudConfigured) "Preparing album upload…" else "Saving album…"
                )
            }
            val result = repository.uploadAlbum(albumTitle, coverUri, tracks) { status ->
                _navState.update { it.copy(uploadStatusText = status) }
            }
            result.onSuccess {
                _navState.update {
                    it.copy(
                        isUploading = false,
                        uploadStatusText = null,
                        currentScreen = AppScreen.ADMIN_DASHBOARD
                    )
                }
                showToast(
                    if (repository.isCloudConfigured) {
                        "Album \"$albumTitle\" (${tracks.size} tracks) published to cloud!"
                    } else {
                        "Album \"$albumTitle\" (${tracks.size} tracks) published!"
                    }
                )
                onComplete()
            }.onFailure { err ->
                _navState.update { it.copy(isUploading = false, uploadStatusText = null) }
                showToast(err.localizedMessage ?: "Album upload failed. Please try again.")
            }
        }
    }

    fun deleteSongAsAdmin(song: SongEntity) {
        if (!uiState.value.session.isAdmin) return
        viewModelScope.launch {
            if (playbackState.value.currentSong?.id == song.id) {
                audioPlayer.stopAndClear()
                TunoPlaybackController.stopService(getApplication())
            }
            repository.deleteSong(song)
                .onSuccess {
                    showToast("Removed \"${song.songTitle}\"")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Failed to remove \"${song.songTitle}\"")
                }
        }
    }

    fun deleteAlbumAsAdmin(album: AlbumEntity) {
        if (!uiState.value.session.isAdmin) return
        viewModelScope.launch {
            if (playbackState.value.currentSong?.albumId == album.id) {
                audioPlayer.stopAndClear()
                TunoPlaybackController.stopService(getApplication())
            }
            if (_navState.value.selectedAlbumId == album.id) {
                _navState.update { it.copy(selectedAlbumId = null) }
            }
            repository.deleteAlbum(album)
                .onSuccess {
                    showToast("Removed album \"${album.title}\"")
                }
                .onFailure { err ->
                    showToast(err.localizedMessage ?: "Failed to remove album \"${album.title}\"")
                }
        }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _navState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2800L)
            _navState.update { it.copy(toastMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioPlayer.stopAndClear()
    }
}
