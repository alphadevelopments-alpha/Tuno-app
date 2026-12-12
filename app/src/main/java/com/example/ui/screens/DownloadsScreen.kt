package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SongEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.SongListRowCard
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MintWave
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary

@Composable
fun DownloadsScreen(
    downloadedSongs: List<SongEntity>,
    activeSongId: Long?,
    downloadingSongIds: Set<Long>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onPlaySong: (SongEntity, List<SongEntity>) -> Unit,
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
                top = 14.dp,
                bottom = bottomContentPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "downloads_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(DeepIndigoSurface.copy(alpha = 0.78f))
                            .border(1.dp, GlassBorder, CircleShape)
                            .testTag("downloads_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = TextPure
                        )
                    }
                    Text(
                        text = "Downloads",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPure
                    )
                }
            }

            item(key = "downloads_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    ElectricCyan.copy(alpha = 0.30f),
                                    MintWave.copy(alpha = 0.24f),
                                    DeepIndigoSurface
                                )
                            )
                        )
                        .border(1.dp, ElectricCyan.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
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
                                        Brush.linearGradient(listOf(ElectricCyan, MintWave))
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = null,
                                    tint = ObsidianVoid,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Downloaded Songs",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = TextPure
                                )
                                Text(
                                    text = "${downloadedSongs.size} saved track${if (downloadedSongs.size == 1) "" else "s"} in Music/Tuno",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        if (downloadedSongs.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onPlaySong(downloadedSongs.first(), downloadedSongs) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricCyan,
                                        contentColor = ObsidianVoid
                                    ),
                                    modifier = Modifier.testTag("downloads_play_all_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play All", fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        onPlaySong(downloadedSongs.random(), downloadedSongs.shuffled())
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorder)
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

            if (downloadedSongs.isEmpty()) {
                item(key = "downloads_empty") {
                    GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "No downloaded songs yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPure
                            )
                            Text(
                                text = "Tap the three-dots menu on any song or the download icon on the player to save songs directly to your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(downloadedSongs, key = { "downloaded_${it.id}" }) { song ->
                    SongListRowCard(
                        song = song,
                        isCurrentlyPlaying = song.id == activeSongId,
                        isDownloading = song.id in downloadingSongIds,
                        onPlayClick = { onPlaySong(song, downloadedSongs) },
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
