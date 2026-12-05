package com.unstamped.app

import android.net.Uri

enum class MediaKind { Image, Video }

data class MediaItem(
    val uri: Uri,
    val name: String,
    val kind: MediaKind,
) {
    val key: String get() = uri.toString()
}

data class ScanResult(val items: List<MediaItem>, val skipped: Int)

data class MoveOutcome(val item: MediaItem, val success: Boolean)

/** A folder under DCIM/. [path] is a MediaStore RELATIVE_PATH such as "DCIM/Camera/". */
data class FolderInfo(val path: String, val count: Int)
