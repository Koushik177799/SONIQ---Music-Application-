package com.example.data.audio

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.service.MusicPlaybackService

enum class OemIntegrationType(
    val displayTitle: String,
    val capsuleFeatureName: String
) {
    ORIGIN_ISLAND("Vivo / iQOO", "Origin Island"),
    NOW_BAR("Samsung One UI", "Now Bar & Media Panel"),
    HYPER_ISLAND("Xiaomi / Redmi / POCO", "HyperOS Media Capsule"),
    LIVE_ALERTS("OPPO / OnePlus / Realme", "Live Alerts Capsule"),
    STANDARD_MEDIA_SESSION("Android Media Controls", "Lock Screen & Quick Settings Media")
}

data class OemMediaProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val integrationType: OemIntegrationType,
    val osFlavorLabel: String,
    val isSystemIslandSupported: Boolean,
    val thirdPartyIslandNote: String,
    val summary: String,
    val setupSteps: List<String>
)

data class MediaSessionDiagnostics(
    val isServiceRunning: Boolean = false,
    val isForegroundServiceActive: Boolean = false,
    val isMediaSessionActive: Boolean = false,
    val mediaSessionType: String = "Media3 MediaSessionService",
    val isMetadataPublished: Boolean = false,
    val hasArtworkData: Boolean = false,
    val hasShareableArtworkUri: Boolean = false,
    val isMediaNotificationPosted: Boolean = false,
    val notificationChannelId: String = MusicPlaybackService.CHANNEL_ID,
    val advertisedCommandsSummary: String = "Pending playback",
    val lastTrackSummary: String = "No track active",
    val lastPlaybackStateLabel: String = "IDLE",
    val lastDiagnosticError: String? = null,
    val lastUpdatedTimestampMs: Long = 0L
)

data class DeviceCompatibilityStatus(
    val profile: OemMediaProfile,
    val activeAudioOutput: String,
    val notificationsEnabled: Boolean,
    val postNotificationsGranted: Boolean,
    val isNotificationChannelEnabled: Boolean,
    val isBatteryUnrestricted: Boolean,
    val isOriginIslandGuaranteedByPublicApi: Boolean,
    val mediaSessionAutoActive: Boolean = true,
    val quickSettingsAutoActive: Boolean = true,
    val lockScreenAutoActive: Boolean = true,
    val bluetoothAvrcpAutoActive: Boolean = true
)

/**
 * Inspects device manufacturer, Android version, Funtouch OS / OriginOS / OEM capabilities,
 * notification & channel readiness, battery restrictions, and real AudioManager routing.
 */
object DeviceCompatibilityManager {

    const val DIAG_TAG = "SONIQ_MEDIA_DIAG"

    fun inspectDevice(context: Context): DeviceCompatibilityStatus {
        val profile = classifyOemProfile(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            osDisplayHint = Build.DISPLAY.orEmpty()
        )
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val notificationsEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            notificationManager?.areNotificationsEnabled() ?: true
        } else {
            true
        }
        val channelEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = notificationManager?.getNotificationChannel(MusicPlaybackService.CHANNEL_ID)
            ch == null || ch.importance != NotificationManager.IMPORTANCE_NONE
        } else {
            true
        }
        val postNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val isBatteryUnrestricted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching { powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false }.getOrDefault(false)
        } else {
            true
        }

        // Standard Android API cannot force-whitelist third-party apps into Vivo Origin Island
        val guaranteedByPublicApi = profile.integrationType != OemIntegrationType.ORIGIN_ISLAND &&
            profile.isSystemIslandSupported

        return DeviceCompatibilityStatus(
            profile = profile,
            activeAudioOutput = detectActiveAudioOutputLabel(context),
            notificationsEnabled = notificationsEnabled,
            postNotificationsGranted = postNotificationsGranted,
            isNotificationChannelEnabled = channelEnabled,
            isBatteryUnrestricted = isBatteryUnrestricted,
            isOriginIslandGuaranteedByPublicApi = guaranteedByPublicApi
        )
    }

    /**
     * Pure JVM-testable OEM profile classifier for Vivo/iQOO Funtouch OS & OriginOS,
     * Samsung One UI Now Bar, Xiaomi HyperOS, OPPO/OnePlus/Realme Live Alerts, and AOSP.
     */
    fun classifyOemProfile(
        manufacturer: String,
        brand: String,
        model: String,
        sdkInt: Int,
        androidRelease: String,
        osDisplayHint: String = ""
    ): OemMediaProfile {
        val combined = "$manufacturer $brand $model $osDisplayHint".lowercase()
        val displayMfg = manufacturer.ifBlank { brand.ifBlank { "Android" } }.replaceFirstChar { it.uppercase() }
        val cleanModel = model.ifBlank { "Device" }
        val cleanRelease = androidRelease.ifBlank { "14" }

        return when {
            combined.contains("vivo") || combined.contains("iqoo") ||
                combined.contains("originos") || combined.contains("funtouch") -> {
                val funtouchRegex = Regex("""funtouch[\s_-]*os[\s_-]*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
                val originRegex = Regex("""origin[\s_-]*os[\s_-]*([0-9]+(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
                val originMatch = originRegex.find(osDisplayHint)?.groupValues?.getOrNull(1)
                val funtouchMatch = funtouchRegex.find(osDisplayHint)?.groupValues?.getOrNull(1)

                val flavor = when {
                    originMatch != null -> "OriginOS $originMatch"
                    combined.contains("originos") -> "OriginOS"
                    funtouchMatch != null -> "Funtouch OS $funtouchMatch"
                    sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM -> "Funtouch OS / OriginOS (Android $cleanRelease)"
                    else -> "Funtouch OS (Android $cleanRelease)"
                }

                // Origin Island introduced around Funtouch OS 15 / OriginOS 5+ (Android 15+ / selected Android 14+ models)
                val deviceEligible = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.ORIGIN_ISLAND,
                    osFlavorLabel = flavor,
                    isSystemIslandSupported = deviceEligible,
                    thirdPartyIslandNote = "Vivo / iQOO does not expose a public third-party SDK to force Origin Island activation. Some ROMs restrict Origin Island media pills to OS-whitelisted apps unless OriginOS/Funtouch OS accepts MediaSessionService playback.",
                    summary = "SONIQ exports a standard Jetpack Media3 MediaSessionService with MediaStyle notification, embedded artwork bytes, FileProvider artwork URI, and Play/Pause/Next/Prev/Seek commands. If this $displayMfg ROM permits third-party MediaSession apps on Origin Island, playback appears automatically; otherwise Lock Screen, Quick Settings & Notification controls activate cleanly.",
                    setupSteps = listOf(
                        "Enable SONIQ Notifications and ensure channel 'SONIQ Music Playback' is active.",
                        "In System Settings → Notifications & status bar → Origin Island / Live alerts, enable Music/Media if available on this model.",
                        "Set Battery → Background power consumption management for SONIQ to High background usage so OS doesn't freeze MediaSession."
                    )
                )
            }
            combined.contains("samsung") -> {
                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.NOW_BAR,
                    osFlavorLabel = "Samsung One UI",
                    isSystemIslandSupported = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                    thirdPartyIslandNote = "Samsung One UI mirrors standard Android Media3 MediaSessionService notifications automatically in Quick Panel and Now Bar (One UI 7+).",
                    summary = "Automatic Media3 MediaSessionService & MediaStyle foreground playback integrates directly with Samsung Quick Panel media controls, Lock Screen Now Bar (One UI 7+), and Galaxy Watch/Buds AVRCP.",
                    setupSteps = listOf(
                        "Keep SONIQ notifications allowed for Lock Screen & Quick Panel controls.",
                        "On One UI 7+: Settings → Lock screen and AOD → Now bar → enable Media player."
                    )
                )
            }
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> {
                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.HYPER_ISLAND,
                    osFlavorLabel = "Xiaomi HyperOS / MIUI",
                    isSystemIslandSupported = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                    thirdPartyIslandNote = "HyperOS Control Center and dynamic media cards read standard Media3 MediaSessionService notifications when background autostart/battery restrictions allow.",
                    summary = "SONIQ publishes Media3 MediaSessionService & MediaStyle notifications automatically for Control Center media tiles, Lock Screen controls, and HyperOS dynamic media notifications.",
                    setupSteps = listOf(
                        "Keep Notifications enabled for SONIQ in System Settings.",
                        "Set Battery saver for SONIQ to 'No restrictions' so foreground playback stays active."
                    )
                )
            }
            combined.contains("oppo") || combined.contains("oneplus") || combined.contains("realme") -> {
                val flavor = when {
                    combined.contains("oneplus") -> "OxygenOS"
                    combined.contains("realme") -> "Realme UI"
                    else -> "ColorOS"
                }
                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.LIVE_ALERTS,
                    osFlavorLabel = flavor,
                    isSystemIslandSupported = sdkInt >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                    thirdPartyIslandNote = "$flavor Live Alerts mirrors MediaSession playback if Music/Media Live Alerts is toggled on in system settings.",
                    summary = "SONIQ automatically connects to $flavor Live Alerts, Quick Settings media player, and Lock Screen controls via Media3 MediaSessionService.",
                    setupSteps = listOf(
                        "Keep SONIQ notifications allowed so Live Alerts can mirror active tracks.",
                        "Enable Live Alerts / Fluid Cloud in Settings → Notifications & Status Bar."
                    )
                )
            }
            else -> {
                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.STANDARD_MEDIA_SESSION,
                    osFlavorLabel = "Android $cleanRelease",
                    isSystemIslandSupported = false,
                    thirdPartyIslandNote = "Standard Android device — uses native Lock Screen, Quick Settings Media Player, Notification shade, and Bluetooth AVRCP.",
                    summary = "Full Media3 MediaSessionService, MediaStyle notification, Lock Screen artwork, Quick Settings media player, and Bluetooth AVRCP metadata activate automatically whenever music plays.",
                    setupSteps = listOf(
                        "Keep SONIQ notifications allowed for Lock Screen and Quick Settings controls.",
                        "Bluetooth headphones & car head units receive track title, artist, album, and artwork automatically."
                    )
                )
            }
        }
    }

    fun buildDiagnosticReport(
        status: DeviceCompatibilityStatus,
        diag: MediaSessionDiagnostics
    ): String {
        val p = status.profile
        return buildString {
            appendLine("=== SONIQ MEDIA & ORIGIN ISLAND DIAGNOSTICS ===")
            appendLine("Device: ${p.manufacturer} ${p.model} (${p.brand})")
            appendLine("OS: ${p.osFlavorLabel} | Android ${p.androidRelease} (SDK ${p.sdkInt})")
            appendLine("OEM Media Feature: ${p.integrationType.capsuleFeatureName} (ROM eligible=${p.isSystemIslandSupported})")
            appendLine("Active Audio Output: ${status.activeAudioOutput}")
            appendLine("Notifications Allowed: ${status.notificationsEnabled} | POST_NOTIFICATIONS=${status.postNotificationsGranted} | Channel=${status.isNotificationChannelEnabled}")
            appendLine("Battery Unrestricted: ${status.isBatteryUnrestricted}")
            appendLine("Service Running: ${diag.isServiceRunning} | Foreground=${diag.isForegroundServiceActive}")
            appendLine("MediaSession Active: ${diag.isMediaSessionActive} (${diag.mediaSessionType})")
            appendLine("Metadata Published: ${diag.isMetadataPublished} | ArtworkBytes=${diag.hasArtworkData} | ArtworkUri=${diag.hasShareableArtworkUri}")
            appendLine("Notification Posted: ${diag.isMediaNotificationPosted} (Channel=${diag.notificationChannelId})")
            appendLine("Track: ${diag.lastTrackSummary} | State=${diag.lastPlaybackStateLabel}")
            appendLine("Commands: ${diag.advertisedCommandsSummary}")
            if (!diag.lastDiagnosticError.isNullOrBlank()) {
                appendLine("Last Error: ${diag.lastDiagnosticError}")
            }
            appendLine("Assessment: ${p.thirdPartyIslandNote}")
        }.trim()
    }

    /**
     * Queries AudioManager for the real active audio output route (Bluetooth, Wired, USB DAC, or Speaker).
     */
    fun detectActiveAudioOutputLabel(context: Context): String {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return "Phone Speaker"
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            val btDevice = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET || it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            }
            if (btDevice != null) {
                val label = btDevice.productName?.toString()?.trim().orEmpty()
                return if (label.isNotBlank()) "Bluetooth ($label)" else "Bluetooth Audio"
            }

            val usbDevice = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_ACCESSORY
            }
            if (usbDevice != null) {
                val label = usbDevice.productName?.toString()?.trim().orEmpty()
                return if (label.isNotBlank()) "USB Audio ($label)" else "USB Hi-Fi DAC"
            }

            val wired = outputs.firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
            }
            if (wired != null) {
                return "Wired Headphones"
            }

            "Phone Speaker"
        } catch (_: Throwable) {
            "Phone Speaker"
        }
    }

    fun openSystemMediaNotificationSettings(context: Context) {
        val notificationIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(notificationIntent)
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    fun openAppDetailsSettings(context: Context) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        } catch (_: Exception) {}
    }
}
