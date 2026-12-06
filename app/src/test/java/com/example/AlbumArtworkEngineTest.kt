package com.example

import com.example.data.audio.AlbumArtworkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AlbumArtworkEngineTest {

    @Test
    fun testGenericAlbumAndArtistRejectedFromSharedAlbumKey() {
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("Unknown Album", "Artist A"))
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("Local Audio", "Artist A"))
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("Downloads", "Artist A"))
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("Urban Hymns", "Unknown Artist"))
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("Urban Hymns", "Various Artists"))
        assertNull(AlbumArtworkManager.createVerifiedAlbumKey("", ""))
    }

    @Test
    fun testSameAlbumNameDifferentArtistsProduceDistinctKeys() {
        val key1 = AlbumArtworkManager.createVerifiedAlbumKey("Greatest Hits", "Artist Alpha")
        val key2 = AlbumArtworkManager.createVerifiedAlbumKey("Greatest Hits", "Artist Beta")
        assertNotNull(key1)
        assertNotNull(key2)
        assertNotEquals("Same album title by different artists must not share artwork", key1, key2)
    }

    @Test
    fun testMetadataSignatureInvalidatesOnFileSizeOrTagChanges() {
        val base = AlbumArtworkManager.buildMetadataSignature(
            fileSizeBytes = 8_400_000L,
            albumId = 42L,
            album = "Urban Hymns",
            artist = "The Verve",
            title = "Bitter Sweet Symphony"
        )
        val sameNormalized = AlbumArtworkManager.buildMetadataSignature(
            fileSizeBytes = 8_400_000L,
            albumId = 42L,
            album = " urban hymns ",
            artist = "THE VERVE",
            title = "bitter sweet symphony"
        )
        val diffSize = AlbumArtworkManager.buildMetadataSignature(
            fileSizeBytes = 8_400_123L,
            albumId = 42L,
            album = "Urban Hymns",
            artist = "The Verve",
            title = "Bitter Sweet Symphony"
        )
        val diffAlbumId = AlbumArtworkManager.buildMetadataSignature(
            fileSizeBytes = 8_400_000L,
            albumId = 99L,
            album = "Urban Hymns",
            artist = "The Verve",
            title = "Bitter Sweet Symphony"
        )

        assertEquals(base, sameNormalized)
        assertNotEquals(base, diffSize)
        assertNotEquals(base, diffAlbumId)
    }

    @Test
    fun testSharedDumpFoldersDoNotAllowGenericCoverContamination() {
        assertTrue(AlbumArtworkManager.isSharedDumpFolder("Download"))
        assertTrue(AlbumArtworkManager.isSharedDumpFolder("Downloads"))
        assertTrue(AlbumArtworkManager.isSharedDumpFolder("Music"))
        assertTrue(AlbumArtworkManager.isSharedDumpFolder("WhatsApp Audio"))
        assertFalse(AlbumArtworkManager.isSharedDumpFolder("Dark Side of the Moon"))
    }

    @Test
    fun testArtworkFileAccessibilityValidation() {
        val tempFile = File.createTempFile("soniq_art_test", ".jpg")
        try {
            assertFalse("Empty 0-byte file must not count as valid artwork", AlbumArtworkManager.isArtworkUriAccessible(tempFile.absolutePath))
            tempFile.writeBytes(byteArrayOf(1, 2, 3, 4))
            assertTrue(AlbumArtworkManager.isArtworkUriAccessible(tempFile.absolutePath))
            assertTrue(AlbumArtworkManager.isArtworkUriAccessible(tempFile.toURI().toString()))
        } finally {
            tempFile.delete()
        }
        assertFalse(AlbumArtworkManager.isArtworkUriAccessible(tempFile.absolutePath))
        assertFalse(AlbumArtworkManager.isArtworkUriAccessible(""))
        assertFalse(AlbumArtworkManager.isArtworkUriAccessible(null))
    }
}
