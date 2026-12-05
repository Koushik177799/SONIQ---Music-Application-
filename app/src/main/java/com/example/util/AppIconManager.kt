package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class AppIconVariant(
    val id: String,
    val title: String,
    val description: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val backgroundBrush: Brush,
    val aliasSuffix: String
) {
    ORIGINAL_SONIQ(
        id = "original_soniq",
        title = "Original SONIQ",
        description = "Signature electric blue and glass neon badge",
        primaryColor = Color(0xFF00D2FF),
        secondaryColor = Color(0xFF0070F3),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF070B18), Color(0xFF001F3F))),
        aliasSuffix = "MainActivity"
    ),
    AMOLED_BLACK(
        id = "amoled_black",
        title = "AMOLED Black",
        description = "Pitch black luxury finish with subtle silver rim",
        primaryColor = Color(0xFFFFFFFF),
        secondaryColor = Color(0xFF71717A),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF09090B))),
        aliasSuffix = "IconAmoledBlack"
    ),
    PURE_WHITE(
        id = "pure_white",
        title = "Pure White",
        description = "Clean frosted porcelain look with dark accents",
        primaryColor = Color(0xFF0F172A),
        secondaryColor = Color(0xFF64748B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))),
        aliasSuffix = "IconPureWhite"
    ),
    ELECTRIC_BLUE(
        id = "electric_blue",
        title = "Electric Blue",
        description = "Intense hyper-saturated futuristic neon glow",
        primaryColor = Color(0xFF00E5FF),
        secondaryColor = Color(0xFF2979FF),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF001E3D), Color(0xFF003B73))),
        aliasSuffix = "IconElectricBlue"
    ),
    PURPLE_NEON(
        id = "purple_neon",
        title = "Purple Neon",
        description = "Synthwave ultraviolet aura with violet reflections",
        primaryColor = Color(0xFFC084FC),
        secondaryColor = Color(0xFF7E22CE),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1E0B36), Color(0xFF3B0764))),
        aliasSuffix = "IconPurpleNeon"
    ),
    RED_EDITION(
        id = "red_edition",
        title = "Red Edition",
        description = "Vibrant crimson flame with deep ruby shadows",
        primaryColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFF991B1B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF2B0707), Color(0xFF450A0A))),
        aliasSuffix = "IconRed"
    ),
    MINIMAL_WHITE(
        id = "minimal_white",
        title = "Minimal White",
        description = "Ultra sleek monochrome badge on soft matte paper",
        primaryColor = Color(0xFF1E293B),
        secondaryColor = Color(0xFF475569),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0))),
        aliasSuffix = "IconMinimalWhite"
    ),
    MINIMAL_BLACK(
        id = "minimal_black",
        title = "Minimal Black",
        description = "Stealth matte carbon with dark graphite logo",
        primaryColor = Color(0xFFA1A1AA),
        secondaryColor = Color(0xFF52525B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF09090B))),
        aliasSuffix = "IconMinimalBlack"
    ),
    GRADIENT_EDITION(
        id = "gradient_edition",
        title = "Gradient Edition",
        description = "Sunset to twilight neon prism chromatic shift",
        primaryColor = Color(0xFFFF007A),
        secondaryColor = Color(0xFF7928CA),
        backgroundBrush = Brush.linearGradient(listOf(Color(0xFFFF007A), Color(0xFF7928CA), Color(0xFF0070F3))),
        aliasSuffix = "IconGradient"
    ),
    BRUTALIST_EDITION(
        id = "brutalist_edition",
        title = "Brutalist Edition",
        description = "Industrial safety yellow on brutal dark chassis",
        primaryColor = Color(0xFFFACC15),
        secondaryColor = Color(0xFFEAB308),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1C1917), Color(0xFF000000))),
        aliasSuffix = "IconBrutalist"
    )
}

object AppIconManager {

    /**
     * Programmatically enable the selected launcher alias and disable the rest.
     */
    fun applyIcon(context: Context, variant: AppIconVariant) {
        val pm = context.packageManager
        val packageName = context.packageName

        AppIconVariant.entries.forEach { v ->
            val component = if (v.aliasSuffix == "MainActivity") {
                ComponentName(packageName, "$packageName.MainActivity")
            } else {
                ComponentName(packageName, "$packageName.${v.aliasSuffix}")
            }

            val targetState = if (v == variant) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }

            try {
                pm.setComponentEnabledSetting(
                    component,
                    targetState,
                    PackageManager.DONT_KILL_APP
                )
            } catch (_: Exception) {
                // Ignore platform alias error on debug/restricted containers
            }
        }
    }
}
