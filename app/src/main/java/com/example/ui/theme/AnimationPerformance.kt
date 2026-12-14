package com.example.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AnimationPerformanceMode

/**
 * CompositionLocal propagating the user's selected Animation Performance Mode
 * across SONIQ without causing unnecessary recompositions.
 */
val LocalAnimationPerformanceMode = staticCompositionLocalOf { AnimationPerformanceMode.FULL }
