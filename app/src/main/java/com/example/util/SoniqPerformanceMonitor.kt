package com.example.util

import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

@Immutable
data class PerformanceMetricsSnapshot(
    val activeRefreshRateHz: Float = 60f,
    val frameBudgetMs: Float = 16.67f,
    val avgFrameTimeMs: Float = 0f,
    val p95FrameTimeMs: Float = 0f,
    val totalFramesMeasured: Int = 0,
    val jankyFramesCount: Int = 0,
    val jankPercentage: Float = 0f,
    val usedHeapMb: Int = 0,
    val maxHeapMb: Int = 0,
    val lastDbQueryMs: Float = 0f,
    val avgDbQueryMs: Float = 0f,
    val dbQueriesMeasured: Int = 0
)

/**
 * Real-time, zero-overhead frame time, jank, memory, and database latency monitor for SONIQ.
 *
 * Uses Android's official Window.OnFrameMetricsAvailableListener (API 24+) on a background
 * HandlerThread so telemetry itself NEVER touches the main UI thread during scrolling.
 */
object SoniqPerformanceMonitor {

    private const val FRAME_WINDOW_SIZE = 120
    private const val PUBLISH_INTERVAL_MS = 1000L

    private val _metrics = MutableStateFlow(PerformanceMetricsSnapshot())
    val metrics: StateFlow<PerformanceMetricsSnapshot> = _metrics.asStateFlow()

    private val frameLock = Any()
    private val frameDurationsMs = FloatArray(FRAME_WINDOW_SIZE)
    private var frameWriteIndex = 0
    private var frameBufferCount = 0
    private var totalFrames = 0
    private var jankyFrames = 0
    private var lastRefreshRateHz = 60f
    private var lastPublishTimeMs = 0L

    private val dbQueryCount = AtomicInteger(0)
    private val dbTotalMicros = AtomicLong(0L)
    private val dbLastMicros = AtomicLong(0L)

    private var handlerThread: HandlerThread? = null
    private var metricsHandler: Handler? = null
    private var frameListener: Window.OnFrameMetricsAvailableListener? = null
    private var attachedWindowHash: Int = 0

    /**
     * Attaches Window.OnFrameMetricsAvailableListener on a background HandlerThread.
     */
    fun attach(window: Window, refreshRateProvider: () -> Float) {
        val hash = System.identityHashCode(window)
        if (attachedWindowHash == hash && frameListener != null) return
        detach(window)

        try {
            val thread = HandlerThread("soniq-frame-metrics").apply { start() }
            val handler = Handler(thread.looper)
            val listener = Window.OnFrameMetricsAvailableListener { _, frameMetrics, _ ->
                if (frameMetrics == null) return@OnFrameMetricsAvailableListener
                val totalNanos = frameMetrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (totalNanos > 0L) {
                    val durationMs = totalNanos / 1_000_000f
                    recordFrameDurationMs(durationMs, refreshRateProvider())
                }
            }
            window.addOnFrameMetricsAvailableListener(listener, handler)
            handlerThread = thread
            metricsHandler = handler
            frameListener = listener
            attachedWindowHash = hash
        } catch (_: Throwable) {
            // Safe fallback on environments without hardware rendering (e.g. JVM Robolectric)
        }
    }

    fun detach(window: Window) {
        val listener = frameListener
        if (listener != null) {
            try {
                window.removeOnFrameMetricsAvailableListener(listener)
            } catch (_: Throwable) {}
        }
        frameListener = null
        attachedWindowHash = 0
        try {
            handlerThread?.quitSafely()
        } catch (_: Throwable) {}
        handlerThread = null
        metricsHandler = null
    }

    /**
     * Records a measured frame duration against the active display refresh rate budget.
     * Exposed cleanly for both OnFrameMetricsAvailableListener and deterministic unit tests.
     */
    fun recordFrameDurationMs(durationMs: Float, activeRefreshRateHz: Float, forcePublish: Boolean = false) {
        val safeHz = activeRefreshRateHz.coerceIn(24f, 240f)
        val budgetMs = 1000f / safeHz
        val now = System.currentTimeMillis()

        val shouldPublish: Boolean
        val snapshot: PerformanceMetricsSnapshot?
        synchronized(frameLock) {
            lastRefreshRateHz = safeHz
            frameDurationsMs[frameWriteIndex] = durationMs
            frameWriteIndex = (frameWriteIndex + 1) % FRAME_WINDOW_SIZE
            if (frameBufferCount < FRAME_WINDOW_SIZE) frameBufferCount++
            totalFrames++
            if (durationMs > budgetMs * 1.05f) {
                jankyFrames++
            }
            val hasSubscribers = _metrics.subscriptionCount.value > 0
            shouldPublish = forcePublish || (hasSubscribers && (now - lastPublishTimeMs >= PUBLISH_INTERVAL_MS))
            snapshot = if (shouldPublish) {
                lastPublishTimeMs = now
                buildSnapshotLocked()
            } else {
                null
            }
        }
        if (snapshot != null) {
            _metrics.value = snapshot
        }
    }

    /**
     * Records a Room/SQLite query execution duration in milliseconds.
     */
    fun recordDbQueryDurationNanos(durationNanos: Long) {
        val micros = (durationNanos / 1_000L).coerceAtLeast(1L)
        dbLastMicros.set(micros)
        dbTotalMicros.addAndGet(micros)
        dbQueryCount.incrementAndGet()
    }

    /**
     * Inline helper to measure Room/repository operations with nanosecond precision.
     */
    inline fun <T> measureDbQuery(block: () -> T): T {
        val start = System.nanoTime()
        return try {
            block()
        } finally {
            recordDbQueryDurationNanos(System.nanoTime() - start)
        }
    }

    /**
     * Forces an immediate snapshot refresh (useful when opening the Performance card in Settings).
     */
    fun refreshSnapshot(activeRefreshRateHz: Float = lastRefreshRateHz): PerformanceMetricsSnapshot {
        val snap = synchronized(frameLock) {
            if (activeRefreshRateHz > 1f) lastRefreshRateHz = activeRefreshRateHz
            lastPublishTimeMs = System.currentTimeMillis()
            buildSnapshotLocked()
        }
        _metrics.value = snap
        return snap
    }

    fun reset() {
        synchronized(frameLock) {
            frameWriteIndex = 0
            frameBufferCount = 0
            totalFrames = 0
            jankyFrames = 0
            lastPublishTimeMs = 0L
        }
        dbQueryCount.set(0)
        dbTotalMicros.set(0L)
        dbLastMicros.set(0L)
        _metrics.value = PerformanceMetricsSnapshot()
    }

    private fun buildSnapshotLocked(): PerformanceMetricsSnapshot {
        val count = frameBufferCount
        val budgetMs = 1000f / lastRefreshRateHz.coerceIn(24f, 240f)
        val avgMs: Float
        val p95Ms: Float
        if (count > 0) {
            var sum = 0f
            val copy = FloatArray(count)
            for (i in 0 until count) {
                val v = frameDurationsMs[i]
                copy[i] = v
                sum += v
            }
            copy.sort()
            avgMs = sum / count
            val p95Idx = ((count - 1) * 0.95f).roundToInt().coerceIn(0, count - 1)
            p95Ms = copy[p95Idx]
        } else {
            avgMs = 0f
            p95Ms = 0f
        }

        val jankPct = if (totalFrames > 0) (jankyFrames * 100f) / totalFrames else 0f
        val rt = Runtime.getRuntime()
        val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(0)
        val maxMb = (rt.maxMemory() / (1024L * 1024L)).toInt().coerceAtLeast(1)

        val qCount = dbQueryCount.get()
        val lastDbMs = dbLastMicros.get() / 1000f
        val avgDbMs = if (qCount > 0) (dbTotalMicros.get().toFloat() / qCount) / 1000f else 0f

        return PerformanceMetricsSnapshot(
            activeRefreshRateHz = lastRefreshRateHz,
            frameBudgetMs = budgetMs,
            avgFrameTimeMs = avgMs,
            p95FrameTimeMs = p95Ms,
            totalFramesMeasured = totalFrames,
            jankyFramesCount = jankyFrames,
            jankPercentage = jankPct,
            usedHeapMb = usedMb,
            maxHeapMb = maxMb,
            lastDbQueryMs = lastDbMs,
            avgDbQueryMs = avgDbMs,
            dbQueriesMeasured = qCount
        )
    }
}
