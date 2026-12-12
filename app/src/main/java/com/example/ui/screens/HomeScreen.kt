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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.TunoBannerAdSlot
import com.example.ads.TunoNativeAdCard
import com.example.data.local.AlbumEntity
import com.example.data.local.SongEntity
import com.startapp.sdk.ads.nativead.NativeAdDetails
import com.example.ui.components.AnimatedTunoBrandTitle
import com.example.ui.components.FeaturedSongPosterCard
import com.example.ui.components.GlassCard
import com.example.ui.components.PosterArtwork
import com.example.ui.components.SongListRowCard
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    isAdmin: Boolean,
    isCloudConfigured: Boolean,
    isSyncingCloud: Boolean,
    allSongs: List<SongEntity>,
    albums: List<AlbumEntity>,
    selectedAlbumId: Long?,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onRefreshCloud: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenAlbum: (Long) -> Unit,
    onCloseAlbum: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
    onLikeSong: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit,
    isAdSdkReady: Boolean = false,
    nativeAd: NativeAdDetails? = null
) {
    val selectedAlbum = selectedAlbumId?.let { id -> albums.find { it.id == id } }
    if (selectedAlbum != null) {
        val albumTracks = allSongs.filter { it.albumId == selectedAlbum.id }
        AlbumDetailScreen(
            album = selectedAlbum,
            tracks = albumTracks,
            activeSongId = activeSongId,
            downloadingSongIds = downloadingSongIds,
            bottomContentPadding = bottomContentPadding,
            onBack = onCloseAlbum,
            onPlaySong = { song -> onPlaySong(song, albumTracks) },
            onLikeSong = onLikeSong,
            onDownloadSong = onDownloadSong,
            onShareSong = onShareSong,
            onAddToPlaylist = onAddToPlaylist
        )
        return
    }

    var isPullRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(isSyncingCloud) {
        if (!isSyncingCloud) {
            isPullRefreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = isPullRefreshing && isSyncingCloud,
        onRefresh = {
            if (isCloudConfigured) {
                isPullRefreshing = true
                onRefreshCloud()
            }
        },
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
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
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Cinematic Header with Animated "Tuno" Brand Title & Exclusive Admin Shortcut
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AnimatedTunoBrandTitle(logoSize = 38.dp)

                    if (isAdmin) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                CinemaGold.copy(alpha = 0.24f),
                                                NeonViolet.copy(alpha = 0.28f)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        CinemaGold.copy(alpha = 0.65f),
                                        RoundedCornerShape(22.dp)
                                    )
                                    .clickable(onClick = onOpenAdminDashboard)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("home_admin_shortcut")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Open Admin Panel",
                                        tint = CinemaGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Admin",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CinemaGold
                                    )
                                }
                            }
                        }
                }
            }

            // 2. Featured Spotlight Hero Banner
            val spotlightSong = allSongs.firstOrNull()
            if (spotlightSong != null) {
                item(key = "spotlight_hero") {
                    SpotlightHeroBanner(
                        song = spotlightSong,
                        onPlay = { onPlaySong(spotlightSong, allSongs) },
                        onShuffleAll = {
                            if (allSongs.isNotEmpty()) {
                                onPlaySong(allSongs.random(), allSongs.shuffled())
                            }
                        }
                    )
                }
            }

            // 2b. High-Fill Start.io Banner Ad Slot (auto-hides gracefully when offline or unfilled)
            if (isAdSdkReady) {
                item(key = "home_banner_ad") {
                    TunoBannerAdSlot(isSdkReady = true)
                }
            }

            // 3. Albums Shelf
            if (albums.isNotEmpty()) {
                item(key = "albums_section") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Cinema Albums",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(albums, key = { "album_${it.id}" }) { album ->
                                val count = allSongs.count { it.albumId == album.id }
                                AlbumShelfCard(
                                    album = album,
                                    trackCount = count,
                                    onClick = { onOpenAlbum(album.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Trending Posters Horizontal Carousel
            if (allSongs.isNotEmpty()) {
                item(key = "trending_posters") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Featured Releases",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(allSongs.take(8), key = { "feat_${it.id}" }) { song ->
                                FeaturedSongPosterCard(
                                    song = song,
                                    isCurrentlyPlaying = song.id == activeSongId,
                                    isDownloading = song.id in downloadingSongIds,
                                    onPlayClick = { onPlaySong(song, allSongs) },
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

            // 4b. Non-intrusive Native Advanced Ad Card (hidden gracefully if offline/unfilled)
            if (nativeAd != null) {
                item(key = "home_native_ad") {
                    TunoNativeAdCard(nativeAd = nativeAd)
                }
            }

            // 5. All Songs Catalog List
            item(key = "all_songs_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "All Tracks",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPure
                    )
                    Text(
                        text = "${allSongs.size} songs",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            items(allSongs, key = { "song_${it.id}" }) { song ->
                SongListRowCard(
                    song = song,
                    isCurrentlyPlaying = song.id == activeSongId,
                    isDownloading = song.id in downloadingSongIds,
                    onPlayClick = { onPlaySong(song, allSongs) },
                    onLikeClick = { onLikeSong(song) },
                    onDownloadClick = { onDownloadSong(song) },
                    onShareClick = { onShareSong(song) },
                    onAddToPlaylistClick = { onAddToPlaylist(song) }
                )
            }
        }
    }
}

@Composable
private fun SpotlightHeroBanner(
    song: SongEntity,
    onPlay: () -> Unit,
    onShuffleAll: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(216.dp)
            .clip(RoundedCornerShape(26.dp))
            .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
            .clickable(onClick = onPlay)
            .testTag("spotlight_hero_card")
    ) {
        PosterArtwork(
            posterUri = song.posterUri,
            contentDescription = song.songTitle,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.92f),
                            ObsidianVoid.copy(alpha = 0.62f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(ElectricCyan.copy(alpha = 0.2f))
                    .border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "FEATURED SOUNDTRACK",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = song.songTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPure,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${song.singerName} · ${song.movieTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onPlay,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianVoid
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("spotlight_play_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Play Now", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onShuffleAll,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = null,
                            tint = TextPure,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Shuffle", color = TextPure)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumShelfCard(
    album: AlbumEntity,
    trackCount: Int,
    onClick: () -> Unit
) {
    GlassCard(
        cornerRadius = 20.dp,
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onClick)
            .testTag("album_card_${album.id}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                PosterArtwork(
                    posterUri = album.coverUri,
                    contentDescription = album.title,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = album.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPure,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = NeonViolet,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "$trackCount track${if (trackCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumDetailScreen(
    album: AlbumEntity,
    tracks: List<SongEntity>,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onLikeSong: (SongEntity) -> Unit,
    onDownloadSong: (SongEntity) -> Unit,
    onShareSong: (SongEntity) -> Unit,
    onAddToPlaylist: (SongEntity) -> Unit
) {
    BackHandler(onBack = onBack)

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
            item(key = "album_top") {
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
                    Text(
                        text = "Album",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPure
                    )
                }
            }

            item(key = "album_hero") {
                GlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, GlassBorder, RoundedCornerShape(18.dp))
                        ) {
                            PosterArtwork(
                                posterUri = album.coverUri,
                                contentDescription = album.title,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = album.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPure,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (album.musicDirector.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Music by ${album.musicDirector}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricCyan
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${tracks.size} Tracks",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            if (tracks.isNotEmpty()) {
                                Button(
                                    onClick = { onPlaySong(tracks.first()) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = ObsidianVoid
                                    )
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play Album", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            items(tracks, key = { "album_track_${it.id}" }) { song ->
                SongListRowCard(
                    song = song,
                    isCurrentlyPlaying = song.id == activeSongId,
                    isDownloading = song.id in downloadingSongIds,
                    onPlayClick = { onPlaySong(song) },
                    onLikeClick = { onLikeSong(song) },
                    onDownloadClick = { onDownloadSong(song) },
                    onShareClick = { onShareSong(song) },
                    onAddToPlaylistClick = { onAddToPlaylist(song) }
                )
            }
        }
    }
}
