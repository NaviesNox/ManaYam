package com.manayam.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

const val TABLET_EXPANDED_WIDTH_DP = 600

enum class WindowWidthClass {
    /** Compact phone portrait (< 600dp) */
    COMPACT,

    /** Small tablet / large foldable / landscape phone (600dp..839dp) */
    MEDIUM,

    /** Full tablet / POS counter landscape (>= 840dp) */
    EXPANDED
}

@Immutable
data class AdaptiveLayoutInfo(
    val screenWidthDp: Int = 360,
    val screenHeightDp: Int = 800,
    val widthClass: WindowWidthClass = WindowWidthClass.COMPACT,
    val isExpandedWidth: Boolean = false,
    val isLandscape: Boolean = false,
    val horizontalPadding: Dp = 16.dp,
    val recommendedGridColumns: Int = 1
) {
    /** Alias matching tablet / two-pane threshold (`screenWidthDp >= 600`). */
    val isTablet: Boolean
        get() = isExpandedWidth
}

val LocalAdaptiveLayout = compositionLocalOf { AdaptiveLayoutInfo() }

@Composable
fun rememberAdaptiveLayoutInfo(): AdaptiveLayoutInfo {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp
    val heightDp = configuration.screenHeightDp
    val widthClass = when {
        widthDp >= 840 -> WindowWidthClass.EXPANDED
        widthDp >= TABLET_EXPANDED_WIDTH_DP -> WindowWidthClass.MEDIUM
        else -> WindowWidthClass.COMPACT
    }
    val isExpanded = widthDp >= TABLET_EXPANDED_WIDTH_DP
    val columns = when (widthClass) {
        WindowWidthClass.COMPACT -> 1
        WindowWidthClass.MEDIUM -> 2
        WindowWidthClass.EXPANDED -> 3
    }
    val padding = if (isExpanded) 24.dp else 16.dp

    return AdaptiveLayoutInfo(
        screenWidthDp = widthDp,
        screenHeightDp = heightDp,
        widthClass = widthClass,
        isExpandedWidth = isExpanded,
        isLandscape = widthDp > heightDp,
        horizontalPadding = padding,
        recommendedGridColumns = columns
    )
}
