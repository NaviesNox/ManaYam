package com.manayam.app.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
// ManaYam Warm Culinary Brand Palette (Roasted Terracotta, Turmeric Gold, Kemangi Herb)
// ============================================================================

// Light Theme Tokens
val TerracottaPrimaryLight = Color(0xFFC84B11)
val OnTerracottaPrimaryLight = Color(0xFFFFFFFF)
val TerracottaContainerLight = Color(0xFFFFDBCE)
val OnTerracottaContainerLight = Color(0xFF3C0D00)

val TurmericSecondaryLight = Color(0xFF8C5E00)
val OnTurmericSecondaryLight = Color(0xFFFFFFFF)
val TurmericContainerLight = Color(0xFFFFDF9E)
val OnTurmericContainerLight = Color(0xFF2C1B00)

val KemangiTertiaryLight = Color(0xFF2E6B40)
val OnKemangiTertiaryLight = Color(0xFFFFFFFF)
val KemangiContainerLight = Color(0xFFB1F1BD)
val OnKemangiContainerLight = Color(0xFF00210B)

val WarmBackgroundLight = Color(0xFFFFF8F4)
val OnWarmBackgroundLight = Color(0xFF221A16)
val WarmSurfaceLight = Color(0xFFFFF8F4)
val OnWarmSurfaceLight = Color(0xFF221A16)
val WarmSurfaceVariantLight = Color(0xFFF5DED4)
val OnWarmSurfaceVariantLight = Color(0xFF53433C)
val WarmOutlineLight = Color(0xFF85736B)
val WarmOutlineVariantLight = Color(0xFFD8C2B8)

// Dark Theme Tokens
val TerracottaPrimaryDark = Color(0xFFFFB596)
val OnTerracottaPrimaryDark = Color(0xFF5E1900)
val TerracottaContainerDark = Color(0xFF862800)
val OnTerracottaContainerDark = Color(0xFFFFDBCE)

val TurmericSecondaryDark = Color(0xFFF9BD48)
val OnTurmericSecondaryDark = Color(0xFF492F00)
val TurmericContainerDark = Color(0xFF694600)
val OnTurmericContainerDark = Color(0xFFFFDF9E)

val KemangiTertiaryDark = Color(0xFF96D5A3)
val OnKemangiTertiaryDark = Color(0xFF003917)
val KemangiContainerDark = Color(0xFF13522A)
val OnKemangiContainerDark = Color(0xFFB1F1BD)

val WarmBackgroundDark = Color(0xFF1A120E)
val OnWarmBackgroundDark = Color(0xFFF0DFD8)
val WarmSurfaceDark = Color(0xFF1A120E)
val OnWarmSurfaceDark = Color(0xFFF0DFD8)
val WarmSurfaceVariantDark = Color(0xFF53433C)
val OnWarmSurfaceVariantDark = Color(0xFFD8C2B8)
val WarmOutlineDark = Color(0xFFA08D84)
val WarmOutlineVariantDark = Color(0xFF53433C)

// Semantic Financial & Inventory Status Colors
val ProfitGreen = Color(0xFF1E7E3E)
val ProfitGreenContainer = Color(0xFFD7F5DF)
val WarningAmber = Color(0xFFB26A00)
val WarningAmberContainer = Color(0xFFFFE7BA)
val LossRed = Color(0xFFBA1A1A)
val LossRedContainer = Color(0xFFFFDAD6)
val InfoBlue = Color(0xFF1565C0)
val InfoBlueContainer = Color(0xFFD6E4FF)

// Semantic Sales Channel Brand Colors
object ChannelColors {
    val GoFood = Color(0xFFEE2737)
    val GrabFood = Color(0xFF00B14F)
    val ShopeeFood = Color(0xFFEE4D2D)
    val WhatsApp = Color(0xFF1EBE57)
    val Catering = Color(0xFFB86B00)
    val Direct = Color(0xFFC84B11)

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
