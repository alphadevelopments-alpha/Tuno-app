package com.example.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdDiagnosticsState
import com.example.ads.TunoAdManager
import com.example.data.local.AlbumEntity
import com.example.data.local.SongEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.PosterArtwork
import com.example.ui.components.TunoGeometricLogo
import com.example.ui.components.TunoObsidianBackground
import com.example.ui.theme.CinemaGold
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MintWave
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

private enum class AdminCatalogFilter(val label: String) {
    ALL("All"),
    ALBUMS("Albums"),
    SONGS("Songs")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    allSongs: List<SongEntity>,
    albums: List<AlbumEntity>,
    showUploadChoiceSheet: Boolean,
    isCloudConfigured: Boolean,
    isSyncingCloud: Boolean,
    onSyncNow: () -> Unit,
    onNavigateHome: () -> Unit,
    onOpenUploadChoice: () -> Unit,
    onDismissUploadChoice: () -> Unit,
    onChooseSingleSong: () -> Unit,
    onChooseAlbum: () -> Unit,
    onPlaySong: (SongEntity) -> Unit,
    onDeleteSong: (SongEntity) -> Unit,
    onDeleteAlbum: (AlbumEntity) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val adDiagnostics by TunoAdManager.diagnostics.collectAsStateWithLifecycle()
    var albumPendingDelete by remember { mutableStateOf<AlbumEntity?>(null) }
    var songPendingDelete by remember { mutableStateOf<SongEntity?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(AdminCatalogFilter.ALL) }

    val trimmedQuery = searchQuery.trim()
    val isSearching = trimmedQuery.isNotEmpty()
    val queryTokens = remember(trimmedQuery) {
        trimmedQuery.lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    val filteredAlbums = remember(albums, queryTokens) {
        if (queryTokens.isEmpty()) {
            albums
        } else {
            albums.filter { album ->
                val haystack = listOf(
                    album.title,
                    album.movieTitle,
                    album.musicDirector
                ).joinToString(" ").lowercase()
                queryTokens.all { token -> haystack.contains(token) }
            }
        }
    }

    val filteredSongs = remember(allSongs, queryTokens) {
        if (queryTokens.isEmpty()) {
            allSongs
        } else {
            allSongs.filter { song ->
                val haystack = listOf(
                    song.songTitle,
                    song.movieTitle,
                    song.albumTitle,
                    song.singerName,
                    song.musicDirector,
                    song.actorName,
                    song.actressName,
                    song.language,
                    song.genre,
                    song.releaseYear
                ).joinToString(" ").lowercase()
                queryTokens.all { token -> haystack.contains(token) }
            }
        }
    }

    val showAlbumsSection = selectedFilter != AdminCatalogFilter.SONGS
    val showSongsSection = selectedFilter != AdminCatalogFilter.ALBUMS

    val targetDeleteAlbum = albumPendingDelete
    if (targetDeleteAlbum != null) {
        val trackCount = allSongs.count { it.albumId == targetDeleteAlbum.id }
        AlertDialog(
            onDismissRequest = { albumPendingDelete = null },
            containerColor = MidnightSlate,
            titleContentColor = TextPure,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete Album?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "This will remove \"${targetDeleteAlbum.title}\" and its $trackCount track${if (trackCount == 1) "" else "s"} from the catalog.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAlbum(targetDeleteAlbum)
                        albumPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_album_button")
                ) {
                    Text("Delete", color = CoralError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { albumPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    val targetDeleteSong = songPendingDelete
    if (targetDeleteSong != null) {
        AlertDialog(
            onDismissRequest = { songPendingDelete = null },
            containerColor = MidnightSlate,
            titleContentColor = TextPure,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete Song?",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "Remove \"${targetDeleteSong.songTitle}\" (${targetDeleteSong.movieTitle}) permanently from the catalog?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSong(targetDeleteSong)
                        songPendingDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_song_button")
                ) {
                    Text("Delete", color = CoralError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { songPendingDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showUploadChoiceSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismissUploadChoice,
            sheetState = sheetState,
            containerColor = MidnightSlate,
            contentColor = TextPure
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Choose Upload Type",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPure
                )

                UploadOptionCard(
                    title = "Single Song",
                    icon = Icons.Rounded.AudioFile,
                    accent = ElectricCyan,
                    onClick = onChooseSingleSong,
                    testTag = "upload_option_single_song"
                )

                UploadOptionCard(
                    title = "Album",
                    icon = Icons.Rounded.Album,
                    accent = NeonViolet,
                    onClick = onChooseAlbum,
                    testTag = "upload_option_album"
                )
            }
        }
    }

    TunoObsidianBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 900.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Top Bar with Logo, Admin Badge, Prominent HOME button & Logout
                item(key = "admin_top_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TunoGeometricLogo(size = 38.dp, animate = true)
                            Column {
                                Text(
                                    text = stringResource(R.string.admin_dashboard_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "TUNOMUSIC CONTROL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CinemaGold
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onNavigateHome,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("admin_home_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Home,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Home", fontWeight = FontWeight.Bold)
                            }

                            IconButton(
                                onClick = onLogout,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("admin_logout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Log out",
                                    tint = CoralError
                                )
                            }
                        }
                    }
                }

                // Quick Catalog Search Bar (jumps straight to matching albums & songs for fast management/deletion)
                item(key = "admin_catalog_search") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.admin_search_placeholder),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search catalog",
                                    tint = ElectricCyan
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            selectedFilter = AdminCatalogFilter.ALL
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("admin_clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = TextSecondary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricCyan,
                                unfocusedBorderColor = GlassBorder,
                                focusedContainerColor = DeepIndigoSurface.copy(alpha = 0.88f),
                                unfocusedContainerColor = DeepIndigoSurface.copy(alpha = 0.65f),
                                focusedTextColor = TextPure,
                                unfocusedTextColor = TextPure
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input")
                        )

                        if (isSearching || selectedFilter != AdminCatalogFilter.ALL) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdminCatalogFilter.entries.forEach { filter ->
                                    val isSelected = selectedFilter == filter
                                    val count = when (filter) {
                                        AdminCatalogFilter.ALL -> filteredAlbums.size + filteredSongs.size
                                        AdminCatalogFilter.ALBUMS -> filteredAlbums.size
                                        AdminCatalogFilter.SONGS -> filteredSongs.size
                                    }
                                    val accent = when (filter) {
                                        AdminCatalogFilter.ALL -> ElectricCyan
                                        AdminCatalogFilter.ALBUMS -> NeonViolet
                                        AdminCatalogFilter.SONGS -> MintWave
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (isSelected) accent.copy(alpha = 0.22f)
                                                else DeepIndigoSurface.copy(alpha = 0.65f)
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) accent else GlassBorder,
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable { selectedFilter = filter }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("admin_filter_${filter.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = "${filter.label} ($count)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) accent else TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (!isSearching) {
                // Cloud Storage & Sync Status Banner
                item(key = "cloud_status_banner") {
                    val accent = if (isCloudConfigured) MintWave else ElectricCyan
                    GlassCard(
                        cornerRadius = 18.dp,
                        borderColor = accent.copy(alpha = 0.50f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_cloud_status_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCloudConfigured) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isCloudConfigured) "Cloud Storage Connected" else "Local Mode Active",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = accent
                                )
                                Text(
                                    text = if (isCloudConfigured) {
                                        "Uploads stream to all devices automatically"
                                    } else {
                                        "Add SUPABASE_URL & SUPABASE_ANON_KEY in AI Studio Secrets to sync across devices"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (isCloudConfigured) {
                                OutlinedButton(
                                    onClick = onSyncNow,
                                    enabled = !isSyncingCloud,
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("admin_sync_now_button")
                                ) {
                                    if (isSyncingCloud) {
                                        CircularProgressIndicator(
                                            color = accent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Sync", color = accent, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Start.io Monetization & Live Ad Diagnostics (Admin-only)
                item(key = "startio_ad_monitor") {
                    StartIoAdMonitorCard(
                        diagnostics = adDiagnostics,
                        onRetryLiveAds = {
                            TunoAdManager.forceReloadAllAds(context)
                            Toast.makeText(context, "Refreshing Start.io live ads…", Toast.LENGTH_SHORT).show()
                        },
                        onPreviewSampleAd = {
                            val activity = context as? Activity
                            if (activity != null) {
                                TunoAdManager.showAdminSampleAdPreview(activity) { message ->
                                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    )
                }

                // Primary Upload Hero Action Card
                item(key = "upload_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ElectricCyan.copy(alpha = 0.22f),
                                        NeonViolet.copy(alpha = 0.28f),
                                        PulseMagenta.copy(alpha = 0.20f)
                                    )
                                )
                            )
                            .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Publish New Music",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPure
                            )
                            Text(
                                text = "Upload single cinema tracks or complete multi-song albums with posters and rich metadata directly to the live Tuno catalog.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onOpenUploadChoice,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = TextPure
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(ElectricCyan, NeonViolet)
                                            )
                                        )
                                        .testTag("admin_upload_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudUpload,
                                        contentDescription = null,
                                        tint = ObsidianVoid,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.upload_music_button),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ObsidianVoid
                                    )
                                }

                                OutlinedButton(
                                    onClick = onNavigateHome,
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder),
                                    modifier = Modifier.height(54.dp)
                                ) {
                                    Text("Consumer App", color = TextPure)
                                }
                            }
                        }
                    }
                }

                // Live Stats
                item(key = "admin_stats") {
                    val adminUploads = allSongs.count { it.isAdminUpload }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdminMetricCard(
                            icon = Icons.Rounded.MusicNote,
                            value = allSongs.size.toString(),
                            label = "Live Songs",
                            accent = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            icon = Icons.Rounded.LibraryMusic,
                            value = albums.size.toString(),
                            label = "Albums",
                            accent = NeonViolet,
                            modifier = Modifier.weight(1f)
                        )
                        AdminMetricCard(
                            icon = Icons.Rounded.CloudUpload,
                            value = adminUploads.toString(),
                            label = "Uploads",
                            accent = MintWave,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                }

                if (isSearching &&
                    (!showAlbumsSection || filteredAlbums.isEmpty()) &&
                    (!showSongsSection || filteredSongs.isEmpty())
                ) {
                    item(key = "admin_search_empty") {
                        GlassCard(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_empty_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No results for \"$trimmedQuery\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPure
                                )
                                Text(
                                    text = "Try a song title, album name, movie, singer, music director, or year.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                TextButton(
                                    onClick = {
                                        searchQuery = ""
                                        selectedFilter = AdminCatalogFilter.ALL
                                    }
                                ) {
                                    Text("Clear Search", color = ElectricCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (showAlbumsSection && filteredAlbums.isNotEmpty()) {
                    item(key = "albums_catalog_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Albums Management",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPure
                            )
                            Text(
                                text = if (isSearching) {
                                    "${filteredAlbums.size} of ${albums.size} album${if (albums.size == 1) "" else "s"}"
                                } else {
                                    "${albums.size} album${if (albums.size == 1) "" else "s"}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSearching) NeonViolet else TextMuted
                            )
                        }
                    }

                    items(filteredAlbums, key = { "admin_album_${it.id}" }) { album ->
                        val trackCount = allSongs.count { it.albumId == album.id }
                        GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    PosterArtwork(
                                        posterUri = album.coverUri,
                                        contentDescription = album.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = album.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPure,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (album.cloudId != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ElectricCyan.copy(alpha = 0.16f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "CLOUD",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricCyan
                                                )
                                            }
                                        } else if (album.isAdminUpload) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(MintWave.copy(alpha = 0.16f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "LOCAL",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MintWave
                                                )
                                            }
                                        }
                                    }
                                    val albumMeta = listOf(
                                        "$trackCount track${if (trackCount == 1) "" else "s"}",
                                        album.movieTitle,
                                        album.musicDirector
                                    ).filter { it.isNotBlank() }.joinToString(" · ")
                                    Text(
                                        text = albumMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { albumPendingDelete = album },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("admin_delete_album_${album.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete album",
                                        tint = CoralError.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showSongsSection && (!isSearching || filteredSongs.isNotEmpty())) {
                item(key = "catalog_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Songs Management",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        Text(
                            text = if (isSearching) {
                                "${filteredSongs.size} of ${allSongs.size} song${if (allSongs.size == 1) "" else "s"}"
                            } else {
                                "${allSongs.size} song${if (allSongs.size == 1) "" else "s"}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSearching) ElectricCyan else TextMuted
                        )
                    }
                }

                items(filteredSongs, key = { "admin_song_${it.id}" }) { song ->
                    GlassCard(cornerRadius = 18.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                PosterArtwork(
                                    posterUri = song.posterUri,
                                    contentDescription = song.songTitle,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = song.songTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPure,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (song.cloudId != null) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ElectricCyan.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "CLOUD",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan
                                            )
                                        }
                                    } else if (song.isAdminUpload) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MintWave.copy(alpha = 0.16f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "LOCAL",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MintWave
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${song.movieTitle} · ${song.singerName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaSummary = listOf(
                                    song.durationText,
                                    song.language,
                                    song.genre,
                                    song.releaseYear,
                                    if (song.trackType.equals("BGM / Ringtone", ignoreCase = true)) "BGM" else ""
                                ).filter { it.isNotBlank() }.joinToString(" · ")
                                Text(
                                    text = metaSummary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onPlaySong(song) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview track",
                                    tint = ElectricCyan
                                )
                            }
                            IconButton(
                                onClick = { songPendingDelete = song },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("admin_delete_song_${song.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete song",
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
}

@Composable
private fun UploadOptionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    GlassCard(
        cornerRadius = 20.dp,
        borderColor = accent.copy(alpha = 0.55f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPure
            )
        }
    }
}

@Composable
private fun AdminMetricCard(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(cornerRadius = 18.dp, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = TextPure)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun StartIoAdMonitorCard(
    diagnostics: AdDiagnosticsState,
    onRetryLiveAds: () -> Unit,
    onPreviewSampleAd: () -> Unit
) {
    val modeLabel = if (diagnostics.isLiveMode) "LIVE ADS" else "TEST ADS"
    val modeColor = if (diagnostics.isLiveMode) MintWave else CinemaGold

    GlassCard(
        cornerRadius = 20.dp,
        borderColor = ElectricCyan.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_startio_monitor_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Start.io Monetization Status",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPure
                    )
                    Text(
                        text = "App ID: ${diagnostics.appId} · ${if (diagnostics.isEmulatorDevice) "Emulator" else "Real Device"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(modeColor.copy(alpha = 0.16f))
                        .border(1.dp, modeColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = modeColor
                    )
                }
            }

            AdStatusRow(label = "SDK", value = diagnostics.sdkStatus)
            AdStatusRow(label = "Home Banner", value = diagnostics.bannerStatus)
            AdStatusRow(label = "Download Ad", value = diagnostics.downloadAdStatus)
            AdStatusRow(label = "Home Native", value = diagnostics.nativeAdStatus)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRetryLiveAds,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_retry_ads_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Retry Live Ads",
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = onPreviewSampleAd,
                    enabled = !diagnostics.isPreviewLoading,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaGold.copy(alpha = 0.2f),
                        contentColor = CinemaGold
                    ),
                    border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_preview_sample_ad_button")
                ) {
                    if (diagnostics.isPreviewLoading) {
                        CircularProgressIndicator(
                            color = CinemaGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Preview Ad",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdStatusRow(label: String, value: String) {
    val isGood = value.startsWith("Initialized") || value.startsWith("Loaded") || value.startsWith("Ready")
    val isError = value.startsWith("Unfilled") || value.startsWith("Error")
    val statusColor = when {
        isGood -> MintWave
        isError -> CinemaGold
        else -> TextSecondary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
