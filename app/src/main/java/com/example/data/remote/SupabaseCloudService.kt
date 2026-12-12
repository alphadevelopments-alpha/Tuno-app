package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class CloudAlbumDto(
    val id: String,
    val title: String,
    val coverUrl: String,
    val movieTitle: String,
    val musicDirector: String,
    val createdAt: Long
)

data class CloudSongDto(
    val id: String,
    val albumCloudId: String?,
    val albumTitle: String,
    val movieTitle: String,
    val songTitle: String,
    val actorName: String,
    val actressName: String,
    val musicDirector: String,
    val singerName: String,
    val language: String,
    val genre: String,
    val releaseYear: String,
    val trackType: String,
    val durationText: String,
    val durationMs: Long,
    val audioUrl: String,
    val posterUrl: String,
    val createdAt: Long
)

class SupabaseCloudService {

    companion object {
        private const val BUCKET_NAME = "tuno-media"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val baseUrl: String = normalizeSupabaseBaseUrl(BuildConfig.SUPABASE_URL)
    private val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim().trim('"', '\'')

    val isConfigured: Boolean
        get() {
            if (baseUrl.isBlank() || anonKey.isBlank()) return false
            if (baseUrl.equals("YOUR_SUPABASE_URL", ignoreCase = true)) return false
            if (anonKey.equals("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)) return false
            val parsed = baseUrl.toHttpUrlOrNull() ?: return false
            return parsed.scheme == "https" && parsed.host.isNotBlank()
        }

    private fun normalizeSupabaseBaseUrl(raw: String): String {
        val cleaned = raw.trim().trim('"', '\'').trimEnd('/')
        if (cleaned.isBlank()) return ""
        val withScheme = if (
            cleaned.startsWith("http://", ignoreCase = true) ||
            cleaned.startsWith("https://", ignoreCase = true)
        ) {
            cleaned
        } else if (cleaned.contains(".")) {
            "https://$cleaned"
        } else {
            return cleaned
        }
        val parsed = withScheme.toHttpUrlOrNull() ?: return cleaned
        val portSuffix = if (
            (parsed.scheme == "https" && parsed.port != 443) ||
            (parsed.scheme == "http" && parsed.port != 80)
        ) ":${parsed.port}" else ""
        return "${parsed.scheme}://${parsed.host}$portSuffix"
    }

    private fun ensureConfigured() {
        if (!isConfigured) {
            throw IllegalStateException(
                "Cloud storage is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }
    }

    /**
     * Supports both modern Supabase publishable keys (`sb_publishable_*`, sent via `apikey` only)
     * and legacy JWT anon keys (`eyJ*`, sent via both `apikey` and `Authorization: Bearer`).
     */
    private fun Request.Builder.withSupabaseAuth(): Request.Builder {
        header("apikey", anonKey)
        if (!anonKey.startsWith("sb_", ignoreCase = true)) {
            header("Authorization", "Bearer $anonKey")
        }
        return this
    }

    suspend fun uploadMediaFile(
        file: File,
        folder: String,
        isAudio: Boolean
    ): String = withContext(Dispatchers.IO) {
        ensureConfigured()
        if (!file.exists() || !file.isFile) {
            throw IOException("Selected file could not be read for upload.")
        }

        val safeFolder = folder.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifBlank { if (isAudio) "audio" else "posters" }
        val safeExt = file.extension
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .ifBlank { if (isAudio) "mp3" else "jpg" }
        val objectPath = "$safeFolder/${UUID.randomUUID()}.$safeExt"
        val contentType = resolveMimeType(safeExt, isAudio)

        val uploadUrl = "$baseUrl/storage/v1/object/$BUCKET_NAME/$objectPath"
            .toHttpUrlOrNull()
            ?: throw IllegalStateException("Invalid cloud storage URL.")

        val request = Request.Builder()
            .url(uploadUrl)
            .withSupabaseAuth()
            .header("x-upsert", "true")
            .header("Content-Type", contentType)
            .post(file.asRequestBody(contentType.toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string()?.take(240).orEmpty()
                throw IOException("Cloud upload failed (${response.code}): $errBody")
            }
        }

        "$baseUrl/storage/v1/object/public/$BUCKET_NAME/$objectPath"
    }

    suspend fun insertAlbum(
        title: String,
        coverUrl: String,
        movieTitle: String,
        musicDirector: String,
        createdAt: Long
    ): CloudAlbumDto = withContext(Dispatchers.IO) {
        ensureConfigured()
        val url = "$baseUrl/rest/v1/tuno_albums".toHttpUrlOrNull()
            ?: throw IllegalStateException("Invalid cloud albums endpoint.")

        val payload = JSONObject().apply {
            put("title", title)
            put("cover_url", coverUrl)
            put("movie_title", movieTitle)
            put("music_director", musicDirector)
            put("created_at", createdAt)
        }

        val request = Request.Builder()
            .url(url)
            .withSupabaseAuth()
            .header("Prefer", "return=representation")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Cloud album save failed (${response.code}): ${bodyStr.take(240)}")
            }
            val arr = JSONArray(bodyStr)
            parseAlbum(arr.getJSONObject(0))
        }
    }

    suspend fun insertSong(
        albumCloudId: String?,
        albumTitle: String,
        movieTitle: String,
        songTitle: String,
        actorName: String,
        actressName: String,
        musicDirector: String,
        singerName: String,
        language: String,
        genre: String,
        releaseYear: String,
        trackType: String,
        durationText: String,
        durationMs: Long,
        audioUrl: String,
        posterUrl: String,
        createdAt: Long
    ): CloudSongDto = withContext(Dispatchers.IO) {
        ensureConfigured()
        val url = "$baseUrl/rest/v1/tuno_songs".toHttpUrlOrNull()
            ?: throw IllegalStateException("Invalid cloud songs endpoint.")

        val payload = JSONObject().apply {
            if (!albumCloudId.isNullOrBlank()) {
                put("album_cloud_id", albumCloudId)
            }
            put("album_title", albumTitle)
            put("movie_title", movieTitle)
            put("song_title", songTitle)
            put("actor_name", actorName)
            put("actress_name", actressName)
            put("music_director", musicDirector)
            put("singer_name", singerName)
            put("language", language)
            put("genre", genre)
            put("release_year", releaseYear)
            put("track_type", trackType)
            put("duration_text", durationText)
            put("duration_ms", durationMs)
            put("audio_url", audioUrl)
            put("poster_url", posterUrl)
            put("created_at", createdAt)
        }

        val request = Request.Builder()
            .url(url)
            .withSupabaseAuth()
            .header("Prefer", "return=representation")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Cloud song save failed (${response.code}): ${bodyStr.take(240)}")
            }
            val arr = JSONArray(bodyStr)
            parseSong(arr.getJSONObject(0))
        }
    }

    suspend fun fetchAllAlbums(): List<CloudAlbumDto> = withContext(Dispatchers.IO) {
        ensureConfigured()
        val url = "$baseUrl/rest/v1/tuno_albums".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("select", "*")
            ?.addQueryParameter("order", "created_at.desc")
            ?.build()
            ?: throw IllegalStateException("Invalid cloud albums endpoint.")

        val request = Request.Builder()
            .url(url)
            .withSupabaseAuth()
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch cloud albums (${response.code}): ${bodyStr.take(240)}")
            }
            val arr = JSONArray(bodyStr)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(parseAlbum(arr.getJSONObject(i)))
                }
            }
        }
    }

    suspend fun fetchAllSongs(): List<CloudSongDto> = withContext(Dispatchers.IO) {
        ensureConfigured()
        val url = "$baseUrl/rest/v1/tuno_songs".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("select", "*")
            ?.addQueryParameter("order", "created_at.desc")
            ?.build()
            ?: throw IllegalStateException("Invalid cloud songs endpoint.")

        val request = Request.Builder()
            .url(url)
            .withSupabaseAuth()
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch cloud songs (${response.code}): ${bodyStr.take(240)}")
            }
            val arr = JSONArray(bodyStr)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    add(parseSong(arr.getJSONObject(i)))
                }
            }
        }
    }

    suspend fun deleteSong(cloudId: String) = withContext(Dispatchers.IO) {
        ensureConfigured()
        val url = "$baseUrl/rest/v1/tuno_songs".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("id", "eq.$cloudId")
            ?.build()
            ?: return@withContext

        val request = Request.Builder()
            .url(url)
            .withSupabaseAuth()
            .delete()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to delete cloud song (${response.code})")
            }
        }
    }

    suspend fun deleteAlbum(cloudId: String) = withContext(Dispatchers.IO) {
        ensureConfigured()
        // Delete child songs in this album first, then delete the album itself
        val songsUrl = "$baseUrl/rest/v1/tuno_songs".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("album_cloud_id", "eq.$cloudId")
            ?.build()
        if (songsUrl != null) {
            val deleteSongsReq = Request.Builder()
                .url(songsUrl)
                .withSupabaseAuth()
                .delete()
                .build()
            client.newCall(deleteSongsReq).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Failed to delete album songs (${response.code})")
                }
            }
        }

        val albumUrl = "$baseUrl/rest/v1/tuno_albums".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("id", "eq.$cloudId")
            ?.build()
            ?: return@withContext

        val deleteAlbumReq = Request.Builder()
            .url(albumUrl)
            .withSupabaseAuth()
            .delete()
            .build()

        client.newCall(deleteAlbumReq).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to delete cloud album (${response.code})")
            }
        }
    }

    suspend fun downloadFileToStream(
        fileUrl: String,
        output: OutputStream
    ) = withContext(Dispatchers.IO) {
        val parsed = fileUrl.toHttpUrlOrNull()
            ?: throw IOException("Invalid download URL.")
        if (parsed.scheme != "https" && parsed.scheme != "http") {
            throw IOException("Unsupported download URL scheme.")
        }
        val request = Request.Builder()
            .url(parsed)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Download failed (${response.code}).")
            }
            val body = response.body ?: throw IOException("Empty audio response.")
            body.byteStream().use { input ->
                input.copyTo(output)
            }
        }
    }

    private fun parseAlbum(obj: JSONObject): CloudAlbumDto = CloudAlbumDto(
        id = obj.getString("id"),
        title = obj.optString("title", ""),
        coverUrl = obj.optString("cover_url", ""),
        movieTitle = obj.optString("movie_title", ""),
        musicDirector = obj.optString("music_director", ""),
        createdAt = obj.optLong("created_at", System.currentTimeMillis())
    )

    private fun parseSong(obj: JSONObject): CloudSongDto = CloudSongDto(
        id = obj.getString("id"),
        albumCloudId = if (obj.isNull("album_cloud_id")) null else obj.optString("album_cloud_id", "").ifBlank { null },
        albumTitle = obj.optString("album_title", ""),
        movieTitle = obj.optString("movie_title", ""),
        songTitle = obj.optString("song_title", ""),
        actorName = obj.optString("actor_name", ""),
        actressName = obj.optString("actress_name", ""),
        musicDirector = obj.optString("music_director", ""),
        singerName = obj.optString("singer_name", ""),
        language = obj.optString("language", ""),
        genre = obj.optString("genre", ""),
        releaseYear = obj.optString("release_year", ""),
        trackType = obj.optString("track_type", "Normal Song").ifBlank { "Normal Song" },
        durationText = obj.optString("duration_text", "03:30"),
        durationMs = obj.optLong("duration_ms", 210_000L),
        audioUrl = obj.optString("audio_url", ""),
        posterUrl = obj.optString("poster_url", ""),
        createdAt = obj.optLong("created_at", System.currentTimeMillis())
    )

    private fun resolveMimeType(ext: String, isAudio: Boolean): String = if (isAudio) {
        when (ext) {
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "m4a", "aac" -> "audio/mp4"
            "ogg" -> "audio/ogg"
            "flac" -> "audio/flac"
            else -> "audio/mpeg"
        }
    } else {
        when (ext) {
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "image/jpeg"
        }
    }
}
