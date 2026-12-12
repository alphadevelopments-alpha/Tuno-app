package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaylistEntity
import com.example.data.local.SongEntity
import com.example.data.local.TunoMetadataOptions
import com.example.ui.PlaylistWithSongs
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSubtleBorder
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@Composable
fun AnimatedLikeButton(
    isLiked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "like_bounce"
    )
    IconButton(
        onClick = onToggle,
        modifier = modifier
            .size(48.dp)
            .testTag("like_song_button")
    ) {
        Icon(
            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_like_song),
            tint = if (isLiked) PulseMagenta else TextSecondary,
            modifier = Modifier
                .size(22.dp)
                .scale(scale)
        )
    }
}

@Composable
fun DownloadSongButton(
    isDownloading: Boolean,
    onDownload: () -> Unit,
    tint: Color = TextSecondary,
    testTag: String = "download_song_button",
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onDownload,
        enabled = !isDownloading,
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        if (isDownloading) {
            CircularProgressIndicator(
                color = ElectricCyan,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Download,
                contentDescription = stringResource(R.string.cd_download_song),
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun SongOverflowMenuButton(
    song: SongEntity,
    isDownloading: Boolean,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToPlaylistClick: (() -> Unit)? = null,
    iconTint: Color = TextSecondary,
    containerColor: Color = Color.Transparent,
    testTag: String = "song_menu_btn_${song.id}",
    modifier: Modifier = Modifier
) {
    var expanded by remember(song.id) { mutableStateOf(false) }

    Box(modifier = modifier) {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        color = ElectricCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MidnightSlate,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (song.isLiked) "Remove Like" else "Like",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPure
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (song.isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = if (song.isLiked) PulseMagenta else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onLikeClick()
                },
                modifier = Modifier.testTag("menu_like_${song.id}")
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = if (isDownloading) "Downloading…" else "Download",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPure
                    )
                },
                leadingIcon = {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            color = ElectricCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                enabled = !isDownloading,
                onClick = {
                    expanded = false
                    onDownloadClick()
                },
                modifier = Modifier.testTag("menu_download_${song.id}")
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPure
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    expanded = false
                    onShareClick()
                },
                modifier = Modifier.testTag("menu_share_${song.id}")
            )

            if (onAddToPlaylistClick != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Add to Playlist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPure
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = null,
                            tint = NeonViolet,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onAddToPlaylistClick()
                    },
                    modifier = Modifier.testTag("menu_playlist_${song.id}")
                )
            }
        }
    }
}

@Composable
fun SongListRowCard(
    song: SongEntity,
    isCurrentlyPlaying: Boolean,
    isDownloading: Boolean = false,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToPlaylistClick: () -> Unit,
    matchBadges: List<String> = emptyList(),
    trailingExtra: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val activeBorder = if (isCurrentlyPlaying) ElectricCyan.copy(alpha = 0.65f) else GlassSubtleBorder
    val isBgm = song.trackType.equals(TunoMetadataOptions.TYPE_BGM_RINGTONE, ignoreCase = true)
    GlassCard(
        cornerRadius = 18.dp,
        borderColor = activeBorder,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlayClick)
            .testTag("song_card_${song.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = if (isCurrentlyPlaying) 1.5.dp else 1.dp,
                        color = if (isCurrentlyPlaying) ElectricCyan else GlassBorder,
                        shape = RoundedCornerShape(12.dp)
                    )
            ) {
                PosterArtwork(
                    posterUri = song.posterUri,
                    contentDescription = "${song.songTitle} poster",
                    modifier = Modifier.matchParentSize()
                )
                if (isCurrentlyPlaying) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(ObsidianVoid.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = song.songTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrentlyPlaying) ElectricCyan else TextPure,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isBgm) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonViolet.copy(alpha = 0.24f))
                                .border(0.8.dp, NeonViolet.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "BGM",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPure
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOf(song.singerName, song.movieTitle)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val detailLine = listOf(
                    song.durationText,
                    song.language,
                    song.genre,
                    song.releaseYear
                ).filter { it.isNotBlank() }.joinToString(" · ")
                Text(
                    text = detailLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (matchBadges.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        matchBadges.take(3).forEach { badge ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ElectricCyan.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingExtra?.invoke()
                SongOverflowMenuButton(
                    song = song,
                    isDownloading = isDownloading,
                    onLikeClick = onLikeClick,
                    onDownloadClick = onDownloadClick,
                    onShareClick = onShareClick,
                    onAddToPlaylistClick = onAddToPlaylistClick,
                    testTag = "song_menu_btn_${song.id}"
                )
            }
        }
    }
}

@Composable
fun FeaturedSongPosterCard(
    song: SongEntity,
    isCurrentlyPlaying: Boolean,
    isDownloading: Boolean = false,
    onPlayClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToPlaylistClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isBgm = song.trackType.equals(TunoMetadataOptions.TYPE_BGM_RINGTONE, ignoreCase = true)
    GlassCard(
        cornerRadius = 20.dp,
        borderColor = if (isCurrentlyPlaying) ElectricCyan.copy(alpha = 0.7f) else GlassBorder,
        modifier = modifier
            .width(178.dp)
            .clickable(onClick = onPlayClick)
            .testTag("featured_song_card_${song.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                PosterArtwork(
                    posterUri = song.posterUri,
                    contentDescription = "${song.songTitle} cover",
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.20f),
                                    Color.Transparent,
                                    ObsidianVoid.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
                // Duration chip top-left
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ObsidianVoid.copy(alpha = 0.68f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = song.durationText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPure
                    )
                }
                if (isBgm) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonViolet.copy(alpha = 0.88f))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "BGM",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPure
                        )
                    }
                }
                // Compact 3-dots menu at top-right corner of poster
                SongOverflowMenuButton(
                    song = song,
                    isDownloading = isDownloading,
                    onLikeClick = onLikeClick,
                    onDownloadClick = onDownloadClick,
                    onShareClick = onShareClick,
                    onAddToPlaylistClick = onAddToPlaylistClick,
                    iconTint = TextPure,
                    containerColor = ObsidianVoid.copy(alpha = 0.64f),
                    testTag = "featured_menu_btn_${song.id}",
                    modifier = Modifier.align(Alignment.TopEnd)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = song.songTitle,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentlyPlaying) ElectricCyan else TextPure,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.singerName.ifBlank { song.movieTitle },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val metaLine = listOf(song.language, song.releaseYear, song.movieTitle)
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString(" · ")
            if (metaLine.isNotBlank()) {
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistBottomSheet(
    song: SongEntity,
    playlists: List<PlaylistWithSongs>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (PlaylistEntity) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSlate,
        contentColor = TextPure
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(
                text = "Add to My Playlist",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPure
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${song.songTitle} · ${song.singerName}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Quick create new playlist row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    placeholder = { Text("Create new playlist…", color = TextMuted) },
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
                        .weight(1f)
                        .testTag("sheet_new_playlist_input")
                )
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onCreateAndAdd(newName)
                            newName = ""
                        }
                    },
                    enabled = newName.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("sheet_create_playlist_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (playlists.isEmpty()) {
                Text(
                    text = "No playlists yet. Create your first one above!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(playlists, key = { it.playlist.id }) { item ->
                        val alreadyAdded = item.songs.any { it.id == song.id }
                        GlassCard(
                            cornerRadius = 14.dp,
                            borderColor = if (alreadyAdded) ElectricCyan.copy(alpha = 0.5f) else GlassSubtleBorder,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectPlaylist(item.playlist) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(NeonViolet, ElectricCyan))
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QueueMusic,
                                        contentDescription = null,
                                        tint = TextPure,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.playlist.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPure
                                    )
                                    Text(
                                        text = "${item.songs.size} tracks",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (alreadyAdded) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Already in playlist",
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
