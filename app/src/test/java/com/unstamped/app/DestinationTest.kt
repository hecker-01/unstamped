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
