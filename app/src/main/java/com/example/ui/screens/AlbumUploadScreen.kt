package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.NewSongDraft
import com.example.data.PickedMediaInfo
import com.example.data.local.TunoMetadataOptions
import com.example.ui.components.GlassCard
import com.example.ui.components.PosterArtwork
import com.example.ui.components.TunoObsidianBackground
import com.example.ui.theme.CoralError
import com.example.ui.theme.DeepIndigoSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MintWave
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PulseMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun AlbumUploadScreen(
    isUploading: Boolean,
    uploadStatusText: String?,
    onBack: () -> Unit,
    onImportAudio: suspend (Uri) -> PickedMediaInfo?,
    onImportImage: suspend (Uri) -> PickedMediaInfo?,
    onPublishAlbum: (albumTitle: String, coverUri: String, tracks: List<NewSongDraft>) -> Unit
) {
    BackHandler(enabled = !isUploading, onBack = onBack)

    val scope = rememberCoroutineScope()

    // Album-level state
    var albumTitle by remember { mutableStateOf("") }
    var albumCoverPath by remember { mutableStateOf("") }
    var albumCoverName by remember { mutableStateOf("") }
    val queuedTracks = remember { mutableStateListOf<NewSongDraft>() }
    var albumError by remember { mutableStateOf<String?>(null) }

    // Persistent Add Song composer state
    var isSongComposerExpanded by remember { mutableStateOf(false) }
    var trackAudioPath by remember { mutableStateOf("") }
    var trackAudioName by remember { mutableStateOf("") }
    var trackDurationMs by remember { mutableLongStateOf(0L) }
    var trackPosterOverride by remember { mutableStateOf("") }
    var trackPosterName by remember { mutableStateOf("") }
    var movieTitle by remember { mutableStateOf("") }
    var songTitle by remember { mutableStateOf("") }
    var actorName by remember { mutableStateOf("") }
    var actressName by remember { mutableStateOf("") }
    var musicDirector by remember { mutableStateOf("") }
    var singerName by remember { mutableStateOf("") }
    var selectedLanguage by remember { mutableStateOf(TunoMetadataOptions.LANGUAGES.first()) }
    var selectedGenre by remember { mutableStateOf(TunoMetadataOptions.GENRES.first()) }
    var releaseYear by remember { mutableStateOf("") }
    var selectedTrackType by remember { mutableStateOf(TunoMetadataOptions.TYPE_NORMAL_SONG) }
    var timeDuration by remember { mutableStateOf("") }
    var trackError by remember { mutableStateOf<String?>(null) }

    fun resetSongComposer(preserveSharedCredits: Boolean) {
        trackAudioPath = ""
        trackAudioName = ""
        trackDurationMs = 0L
        trackPosterOverride = ""
        trackPosterName = ""
        songTitle = ""
        singerName = ""
        timeDuration = ""
        selectedTrackType = TunoMetadataOptions.TYPE_NORMAL_SONG
        trackError = null
        if (!preserveSharedCredits) {
            movieTitle = ""
            actorName = ""
            actressName = ""
            musicDirector = ""
            selectedLanguage = TunoMetadataOptions.LANGUAGES.first()
            selectedGenre = TunoMetadataOptions.GENRES.first()
            releaseYear = ""
        }
    }

    val albumCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportImage(uri)
                if (info != null) {
                    albumCoverPath = info.storedPath
                    albumCoverName = info.displayName
                }
            }
        }
    }

    val trackAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportAudio(uri)
                if (info != null) {
                    trackAudioPath = info.storedPath
                    trackAudioName = info.displayName
                    trackDurationMs = info.durationMs
                    if (timeDuration.isBlank() && info.formattedDuration.isNotBlank()) {
                        timeDuration = info.formattedDuration
                    }
                    if (songTitle.isBlank()) {
                        songTitle = info.displayName.substringBeforeLast('.')
                            .replace("_", " ")
                            .replace("-", " ")
                    }
                    trackError = null
                }
            }
        }
    }

    val trackPosterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportImage(uri)
                if (info != null) {
                    trackPosterOverride = info.storedPath
                    trackPosterName = info.displayName
                }
            }
        }
    }

    TunoObsidianBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        enabled = !isUploading,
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
                            text = "Album Upload",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        Text(
                            text = "Cover photo + unlimited sequential tracks",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Album Cover Photo & Title Section
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Album Identity",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(DeepIndigoSurface)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (albumCoverPath.isNotBlank()) {
                                    PosterArtwork(
                                        posterUri = albumCoverPath,
                                        contentDescription = "Album cover preview",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Album,
                                        contentDescription = null,
                                        tint = NeonViolet,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        albumCoverPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("album_pick_cover_button")
                                ) {
                                    Icon(Icons.Rounded.Image, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (albumCoverPath.isNotBlank()) "Change Cover Photo"
                                        else stringResource(R.string.upload_album_cover),
                                        color = TextPure,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (albumCoverName.isNotBlank()) {
                                    Text(
                                        text = albumCoverName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintWave,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        MetadataInputField(
                            label = "Album Title *",
                            value = albumTitle,
                            onValueChange = {
                                albumTitle = it
                                if (movieTitle.isBlank()) movieTitle = it
                                albumError = null
                            },
                            placeholder = "e.g., Midnight Monsoon (OST)",
                            testTag = "album_title_input"
                        )
                    }
                }

                // Persistent "Add Song" Button (Always visible & active below Album Cover section!)
                Button(
                    onClick = {
                        if (!isSongComposerExpanded) {
                            if (movieTitle.isBlank() && albumTitle.isNotBlank()) {
                                movieTitle = albumTitle
                            }
                            isSongComposerExpanded = true
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonViolet.copy(alpha = 0.24f),
                        contentColor = TextPure
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("album_persistent_add_song_button")
                ) {
                    Icon(Icons.Rounded.Add, null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.add_song_button)} (${queuedTracks.size} added)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Expandable Track Composer Form (same audio selector + 7 metadata inputs)
                AnimatedVisibility(visible = isSongComposerExpanded) {
                    GlassCard(
                        cornerRadius = 22.dp,
                        borderColor = ElectricCyan.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Track #${queuedTracks.size + 1} Details",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ElectricCyan
                                )
                                TextButton(onClick = { isSongComposerExpanded = false }) {
                                    Text("Hide", color = TextSecondary)
                                }
                            }

                            OutlinedButton(
                                onClick = { trackAudioPicker.launch(arrayOf("audio/*")) },
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (trackAudioPath.isNotBlank()) MintWave else ElectricCyan
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("album_track_pick_audio_button")
                            ) {
                                Icon(
                                    imageVector = if (trackAudioPath.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = if (trackAudioPath.isNotBlank()) MintWave else ElectricCyan
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = trackAudioName.ifBlank { stringResource(R.string.upload_song_audio) },
                                    color = if (trackAudioPath.isNotBlank()) MintWave else TextPure,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepIndigoSurface)
                                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (trackPosterOverride.isNotBlank()) {
                                        PosterArtwork(
                                            posterUri = trackPosterOverride,
                                            contentDescription = "Selected song poster preview",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            trackPosterPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            1.dp,
                                            if (trackPosterOverride.isNotBlank()) MintWave else NeonViolet
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("album_track_pick_poster_button")
                                    ) {
                                        Icon(
                                            imageVector = if (trackPosterOverride.isNotBlank()) {
                                                Icons.Rounded.CheckCircle
                                            } else {
                                                Icons.Rounded.Image
                                            },
                                            contentDescription = null,
                                            tint = if (trackPosterOverride.isNotBlank()) MintWave else NeonViolet,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (trackPosterOverride.isNotBlank()) "Change Song Poster"
                                            else "Upload Song Poster",
                                            color = if (trackPosterOverride.isNotBlank()) MintWave else TextPure,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (trackPosterName.isNotBlank()) {
                                        Text(
                                            text = trackPosterName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MintWave,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            TrackTypeToggleSelector(
                                selectedType = selectedTrackType,
                                onSelectType = { selectedTrackType = it },
                                testTagPrefix = "album_track_type"
                            )

                            MetadataChipSelector(
                                label = "Language *",
                                options = TunoMetadataOptions.LANGUAGES,
                                selectedOption = selectedLanguage,
                                onSelectOption = { selectedLanguage = it },
                                accentColor = ElectricCyan,
                                testTagPrefix = "album_track_lang"
                            )

                            MetadataChipSelector(
                                label = "Genre *",
                                options = TunoMetadataOptions.GENRES,
                                selectedOption = selectedGenre,
                                onSelectOption = { selectedGenre = it },
                                accentColor = NeonViolet,
                                testTagPrefix = "album_track_genre"
                            )

                            YearInputField(
                                label = "Release Year",
                                value = releaseYear,
                                onValueChange = { releaseYear = it },
                                testTag = "album_track_year"
                            )

                            MetadataInputField("1. Movie Title", movieTitle, { movieTitle = it }, "e.g., Midnight Monsoon", "album_track_movie")
                            MetadataInputField("2. Song Title *", songTitle, { songTitle = it; trackError = null }, "e.g., Baarish Ki Dhun", "album_track_title")
                            MetadataInputField("3. Actor Name", actorName, { actorName = it }, "e.g., Ranbir Kapoor", "album_track_actor")
                            MetadataInputField("4. Actress Name", actressName, { actressName = it }, "e.g., Triptii Dimri", "album_track_actress")
                            MetadataInputField("5. Music Director Name", musicDirector, { musicDirector = it }, "e.g., A. R. Rahman", "album_track_director")
                            MetadataInputField("6. Singer Name", singerName, { singerName = it }, "e.g., Arijit Singh", "album_track_singer")
                            MetadataInputField("7. Time Duration", timeDuration, { timeDuration = it }, "e.g., 03:45", "album_track_duration")

                            if (trackError != null) {
                                Text(
                                    text = trackError!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CoralError
                                )
                            }

                            Button(
                                onClick = {
                                    when {
                                        trackAudioPath.isBlank() -> trackError = "Please pick an audio file for this track."
                                        songTitle.isBlank() -> trackError = "Please enter the Song Title."
                                        else -> {
                                            queuedTracks.add(
                                                NewSongDraft(
                                                    movieTitle = movieTitle.ifBlank { albumTitle },
                                                    songTitle = songTitle,
                                                    actorName = actorName,
                                                    actressName = actressName,
                                                    musicDirector = musicDirector,
                                                    singerName = singerName.ifBlank { "Tuno Artist" },
                                                    language = selectedLanguage,
                                                    genre = selectedGenre,
                                                    releaseYear = releaseYear.trim(),
                                                    trackType = selectedTrackType,
                                                    durationText = timeDuration.ifBlank { "03:30" },
                                                    durationMs = trackDurationMs,
                                                    audioPath = trackAudioPath,
                                                    posterUri = trackPosterOverride.ifBlank { albumCoverPath }
                                                )
                                            )
                                            resetSongComposer(preserveSharedCredits = true)
                                            isSongComposerExpanded = false
                                            albumError = null
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = ObsidianVoid
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("album_confirm_add_track_button")
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(6.dp))
                                Text("Add Track to Album", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Queued Album Tracklist
                if (queuedTracks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Album Tracklist (${queuedTracks.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure
                        )
                        queuedTracks.forEachIndexed { index, track ->
                            GlassCard(cornerRadius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(ElectricCyan.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ElectricCyan
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.songTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPure,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = listOf(
                                                track.singerName,
                                                track.language,
                                                track.genre,
                                                track.releaseYear,
                                                if (track.trackType == TunoMetadataOptions.TYPE_BGM_RINGTONE) "BGM" else ""
                                            ).filter { it.isNotBlank() }.joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { queuedTracks.removeAt(index) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove track",
                                            tint = CoralError
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (albumError != null) {
                    Text(
                        text = albumError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralError
                    )
                }

                // Final Upload Album Button
                Button(
                    enabled = !isUploading,
                    onClick = {
                        when {
                            albumTitle.isBlank() -> albumError = "Please enter an Album Title."
                            queuedTracks.isEmpty() -> albumError = "Add at least one song using the Add Song button."
                            else -> onPublishAlbum(albumTitle, albumCoverPath, queuedTracks.toList())
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        contentColor = TextPure,
                        disabledContentColor = TextPure
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(listOf(ElectricCyan, NeonViolet, PulseMagenta))
                        )
                        .testTag("submit_album_button")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            color = TextPure,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = uploadStatusText ?: "Uploading album…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPure,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Rounded.CloudUpload, null, tint = TextPure)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.upload_album_submit),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPure
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
