package com.example.ui.adaptive

import android.app.Activity
import androidx.compose.material3.adaptive.WindowAdaptiveInfo
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowHeightSizeClass
import androidx.window.core.layout.WindowWidthSizeClass
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import kotlinx.coroutines.flow.map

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
        get() = widthTier != WidthTier.COMPACT && !isCompactHeight

    val isShortWideWindow: Boolean
        get() = widthTier != WidthTier.COMPACT && (
            containerHeightDp < 560.dp ||
            (containerWidthDp >= containerHeightDp * 1.15f && containerHeightDp < 620.dp)
        )

    val useSideNavigationRail: Boolean
        get() = isShortWideWindow && posture != FoldablePosture.TABLETOP

    val gridColumnCount: Int
        get() = when {
            isCompactHeight && widthTier == WidthTier.COMPACT -> 1
            widthTier == WidthTier.LARGE && posture != FoldablePosture.BOOK -> 3
            widthTier == WidthTier.EXPANDED || widthTier == WidthTier.MEDIUM -> 2
            else -> 1
        }
}

@Composable
fun rememberFoldingFeatures(activity: Activity): List<FoldingFeature> {
    val tracker = remember(activity) { WindowInfoTracker.getOrCreate(activity) }
    val layoutInfo by remember(tracker, activity) {
        tracker.windowLayoutInfo(activity)
            .map { info: WindowLayoutInfo ->
                info.displayFeatures.filterIsInstance<FoldingFeature>()
            }
    }.collectAsState(initial = emptyList())
    return layoutInfo
}

@Composable
fun rememberAdaptiveLayoutState(
    activity: Activity,
    containerWidthDp: Dp,
    containerHeightDp: Dp
): AdaptiveLayoutState {
    val adaptiveInfo: WindowAdaptiveInfo = currentWindowAdaptiveInfo()
    val foldingFeatures = rememberFoldingFeatures(activity)
    val density = LocalDensity.current

    return remember(adaptiveInfo, foldingFeatures, containerWidthDp, containerHeightDp, density) {
        val wsc = adaptiveInfo.windowSizeClass
        val widthTier = when {
            containerWidthDp >= 1200.dp -> WidthTier.LARGE
            containerWidthDp >= 840.dp || wsc.windowWidthSizeClass == WindowWidthSizeClass.EXPANDED -> WidthTier.EXPANDED
            containerWidthDp >= 600.dp || wsc.windowWidthSizeClass == WindowWidthSizeClass.MEDIUM -> WidthTier.MEDIUM
            else -> WidthTier.COMPACT
        }
        val isCompactHeight = containerHeightDp < 480.dp ||
            wsc.windowHeightSizeClass == WindowHeightSizeClass.COMPACT

        val primaryFold = foldingFeatures.firstOrNull()
        val isTabletop = (primaryFold != null &&
            primaryFold.orientation == FoldingFeature.Orientation.HORIZONTAL &&
            (primaryFold.state == FoldingFeature.State.HALF_OPENED || primaryFold.isSeparating)) ||
            adaptiveInfo.windowPosture.isTabletop

        val isBook = primaryFold != null &&
            primaryFold.orientation == FoldingFeature.Orientation.VERTICAL &&
            (primaryFold.state == FoldingFeature.State.HALF_OPENED || primaryFold.isSeparating)

        val posture = when {
            isTabletop -> FoldablePosture.TABLETOP
            isBook -> FoldablePosture.BOOK
            else -> FoldablePosture.STANDARD
        }

        val hingeBoundsDp = primaryFold?.bounds?.let { px ->
            with(density) {
                DpRect(
                    left = px.left.toDp(),
                    top = px.top.toDp(),
                    right = px.right.toDp(),
                    bottom = px.bottom.toDp()
                )
            }
        }

        AdaptiveLayoutState(
            widthTier = widthTier,
            isCompactHeight = isCompactHeight,
            posture = posture,
            isSeparatingHinge = primaryFold?.isSeparating == true,
            hingeBoundsDp = hingeBoundsDp,
            containerWidthDp = containerWidthDp,
            containerHeightDp = containerHeightDp
        )
    }
}
