package com.example.ui.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp

enum class WidthTier {
    COMPACT,    // < 600dp (phones, folded cover screens, split-screen thirds)
    MEDIUM,     // 600..839dp (1:1 square foldable inner displays, portrait tablets)
    EXPANDED,   // 840..1199dp (4:3 unfolded foldables, landscape tablets)
    LARGE       // >= 1200dp (large tablets, desktops, Chromebooks)
}

enum class FoldablePosture {
    STANDARD,
    BOOK,       // Vertical separating fold or half-opened vertical hinge
    TABLETOP    // Horizontal separating fold or half-opened horizontal hinge
}

@Immutable
data class AdaptiveLayoutState(
    val widthTier: WidthTier,
    val isCompactHeight: Boolean,
    val posture: FoldablePosture,
    val isSeparatingHinge: Boolean,
    val hingeBoundsDp: DpRect?,
    val containerWidthDp: Dp,
    val containerHeightDp: Dp
) {
    val isMultiColumnCapable: Boolean
        get() = containerWidthDp > 0.dp &&
            containerHeightDp > 0.dp &&
            containerWidthDp.value * 3f + 0.01f >= containerHeightDp.value * 4f

    val isShortWideWindow: Boolean
        get() = widthTier != WidthTier.COMPACT && (
            containerHeightDp < 560.dp ||
            (containerWidthDp >= containerHeightDp * 1.15f && containerHeightDp < 620.dp)
        )

    val useSideNavigationRail: Boolean
        get() = isShortWideWindow && posture != FoldablePosture.TABLETOP

    val gridColumnCount: Int
        get() = when {
            widthTier == WidthTier.LARGE && posture != FoldablePosture.BOOK -> 3
            isMultiColumnCapable -> 2
            else -> 1
        }
}

@Composable
fun rememberAdaptiveLayoutState(
    containerWidthDp: Dp,
    containerHeightDp: Dp
): AdaptiveLayoutState {
    return remember(containerWidthDp, containerHeightDp) {
        val widthTier = when {
            containerWidthDp >= 1200.dp -> WidthTier.LARGE
            containerWidthDp >= 840.dp -> WidthTier.EXPANDED
            containerWidthDp >= 600.dp -> WidthTier.MEDIUM
            else -> WidthTier.COMPACT
        }
        val isCompactHeight = containerHeightDp < 480.dp

        AdaptiveLayoutState(
            widthTier = widthTier,
            isCompactHeight = isCompactHeight,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = containerWidthDp,
            containerHeightDp = containerHeightDp
        )
    }
}
