package com.example

import com.example.data.audio.DeviceCompatibilityManager
import com.example.data.audio.DeviceCompatibilityStatus
import com.example.data.audio.MediaSessionDiagnostics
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
        assertEquals("OriginOS 5", vivoProfile.osFlavorLabel)
        assertTrue(vivoProfile.isSystemIslandSupported)
        assertTrue(vivoProfile.thirdPartyIslandNote.contains("does not expose a public third-party SDK"))

        val iqooProfile = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "vivo",
            brand = "iQOO",
            model = "iQOO 13",
            sdkInt = 35,
            androidRelease = "15",
            osDisplayHint = "Funtouch OS 15 PD2408F"
        )
        assertEquals(OemIntegrationType.ORIGIN_ISLAND, iqooProfile.integrationType)
        assertEquals("Funtouch OS 15", iqooProfile.osFlavorLabel)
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

    @Test
    fun testDiagnosticReportContainsCompleteMediaSessionTelemetry() {
        val iqooProfile = DeviceCompatibilityManager.classifyOemProfile(
            manufacturer = "vivo",
            brand = "iQOO",
            model = "iQOO Neo 10",
            sdkInt = 35,
            androidRelease = "15",
            osDisplayHint = "Funtouch OS 15"
        )
        val status = DeviceCompatibilityStatus(
            profile = iqooProfile,
            activeAudioOutput = "Bluetooth (TWS)",
            notificationsEnabled = true,
            postNotificationsGranted = true,
            isNotificationChannelEnabled = true,
            isBatteryUnrestricted = false,
            isOriginIslandGuaranteedByPublicApi = false
        )
        val diagnostics = MediaSessionDiagnostics(
            isServiceRunning = true,
            isForegroundServiceActive = true,
            isMediaSessionActive = true,
            isMetadataPublished = true,
            hasArtworkData = true,
            hasShareableArtworkUri = true,
            isMediaNotificationPosted = true,
            advertisedCommandsSummary = "Play, Pause, Next, Previous, Seek, Stop",
            lastTrackSummary = "Midnight City — M83",
            lastPlaybackStateLabel = "PLAYING"
        )

        assertFalse(status.isOriginIslandGuaranteedByPublicApi)
        val report = DeviceCompatibilityManager.buildDiagnosticReport(status, diagnostics)
        assertTrue(report.contains("iQOO Neo 10"))
        assertTrue(report.contains("Funtouch OS 15"))
        assertTrue(report.contains("Media3 MediaSessionService"))
        assertTrue(report.contains("ArtworkBytes=true"))
        assertTrue(report.contains("ArtworkUri=true"))
        assertTrue(report.contains("Midnight City — M83"))
        assertTrue(report.contains("Battery Unrestricted: false"))
    }
}
