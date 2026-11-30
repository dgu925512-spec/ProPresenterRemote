package com.propresenter.remote.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PresentationIdentifierNormalizerTest {

    @Test
    fun `normalizeUuid strips braces hyphens whitespace and lowercases`() {
        val rawA = "  {550E8400-E29B-41D4-A716-446655440000} "
        val rawB = "550e8400e29b41d4a716446655440000"

        assertEquals(
            "550e8400e29b41d4a716446655440000",
            PresentationIdentifierNormalizer.normalizeUuid(rawA)
        )
        assertEquals(
            PresentationIdentifierNormalizer.normalizeUuid(rawA),
            PresentationIdentifierNormalizer.normalizeUuid(rawB)
        )
        assertNull(PresentationIdentifierNormalizer.normalizeUuid("   "))
    }

    @Test
    fun `normalizeName removes extensions trims spaces and extracts filename from path`() {
        assertEquals(
            "sunday worship lyrics",
            PresentationIdentifierNormalizer.normalizeName("  Sunday   Worship Lyrics.pro7 ")
        )
        assertEquals(
            "sermon slides",
            PresentationIdentifierNormalizer.normalizeName("/Users/mac/Documents/ProPresenter/Libraries/Default/Sermon Slides.pro")
        )
        assertEquals(
            "welcome loop",
            PresentationIdentifierNormalizer.normalizeName("C:\\ProPresenter\\Media\\Welcome Loop.PRO")
        )
    }

    @Test
    fun `normalizePath unifies directory separators and strips presentation extension`() {
        val macPath = "/Users/ChurchMac/Documents/ProPresenter/Libraries/Worship/Amazing Grace.pro"
        val mixedSlashPath = "\\Users\\ChurchMac\\Documents\\ProPresenter\\Libraries\\Worship\\amazing grace.pro7"

        assertEquals(
            PresentationIdentifierNormalizer.normalizePath(macPath),
            PresentationIdentifierNormalizer.normalizePath(mixedSlashPath)
        )
    }

    @Test
    fun `isSamePresentation matches by UUID regardless of formatting differences`() {
        assertTrue(
            PresentationIdentifierNormalizer.isSamePresentation(
                firstUuid = "{A1B2C3D4-1111-2222-3333-444455556666}",
                firstName = "Song A.pro",
                firstPath = null,
                secondUuid = "a1b2c3d4111122223333444455556666",
                secondName = "Song A (Edited)",
                secondPath = "/Libraries/Worship/Song A.pro"
            )
        )
    }

    @Test
    fun `isSamePresentation returns false when both UUIDs exist and differ`() {
        assertFalse(
            PresentationIdentifierNormalizer.isSamePresentation(
                firstUuid = "11111111-1111-1111-1111-111111111111",
                firstName = "Duplicate Name.pro",
                firstPath = "/Libraries/A/Duplicate Name.pro",
                secondUuid = "22222222-2222-2222-2222-222222222222",
                secondName = "Duplicate Name.pro",
                secondPath = "/Libraries/A/Duplicate Name.pro"
            )
        )
    }

    @Test
    fun `isSamePresentation falls back to normalized path and name when UUID is missing`() {
        assertTrue(
            PresentationIdentifierNormalizer.isSamePresentation(
                firstUuid = null,
                firstName = "Easter Service 2026",
                firstPath = "/Users/studio/ProPresenter/Libraries/Special/Easter Service 2026.pro",
                secondUuid = "",
                secondName = "easter service 2026.pro7",
                secondPath = null
            )
        )
    }
}
