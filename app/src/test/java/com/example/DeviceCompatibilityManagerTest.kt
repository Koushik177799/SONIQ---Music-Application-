package com.example

import com.example.data.audio.DeviceCompatibilityManager
import com.example.data.audio.OemIntegrationType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCompatibilityManagerTest {

    @Test
    fun testDetectsVivoAndIqooOriginIslandDevices() {
        val vivoProfile = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "vivo",
            brand = "vivo",
            model = "X200 Pro",
            sdkInt = 35,
            androidRelease = "15",
            osDisplayHint = "OriginOS 5"
        )
        assertEquals(OemIntegrationType.ORIGIN_ISLAND, vivoProfile.integrationType)
        assertEquals("Origin Island", vivoProfile.integrationType.capsuleFeatureName)
        assertTrue(vivoProfile.isSystemIslandSupported)

        val iqooProfile = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "vivo",
            brand = "iQOO",
            model = "iQOO 13",
            sdkInt = 35,
            androidRelease = "15"
        )
        assertEquals(OemIntegrationType.ORIGIN_ISLAND, iqooProfile.integrationType)
        assertTrue(iqooProfile.isSystemIslandSupported)
    }

    @Test
    fun testDetectsSamsungXiaomiAndOnePlusOemProfiles() {
        val samsung = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "samsung",
            brand = "samsung",
            model = "SM-S928B",
            sdkInt = 35,
            androidRelease = "15"
        )
        assertEquals(OemIntegrationType.NOW_BAR, samsung.integrationType)
        assertTrue(samsung.isSystemIslandSupported)

        val xiaomi = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "2311DRK48C",
            sdkInt = 34,
            androidRelease = "14"
        )
        assertEquals(OemIntegrationType.HYPER_ISLAND, xiaomi.integrationType)

        val onePlus = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "OnePlus",
            brand = "OnePlus",
            model = "CPH2581",
            sdkInt = 35,
            androidRelease = "15"
        )
        assertEquals(OemIntegrationType.LIVE_ALERTS, onePlus.integrationType)
        assertEquals("OxygenOS", onePlus.osFlavorLabel)
    }

    @Test
    fun testStandardAndroidFallbackProvidesMediaSessionIntegration() {
        val pixel = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "Google",
            brand = "google",
            model = "Pixel 9 Pro",
            sdkInt = 35,
            androidRelease = "15"
        )
        assertEquals(OemIntegrationType.STANDARD_MEDIA_SESSION, pixel.integrationType)
        assertFalse(pixel.isSystemIslandSupported)
        assertTrue(pixel.summary.contains("MediaSession"))
    }
}
