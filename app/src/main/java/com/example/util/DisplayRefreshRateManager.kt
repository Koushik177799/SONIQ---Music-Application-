package com.example.util

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import androidx.compose.runtime.Immutable
import com.example.data.model.RefreshRateOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure value representation of an Android Display.Mode for deterministic unit testing
 * and safe mode matching without requiring hardware display handles.
 */
@Immutable
data class DisplayModeSpec(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float
)

@Immutable
data class DisplayRefreshRateState(
    val selectedOption: RefreshRateOption = RefreshRateOption.AUTO,
    val activeRefreshRateHz: Float = 60f,
    val maxSupportedRefreshRateHz: Float = 60f,
    val supportedOptions: List<RefreshRateOption> = listOf(RefreshRateOption.AUTO, RefreshRateOption.HZ_60),
    val supportedRatesHz: List<Int> = listOf(60),
    val isBatterySaverActive: Boolean = false,
    val appliedModeId: Int = 0
)

/**
 * Real Android Display Refresh Rate Manager for SONIQ.
 *
 * Uses official Android Display & Window APIs:
 * - Display.supportedModes / Display.mode
 * - WindowManager.LayoutParams.preferredDisplayModeId (API 23+)
 * - WindowManager.LayoutParams.preferredRefreshRate (fallback hint)
 * - DisplayManager.DisplayListener to observe live refresh rate changes
 *
 * Respects hardware capabilities, Android OS display policies, battery saver, and OEM limits.
 */
object DisplayRefreshRateManager {

    private const val RATE_MATCH_TOLERANCE_HZ = 2.5f

    private val _displayState = MutableStateFlow(DisplayRefreshRateState())
    val displayState: StateFlow<DisplayRefreshRateState> = _displayState.asStateFlow()

    private var activeListener: DisplayManager.DisplayListener? = null
    private var registeredDisplayManager: DisplayManager? = null

    /**
     * Pure computation of supported refresh rate options given the device's display modes.
     * Ensures 144 Hz (or any unsupported tier) is NEVER displayed on devices that don't support it.
     */
    fun computeSupportedOptions(
        modes: List<DisplayModeSpec>,
        currentMode: DisplayModeSpec? = null
    ): List<RefreshRateOption> {
        val relevantModes = filterSameResolutionModes(modes, currentMode)
        val rates = relevantModes.map { it.refreshRate }.filter { it > 1f }
        if (rates.isEmpty()) {
            return listOf(RefreshRateOption.AUTO, RefreshRateOption.HZ_60)
        }

        val supported = mutableListOf(RefreshRateOption.AUTO)
        val discreteTiers = listOf(
            RefreshRateOption.HZ_30,
            RefreshRateOption.HZ_60,
            RefreshRateOption.HZ_90,
            RefreshRateOption.HZ_120,
            RefreshRateOption.HZ_144
        )
        for (tier in discreteTiers) {
            val hasTier = rates.any { abs(it - tier.targetHz) <= RATE_MATCH_TOLERANCE_HZ }
            if (hasTier) {
                supported.add(tier)
            }
        }
        return supported
    }

    /**
     * Computes maximum refresh rate in Hz among modes matching current display resolution.
     */
    fun computeMaxRefreshRateHz(
        modes: List<DisplayModeSpec>,
        currentMode: DisplayModeSpec? = null
    ): Float {
        val relevant = filterSameResolutionModes(modes, currentMode)
        return relevant.maxOfOrNull { it.refreshRate }?.takeIf { it > 1f }
            ?: currentMode?.refreshRate?.takeIf { it > 1f }
            ?: 60f
    }

    /**
     * Selects the best Display.Mode ID matching the current physical resolution and target Hz.
     * Returns 0 when option is AUTO (deferring refresh rate control back to Android OS).
     */
    fun findBestModeIdForOption(
        modes: List<DisplayModeSpec>,
        currentMode: DisplayModeSpec?,
        option: RefreshRateOption
    ): Int {
        if (option == RefreshRateOption.AUTO) return 0
        val relevant = filterSameResolutionModes(modes, currentMode)
        if (relevant.isEmpty()) return 0

        val exactMatch = relevant
            .filter { abs(it.refreshRate - option.targetHz) <= RATE_MATCH_TOLERANCE_HZ }
            .minByOrNull { abs(it.refreshRate - option.targetHz) }
        if (exactMatch != null) return exactMatch.modeId

        // If user restored a preference from a backup higher than this device's max,
        // gracefully clamp to the highest supported mode <= target, or closest available.
        val lowerOrEqual = relevant
            .filter { it.refreshRate <= option.targetHz + RATE_MATCH_TOLERANCE_HZ }
            .maxByOrNull { it.refreshRate }
        return lowerOrEqual?.modeId ?: relevant.minByOrNull { abs(it.refreshRate - option.targetHz) }?.modeId ?: 0
    }

    /**
     * Normalizes a previously persisted option against this device's real supported options.
     */
    fun resolveSafeOption(
        preferred: RefreshRateOption,
        supportedOptions: List<RefreshRateOption>
    ): RefreshRateOption {
        if (preferred in supportedOptions) return preferred
        return RefreshRateOption.AUTO
    }

    private fun filterSameResolutionModes(
        modes: List<DisplayModeSpec>,
        currentMode: DisplayModeSpec?
    ): List<DisplayModeSpec> {
        if (currentMode == null) return modes
        val sameRes = modes.filter {
            it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
        }
        return sameRes.ifEmpty { modes }
    }

    /**
     * Queries the active display on this device and refreshes [displayState].
     */
    fun inspectDisplay(context: Context, selectedOption: RefreshRateOption = _displayState.value.selectedOption): DisplayRefreshRateState {
        val display = resolveDisplay(context)
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batterySaver = try {
            powerManager?.isPowerSaveMode == true
        } catch (_: Exception) {
            false
        }

        if (display == null) {
            val fallback = DisplayRefreshRateState(
                selectedOption = selectedOption,
                activeRefreshRateHz = 60f,
                maxSupportedRefreshRateHz = 60f,
                supportedOptions = listOf(RefreshRateOption.AUTO, RefreshRateOption.HZ_60),
                supportedRatesHz = listOf(60),
                isBatterySaverActive = batterySaver
            )
            _displayState.value = fallback
            return fallback
        }

        val currentModeObj = display.mode
        val currentSpec = currentModeObj?.let {
            DisplayModeSpec(
                modeId = it.modeId,
                physicalWidth = it.physicalWidth,
                physicalHeight = it.physicalHeight,
                refreshRate = it.refreshRate
            )
        }

        val allSpecs = try {
            display.supportedModes.map { mode ->
                DisplayModeSpec(
                    modeId = mode.modeId,
                    physicalWidth = mode.physicalWidth,
                    physicalHeight = mode.physicalHeight,
                    refreshRate = mode.refreshRate
                )
            }
        } catch (_: Exception) {
            listOfNotNull(currentSpec)
        }

        val supportedOptions = computeSupportedOptions(allSpecs, currentSpec)
        val maxHz = computeMaxRefreshRateHz(allSpecs, currentSpec)
        val activeHz = currentSpec?.refreshRate?.takeIf { it > 1f }
            ?: display.refreshRate.takeIf { it > 1f }
            ?: 60f
        val distinctRates = filterSameResolutionModes(allSpecs, currentSpec)
            .map { it.refreshRate.roundToInt() }
            .filter { it > 0 }
            .distinct()
            .sorted()
            .ifEmpty { listOf(activeHz.roundToInt()) }

        val updated = DisplayRefreshRateState(
            selectedOption = selectedOption,
            activeRefreshRateHz = activeHz,
            maxSupportedRefreshRateHz = maxHz,
            supportedOptions = supportedOptions,
            supportedRatesHz = distinctRates,
            isBatterySaverActive = batterySaver,
            appliedModeId = currentSpec?.modeId ?: 0
        )
        _displayState.value = updated
        return updated
    }

    /**
     * Applies the user's preferred refresh rate to the Activity window using supported Android APIs.
     * Note: Android OS, display hardware, Battery Saver, and OEM display managers make the final decision.
     */
    fun applyToActivity(activity: Activity, option: RefreshRateOption): DisplayRefreshRateState {
        val window = activity.window ?: return inspectDisplay(activity, option)
        val display = resolveDisplay(activity)
        val currentModeObj = display?.mode
        val currentSpec = currentModeObj?.let {
            DisplayModeSpec(
                modeId = it.modeId,
                physicalWidth = it.physicalWidth,
                physicalHeight = it.physicalHeight,
                refreshRate = it.refreshRate
            )
        }
        val allSpecs = try {
            display?.supportedModes?.map {
                DisplayModeSpec(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate)
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        val targetModeId = findBestModeIdForOption(allSpecs, currentSpec, option)
        try {
            val attrs = window.attributes
            if (option == RefreshRateOption.AUTO) {
                attrs.preferredDisplayModeId = 0
                @Suppress("DEPRECATION")
                attrs.preferredRefreshRate = 0f
            } else {
                attrs.preferredDisplayModeId = targetModeId
                val matchedRate = allSpecs.firstOrNull { it.modeId == targetModeId }?.refreshRate
                    ?: option.targetHz.toFloat()
                @Suppress("DEPRECATION")
                attrs.preferredRefreshRate = matchedRate
            }
            window.attributes = attrs
        } catch (_: Exception) {
            // Gracefully ignore OEM/window restrictions without crashing
        }

        return inspectDisplay(activity, option).copy(appliedModeId = targetModeId)
    }

    /**
     * Registers a lightweight DisplayListener so the active Hz readout updates automatically
     * when LTPO/VRR, Battery Saver, or system display settings switch refresh rates.
     */
    fun startObserving(context: Context) {
        if (activeListener != null) return
        val appContext = context.applicationContext
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                if (displayId == Display.DEFAULT_DISPLAY) {
                    inspectDisplay(appContext, _displayState.value.selectedOption)
                }
            }
        }
        try {
            dm.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
            registeredDisplayManager = dm
            activeListener = listener
        } catch (_: Exception) {}
    }

    fun stopObserving() {
        val listener = activeListener ?: return
        try {
            registeredDisplayManager?.unregisterDisplayListener(listener)
        } catch (_: Exception) {}
        activeListener = null
        registeredDisplayManager = null
    }

    private fun resolveDisplay(context: Context): Display? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                context.display?.let { return it }
            } catch (_: Exception) {}
        }
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
    }
}
