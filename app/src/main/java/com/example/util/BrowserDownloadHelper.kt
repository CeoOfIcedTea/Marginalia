package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.CookieManager
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class BrowserDownloadResult {
    data class Success(val fileName: String, val locationLabel: String) : BrowserDownloadResult()
    data class Error(val message: String) : BrowserDownloadResult()
}

object BrowserDownloadHelper {

    private const val APP_SUBFOLDER = "Marginalia"
    private val blockedExtensions = setOf("dex", "jar", "so", "apk")

    suspend fun downloadMedia(
        context: Context,
        url: String,
        userAgent: String? = null,
        contentDisposition: String? = null,
        mimeTypeHint: String? = null,
        referer: String? = null
    ): BrowserDownloadResult = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return@withContext BrowserDownloadResult.Error("Invalid download link.")
        }

        if (cleanUrl.startsWith("data:", ignoreCase = true)) {
            return@withContext saveDataUri(context, cleanUrl, mimeTypeHint)
        }

        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            return@withContext BrowserDownloadResult.Error("Unsupported download source.")
        }

        var conn: HttpURLConnection? = null
        try {
            var currentUrl = cleanUrl
            var redirectCount = 0
            while (redirectCount < 6) {
                val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    if (!userAgent.isNullOrBlank()) setRequestProperty("User-Agent", userAgent)
                    if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
                    val cookies = runCatching { CookieManager.getInstance().getCookie(currentUrl) }.getOrNull()
                    if (!cookies.isNullOrBlank()) setRequestProperty("Cookie", cookies)
                }
                connection.connect()
                val code = connection.responseCode
                if (code in listOf(
                        HttpURLConnection.HTTP_MOVED_PERM,
                        HttpURLConnection.HTTP_MOVED_TEMP,
                        HttpURLConnection.HTTP_SEE_OTHER,
                        307,
                        308
                    )
                ) {
                    val next = connection.getHeaderField("Location")
                    connection.disconnect()
                    if (next.isNullOrBlank()) break
                    currentUrl = URL(URL(currentUrl), next).toString()
                    redirectCount++
                } else {
                    conn = connection
                    break
                }
            }

            val activeConn = conn
                ?: return@withContext BrowserDownloadResult.Error("Could not connect to download server.")

            val statusCode = activeConn.responseCode
            if (statusCode !in 200..299) {
                return@withContext BrowserDownloadResult.Error("Download failed (HTTP $statusCode).")
            }

            val resolvedDisposition = contentDisposition ?: activeConn.getHeaderField("Content-Disposition")
            val serverMime = activeConn.contentType?.substringBefore(';')?.trim()?.lowercase()
            val finalMime = resolveMimeType(currentUrl, serverMime, mimeTypeHint)
            val rawName = URLUtil.guessFileName(currentUrl, resolvedDisposition, finalMime)
            val safeName = sanitizeFileName(rawName, finalMime)

            activeConn.inputStream.use { input ->
                saveStreamToStorage(context, input, safeName, finalMime)
            }
        } catch (e: Exception) {
            BrowserDownloadResult.Error(e.localizedMessage ?: "Download failed.")
        } finally {
            conn?.disconnect()
        }
    }

    private fun saveDataUri(
        context: Context,
        dataUri: String,
        mimeTypeHint: String?
    ): BrowserDownloadResult {
        return try {
            val commaIndex = dataUri.indexOf(',')
            if (commaIndex <= 0) {
                return BrowserDownloadResult.Error("Invalid embedded media data.")
            }
            val meta = dataUri.substring(5, commaIndex)
            val payload = dataUri.substring(commaIndex + 1)
            val isBase64 = meta.contains(";base64", ignoreCase = true)
            val mime = meta.substringBefore(';').trim().lowercase()
                .ifBlank { mimeTypeHint?.lowercase().orEmpty() }
                .ifBlank { "application/octet-stream" }

            val bytes = if (isBase64) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                Uri.decode(payload).toByteArray(Charsets.UTF_8)
            }
            if (bytes.isEmpty()) {
                return BrowserDownloadResult.Error("Embedded media was empty.")
            }

            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "bin"
            val fileName = sanitizeFileName("marginalia_${System.currentTimeMillis()}.$ext", mime)
            bytes.inputStream().use { input ->
                saveStreamToStorage(context, input, fileName, mime)
            }
        } catch (e: Exception) {
            BrowserDownloadResult.Error(e.localizedMessage ?: "Failed to save embedded media.")
        }
    }

    private fun saveStreamToStorage(
        context: Context,
        input: InputStream,
        fileName: String,
        mimeType: String
    ): BrowserDownloadResult {
        val isImage = mimeType.startsWith("image/")
        val isVideo = mimeType.startsWith("video/")
        val isAudio = mimeType.startsWith("audio/")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val (collection, relativePath, friendlyDir) = when {
                isImage -> Triple(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_PICTURES}/$APP_SUBFOLDER",
                    "Pictures/$APP_SUBFOLDER"
                )
                isVideo -> Triple(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_MOVIES}/$APP_SUBFOLDER",
                    "Movies/$APP_SUBFOLDER"
                )
                isAudio -> Triple(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_MUSIC}/$APP_SUBFOLDER",
                    "Music/$APP_SUBFOLDER"
                )
                else -> Triple(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${Environment.DIRECTORY_DOWNLOADS}/$APP_SUBFOLDER",
                    "Downloads/$APP_SUBFOLDER"
                )
            }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(collection, values)
            if (uri != null) {
                return try {
                    val out = resolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Could not open destination stream.")
                    out.use { input.copyTo(it) }
                    val doneValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(uri, doneValues, null, null)
                    BrowserDownloadResult.Success(fileName, "$friendlyDir/$fileName")
                } catch (e: Exception) {
                    runCatching { resolver.delete(uri, null, null) }
                    BrowserDownloadResult.Error(e.localizedMessage ?: "Failed writing file.")
                }
            }
        }

        // Fallback for Android 9 and below or if MediaStore insert returned null
        val targetDir = runCatching {
            val base = when {
                isImage -> Environment.DIRECTORY_PICTURES
                isVideo -> Environment.DIRECTORY_MOVIES
                isAudio -> Environment.DIRECTORY_MUSIC
                else -> Environment.DIRECTORY_DOWNLOADS
            }
            val dir = File(context.getExternalFilesDir(base) ?: File(context.filesDir, "downloads"), APP_SUBFOLDER)
            if (!dir.exists()) dir.mkdirs()
            dir
        }.getOrElse {
            File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }
        }

        var outFile = File(targetDir, fileName)
        if (outFile.exists()) {
            val base = fileName.substringBeforeLast('.')
            val ext = fileName.substringAfterLast('.', "")
            val suffix = if (ext.isNotEmpty()) ".$ext" else ""
            outFile = File(targetDir, "${base}_${System.currentTimeMillis()}$suffix")
        }

        FileOutputStream(outFile).use { output ->
            input.copyTo(output)
        }
        return BrowserDownloadResult.Success(outFile.name, "${targetDir.name}/${outFile.name}")
    }

    private fun resolveMimeType(url: String, serverMime: String?, hint: String?): String {
        val cleanServer = serverMime?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
        if (cleanServer != null) return cleanServer
        val cleanHint = hint?.substringBefore(';')?.trim()?.lowercase()
            ?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
        if (cleanHint != null) return cleanHint

        val ext = MimeTypeMap.getFileExtensionFromUrl(url)?.lowercase().orEmpty()
        if (ext.isNotBlank()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)?.let { return it }
            return when (ext) {
                "pdf" -> "application/pdf"
                "epub" -> "application/epub+zip"
                "cbz" -> "application/vnd.comicbook+zip"
                "webp" -> "image/webp"
                "mp4" -> "video/mp4"
                "webm" -> "video/webm"
                "mp3" -> "audio/mpeg"
                else -> "application/octet-stream"
            }
        }
        return serverMime ?: hint ?: "application/octet-stream"
    }

    private fun sanitizeFileName(raw: String, mimeType: String): String {
        val cleaned = raw
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .trim()
            .ifBlank { "download_${System.currentTimeMillis()}" }

        val ext = cleaned.substringAfterLast('.', "").lowercase()
        if (ext in blockedExtensions) {
            return "${cleaned.substringBeforeLast('.')}.bin"
        }
        if (ext.isBlank() || cleaned == ext) {
            val guessedExt = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
            return if (!guessedExt.isNullOrBlank() && guessedExt.lowercase() !in blockedExtensions) {
                "$cleaned.$guessedExt"
            } else {
                "$cleaned.bin"
            }
        }
        return cleaned
    }

    fun isLikelyDirectDownloadUrl(url: String): Boolean {
        val clean = url.substringBefore('?').substringBefore('#').lowercase()
        return listOf(
            ".pdf", ".epub", ".mobi", ".cbz", ".cbr", ".zip", ".rar", ".7z",
            ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx", ".csv",
            ".mp3", ".wav", ".ogg", ".m4a", ".flac",
            ".mp4", ".webm", ".mkv", ".mov", ".avi"
        ).any { clean.endsWith(it) }
    }
}
