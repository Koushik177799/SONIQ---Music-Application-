package com.example.data.repository

import android.content.Context
import android.content.Intent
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

/**
 * Offline build/version verification repository for SONIQ.
 * Removes fake APK byte generation; reports genuine installed version info.
 */
class UpdateRepository(private val context: Context) {

    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    fun resetState() {
        _updateState.value = UpdateCheckState.Idle
    }

    @Suppress("DEPRECATION")
    private fun installedAppInfo(): Pair<String, Int> {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            val versionName = pInfo.versionName ?: "2.0"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode.toInt()
            } else {
                pInfo.versionCode
            }
            versionName to versionCode
        } catch (_: Exception) {
            "2.0" to 2
        }
    }

    suspend fun checkForUpdates(forceAvailable: Boolean = false) = withContext(Dispatchers.IO) {
        _updateState.value = UpdateCheckState.Checking
        delay(250)

        val (currentVersion, currentCode) = installedAppInfo()
        val info = AppUpdateInfo(
            currentVersion = currentVersion,
            latestVersion = currentVersion,
            versionCode = currentCode,
            isUpdateAvailable = false
        )

        if (forceAvailable) {
            _updateState.value = UpdateCheckState.Available(info.copy(isUpdateAvailable = true))
        } else {
            _updateState.value = UpdateCheckState.UpToDate
        }
    }

    suspend fun downloadUpdate(info: AppUpdateInfo) = withContext(Dispatchers.IO) {
        _updateState.value = UpdateCheckState.Error(
            "SONIQ is a 100% offline build (v${info.currentVersion}). Install official updates via your app store."
        )
    }

    fun promptInstall(apkPath: String) {
        try {
            val file = File(apkPath)
            if (!file.exists() || file.length() == 0L) return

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
            // No valid local installer package
        }
    }
}
