package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Permanent local disk cache for remote song/album posters stored under filesDir
 * (not cacheDir), ensuring uploaded posters always display reliably even when completely offline.
 */
object PosterCacheManager {

    private const val CACHE_DIR_NAME = "tuno_poster_cache"

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val inFlightUrls = ConcurrentHashMap.newKeySet<String>()

    fun isRemoteUrl(uri: String): Boolean =
        uri.startsWith("https://", ignoreCase = true) || uri.startsWith("http://", ignoreCase = true)

    fun getCachedFile(context: Context, url: String): File? {
        if (!isRemoteUrl(url)) return null
        val file = targetFileForUrl(context, url)
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun cacheLocalFileForUrl(context: Context, sourceFile: File, remoteUrl: String) {
        if (!isRemoteUrl(remoteUrl) || !sourceFile.exists() || sourceFile.length() <= 0L) return
        try {
            val dest = targetFileForUrl(context, remoteUrl)
            dest.parentFile?.mkdirs()
            val temp = File(dest.parentFile, "${dest.name}.tmp")
            sourceFile.inputStream().use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output)
                }
            }
            if (temp.length() > 0L) {
                if (dest.exists()) dest.delete()
                temp.renameTo(dest)
            } else {
                temp.delete()
            }
        } catch (_: Exception) {
        }
    }

    suspend fun ensureCachedFromUrl(context: Context, remoteUrl: String): File? =
        withContext(Dispatchers.IO) {
            if (!isRemoteUrl(remoteUrl)) return@withContext null
            val existing = getCachedFile(context, remoteUrl)
            if (existing != null) return@withContext existing

            if (!inFlightUrls.add(remoteUrl)) {
                return@withContext getCachedFile(context, remoteUrl)
            }
            try {
                val dest = targetFileForUrl(context, remoteUrl)
                dest.parentFile?.mkdirs()
                val temp = File(dest.parentFile, "${dest.name}.tmp")
                val request = Request.Builder().url(remoteUrl).get().build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val body = response.body ?: return@withContext null
                    body.byteStream().use { input ->
                        FileOutputStream(temp).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                if (temp.exists() && temp.length() > 0L) {
                    if (dest.exists()) dest.delete()
                    if (temp.renameTo(dest)) dest else null
                } else {
                    temp.delete()
                    null
                }
            } catch (_: Exception) {
                null
            } finally {
                inFlightUrls.remove(remoteUrl)
            }
        }

    private fun targetFileForUrl(context: Context, url: String): File {
        val dir = File(context.applicationContext.filesDir, CACHE_DIR_NAME)
        val hash = sha256Hex(url.trim())
        return File(dir, "$hash.img")
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }
}
