package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppView
import com.example.ui.theme.ClipboardTheme
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sin

private val SingleFlipEasing = CubicBezierEasing(0.32f, 0.0f, 0.18f, 1.0f)
private val MultiFlipEasing = CubicBezierEasing(0.38f, 0.02f, 0.22f, 1.0f)

private const val SINGLE_FLIP_DURATION_MS = 680
private const val MULTI_FLIP_STEP_DURATION_MS = 480

/**
 * Coordinates continuous fractional clipboard page positions:
 * 0f = Calculator (flat top sheet, bare clip visible)
 * 1f = Inventory (1 sheet flipped smoothly over the clip)
 * 2f = Equipment (2 stacked sheets flipped smoothly over the clip)
 *
 * Jumps across 2 pages (Calculator <-> Equipment) animate continuously across
 * the intermediate page with no dead pause so every sheet visibly turns past.
 */
@Stable
class PageFlipState(initialView: AppView) {
    val position = Animatable(initialView.ordinal.toFloat())
    var settledViewIndex by mutableIntStateOf(initialView.ordinal)
        internal set

    private var pendingSnapTarget: AppView? = null

    val rollAmount: Float
        get() = position.value.coerceIn(0f, 2f)

    fun requestSnap(target: AppView) {
        pendingSnapTarget = target
    }

    suspend fun snapTo(target: AppView) {
        pendingSnapTarget = null
        position.snapTo(target.ordinal.toFloat())
        settledViewIndex = target.ordinal
    }

    suspend fun navigateTo(target: AppView) {
        if (pendingSnapTarget == target) {
            snapTo(target)
        } else {
            animateTo(target)
        }
    }

    suspend fun animateTo(target: AppView) {
        val targetValue = target.ordinal.toFloat()
        val start = position.value
        if (kotlin.math.abs(targetValue - start) < 0.001f) {
            position.snapTo(targetValue)
            settledViewIndex = target.ordinal
            return
        }

        val forward = targetValue > start
        val totalDistance = kotlin.math.abs(targetValue - start)
        val isMultiStep = totalDistance > 1.05f

        var cursor = start
        while (kotlin.math.abs(targetValue - cursor) > 0.001f) {
            val nextBoundary = if (forward) {
                (floor(cursor + 0.001f) + 1f).coerceAtMost(targetValue)
            } else {
                (ceil(cursor - 0.001f) - 1f).coerceAtLeast(targetValue)
            }
            val stepFraction = kotlin.math.abs(nextBoundary - cursor).coerceIn(0.15f, 1f)
            val baseDuration = if (isMultiStep) MULTI_FLIP_STEP_DURATION_MS else SINGLE_FLIP_DURATION_MS
            val durationMs = (baseDuration * stepFraction).toInt().coerceAtLeast(90)

            position.animateTo(
                targetValue = nextBoundary,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = if (isMultiStep) MultiFlipEasing else SingleFlipEasing
                )
            )
            cursor = nextBoundary
            settledViewIndex = cursor.toInt().coerceIn(0, AppView.entries.lastIndex)
        }
        position.snapTo(targetValue)
        settledViewIndex = target.ordinal
    }
}

@Composable
fun rememberPageFlipState(targetView: AppView): PageFlipState {
    val state = remember { PageFlipState(targetView) }
    LaunchedEffect(targetView) {
        state.navigateTo(targetView)
    }
    return state
}

private data class FlipLayerSelection(
    val isTransitioning: Boolean,
    val rawFloor: Int,
    val restingViewIndex: Int
)

/**
 * Renders the active clipboard sheet plus any in-flight page-flip transition.
 *
 * Layering keeps the stationary clip and any already-flipped curls (`clipOverlay`) ABOVE the
 * lifting front sheet (0° -> 90°) yet BELOW the turning back face (90° -> 180°) so subsequent
 * page flips visibly sweep OVER existing curled pages rather than slipping underneath them.
 */
@Composable
fun ClipboardPageFlipViewport(
    flipState: PageFlipState,
    modifier: Modifier = Modifier,
    hingeTopOffset: Dp = BoardTopRestOffset + 43.dp,
    maxBoardWidth: Dp = 840.dp,
    outerHorizontalPadding: Dp = 0.dp,
    boardHorizontalPadding: Dp = 20.dp,
    clipOverlay: @Composable BoxScope.() -> Unit = {},
    sheetContent: @Composable (AppView) -> Unit
) {
    val pal = ClipboardTheme.palette
    val tabs = AppView.entries

    val selection by remember(flipState) {
        derivedStateOf {
            val pos = flipState.position.value.coerceIn(0f, tabs.lastIndex.toFloat())
            val floorIdx = floor(pos).toInt().coerceIn(0, tabs.lastIndex)
            val frac = (pos - floorIdx).coerceIn(0f, 1f)
            val transitioning = frac > 0.002f && frac < 0.998f && floorIdx < tabs.lastIndex
            val restingIdx = if (frac >= 0.998f) (floorIdx + 1).coerceAtMost(tabs.lastIndex) else floorIdx
            FlipLayerSelection(
                isTransitioning = transitioning,
                rawFloor = floorIdx,
                restingViewIndex = restingIdx
            )
        }
    }

    if (!selection.isTransitioning) {
        val visibleView = tabs[selection.restingViewIndex]
        Box(modifier = modifier.fillMaxSize()) {
            key(visibleView) {
                sheetContent(visibleView)
            }
            clipOverlay()
        }
        return
    }

    val pairFloor = selection.rawFloor
    val topView = tabs[pairFloor]
    val underView = tabs[(pairFloor + 1).coerceAtMost(tabs.lastIndex)]

    fun currentFrac(): Float = (flipState.position.value.coerceIn(0f, tabs.lastIndex.toFloat()) - pairFloor).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Underlying destination sheet with a receding cast shadow below hingeY
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val frac = currentFrac()
                    val shadowFade = (1f - (frac / 0.88f)).coerceIn(0f, 1f)
                    if (shadowFade > 0.005f) {
                        val liftSin = sin(frac * kotlin.math.PI).toFloat()
                        val hingeY = hingeTopOffset.toPx().coerceIn(0f, size.height * 0.35f)
                        val coverAlpha = (0.30f * shadowFade * (0.45f + 0.55f * liftSin)).coerceIn(0f, 0.40f)
                        val shadowEndY = (hingeY + (size.height - hingeY) * (0.28f + 0.72f * shadowFade))
                            .coerceAtLeast(hingeY + 1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to pal.paperCurlShadow.copy(alpha = (coverAlpha * 1.05f).coerceIn(0f, 0.45f)),
                                    0.50f to pal.paperCurlShadow.copy(alpha = coverAlpha * 0.46f),
                                    1.0f to Color.Transparent
                                ),
                                startY = hingeY,
                                endY = shadowEndY
                            ),
                            topLeft = Offset(0f, hingeY),
                            size = Size(size.width, (shadowEndY - hingeY).coerceAtLeast(0f))
                        )
                    }
                }
        ) {
            key(underView) {
                sheetContent(underView)
            }
        }

        // 2. Front face of outgoing sheet hinging cleanly up from below the clip/curl (0° -> 90°)
        // Clipped above hingeY so the clamped wood/paper top stays anchored cleanly behind the clip.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val frac = currentFrac()
                    val angle = frac * 180f
                    val hingeY = hingeTopOffset.toPx()
                    val pivotY = if (size.height > 1f) (hingeY / size.height).coerceIn(0f, 0.35f) else 0f
                    transformOrigin = TransformOrigin(0.5f, pivotY)
                    cameraDistance = 20f * density
                    rotationX = angle.coerceAtMost(90f)
                    alpha = if (angle <= 90f) 1f else 0f
                }
                .drawWithContent {
                    val frac = currentFrac()
                    val angle = frac * 180f
                    val hingeY = hingeTopOffset.toPx().coerceIn(0f, size.height * 0.35f)
                    if (angle > 0.5f) {
                        clipRect(top = hingeY) {
                            this@drawWithContent.drawContent()
                        }
                    } else {
                        drawContent()
                    }
                    val tilt = (frac * 2f).coerceIn(0f, 1f)
                    if (tilt > 0.01f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.45f to pal.paperCurlShadow.copy(alpha = 0.14f * tilt),
                                    1.0f to pal.paperCurlShadow.copy(alpha = 0.36f * tilt)
                                ),
                                startY = hingeY,
                                endY = size.height
                            ),
                            topLeft = Offset(0f, hingeY),
                            size = Size(size.width, (size.height - hingeY).coerceAtLeast(0f))
                        )
                    }
                }
        ) {
            key(topView) {
                sheetContent(topView)
            }
        }

        // 3. Stationary metal clip & curled paper stack sit ABOVE the lifting sheet (0° -> 90°)
        // and BELOW the turning back face (90° -> 180°) so new flips sweep OVER existing curls.
        clipOverlay()

        // 4. Blank paper back of the turning sheet sweeping UP & OVER the clip / curl (90° -> 180°)
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = hingeTopOffset)
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = outerHorizontalPadding)
                    .widthIn(max = maxBoardWidth)
                    .padding(horizontal = boardHorizontalPadding)
                    .graphicsLayer {
                        val frac = currentFrac()
                        val angle = frac * 180f
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        cameraDistance = 20f * density
                        rotationX = angle.coerceIn(90f, 180f)
                        val visible = angle > 90f
                        val fadeOut = (1f - ((angle - 142f) / 36f)).coerceIn(0f, 1f)
                        alpha = if (visible) fadeOut else 0f
                    }
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to pal.paperCurlBack,
                                0.05f to pal.paperCurlMid,
                                0.14f to pal.paperCurlHi,
                                0.34f to pal.paperCurlMid,
                                1.00f to pal.paperCurlBack
                            )
                        )
                    )
                    .drawWithContent {
                        drawContent()
                        val edgeAlpha = if (pal.isDark) 0.45f else 0.55f
                        drawLine(
                            color = pal.paperCurlEdge.copy(alpha = edgeAlpha),
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 0.9.dp.toPx()
                        )
                        drawLine(
                            color = pal.paperCurlEdge.copy(alpha = edgeAlpha),
                            start = Offset(size.width, 0f),
                            end = Offset(size.width, size.height),
                            strokeWidth = 0.9.dp.toPx()
                        )
                    }
            )
        }
    }
}

/**
 * Rotates the entire clipboard board 180 degrees in 3D space to reveal Settings on its wooden back:
 * - Portrait / square / tall screens: horizontal flip (`rotationY`: 0° -> 180°)
 * - Landscape screens: vertical flip (`rotationX`: 0° -> 180°)
 *
 * Uses direct `graphicsLayer` transforms to avoid manual snapshot-layer flickering or cropping.
 */
@Composable
fun BoardFlip3DContainer(
    showBack: Boolean,
    flipVertically: Boolean,
    frontContent: @Composable () -> Unit,
    backContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val angle by animateFloatAsState(
        targetValue = if (showBack) 180f else 0f,
        animationSpec = tween(
            durationMillis = 680,
            easing = CubicBezierEasing(0.32f, 0.02f, 0.18f, 1.0f)
        ),
        label = "board_flip_angle"
    )
    val showingBackFace by remember { derivedStateOf { angle > 90f } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                cameraDistance = 18f * density
                val turnLift = sin(angle * kotlin.math.PI / 180.0).toFloat()
                val scale = 1f - 0.05f * turnLift
                scaleX = scale
                scaleY = scale
                if (flipVertically) {
                    rotationX = angle
                } else {
                    rotationY = angle
                }
            }
    ) {
        if (!showingBackFace) {
            Box(modifier = Modifier.fillMaxSize()) {
                frontContent()
            }
        } else {
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (flipVertically) {
                            rotationX = 180f
                        } else {
                            rotationY = 180f
                        }
                    }
            ) {
                backContent()
            }
        }
    }
}
