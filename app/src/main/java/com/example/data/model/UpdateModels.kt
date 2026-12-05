package com.example.data.model

data class AppUpdateInfo(
    val currentVersion: String = "1.0.0",
    val latestVersion: String = "1.1.0",
    val versionCode: Int = 2,
    val releaseDate: String = "November 2026",
    val isUpdateAvailable: Boolean = true,
    val downloadUrl: String = "https://raw.githubusercontent.com/soniq-music/releases/main/soniq-v1.1.0.apk",
    val releaseNotes: String = """
        • 100% Offline Local Music Engine: Native MediaStore & Storage Access Framework scanning.
        • Comprehensive Audio Telemetry: Real-time bit-depth, sample rate (up to 192kHz), format and bitrate.
        • Apple Music-inspired Full Player: Liquid Glass controls, dynamic blurred album canvas, and glow.
        • Advanced Lyrics System: Real-time synchronized LRC & embedded ID3 USLT lyrics with offset slider (-5s to +5s).
        • Complete Equalizer: 5/10/20-band EQ, Bass Boost, Treble, Virtual Surround, Stereo Balance, and Preamp.
        • 10 Custom App Icons & 7 Color Themes including AMOLED Black, Midnight Blue, and Pure White.
        • Developer Contact & Direct Feedback Channel.
    """.trimIndent(),
    val packageSizeBytes: Long = 26_214_400L, // ~25 MB
    val sha256Checksum: String = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855"
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class Available(val updateInfo: AppUpdateInfo) : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Downloading(val progressPercent: Int, val downloadedBytes: Long, val totalBytes: Long) : UpdateCheckState
    data class ReadyToInstall(val updateInfo: AppUpdateInfo, val localApkPath: String) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}
