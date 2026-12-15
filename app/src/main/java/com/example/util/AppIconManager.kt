package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.CustomAppIcon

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
        description = "Signature SONIQ emblem with bold studio contrast",
        primaryColor = Color(0xFFE12626),
        secondaryColor = Color(0xFF111111),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFF5EFE2), Color(0xFFE8DFCE))),
        aliasSuffix = "IconOriginalSoniq"
    ),
    MINIMAL_WHITE(
        id = "minimal_white",
        title = "Minimal White",
        description = "Ultra sleek monochrome emblem on soft matte paper",
        primaryColor = Color(0xFF1E293B),
        secondaryColor = Color(0xFF475569),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFFE2E8F0))),
        aliasSuffix = "IconMinimalWhite"
    ),
    MINIMAL_BLACK(
        id = "minimal_black",
        title = "Minimal Black",
        description = "Stealth matte carbon with dark graphite mark",
        primaryColor = Color(0xFFA1A1AA),
        secondaryColor = Color(0xFF52525B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF18181B), Color(0xFF09090B))),
        aliasSuffix = "IconMinimalBlack"
    ),
    AMOLED_BLACK(
        id = "amoled_black",
        title = "AMOLED Black",
        description = "True #000000 OLED pitch black with crisp white frame",
        primaryColor = Color(0xFFFFFFFF),
        secondaryColor = Color(0xFF71717A),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF000000), Color(0xFF09090B))),
        aliasSuffix = "IconAmoledBlack"
    ),
    PURE_WHITE(
        id = "pure_white",
        title = "Pure White",
        description = "Clean frosted porcelain finish with sharp dark ink",
        primaryColor = Color(0xFF0F172A),
        secondaryColor = Color(0xFF64748B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F5F9))),
        aliasSuffix = "IconPureWhite"
    ),
    RED_EDITION(
        id = "red_edition",
        title = "Red Edition",
        description = "Vibrant crimson flame with deep ruby studio shadows",
        primaryColor = Color(0xFFEF4444),
        secondaryColor = Color(0xFF991B1B),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF2B0707), Color(0xFF450A0A))),
        aliasSuffix = "IconRed"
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
    NEON_CYBER(
        id = "neon_cyber",
        title = "Neon Cyber",
        description = "High-voltage cyber cyan & hot magenta grid",
        primaryColor = Color(0xFF00F0FF),
        secondaryColor = Color(0xFFFF007F),
        backgroundBrush = Brush.linearGradient(listOf(Color(0xFF090814), Color(0xFF1E1038), Color(0xFF0B1F2E))),
        aliasSuffix = "IconNeonCyber"
    ),
    PREMIUM_DARK(
        id = "premium_dark",
        title = "Premium Dark",
        description = "Brushed titanium charcoal with warm champagne gold",
        primaryColor = Color(0xFFF59E0B),
        secondaryColor = Color(0xFF9CA3AF),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF111318), Color(0xFF1F242D))),
        aliasSuffix = "IconPremiumDark"
    ),
    RETRO_SONIQ(
        id = "retro_soniq",
        title = "Retro SONIQ",
        description = "Analog cassette amber, burnt coral & vintage wax",
        primaryColor = Color(0xFFE76F51),
        secondaryColor = Color(0xFFE9C46A),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF261F1A), Color(0xFF16110E))),
        aliasSuffix = "IconRetroSoniq"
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
        title = "KOMI Brutalist",
        description = "Industrial caution yellow on bold black chassis",
        primaryColor = Color(0xFFFACC15),
        secondaryColor = Color(0xFFEAB308),
        backgroundBrush = Brush.verticalGradient(listOf(Color(0xFF1C1917), Color(0xFF000000))),
        aliasSuffix = "IconBrutalist"
    );

    fun toCustomAppIcon(): CustomAppIcon = when (this) {
        ORIGINAL_SONIQ -> CustomAppIcon.ORIGINAL_SONIQ
        AMOLED_BLACK -> CustomAppIcon.AMOLED_BLACK
        PURE_WHITE -> CustomAppIcon.PURE_WHITE
        ELECTRIC_BLUE -> CustomAppIcon.ELECTRIC_BLUE
        PURPLE_NEON -> CustomAppIcon.PURPLE_NEON
        RED_EDITION -> CustomAppIcon.RED_EDITION
        MINIMAL_WHITE -> CustomAppIcon.MINIMAL_WHITE
        MINIMAL_BLACK -> CustomAppIcon.MINIMAL_BLACK
        GRADIENT_EDITION -> CustomAppIcon.GRADIENT_EDITION
        BRUTALIST_EDITION -> CustomAppIcon.BRUTALIST_EDITION
        NEON_CYBER -> CustomAppIcon.NEON_CYBER
        PREMIUM_DARK -> CustomAppIcon.PREMIUM_DARK
        RETRO_SONIQ -> CustomAppIcon.RETRO_SONIQ
    }

    companion object {
        fun fromCustomAppIcon(icon: CustomAppIcon): AppIconVariant = when (icon) {
            CustomAppIcon.ORIGINAL_SONIQ -> ORIGINAL_SONIQ
            CustomAppIcon.AMOLED_BLACK -> AMOLED_BLACK
            CustomAppIcon.PURE_WHITE -> PURE_WHITE
            CustomAppIcon.ELECTRIC_BLUE -> ELECTRIC_BLUE
            CustomAppIcon.PURPLE_NEON -> PURPLE_NEON
            CustomAppIcon.RED_EDITION -> RED_EDITION
            CustomAppIcon.MINIMAL_WHITE -> MINIMAL_WHITE
            CustomAppIcon.MINIMAL_BLACK -> MINIMAL_BLACK
            CustomAppIcon.GRADIENT_EDITION -> GRADIENT_EDITION
            CustomAppIcon.BRUTALIST_EDITION -> BRUTALIST_EDITION
            CustomAppIcon.NEON_CYBER -> NEON_CYBER
            CustomAppIcon.PREMIUM_DARK -> PREMIUM_DARK
            CustomAppIcon.RETRO_SONIQ -> RETRO_SONIQ
        }
    }
}

@Immutable
data class IconSwitchResult(
    val success: Boolean,
    val appliedVariant: AppIconVariant,
    val verifiedComponentClass: String,
    val message: String
)

/**
 * Verified Android launcher icon switcher using `<activity-alias>` components.
 *
 * CRITICAL ANDROID PACKAGING FIX:
 * In `app/build.gradle.kts`, `namespace = "com.example"` while `applicationId = "com.aistudio.soniq.vxqzt"`.
 * Relative `.Icon*` activity-alias names in AndroidManifest.xml resolve against `namespace` (`com.example.*`),
 * NOT `applicationId` (`context.packageName`).
 *
 * Furthermore, `.MainActivity` MUST remain permanently ENABLED (never toggled), and every launcher entry
 * (including Original SONIQ) is backed by its own `<activity-alias android:targetActivity=".MainActivity">`.
 * We always enable the target alias FIRST before disabling all other aliases so the launcher never sees
 * zero active entry points.
 */
object AppIconManager {

    const val MANIFEST_NAMESPACE = "com.example"

    fun componentNameFor(context: Context, variant: AppIconVariant): ComponentName {
        return ComponentName(context.packageName, "$MANIFEST_NAMESPACE.${variant.aliasSuffix}")
    }

    fun mainActivityComponent(context: Context): ComponentName {
        return ComponentName(context.packageName, "$MANIFEST_NAMESPACE.MainActivity")
    }

    /**
     * Enables [variant]'s launcher alias FIRST, then disables all other launcher aliases,
     * keeping MainActivity strictly enabled at all times, and verifies the resulting
     * PackageManager component state.
     */
    fun applyIcon(context: Context, variant: AppIconVariant): IconSwitchResult {
        val pm = context.packageManager
        val targetComponent = componentNameFor(context, variant)

        return try {
            // 1. Guarantee targetActivity (.MainActivity) stays enabled
            val mainComp = mainActivityComponent(context)
            if (pm.getComponentEnabledSetting(mainComp) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                pm.setComponentEnabledSetting(
                    mainComp,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP
                )
            }

            // 2. Enable the newly selected launcher alias FIRST so Android always has a valid launcher entry
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )

            // 3. Disable all other launcher aliases
            for (other in AppIconVariant.entries) {
                if (other == variant) continue
                val otherComp = componentNameFor(context, other)
                try {
                    pm.setComponentEnabledSetting(
                        otherComp,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Exception) {
                    // Continue disabling remaining aliases even if one throws
                }
            }

            // 4. Verify PackageManager actually enabled the target alias
            val actualState = pm.getComponentEnabledSetting(targetComponent)
            val verified = actualState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            IconSwitchResult(
                success = verified,
                appliedVariant = variant,
                verifiedComponentClass = targetComponent.className,
                message = if (verified) {
                    "Applied '${variant.title}'. Your Android launcher may take 2–10 seconds to refresh the home screen icon."
                } else {
                    "Requested '${variant.title}', but launcher component verification returned state=$actualState."
                }
            )
        } catch (e: Exception) {
            IconSwitchResult(
                success = false,
                appliedVariant = getActiveIconVariant(context),
                verifiedComponentClass = targetComponent.className,
                message = "Could not switch launcher icon: ${e.message ?: "Component unavailable"}"
            )
        }
    }

    /**
     * Queries Android PackageManager to detect which launcher alias is currently active.
     */
    fun getActiveIconVariant(context: Context): AppIconVariant {
        val pm = context.packageManager
        for (variant in AppIconVariant.entries) {
            val comp = componentNameFor(context, variant)
            val state = try {
                pm.getComponentEnabledSetting(comp)
            } catch (_: Exception) {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return variant
            }
        }
        // If none explicitly overridden, Original SONIQ is android:enabled="true" in manifest
        return AppIconVariant.ORIGINAL_SONIQ
    }
}
