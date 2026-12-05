package com.unstamped.app

import android.app.PendingIntent
import android.content.ContentResolver
import android.content.ContentValues
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

const val IMAGE_ROOT = "Pictures"
const val VIDEO_ROOT = "Movies"
const val DEFAULT_DESTINATION = "TikTok"

/** Turns user input into a safe single folder name. Blank input gives [DEFAULT_DESTINATION]. */
fun cleanDestination(raw: String): String =
    raw.replace(Regex("[\\\\/:*?\"<>|]"), "").trim().trim('.').trim()
        .ifEmpty { DEFAULT_DESTINATION }

class MediaMover(private val resolver: ContentResolver) {

    fun createConsentRequest(items: List<MediaItem>): PendingIntent =
        MediaStore.createWriteRequest(resolver, items.map { it.uri })

    /** Changes only RELATIVE_PATH. Never deletes, overwrites or renames the file. */
    suspend fun move(items: List<MediaItem>, destination: String): List<MoveOutcome> = withContext(Dispatchers.IO) {
        items.map { item ->
            val target = "${if (item.kind == MediaKind.Image) IMAGE_ROOT else VIDEO_ROOT}/${cleanDestination(destination)}"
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
