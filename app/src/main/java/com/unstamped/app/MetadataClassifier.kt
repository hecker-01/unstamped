package com.unstamped.app

import androidx.exifinterface.media.ExifInterface

/** The only list of tags that counts as "has EXIF". */
val EXIF_TAGS: List<String> = listOf(
    ExifInterface.TAG_MAKE,
    ExifInterface.TAG_MODEL,
    ExifInterface.TAG_DATETIME,
    ExifInterface.TAG_DATETIME_ORIGINAL,
    ExifInterface.TAG_DATETIME_DIGITIZED,
    ExifInterface.TAG_F_NUMBER,
    ExifInterface.TAG_EXPOSURE_TIME,
    ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, // "ISOSpeedRatings"
    ExifInterface.TAG_FOCAL_LENGTH,
    ExifInterface.TAG_GPS_LATITUDE,
    ExifInterface.TAG_GPS_LONGITUDE,
)

/** Pure classifier. True when no tag in [EXIF_TAGS] has a non-blank value. */
fun hasNoExif(tags: Map<String, String?>): Boolean =
    EXIF_TAGS.none { !tags[it].isNullOrBlank() }

fun readExifTags(exif: ExifInterface): Map<String, String?> =
    EXIF_TAGS.associateWith { exif.getAttribute(it) }

private val HASH_NAME = Regex("^[0-9a-fA-F]{32}(\\.[A-Za-z0-9]+)?$")

/** Downloaded clips often have a 32 character hex name such as a379b589...d7d.mp4. */
fun looksLikeHashName(fileName: String): Boolean = HASH_NAME.matches(fileName)
