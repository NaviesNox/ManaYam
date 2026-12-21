package com.manayam.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// ============================================================================
// ManaYam Dual-Theme Operational Color System
// Light: Crisp Operational Light (Off-White #F8FAFC + Deep Emerald #059669)
// Dark:  Low-Glare Dark Mode     (Deep Slate #0F172A + Vibrant Amber #F59E0B)
// ============================================================================

// Light Theme Tokens — Crisp Operational Light
val BgBaseLight = Color(0xFFF8FAFC)            // Cool Alabaster
val BgSurfaceLight = Color(0xFFFFFFFF)         // Pure White
val BgSubtleLight = Color(0xFFF1F5F9)          // Slate 100
val BorderDefaultLight = Color(0xFFE2E8F0)     // Slate Mist
val OutlineStrongLight = Color(0xFFCBD5E1)     // Slate 300
val AccentPrimaryLight = Color(0xFF059669)     // Deep Emerald
val AccentPrimaryHoverLight = Color(0xFF047857) // Forest Green
val TextPrimaryLight = Color(0xFF0F172A)       // Slate 900
val TextSecondaryLight = Color(0xFF64748B)     // Slate 500
val TextOnAccentLight = Color(0xFFFFFFFF)      // Pure White

// Dark Theme Tokens — Low-Glare Dark Mode (No pure #000000)
val BgBaseDark = Color(0xFF0F172A)             // Deep Slate
val BgSurfaceDark = Color(0xFF1E293B)          // Charcoal Slate
val BgSurfaceLowDark = Color(0xFF162033)       // Elevated Slate
val BgSubtleDark = Color(0xFF263349)           // Slate 800
val BorderDefaultDark = Color(0xFF334155)      // Muted Slate
val OutlineStrongDark = Color(0xFF475569)      // Slate 600
val AccentPrimaryDark = Color(0xFFF59E0B)      // Vibrant Amber
val AccentPrimaryHoverDark = Color(0xFFD97706) // Deep Amber
val TextPrimaryDark = Color(0xFFF8FAFC)        // Off-White
val TextSecondaryDark = Color(0xFF94A3B8)      // Cool Gray
val TextOnAccentDark = Color(0xFF020617)       // Slate 950 (WCAG AA/AAA on Amber)

// Semantic Status Colors (Consistent across both themes)
// Dark *Text tokens are slightly lifted so small badge text meets WCAG AA >= 4.5:1 over 15% tints on #1E293B
val StatusSuccess = Color(0xFF10B981)
val StatusSuccessBgLight = Color(0xFFECFDF5)
val StatusSuccessBgDark = Color(0x2610B981)    // rgba(16, 185, 129, 0.15)
val StatusSuccessTextLight = Color(0xFF047857) // 5.21:1 on #ECFDF5
val StatusSuccessTextDark = Color(0xFF34D399)  // > 6.5:1 on tinted #1E293B

val StatusWarning = Color(0xFFF59E0B)
val StatusWarningBgLight = Color(0xFFFFFBEB)
val StatusWarningBgDark = Color(0x26F59E0B)    // rgba(245, 158, 11, 0.15)
val StatusWarningTextLight = Color(0xFFB45309) // 4.84:1 on #FFFBEB

val StatusDanger = Color(0xFFEF4444)
val StatusDangerBgLight = Color(0xFFFEF2F2)
val StatusDangerBgDark = Color(0x26EF4444)     // rgba(239, 68, 68, 0.15)
val StatusDangerTextLight = Color(0xFFB91C1C)  // 5.91:1 on #FEF2F2
val StatusDangerTextDark = Color(0xFFFCA5A5)   // > 6.8:1 on tinted #1E293B

val StatusInfo = Color(0xFF3B82F6)
val StatusInfoBgLight = Color(0xFFEFF6FF)
val StatusInfoBgDark = Color(0x263B82F6)       // rgba(59, 130, 246, 0.15)
val StatusInfoTextLight = Color(0xFF1D4ED8)    // 6.16:1 on #EFF6FF
val StatusInfoTextDark = Color(0xFF93C5FD)     // > 7.2:1 on tinted #1E293B

// Theme-aware semantic bundle exposed via LocalStatusColors
@Immutable
data class ManaYamStatusColors(
    val isDark: Boolean,
    val bgBase: Color,
    val bgSurface: Color,
    val bgSubtle: Color,
    val borderDefault: Color,
    val accentPrimary: Color,
    val accentPrimaryHover: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textOnAccent: Color,
    val success: Color,
    val successText: Color,
    val successBg: Color,
    val warning: Color,
    val warningText: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerText: Color,
    val dangerBg: Color,
    val info: Color,
    val infoText: Color,
    val infoBg: Color
)

val LightStatusColors = ManaYamStatusColors(
    isDark = false,
    bgBase = BgBaseLight,
    bgSurface = BgSurfaceLight,
    bgSubtle = BgSubtleLight,
    borderDefault = BorderDefaultLight,
    accentPrimary = AccentPrimaryLight,
    accentPrimaryHover = AccentPrimaryHoverLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textOnAccent = TextOnAccentLight,
    success = StatusSuccess,
    successText = StatusSuccessTextLight,
    successBg = StatusSuccessBgLight,
    warning = StatusWarning,
    warningText = StatusWarningTextLight,
    warningBg = StatusWarningBgLight,
    danger = StatusDanger,
    dangerText = StatusDangerTextLight,
    dangerBg = StatusDangerBgLight,
    info = StatusInfo,
    infoText = StatusInfoTextLight,
    infoBg = StatusInfoBgLight
)

val DarkStatusColors = ManaYamStatusColors(
    isDark = true,
    bgBase = BgBaseDark,
    bgSurface = BgSurfaceDark,
    bgSubtle = BgSubtleDark,
    borderDefault = BorderDefaultDark,
    accentPrimary = AccentPrimaryDark,
    accentPrimaryHover = AccentPrimaryHoverDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textOnAccent = TextOnAccentDark,
    success = StatusSuccess,
    successText = StatusSuccessTextDark,
    successBg = StatusSuccessBgDark,
    warning = StatusWarning,
    warningText = StatusWarning,
    warningBg = StatusWarningBgDark,
    danger = StatusDanger,
    dangerText = StatusDangerTextDark,
    dangerBg = StatusDangerBgDark,
    info = StatusInfo,
    infoText = StatusInfoTextDark,
    infoBg = StatusInfoBgDark
)

// Backwards-compatible semantic aliases (aligned to new Color System spec)
val ProfitGreen = StatusSuccess
val ProfitGreenContainer = StatusSuccessBgLight
val WarningAmber = StatusWarning
val WarningAmberContainer = StatusWarningBgLight
val LossRed = StatusDanger
val LossRedContainer = StatusDangerBgLight
val InfoBlue = StatusInfo
val InfoBlueContainer = StatusInfoBgLight

// Semantic Sales Channel Brand Colors
object ChannelColors {
    val GoFood = Color(0xFFEE2737)
    val GrabFood = Color(0xFF00B14F)
    val ShopeeFood = Color(0xFFEE4D2D)
    val WhatsApp = Color(0xFF1EBE57)
    val Catering = Color(0xFFD97706)
    val Direct = Color(0xFF059669)

    /**
     * Resolves a semantic brand [Color] for built-in Indonesian restaurant channels
     * (`GOFOOD`, `GRABFOOD`, `SHOPEEFOOD`, `WHATSAPP`, `CATERING`), or parses [fallbackHex].
     */
    fun forChannel(codeOrName: String, fallbackHex: String? = null): Color {
        val key = codeOrName.trim().uppercase()
        return when {
            key.contains("GOFOOD") || key == "GO_FOOD" -> GoFood
            key.contains("GRAB") -> GrabFood
            key.contains("SHOPEE") -> ShopeeFood
            key.contains("WHATSAPP") || key == "WA" -> WhatsApp
            key.contains("CATER") || key.contains("KATER") || key == "PO" -> Catering
            else -> parseHexColorOrNull(fallbackHex) ?: Direct
        }
    }

    private fun parseHexColorOrNull(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        val cleaned = hex.trim().removePrefix("#")
        val argb = when (cleaned.length) {
            6 -> ("FF$cleaned").toLongOrNull(16)
            8 -> cleaned.toLongOrNull(16)
            else -> null
        } ?: return null
        return Color(argb)
    }
}
