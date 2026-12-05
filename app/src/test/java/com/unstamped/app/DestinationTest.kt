package com.unstamped.app

import org.junit.Assert.assertEquals
import org.junit.Test

class DestinationTest {
    @Test fun keepsPlainName() = assertEquals("Reels", cleanDestination("Reels"))
    @Test fun blankGivesDefault() = assertEquals("TikTok", cleanDestination("   "))
    @Test fun stripsSeparators() = assertEquals("abc", cleanDestination("a/b\\c"))
    @Test fun stripsDotsAtEnds() = assertEquals("TikTok", cleanDestination(".."))
    @Test fun keepsInnerSpaces() = assertEquals("My Clips", cleanDestination(" My Clips "))
}

class HashNameTest {
    @org.junit.Test fun matchesHexMp4() =
        org.junit.Assert.assertTrue(looksLikeHashName("a379b589a5f48de3ed1b988e1bf73d7d.mp4"))
    @org.junit.Test fun matchesHexWithoutExtension() =
        org.junit.Assert.assertTrue(looksLikeHashName("1fbdd91e84f4f3655afb413c7a9f1948"))
    @org.junit.Test fun matchesUppercaseHex() =
        org.junit.Assert.assertTrue(looksLikeHashName("A379B589A5F48DE3ED1B988E1BF73D7D.MP4"))
    @org.junit.Test fun rejectsDateName() =
        org.junit.Assert.assertFalse(looksLikeHashName("20261007_150713.jpg"))
    @org.junit.Test fun rejectsWrongLength() =
        org.junit.Assert.assertFalse(looksLikeHashName("a379b589a5f48de3.mp4"))
    @org.junit.Test fun rejectsNonHexLetters() =
        org.junit.Assert.assertFalse(looksLikeHashName("g379b589a5f48de3ed1b988e1bf73d7d.mp4"))
}
