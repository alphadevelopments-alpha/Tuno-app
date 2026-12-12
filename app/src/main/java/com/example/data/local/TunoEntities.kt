package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "albums",
    indices = [Index(value = ["cloudId"], unique = true)]
)
data class AlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cloudId: String? = null,
    val title: String,
    val coverUri: String,
    val movieTitle: String = "",
    val musicDirector: String = "",
    val isAdminUpload: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

object TunoMetadataOptions {
    val LANGUAGES = listOf(
        "Telugu",
        "Hindi",
        "Tamil",
        "Kannada",
        "Malayalam",
        "English"
    )

    val GENRES = listOf(
        "Love / Romantic",
        "Sad",
        "Melody",
        "Dance / Party",
        "Mass / Hero Elevation",
        "Item",
        "Wedding",
        "Devotional",
        "Motivational",
        "Pop",
        "Hip Hop",
        "Rock",
        "Smooth"
    )

    const val TYPE_NORMAL_SONG = "Normal Song"
    const val TYPE_BGM_RINGTONE = "BGM / Ringtone"

    val TRACK_TYPES = listOf(
        TYPE_NORMAL_SONG,
        TYPE_BGM_RINGTONE
    )
}

@Entity(
    tableName = "songs",
    indices = [
        Index(value = ["albumId"]),
        Index(value = ["cloudId"], unique = true)
    ]
)
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cloudId: String? = null,
    val albumId: Long? = null,
    val albumTitle: String = "",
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
    val posterUri: String,
    val isLiked: Boolean = false,
    val isDownloaded: Boolean = false,
    val isAdminUpload: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val addedAt: Long = System.currentTimeMillis()
)
