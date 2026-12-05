package com.unstamped.app

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataClassifierTest {
    @Test fun emptyMapHasNoExif() = assertTrue(hasNoExif(emptyMap()))

    @Test fun nullAndBlankValuesHaveNoExif() =
        assertTrue(hasNoExif(mapOf(ExifInterface.TAG_MAKE to null, ExifInterface.TAG_MODEL to "  ")))

    @Test fun gpsOnlyHasExif() =
        assertFalse(hasNoExif(mapOf(ExifInterface.TAG_GPS_LATITUDE to "52/1,22/1,0/1")))

    @Test fun gpsLongitudeOnlyHasExif() =
        assertFalse(hasNoExif(mapOf(ExifInterface.TAG_GPS_LONGITUDE to "4/1,54/1,0/1")))

    @Test fun dateOnlyHasExif() =
        assertFalse(hasNoExif(mapOf(ExifInterface.TAG_DATETIME_ORIGINAL to "2026:01:01 10:00:00")))

    @Test fun makeOnlyHasExif() =
        assertFalse(hasNoExif(mapOf(ExifInterface.TAG_MAKE to "Google")))

    @Test fun cameraSettingsOnlyHaveExif() =
        assertFalse(hasNoExif(mapOf(ExifInterface.TAG_F_NUMBER to "1.8", ExifInterface.TAG_ISO_SPEED_RATINGS to "100")))

    @Test fun unlistedTagsAreIgnored() =
        assertTrue(hasNoExif(mapOf(ExifInterface.TAG_SOFTWARE to "Editor", ExifInterface.TAG_IMAGE_WIDTH to "100")))

    @Test fun tagListHasElevenEntries() = assertEquals(11, EXIF_TAGS.size)
}
