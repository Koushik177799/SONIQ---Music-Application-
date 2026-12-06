package com.example.data.audio

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

enum class OemIntegrationType(
    val displayTitle: String,
    val capsuleFeatureName: String
) {
    ORIGIN_ISLAND("Vivo / iQOO OriginOS", "Origin Island"),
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
    val summary: String,
    val setupSteps: List<String>
)

data class DeviceCompatibilityStatus(
    val profile: OemMediaProfile,
    val activeAudioOutput: String,
    val notificationsEnabled: Boolean,
    val postNotificationsGranted: Boolean,
    val mediaSessionAutoActive: Boolean = true,
    val quickSettingsAutoActive: Boolean = true,
    val lockScreenAutoActive: Boolean = true,
    val bluetoothAvrcpAutoActive: Boolean = true
)

/**
 * Inspects device manufacturer, Android version, OEM OS capabilities, notification readiness,
 * and real active audio output routing via AudioManager.
 */
object DeviceCompatibilityManager {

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
        val postNotificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        return DeviceCompatibilityStatus(
            profile = profile,
            activeAudioOutput = detectActiveAudioOutputLabel(context),
            notificationsEnabled = notificationsEnabled,
            postNotificationsGranted = postNotificationsGranted
        )
    }

    /**
     * Pure JVM-testable OEM profile classifier for Origin Island, Now Bar, Live Alerts,
     * HyperOS Media Capsule, and standard Android MediaSession devices.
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
            combined.contains("vivo") || combined.contains("iqoo") || combined.contains("originos") -> {
                val isOriginHint = combined.contains("originos") || sdkInt >= Build.VERSION_CODES.VANILLA_ICE_CREAM
                val flavor = if (isOriginHint) "OriginOS / FuntouchOS" else "FuntouchOS / OriginOS"
                OemMediaProfile(
                    manufacturer = displayMfg,
                    brand = brand,
                    model = cleanModel,
                    androidRelease = cleanRelease,
                    sdkInt = sdkInt,
                    integrationType = OemIntegrationType.ORIGIN_ISLAND,
                    osFlavorLabel = flavor,
                    isSystemIslandSupported = sdkInt >= Build.VERSION_CODES.TIRAMISU,
                    summary = "SONIQ automatically publishes standard Android MediaSession + MediaStyle foreground notifications during playback. On Vivo & iQOO devices running OriginOS 5+, Origin Island mirrors active MediaSession playback when app notifications & Origin Island media alerts are allowed.",
                    setupSteps = listOf(
                        "Ensure SONIQ Notifications remain enabled in Android Settings.",
                        "On OriginOS: Settings → Notifications & Status Bar → Origin Island → allow Media / Music capsules.",
                        "Start any track in SONIQ — MediaSession & foreground service activate automatically."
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
                    summary = "Automatic MediaSession & MediaStyle foreground playback integrates directly with Samsung Quick Panel media controls, Lock Screen Now Bar (One UI 7+), and Galaxy Watch/Buds AVRCP.",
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
                    summary = "SONIQ publishes MediaSession & MediaStyle notifications automatically for Control Center media tiles, Lock Screen controls, and HyperOS dynamic media notifications.",
                    setupSteps = listOf(
                        "Keep Notifications enabled for SONIQ in System Settings.",
                        "Disable aggressive MIUI battery restriction so foreground playback stays active."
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
                    summary = "SONIQ automatically connects to $flavor Live Alerts, Quick Settings media player, and Lock Screen controls via MediaSession + Foreground Service.",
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
                    summary = "Full Android MediaSession, MediaStyle notification, Lock Screen artwork, Quick Settings media player, and Bluetooth AVRCP metadata activate automatically whenever music plays.",
                    setupSteps = listOf(
                        "Keep SONIQ notifications allowed for Lock Screen and Quick Settings controls.",
                        "Bluetooth headphones & car head units receive track title, artist, album, and artwork automatically."
                    )
                )
            }
        }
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
                data = android.net.Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(notificationIntent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) {}
        }
    }
}
