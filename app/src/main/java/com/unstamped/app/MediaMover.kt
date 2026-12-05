package com.unstamped.app

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentValues
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val IMAGE_TARGET = "Pictures/TikTok"
const val VIDEO_TARGET = "Movies/TikTok"

class MediaMover(private val resolver: ContentResolver) {

    fun createConsentRequest(items: List<MediaItem>): PendingIntent =
        MediaStore.createWriteRequest(resolver, items.map { it.uri })

    /** Changes only RELATIVE_PATH. Never deletes, overwrites or renames the file. */
    suspend fun move(items: List<MediaItem>): List<MoveOutcome> = withContext(Dispatchers.IO) {
        items.map { item ->
            val target = if (item.kind == MediaKind.Image) IMAGE_TARGET else VIDEO_TARGET
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.RELATIVE_PATH, target)
            }
            val ok = try {
                resolver.update(item.uri, values, null, null) > 0
            } catch (e: Exception) {
                false
            }
            MoveOutcome(item, ok)
        }
    }
}
