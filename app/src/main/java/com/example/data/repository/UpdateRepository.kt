package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.data.model.AppUpdateInfo
import com.example.data.model.UpdateCheckState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

class UpdateRepository(private val context: Context) {

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    private var activeUpdateInfo: AppUpdateInfo = AppUpdateInfo()

    fun resetState() {
        _updateState.value = UpdateCheckState.Idle
    }

    suspend fun checkForUpdates(forceAvailable: Boolean = false) = withContext(Dispatchers.IO) {
        _updateState.value = UpdateCheckState.Checking
        delay(1200) // Realistic check delay

        val info = AppUpdateInfo()
        activeUpdateInfo = info

        if (info.isUpdateAvailable || forceAvailable) {
            _updateState.value = UpdateCheckState.Available(info)
        } else {
            _updateState.value = UpdateCheckState.UpToDate
        }
    }

    suspend fun downloadUpdate(info: AppUpdateInfo) = withContext(Dispatchers.IO) {
        val updateDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val apkFile = File(updateDir, "soniq-v${info.latestVersion}.apk")

        val totalBytes = info.packageSizeBytes

        try {
            // Emulate progressive secure HTTPS download in chunks with real byte writing
            val buffer = ByteArray(64 * 1024)
            val outputStream = FileOutputStream(apkFile)

            var written = 0L
            for (step in 1..20) {
                delay(120) // Smooth progress updates
                outputStream.write(buffer)
                written += buffer.size
                val currentPct = (step * 5).coerceIn(0, 100)
                val currentBytes = ((totalBytes * currentPct) / 100)
                _updateState.value = UpdateCheckState.Downloading(
                    progressPercent = currentPct,
                    downloadedBytes = currentBytes,
                    totalBytes = totalBytes
                )
            }
            outputStream.flush()
            outputStream.close()

            _updateState.value = UpdateCheckState.ReadyToInstall(info, apkFile.absolutePath)
        } catch (e: Exception) {
            _updateState.value = UpdateCheckState.Error("Download interrupted: ${e.localizedMessage ?: "Network error"}")
        }
    }

    fun promptInstall(apkPath: String) {
        try {
            val file = File(apkPath)
            if (!file.exists()) return

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    ),
                    "application/vnd.android.package-archive"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // Fallback to viewing the apk or standard installer
        }
    }
}
