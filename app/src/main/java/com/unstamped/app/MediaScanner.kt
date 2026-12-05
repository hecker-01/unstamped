package com.unstamped.app

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.InputStream
import kotlin.coroutines.coroutineContext

class MediaScanner(private val context: Context) {
    private val resolver: ContentResolver = context.contentResolver

    /** Scans DCIM/ only, on Dispatchers.IO. [onProgress] receives the count of files examined. */
    suspend fun scan(onProgress: (Int) -> Unit): ScanResult = withContext(Dispatchers.IO) {
        val found = mutableListOf<MediaItem>()
        var examined = 0
        var skipped = 0
        for (kind in MediaKind.entries) {
            val collection = when (kind) {
                MediaKind.Image -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                MediaKind.Video -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            }
            val projection = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.DISPLAY_NAME,
            )
            resolver.query(
                collection,
                projection,
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf("DCIM/%"),
                "${MediaStore.MediaColumns._ID} ASC",
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    val uri = android.content.ContentUris.withAppendedId(collection, cursor.getLong(idCol))
                    val item = MediaItem(uri, cursor.getString(nameCol) ?: "?", kind)
                    val result = try {
                        when (kind) {
                            MediaKind.Image -> imageHasNoExif(uri)
                            MediaKind.Video -> videoHasNoMetadata(uri)
                        }
                    } catch (e: Exception) {
                        null
                    }
                    when (result) {
                        null -> skipped++
                        true -> found += item
                        false -> Unit
                    }
                    examined++
                    onProgress(examined)
                }
            }
        }
        ScanResult(found, skipped)
    }

    private fun imageHasNoExif(uri: Uri): Boolean =
        openImage(uri).use { stream ->
            hasNoExif(readExifTags(ExifInterface(stream)))
        }

    /** Opens the original so GPS tags are not redacted. Falls back to the plain URI. */
    private fun openImage(uri: Uri): InputStream {
        try {
            val original = MediaStore.setRequireOriginal(uri)
            resolver.openInputStream(original)?.let { return it }
        } catch (e: Exception) {
            // fall through to the plain URI
        }
        return resolver.openInputStream(uri) ?: throw java.io.FileNotFoundException(uri.toString())
    }

    private fun videoHasNoMetadata(uri: Uri): Boolean {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            return retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE) == null &&
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION) == null
        } finally {
            retriever.release()
        }
    }
}
