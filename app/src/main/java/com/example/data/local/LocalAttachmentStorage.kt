package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.data.AttachmentType
import com.example.data.DiaryAttachment
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Copies user-picked photos and documents into app-private internal storage so they remain
 * 100% locally accessible offline even after temporary picker URI permissions expire.
 */
class LocalAttachmentStorage(context: Context) {

    private val appContext = context.applicationContext
    private val imagesDir = File(appContext.filesDir, "diary_attachments/images").apply { mkdirs() }
    private val filesDir = File(appContext.filesDir, "diary_attachments/files").apply { mkdirs() }

    suspend fun importUri(
        uri: Uri,
        dateIso: String,
        forcedType: AttachmentType
    ): Result<DiaryAttachment> = withContext(Dispatchers.IO) {
        try {
            val resolver = appContext.contentResolver
            var originalName = queryDisplayName(uri)
            val declaredSize = queryFileSize(uri)

            if (declaredSize != null && declaredSize > MAX_FILE_BYTES) {
                return@withContext Result.failure(
                    IllegalArgumentException("File exceeds the 25 MB local attachment limit.")
                )
            }

            val detectedMime = resolver.getType(uri)
                ?: inferMimeFromName(originalName)
                ?: if (forcedType == AttachmentType.IMAGE) "image/jpeg" else "application/octet-stream"

            if (originalName.isBlank()) {
                val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(detectedMime)
                val base = if (forcedType == AttachmentType.IMAGE) "photo" else "document"
                originalName = if (!ext.isNullOrBlank()) "$base.$ext" else base
            }
            val safeName = sanitizeDisplayName(originalName)

            val id = UUID.randomUUID().toString()
            val targetDir = if (forcedType == AttachmentType.IMAGE) imagesDir else filesDir
            if (!targetDir.exists()) targetDir.mkdirs()

            val ext = safeName.substringAfterLast('.', "").take(10)
            val storedFileName = if (ext.isNotBlank()) "${id}.$ext" else id
            val destFile = File(targetDir, storedFileName)

            var copiedBytes = 0L
            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        copiedBytes += read
                        if (copiedBytes > MAX_FILE_BYTES) {
                            output.flush()
                            destFile.delete()
                            return@withContext Result.failure(
                                IllegalArgumentException("File exceeds the 25 MB local attachment limit.")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            } ?: return@withContext Result.failure(
                IllegalStateException("Could not read the selected item.")
            )

            Result.success(
                DiaryAttachment(
                    id = id,
                    dateIso = dateIso,
                    type = forcedType.name,
                    displayName = safeName,
                    localPath = destFile.absolutePath,
                    mimeType = detectedMime,
                    sizeBytes = copiedBytes,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteLocalFile(path: String) {
        try {
            if (path.isBlank()) return
            val file = File(path)
            // Safety guard: only delete inside our own app-private diary_attachments directory
            val baseDir = File(appContext.filesDir, "diary_attachments").canonicalPath
            val targetCanonical = file.canonicalPath
            if (targetCanonical.startsWith(baseDir) && file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Best-effort cleanup
        }
    }

    private fun queryDisplayName(uri: Uri): String {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx).orEmpty() else ""
                } else ""
            }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun queryFileSize(uri: Uri): Long? {
        return try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun inferMimeFromName(name: String): String? {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isBlank()) return null
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
    }

    private fun sanitizeDisplayName(raw: String): String {
        val cleaned = raw.replace(Regex("[/\\\\:*?\"<>|\\r\\n]"), "_").trim()
        return cleaned.ifBlank { "attachment" }.take(120)
    }

    companion object {
        const val MAX_FILE_BYTES: Long = 25L * 1024L * 1024L // 25 MB

        fun formatFileSize(bytes: Long): String = when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
        }

        suspend fun loadSampledBitmap(path: String, reqSizePx: Int = 360): Bitmap? =
            withContext(Dispatchers.IO) {
                try {
                    val file = File(path)
                    if (!file.exists()) return@withContext null

                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(file.absolutePath, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

                    var sample = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sample > reqSizePx * 2) {
                        sample *= 2
                    }

                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    }
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                } catch (_: Exception) {
                    null
                }
            }
    }
}
