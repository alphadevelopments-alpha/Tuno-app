package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPure
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SingleSongUploadScreen(
    isUploading: Boolean,
    uploadStatusText: String?,
    onBack: () -> Unit,
    onImportAudio: suspend (Uri) -> PickedMediaInfo?,
    onImportImage: suspend (Uri) -> PickedMediaInfo?,
    onPublishSong: (NewSongDraft) -> Unit
) {
    BackHandler(enabled = !isUploading, onBack = onBack)

    val scope = rememberCoroutineScope()
    var audioPath by remember { mutableStateOf("") }
    var audioFileName by remember { mutableStateOf("") }
    var audioDurationMs by remember { mutableLongStateOf(0L) }
    var posterPath by remember { mutableStateOf("") }
    var posterFileName by remember { mutableStateOf("") }

    // Metadata fields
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
    var validationError by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportAudio(uri)
                if (info != null) {
                    audioPath = info.storedPath
                    audioFileName = info.displayName
                    audioDurationMs = info.durationMs
                    if (timeDuration.isBlank() && info.formattedDuration.isNotBlank()) {
                        timeDuration = info.formattedDuration
                    }
                    if (songTitle.isBlank()) {
                        songTitle = info.displayName.substringBeforeLast('.')
                            .replace("_", " ")
                            .replace("-", " ")
                    }
                    validationError = null
                }
            }
        }
    }

    val posterPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = onImportImage(uri)
                if (info != null) {
                    posterPath = info.storedPath
                    posterFileName = info.displayName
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
                            text = "Single Song Upload",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPure
                        )
                        Text(
                            text = "Attach audio, poster & cinema metadata",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                // Media Pickers Card (Upload Song + Upload Poster)
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Media Files",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure
                        )

                        // Upload Song Button (audio/*)
                        OutlinedButton(
                            onClick = { audioPicker.launch(arrayOf("audio/*")) },
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (audioPath.isNotBlank()) MintWave else ElectricCyan
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("single_pick_audio_button")
                        ) {
                            Icon(
                                imageVector = if (audioPath.isNotBlank()) Icons.Rounded.CheckCircle else Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = if (audioPath.isNotBlank()) MintWave else ElectricCyan
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (audioFileName.isNotBlank()) audioFileName else stringResource(R.string.upload_song_audio),
                                color = if (audioPath.isNotBlank()) MintWave else TextPure,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Upload Poster Button (image/*) + Live Preview
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepIndigoSurface)
                                    .border(1.dp, GlassBorder, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (posterPath.isNotBlank()) {
                                    PosterArtwork(
                                        posterUri = posterPath,
                                        contentDescription = "Selected poster preview",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = TextMuted,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        posterPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, NeonViolet),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("single_pick_poster_button")
                                ) {
                                    Icon(Icons.Rounded.Image, null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (posterPath.isNotBlank()) "Change Poster" else stringResource(R.string.upload_poster),
                                        color = TextPure
                                    )
                                }
                                if (posterFileName.isNotBlank()) {
                                    Text(
                                        text = posterFileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MintWave,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Track Classification Card (Type, Language, Genre, Year)
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Track Category & Discovery",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure
                        )

                        TrackTypeToggleSelector(
                            selectedType = selectedTrackType,
                            onSelectType = { selectedTrackType = it },
                            testTagPrefix = "single_track_type"
                        )

                        MetadataChipSelector(
                            label = "Language *",
                            options = TunoMetadataOptions.LANGUAGES,
                            selectedOption = selectedLanguage,
                            onSelectOption = { selectedLanguage = it },
                            accentColor = ElectricCyan,
                            testTagPrefix = "single_lang"
                        )

                        MetadataChipSelector(
                            label = "Genre *",
                            options = TunoMetadataOptions.GENRES,
                            selectedOption = selectedGenre,
                            onSelectOption = { selectedGenre = it },
                            accentColor = NeonViolet,
                            testTagPrefix = "single_genre"
                        )

                        YearInputField(
                            label = "Release Year",
                            value = releaseYear,
                            onValueChange = { releaseYear = it },
                            testTag = "single_field_year"
                        )
                    }
                }

                // Track Credits & Metadata Card
                GlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Track Metadata",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPure
                        )

                        MetadataInputField("1. Movie Title", movieTitle, { movieTitle = it }, "e.g., Midnight Monsoon", "field_movie_title")
                        MetadataInputField("2. Song Title *", songTitle, { songTitle = it; validationError = null }, "e.g., Baarish Ki Dhun", "field_song_title")
                        MetadataInputField("3. Actor Name", actorName, { actorName = it }, "e.g., Ranbir Kapoor", "field_actor_name")
                        MetadataInputField("4. Actress Name", actressName, { actressName = it }, "e.g., Triptii Dimri", "field_actress_name")
                        MetadataInputField("5. Music Director Name", musicDirector, { musicDirector = it }, "e.g., A. R. Rahman", "field_music_director")
                        MetadataInputField("6. Singer Name", singerName, { singerName = it }, "e.g., Arijit Singh", "field_singer_name")
                        MetadataInputField("7. Time Duration", timeDuration, { timeDuration = it }, "e.g., 03:45", "field_time_duration")
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CoralError
                    )
                }

                // Final Submit Button
                Button(
                    enabled = !isUploading,
                    onClick = {
                        when {
                            audioPath.isBlank() -> validationError = "Please select an audio file using Upload Song."
                            songTitle.isBlank() -> validationError = "Please enter the Song Title."
                            else -> {
                                onPublishSong(
                                    NewSongDraft(
                                        movieTitle = movieTitle.ifBlank { "Single Release" },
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
                                        durationMs = audioDurationMs,
                                        audioPath = audioPath,
                                        posterUri = posterPath
                                    )
                                )
                            }
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        contentColor = ObsidianVoid,
                        disabledContentColor = ObsidianVoid
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(ElectricCyan, NeonViolet)))
                        .testTag("submit_single_song_button")
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(
                            color = ObsidianVoid,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = uploadStatusText ?: "Uploading…",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianVoid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(Icons.Rounded.CloudUpload, null, tint = ObsidianVoid)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.upload_song_submit),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianVoid
                        )
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
internal fun MetadataInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextMuted) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassBorder,
            focusedContainerColor = DeepIndigoSurface.copy(alpha = 0.7f),
            unfocusedContainerColor = DeepIndigoSurface.copy(alpha = 0.45f),
            focusedTextColor = TextPure,
            unfocusedTextColor = TextPure,
            focusedLabelColor = ElectricCyan,
            unfocusedLabelColor = TextSecondary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
internal fun YearInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() }.take(4))
        },
        label = { Text(label) },
        placeholder = { Text("e.g., 2025", color = TextMuted) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ElectricCyan,
            unfocusedBorderColor = GlassBorder,
            focusedContainerColor = DeepIndigoSurface.copy(alpha = 0.7f),
            unfocusedContainerColor = DeepIndigoSurface.copy(alpha = 0.45f),
            focusedTextColor = TextPure,
            unfocusedTextColor = TextPure,
            focusedLabelColor = ElectricCyan,
            unfocusedLabelColor = TextSecondary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
internal fun TrackTypeToggleSelector(
    selectedType: String,
    onSelectType: (String) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Track Type *",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TunoMetadataOptions.TRACK_TYPES.forEach { option ->
                val isSelected = selectedType == option
                val isBgm = option == TunoMetadataOptions.TYPE_BGM_RINGTONE
                val accent = if (isBgm) NeonViolet else ElectricCyan
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.22f)
                            else DeepIndigoSurface.copy(alpha = 0.50f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accent else GlassBorder,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectType(option) }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("${testTagPrefix}_${if (isBgm) "bgm" else "normal"}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isBgm) Icons.Rounded.GraphicEq else Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (isSelected) accent else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = option,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TextPure else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MetadataChipSelector(
    label: String,
    options: List<String>,
    selectedOption: String,
    onSelectOption: (String) -> Unit,
    accentColor: Color,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = selectedOption == option
                val safeTag = option.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) accentColor.copy(alpha = 0.24f)
                            else DeepIndigoSurface.copy(alpha = 0.50f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else GlassBorder,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelectOption(option) }
                        .padding(horizontal = 13.dp, vertical = 9.dp)
                        .testTag("${testTagPrefix}_$safeTag"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) TextPure else TextSecondary
                    )
                }
            }
        }
    }
}
