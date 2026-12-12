package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.data.local.SongEntity
import com.example.ui.PlaylistWithSongs
import com.example.ui.components.GlassCard
import com.example.ui.components.PosterArtwork
import com.example.ui.components.SongListRowCard
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@Composable
fun LikedSongsScreen(
    likedSongs: List<SongEntity>,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: Dp,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onLikeSong: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "liked_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    PulseMagenta.copy(alpha = 0.35f),
                                    NeonViolet.copy(alpha = 0.32f),
                                    DeepIndigoSurface
                                )
                            )
                        )
                        .border(1.dp, PulseMagenta.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(listOf(PulseMagenta, NeonViolet))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = TextPure,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Liked Songs",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = TextPure
                                )
                                Text(
                                    text = "${likedSongs.size} favorite track${if (likedSongs.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (likedSongs.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onPlaySong(likedSongs.first(), likedSongs) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PulseMagenta,
                                        contentColor = TextPure
                                    ),
                                    modifier = Modifier.testTag("liked_play_all_btn")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play All", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shuffled = likedSongs.shuffled()
                                        onPlaySong(shuffled.first(), shuffled)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder)
                                ) {
                                    Icon(Icons.Rounded.Shuffle, null, tint = TextPure, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", color = TextPure)
                                }
                            }
                        }
                    }
                }
            }

            if (likedSongs.isEmpty()) {
                item(key = "liked_empty") {
                    GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "Your Liked folder is empty",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = "Tap the heart icon on any song card or inside the full-screen player to save tracks here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(likedSongs, key = { "liked_${it.id}" }) { song ->
                    SongListRowCard(
                        song = song,
                        isCurrentlyPlaying = song.id == activeSongId,
                        isDownloading = song.id in downloadingSongIds,
                        onPlayClick = { onPlaySong(song, likedSongs) },
                        onLikeClick = { onLikeSong(song) },
                        onDownloadClick = { onDownloadSong(song) },
                        onShareClick = { onShareSong(song) },
                        onAddToPlaylistClick = { onAddToPlaylist(song) }
                    )
                }
            }
        }
    }
}

@Composable
fun MyPlaylistsScreen(
    playlists: List<PlaylistWithSongs>,
    allSongs: List<SongEntity>,
    selectedPlaylistId: Long?,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: Dp,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (PlaylistEntity) -> Unit,
    onAddSongToPlaylist: (PlaylistEntity, SongEntity) -> Unit,
    onRemoveSongFromPlaylist: (Long, SongEntity) -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onLikeSong: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onAddToPlaylistSheet: (SongEntity) -> Unit
) {
    val selected = selectedPlaylistId?.let { id -> playlists.find { it.playlist.id == id } }
    if (selected != null) {
        PlaylistDetailScreen(
            playlistWithSongs = selected,
            allCatalogSongs = allSongs,
            activeSongId = activeSongId,
            downloadingSongIds = downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onBack = onClosePlaylist,
            onAddSong = { song -> onAddSongToPlaylist(selected.playlist, song) },
            onRemoveSong = { song -> onRemoveSongFromPlaylist(selected.playlist.id, song) },
            onPlaySong = { song -> onPlaySong(song, selected.songs) },
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToOtherPlaylist = onAddToPlaylistSheet
        )
        return
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MidnightSlate,
            titleContentColor = TextPure,
            textContentColor = TextSecondary,
            title = { Text("Create New Playlist", style = MaterialTheme.typography.headlineMedium) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g., Monsoon Vibes, Workout Mix…", color = TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = GlassBorder,
                        focusedContainerColor = DeepIndigoSurface,
                        unfocusedContainerColor = DeepIndigoSurface,
                        focusedTextColor = TextPure,
                        unfocusedTextColor = TextPure
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_playlist_dialog_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            onCreatePlaylist(newPlaylistName)
                            newPlaylistName = ""
                            showCreateDialog = false
                        }
                    },
                    enabled = newPlaylistName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier.testTag("confirm_create_playlist_btn")
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "playlist_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "My Playlist",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPure
                        )
                        Text(
                            text = "${playlists.size} custom collection${if (playlists.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("new_playlist_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.create_playlist), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (playlists.isEmpty()) {
                item(key = "empty_playlists") {
                    GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LibraryMusic,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = "Create your first playlist",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = "Group your favorite soundtracks, singers, or moods into custom playlists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(playlists, key = { "pl_${it.playlist.id}" }) { item ->
                    val coverUri = item.songs.firstOrNull()?.posterUri
                    GlassCard(
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenPlaylist(item.playlist.id) }
                            .testTag("playlist_card_${item.playlist.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(listOf(NeonViolet, ElectricCyan))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (coverUri != null) {
                                    PosterArtwork(
                                        posterUri = coverUri,
                                        contentDescription = item.playlist.name,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = TextPure,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.playlist.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPure,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${item.songs.size} song${if (item.songs.size == 1) "" else "s"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { onDeletePlaylist(item.playlist) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete playlist",
                                    tint = CoralError.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailScreen(
    playlistWithSongs: PlaylistWithSongs,
    allCatalogSongs: List<SongEntity>,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onAddSong: (SongEntity) -> Unit,
    onRemoveSong: (SongEntity) -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onLikeSong: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onAddToOtherPlaylist: (SongEntity) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddSongsSheet by remember { mutableStateOf(false) }

    if (showAddSongsSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val existingIds = playlistWithSongs.songs.map { it.id }.toSet()
        val availableSongs = allCatalogSongs.filter { it.id !in existingIds }

        ModalBottomSheet(
            onDismissRequest = { showAddSongsSheet = false },
            sheetState = sheetState,
            containerColor = MidnightSlate,
            contentColor = TextPure
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Add Songs to ${playlistWithSongs.playlist.name}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPure
                )
                if (availableSongs.isEmpty()) {
                    Text(
                        text = "All songs in the catalog are already in this playlist!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableSongs, key = { "pick_${it.id}" }) { song ->
                            GlassCard(
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAddSong(song) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    ) {
                                        PosterArtwork(
                                            posterUri = song.posterUri,
                                            contentDescription = song.songTitle,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = song.songTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPure,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${song.singerName} · ${song.movieTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onAddSong(song) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add song",
                                            tint = ElectricCyan
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "pl_detail_top") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(DeepIndigoSurface)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = TextPure
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = playlistWithSongs.playlist.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPure
                            )
                            Text(
                                text = "${playlistWithSongs.songs.size} tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { showAddSongsSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier.testTag("playlist_add_songs_btn")
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Songs", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (playlistWithSongs.songs.isNotEmpty()) {
                item(key = "pl_actions") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onPlaySong(playlistWithSongs.songs.first()) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = TextPure
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Play Playlist", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (playlistWithSongs.songs.isEmpty()) {
                item(key = "pl_empty") {
                    GlassCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No tracks added yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = "Tap \"Add Songs\" above to add any track from Tuno into this playlist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(playlistWithSongs.songs, key = { "pl_song_${it.id}" }) { song ->
                    SongListRowCard(
                        song = song,
                        isCurrentlyPlaying = song.id == activeSongId,
                        isDownloading = song.id in downloadingSongIds,
                        onPlayClick = { onPlaySong(song) },
                        onLikeClick = { onLikeSong(song) },
                        onDownloadClick = { onDownloadSong(song) },
                        onShareClick = { onShareSong(song) },
                        onAddToPlaylistClick = { onAddToOtherPlaylist(song) },
                        trailingExtra = {
                            IconButton(
                                onClick = { onRemoveSong(song) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = "Remove from playlist",
                                    tint = CoralError.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}
