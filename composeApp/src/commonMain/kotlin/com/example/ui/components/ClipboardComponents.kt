package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AppView
import com.example.data.WeightUnit
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ClipboardTheme

val ClipHeaderExpandedHeight = 70.dp
val ClipHeaderCollapsedHeight = 28.dp
val BoardTopRestOffset = 0.dp
val SheetTopClipClearance = 42.dp
val FloatingBottomBarClearance = 82.dp
val LocalSheetBottomClearance = compositionLocalOf { 22.dp }
val LocalMinSheetHeight = compositionLocalOf { 0.dp }

/**
 * Conventional, wider, low-profile stamped-steel spring clipboard clasp permanently centered
 * at the top of the wooden board. No longer contains tab text or glides sideways.
 *
 * When Inventory or Equipment is active (`rollAmountProvider > 0`), layered curved paper rolls
 * curl UP and OVER the front of the wide steel clasp like a real clipboard, casting shadows
 * onto the sheet margin below and the clasp behind.
 *
 * As content scrolls, the clasp compresses smoothly into a slim top profile while the scroll
 * fade aligns directly along the beveled jaw line.
 */
@Composable
fun StationaryClipboardClip(
    rollAmountProvider: () -> Float = { 0f },
    collapseProvider: () -> Float = { 0f },
    clipScrollOffsetProvider: () -> Float = { 0f },
    rollScrollOffsetProvider: () -> Float = { 0f },
    maxBoardWidth: Dp = 840.dp,
    outerHorizontalPadding: Dp = 0.dp,
    boardHorizontalPadding: Dp = 20.dp,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val overlayHeight = topInset + ClipHeaderExpandedHeight + 24.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(overlayHeight),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = outerHorizontalPadding)
                .widthIn(max = maxBoardWidth),
            contentAlignment = Alignment.TopCenter
        ) {
            // Conventional wider, shorter clasp proportions across phone, foldable, and tablet widths
            val clipWidth = (maxWidth * 0.40f).coerceIn(136.dp, 184.dp)

            // Draped bend of flipped page(s) going UP and OVER the clip & very top edge of the board
            CurledPaperRollStack(
                rollAmountProvider = rollAmountProvider,
                collapseProvider = collapseProvider,
                clipWidthDp = clipWidth,
                sheetHorizontalInset = boardHorizontalPadding,
                topInset = topInset,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(overlayHeight)
                    .zIndex(2f)
                    .graphicsLayer {
                        translationY = -rollScrollOffsetProvider()
                    }
            )

            // Simplified low-profile rectangular clipboard clip seated below the status bar
            Canvas(
                modifier = Modifier
                    .padding(top = topInset)
                    .width(clipWidth)
                    .height(BoardTopRestOffset + 40.dp)
                    .zIndex(1f)
                    .graphicsLayer {
                        translationY = -clipScrollOffsetProvider()
                        val covered = ((rollAmountProvider() - 0.52f) / 0.10f).coerceIn(0f, 1f)
                        val nextAlpha = 1f - covered
                        alpha = nextAlpha
                        val c = collapseProvider().coerceIn(0f, 1f)
                        compositingStrategy = if (c > 0.01f || nextAlpha in 0.01f..0.99f) {
                            CompositingStrategy.Offscreen
                        } else {
                            CompositingStrategy.Auto
                        }
                    }
                    .drawWithContent {
                        drawContent()
                        val c = collapseProvider().coerceIn(0f, 1f)
                        if (c > 0.01f) {
                            val fadeEndY = (3.5.dp * c).toPx().coerceAtLeast(1f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.55f to Color.Black.copy(alpha = 0.65f),
                                        1.0f to Color.Black
                                    ),
                                    startY = 0f,
                                    endY = fadeEndY
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
            ) {
                val c = collapseProvider().coerceIn(0f, 1f)
                val w = size.width
                val clipTop = BoardTopRestOffset.toPx()
                val clipH = 34.dp.toPx() + (20.dp.toPx() - 34.dp.toPx()) * c
                val clipBottom = clipTop + clipH
                val corner = 6.dp.toPx()

                val barrelH = 10.dp.toPx() * (1f - 0.25f * c)
                val barrelInset = 4.dp.toPx()
                val barrelW = (w - barrelInset * 2f).coerceAtLeast(40.dp.toPx())
                val barrelBottom = clipTop + barrelH
                val jawY = clipBottom - 6.dp.toPx() * (1f - 0.2f * c)

                val highlightAlpha = if (pal.isDark) 0.24f else 0.78f
                val innerLineDark = if (pal.isDark) Color.Black.copy(alpha = 0.45f) else pal.clipEdge.copy(alpha = 0.45f)

                // 1. Clean soft cast shadow directly beneath the clip
                drawRoundRect(
                    color = Color.Black.copy(alpha = if (pal.isDark) 0.48f else 0.24f),
                    topLeft = Offset(1.dp.toPx(), clipTop + 2.5.dp.toPx()),
                    size = Size(w - 2.dp.toPx(), clipH + 1.5.dp.toPx()),
                    cornerRadius = CornerRadius(corner, corner)
                )

                // 2. Clean flat rectangular plate
                val bodyTop = barrelBottom - 2.dp.toPx()
                val bodyH = (clipBottom - bodyTop).coerceAtLeast(1f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to pal.clipHi,
                            0.38f to pal.clipMid,
                            1.0f to pal.clipLo
                        ),
                        startY = bodyTop,
                        endY = clipBottom
                    ),
                    topLeft = Offset(0f, bodyTop),
                    size = Size(w, bodyH),
                    cornerRadius = CornerRadius(corner, corner)
                )

                // Subtle bottom jaw crease
                val jawInset = 8.dp.toPx()
                drawLine(
                    color = innerLineDark,
                    start = Offset(jawInset, jawY),
                    end = Offset(w - jawInset, jawY),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Crisp perimeter stroke
                drawRoundRect(
                    color = pal.clipEdge,
                    topLeft = Offset(0f, bodyTop),
                    size = Size(w, bodyH),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
                )

                // 3. Twin minimal rivets
                val faceMidY = (barrelBottom + jawY) / 2f
                if ((jawY - barrelBottom) > 9.dp.toPx()) {
                    val rivetR = 2.8.dp.toPx() * (1f - 0.15f * c)
                    val rivetInset = 20.dp.toPx()
                    listOf(rivetInset, w - rivetInset).forEach { rx ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (pal.isDark) 0.42f else 0.92f),
                                    pal.clipMid,
                                    pal.clipLo
                                ),
                                center = Offset(rx - 0.7.dp.toPx(), faceMidY - 0.7.dp.toPx()),
                                radius = rivetR * 1.45f
                            ),
                            radius = rivetR,
                            center = Offset(rx, faceMidY)
                        )
                        drawCircle(
                            color = pal.clipEdge,
                            radius = rivetR,
                            center = Offset(rx, faceMidY),
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }
                }

                // 4. Simple top horizontal hinge bar with single specular highlight
                val barrelCorner = (barrelH / 2f).coerceAtMost(5.dp.toPx())
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to pal.clipMid,
                            0.35f to pal.clipHi,
                            1.0f to pal.clipLo
                        ),
                        startY = clipTop,
                        endY = barrelBottom
                    ),
                    topLeft = Offset(barrelInset, clipTop),
                    size = Size(barrelW, barrelH),
                    cornerRadius = CornerRadius(barrelCorner, barrelCorner)
                )
                drawLine(
                    color = Color.White.copy(alpha = highlightAlpha),
                    start = Offset(barrelInset + barrelCorner + 2.dp.toPx(), clipTop + barrelH * 0.30f),
                    end = Offset(barrelInset + barrelW - barrelCorner - 2.dp.toPx(), clipTop + barrelH * 0.30f),
                    strokeWidth = 0.9.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawRoundRect(
                    color = pal.clipEdge,
                    topLeft = Offset(barrelInset, clipTop),
                    size = Size(barrelW, barrelH),
                    cornerRadius = CornerRadius(barrelCorner, barrelCorner),
                    style = Stroke(width = 0.95.dp.toPx(), join = StrokeJoin.Round)
                )
            }
        }
    }
}

/**
 * Standard Material Design 3 trailing header icon button for opening Settings inline beside each page title.
 */
@Composable
fun SettingsHeaderIconButton(
    onClick: () -> Unit,
    isBackFace: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    androidx.compose.material3.IconButton(
        onClick = onClick,
        modifier = modifier.testTag(if (isBackFace) "settings_flip_back_button" else "header_settings_button")
    ) {
        Icon(
            imageVector = if (isBackFace) Icons.Rounded.Close else Icons.Rounded.Settings,
            contentDescription = if (isBackFace) "Close Settings" else "Settings",
            tint = pal.textMuted,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * Floating One UI 9/9.5-style capsule navigation bar anchored cleanly above the bottom edge.
 * Uses a compact, matte-frosted full-pill container for primary views (Calculator, Inventory,
 * Equipment) paired with a matching detached circular More button for contextual actions.
 */
@Composable
fun FloatingPaperBottomBar(
    activeView: AppView,
    settingsOpen: Boolean,
    editActive: Boolean,
    onSelectView: (AppView) -> Unit,
    onClickEdit: () -> Unit,
    isEditing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val barHeight = 60.dp
    val capsuleStyle = rememberPaperCapsuleStyle(pal)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(min = 260.dp, max = 368.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = capsuleStyle.baseColor,
                border = capsuleStyle.border,
                modifier = Modifier
                    .weight(1f)
                    .height(barHeight)
                    .shadow(
                        elevation = 10.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = capsuleStyle.shadowAmbient,
                        spotColor = capsuleStyle.shadowSpot
                    )
            ) {
                val itemGap = 2.dp
                val tabs = AppView.entries
                val selectedIndex = tabs.indexOf(activeView).coerceAtLeast(0)
                val indicatorAlpha by animateFloatAsState(
                    targetValue = if (settingsOpen) 0f else 1f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "bottom_pill_alpha"
                )
                val indicatorColor = if (pal.isDark) Color.White.copy(alpha = 0.14f) else pal.text.copy(alpha = 0.10f)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(5.dp)
                ) {
                    val tabWidth = ((maxWidth - itemGap * (tabs.size - 1)) / tabs.size).coerceAtLeast(0.dp)
                    val indicatorOffsetX by animateDpAsState(
                        targetValue = (tabWidth + itemGap) * selectedIndex,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                        label = "bottom_pill_slide_x"
                    )

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffsetX.roundToPx(), 0) }
                            .width(tabWidth)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = indicatorAlpha }
                            .clip(CircleShape)
                            .background(indicatorColor)
                            .testTag("nav_bottom_active_pill")
                    )

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(itemGap)
                    ) {
                        tabs.forEach { tab ->
                            val isActive = !settingsOpen && tab == activeView
                            val icon = when (tab) {
                                AppView.CALCULATOR -> Icons.Rounded.Calculate
                                AppView.INVENTORY -> Icons.Rounded.Inventory2
                                AppView.EQUIPMENT -> Icons.Rounded.FitnessCenter
                            }
                            BottomBarNavItem(
                                label = tab.label,
                                icon = icon,
                                isActive = isActive,
                                testTag = "nav_tab_${tab.name.lowercase()}",
                                onClick = { onSelectView(tab) },
                                showActiveBackground = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }

            MoreActionCircleButton(
                isActive = !settingsOpen && editActive,
                isEditing = !settingsOpen && isEditing,
                size = barHeight,
                capsuleStyle = capsuleStyle,
                testTag = "nav_tab_edit",
                onClick = onClickEdit
            )
        }
    }
}

private data class PaperCapsuleStyle(
    val baseColor: Color,
    val border: BorderStroke,
    val shadowAmbient: Color,
    val shadowSpot: Color
)

@Composable
private fun rememberPaperCapsuleStyle(pal: com.example.ui.theme.ClipboardPalette): PaperCapsuleStyle {
    return remember(pal) {
        PaperCapsuleStyle(
            baseColor = if (pal.isDark) {
                Color(0xFF1A1C20).copy(alpha = 0.86f)
            } else {
                pal.surface.copy(alpha = 0.88f)
            },
            border = BorderStroke(
                width = 0.75.dp,
                color = if (pal.isDark) Color.White.copy(alpha = 0.11f) else pal.borderStrong.copy(alpha = 0.65f)
            ),
            shadowAmbient = Color.Black.copy(alpha = if (pal.isDark) 0.48f else 0.28f),
            shadowSpot = Color.Black.copy(alpha = if (pal.isDark) 0.56f else 0.34f)
        )
    }
}

@Composable
private fun MoreActionCircleButton(
    isActive: Boolean,
    isEditing: Boolean,
    size: Dp,
    capsuleStyle: PaperCapsuleStyle,
    testTag: String,
    onClick: () -> Unit
) {
    val pal = ClipboardTheme.palette
    val interaction = remember(testTag) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val solidAccent = isActive || isEditing
    val inactiveFg = pal.textMuted.copy(alpha = if (pal.isDark) 0.78f else 0.80f)
    val rippleColor = if (solidAccent) pal.accentFg else if (pal.isDark) Color.White else pal.text

    val containerColor by animateColorAsState(
        targetValue = when {
            solidAccent -> pal.accent
            hovered && pal.isDark -> Color(0xFF23262D).copy(alpha = 0.88f)
            hovered -> pal.surfaceSubtle.copy(alpha = 0.86f)
            else -> capsuleStyle.baseColor
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "more_circle_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = when {
            solidAccent -> pal.accentFg
            hovered || focused -> pal.text.copy(alpha = 0.92f)
            else -> inactiveFg
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "more_circle_fg"
    )

    Box(modifier = Modifier.size(size)) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            border = when {
                focused -> BorderStroke(1.5.dp, pal.highlight)
                solidAccent -> BorderStroke(1.5.dp, pal.accentFg.copy(alpha = 0.28f))
                else -> capsuleStyle.border
            },
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = if (solidAccent) 14.dp else 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = capsuleStyle.shadowAmbient,
                    spotColor = capsuleStyle.shadowSpot
                )
                .clip(CircleShape)
                .testTag(testTag)
                .semantics {
                    contentDescription = if (isEditing) "More actions, editing active" else "More actions"
                    selected = solidAccent
                }
                .focusable(interactionSource = interaction)
                .hoverable(interactionSource = interaction)
                .clickable(
                    role = Role.Button,
                    interactionSource = interaction,
                    indication = androidx.compose.material3.ripple(color = rippleColor),
                    onClick = onClick
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreHoriz,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "More",
                    fontFamily = DmSansFamily,
                    fontWeight = if (solidAccent) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    color = fgColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        if (isEditing) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(pal.surface)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(pal.highlight)
            )
        }
    }
}

@Composable
private fun BottomBarNavItem(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    testTag: String,
    onClick: () -> Unit,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
    showActiveBackground: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val interaction = remember(testTag) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val activeFg = pal.text
    val inactiveFg = pal.textMuted.copy(alpha = if (pal.isDark) 0.78f else 0.80f)

    val contentColor by animateColorAsState(
        targetValue = when {
            isActive -> activeFg
            hovered || focused -> activeFg.copy(alpha = 0.92f)
            else -> inactiveFg
        },
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "bottom_tab_fg_$testTag"
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .hoverable(interactionSource = interaction)
            .focusable(interactionSource = interaction)
            .testTag(testTag)
            .semantics { selected = isActive }
            .clickable(
                role = Role.Tab,
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontFamily = DmSansFamily,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class EditMenuAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val isDanger: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Contextual floating parchment popover triggered by the Edit tab, exposing Add / Edit / Delete
 * options tailored to the active sheet without cluttering the clipboard with a floating FAB.
 */
@Composable
fun BoxScope.EditActionsOverlay(
    visible: Boolean,
    title: String,
    actions: List<EditMenuAction>,
    onDismiss: () -> Unit,
    useSideAnchor: Boolean,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(24f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.92f),
        exit = fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
            .align(if (useSideAnchor) Alignment.BottomStart else Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(
                start = if (useSideAnchor) 112.dp else 20.dp,
                end = 20.dp,
                bottom = if (useSideAnchor) 20.dp else FloatingBottomBarClearance + 2.dp
            )
            .zIndex(25f)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = pal.surface,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, pal.borderStrong),
            modifier = Modifier.widthIn(min = 216.dp, max = 280.dp)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.6.sp,
                    color = pal.textMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )

                PaperDivider()

                actions.forEach { action ->
                    val itemColor = when {
                        action.active -> pal.accentFg
                        !action.enabled -> pal.textSubtle
                        action.isDanger -> pal.danger
                        else -> pal.text
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            action.active -> pal.accent
                            action.isDanger && action.enabled -> pal.dangerSoft.copy(alpha = 0.55f)
                            else -> Color.Transparent
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("edit_action_${action.id}")
                            .clickable(
                                enabled = action.enabled,
                                indication = androidx.compose.material3.ripple(),
                                interactionSource = remember(action.id) { MutableInteractionSource() }
                            ) {
                                onDismiss()
                                action.onClick()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = itemColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = action.label,
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Smoked dark frosted-glass surface sitting behind the clipboard in both themes.
 * Uses cached ambient light washes, a subtle diagonal specular frost sheen, and
 * fine matte micro-grain so the area around and above the board feels rich and
 * tactile instead of flat black.
 */
@Composable
fun FrostedGlassBackdrop(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val baseBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF181B22),
                        0.32f to Color(0xFF101217),
                        0.72f to Color(0xFF0B0D11),
                        1.0f to Color(0xFF13151B)
                    )
                )
                val coolGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF8FA4C2).copy(alpha = 0.22f),
                        Color(0xFF4F5E75).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.03f),
                    radius = (maxOf(w, h) * 0.58f).coerceAtLeast(1f)
                )
                val warmGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD0A373).copy(alpha = 0.16f),
                        Color(0xFF8F653B).copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.84f, h * 0.06f),
                    radius = (maxOf(w, h) * 0.48f).coerceAtLeast(1f)
                )
                val lowerGlow = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF7B8FA8).copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.98f),
                    radius = (maxOf(w, h) * 0.50f).coerceAtLeast(1f)
                )
                val frostSheen = Brush.linearGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.08f),
                        0.28f to Color.White.copy(alpha = 0.025f),
                        0.55f to Color.Transparent,
                        0.82f to Color.White.copy(alpha = 0.03f),
                        1.0f to Color.White.copy(alpha = 0.06f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h * 0.85f)
                )
                val frostVeil = Color(0xFFFFFFFF).copy(alpha = 0.035f)
                val topRim = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (h * 0.06f).coerceAtLeast(1f)
                )

                // Deterministic fine etched-glass micro-grain (cached per size)
                val grainCount = ((w * h) / 3800f).toInt().coerceIn(220, 650)
                val grainPoints = FloatArray(grainCount * 3)
                var seed = 0x51A7F31BL
                fun nextFloat(): Float {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    return ((seed ushr 40).toInt() and 0xFFFF) / 65535f
                }
                for (i in 0 until grainCount) {
                    grainPoints[i * 3] = nextFloat() * w
                    grainPoints[i * 3 + 1] = nextFloat() * h
                    grainPoints[i * 3 + 2] = if (i % 3 == 0) 1.3f else 0.9f
                }
                val grainColorLight = Color.White.copy(alpha = 0.045f)
                val grainColorDark = Color.Black.copy(alpha = 0.09f)

                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawRect(brush = coolGlow)
                    drawRect(brush = warmGlow)
                    drawRect(brush = lowerGlow)
                    drawRect(color = frostVeil)
                    drawRect(brush = frostSheen)
                    drawRect(brush = topRim)
                    for (i in 0 until grainCount) {
                        val px = grainPoints[i * 3]
                        val py = grainPoints[i * 3 + 1]
                        val r = grainPoints[i * 3 + 2]
                        drawCircle(
                            color = if (i % 2 == 0) grainColorLight else grainColorDark,
                            radius = r,
                            center = Offset(px, py)
                        )
                    }
                }
            }
    )
}

/**
 * Warm wooden clipboard backing container that holds the continuous paper sheet.
 */
@Composable
fun ClipboardBoardContainer(
    modifier: Modifier = Modifier,
    topPadding: Dp = 26.dp,
    bottomPadding: Dp = 16.dp,
    horizontalPadding: Dp = 20.dp,
    verticalSpacing: Dp = 0.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(22.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = ClipboardTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (pal.isDark) 10.dp else 6.dp, shape = shape, clip = false)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(pal.boardA, pal.boardB)
                )
            )
            .border(1.dp, pal.boardEdge, shape)
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
                bottom = bottomPadding
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

/**
 * Continuous cream/espresso legal-pad sheet resting on the wooden board.
 * Holds recessed sections and horizontal page dividers with generous breathing room.
 */
@Composable
fun ContinuousClipboardSheet(
    modifier: Modifier = Modifier,
    topPadding: Dp = SheetTopClipClearance,
    bottomPadding: Dp = LocalSheetBottomClearance.current,
    horizontalPadding: Dp = 18.dp,
    sectionSpacing: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = ClipboardTheme.palette
    val minSheetHeight = LocalMinSheetHeight.current
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (minSheetHeight > 0.dp) Modifier.heightIn(min = minSheetHeight) else Modifier)
            .shadow(
                elevation = if (pal.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = Color(0x401C120A),
                spotColor = Color(0x4D1C120A)
            )
            .clip(shape)
            .background(pal.surface)
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = topPadding,
                bottom = bottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing),
        content = content
    )
}

/**
 * Individual paper sheet surface (for dialogs/modals).
 */
@Composable
fun ClipboardPaper(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = ClipboardTheme.palette
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (pal.isDark) 10.dp else 6.dp,
                shape = shape,
                ambientColor = Color(0x401C120A),
                spotColor = Color(0x4D1C120A)
            )
            .clip(shape)
            .background(pal.surface)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Floating vertical capsule navigation rail used on wide tablets and landscape phones.
 * Mirrors the portrait FloatingPaperBottomBar 1:1 with a stacked matte-frosted full-pill
 * container paired with a matching detached circular More button underneath.
 */
@Composable
fun ClipboardSideRail(
    activeView: AppView,
    settingsOpen: Boolean,
    editActive: Boolean,
    onSelectView: (AppView) -> Unit,
    onClickEdit: () -> Unit,
    isEditing: Boolean = false,
    isCompactHeight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val capsuleStyle = rememberPaperCapsuleStyle(pal)
    val railWidth = if (isCompactHeight) 80.dp else 84.dp
    val itemHeight = if (isCompactHeight) 72.dp else 84.dp

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Surface(
            shape = CircleShape,
            color = capsuleStyle.baseColor,
            border = capsuleStyle.border,
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = capsuleStyle.shadowAmbient,
                    spotColor = capsuleStyle.shadowSpot
                )
        ) {
            val itemGap = 2.dp
            val tabs = AppView.entries
            val selectedIndex = tabs.indexOf(activeView).coerceAtLeast(0)
            val indicatorOffsetY by animateDpAsState(
                targetValue = (itemHeight + itemGap) * selectedIndex,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "rail_pill_slide_y"
            )
            val indicatorAlpha by animateFloatAsState(
                targetValue = if (settingsOpen) 0f else 1f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "rail_pill_alpha"
            )
            val indicatorColor = if (pal.isDark) Color.White.copy(alpha = 0.14f) else pal.text.copy(alpha = 0.10f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(0, indicatorOffsetY.roundToPx()) }
                        .fillMaxWidth()
                        .height(itemHeight)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .testTag("nav_rail_active_pill")
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(itemGap)
                ) {
                    tabs.forEach { tab ->
                        val isActive = !settingsOpen && tab == activeView
                        val icon = when (tab) {
                            AppView.CALCULATOR -> Icons.Rounded.Calculate
                            AppView.INVENTORY -> Icons.Rounded.Inventory2
                            AppView.EQUIPMENT -> Icons.Rounded.FitnessCenter
                        }
                        BottomBarNavItem(
                            label = tab.label,
                            icon = icon,
                            isActive = isActive,
                            testTag = "nav_rail_${tab.name.lowercase()}",
                            onClick = { onSelectView(tab) },
                            shape = CircleShape,
                            showActiveBackground = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(itemHeight)
                        )
                    }
                }
            }
        }

        MoreActionCircleButton(
            isActive = !settingsOpen && editActive,
            isEditing = !settingsOpen && isEditing,
            size = railWidth,
            capsuleStyle = capsuleStyle,
            testTag = "nav_rail_edit",
            onClick = onClickEdit
        )
    }
}

/**
 * Dual-page Book Posture clipboard splitting clean left and right sheets around the physical hinge.
 */
@Composable
fun BookFoldClipboardBoard(
    hingeWidth: Dp,
    leftContent: @Composable ColumnScope.() -> Unit,
    rightContent: @Composable ColumnScope.() -> Unit,
    sectionSpacing: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 92.dp, start = 4.dp, end = 4.dp)
        ) {
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(
                    topPadding = 22.dp,
                    sectionSpacing = sectionSpacing,
                    content = leftContent
                )
            }
        }

        Spacer(modifier = Modifier.width(hingeWidth.coerceAtLeast(16.dp)))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 92.dp, start = 4.dp, end = 4.dp)
        ) {
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(
                    topPadding = 22.dp,
                    sectionSpacing = sectionSpacing,
                    content = rightContent
                )
            }
        }
    }
}

data class FabAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val enabled: Boolean = true,
    val active: Boolean = false,
    val onClick: () -> Unit
)

/**
 * Shared expandable bottom-right Floating Action Button (speed dial).
 */
@Composable
fun BoxScope.ActionFab(
    actions: List<FabAction>,
    ariaLabel: String,
    bottomExtraPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    var open by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (open) 45f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "fab_rotation"
    )
    val mainInteraction = remember { MutableInteractionSource() }
    val mainHovered by mainInteraction.collectIsHoveredAsState()
    val mainFocused by mainInteraction.collectIsFocusedAsState()

    // Scrim overlay
    AnimatedVisibility(
        visible = open,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(20f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { open = false }
                )
        )
    }

    Column(
        modifier = modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 18.dp, bottom = 18.dp + bottomExtraPadding)
            .zIndex(21f),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedVisibility(
            visible = open,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f)
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                actions.forEach { action ->
                    val itemInteraction = remember(action.id) { MutableInteractionSource() }
                    val itemHovered by itemInteraction.collectIsHoveredAsState()
                    val itemFocused by itemInteraction.collectIsFocusedAsState()
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = when {
                            action.active -> pal.accent
                            itemHovered -> pal.surfaceSubtle
                            else -> pal.surface
                        },
                        shadowElevation = 6.dp,
                        border = BorderStroke(
                            if (itemFocused) 2.dp else 1.dp,
                            if (itemFocused) pal.highlight else if (action.active) pal.accent else pal.borderStrong
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("fab_action_${action.id}")
                            .focusable(enabled = action.enabled, interactionSource = itemInteraction)
                            .hoverable(interactionSource = itemInteraction, enabled = action.enabled)
                            .clickable(
                                enabled = action.enabled,
                                interactionSource = itemInteraction,
                                indication = androidx.compose.material3.ripple()
                            ) {
                                open = false
                                action.onClick()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = action.label,
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (action.active) {
                                    pal.accentFg
                                } else if (action.enabled) {
                                    pal.text
                                } else {
                                    pal.textSubtle
                                }
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (action.active) pal.accentFg.copy(alpha = 0.16f)
                                        else pal.surfaceSubtle
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = action.icon,
                                    contentDescription = null,
                                    tint = if (action.active) {
                                        pal.accentFg
                                    } else if (action.enabled) {
                                        pal.text
                                    } else {
                                        pal.textSubtle
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = if (mainHovered) pal.accent.copy(alpha = 0.9f) else pal.accent,
            shadowElevation = if (mainHovered) 10.dp else 8.dp,
            border = if (mainFocused) BorderStroke(2.dp, pal.highlight) else null,
            modifier = Modifier
                .size(56.dp)
                .testTag("main_action_fab")
                .semantics {
                    contentDescription = if (open) "Close quick actions" else ariaLabel
                }
                .focusable(interactionSource = mainInteraction)
                .hoverable(interactionSource = mainInteraction)
                .clickable(
                    interactionSource = mainInteraction,
                    indication = androidx.compose.material3.ripple()
                ) { open = !open }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = pal.accentFg,
                    modifier = Modifier
                        .size(26.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}

/**
 * Cylindrical loop of paper flipped UP and OVER the top edge of the clipboard,
 * concealing the metal clasp underneath.
 *
 * Visually distinguishes 1 curled page (`stackDepth = 0f`) from 2 curled pages (`stackDepth = 1f`)
 * within the same footprint by shifting curvature lighting, sheen width/position, under-belly
 * occlusion, edge thickness cues, and cast shadow depth/spread to convey a larger-radius arch.
 */
@Composable
fun CurledPaperRollStack(
    rollAmountProvider: () -> Float,
    collapseProvider: () -> Float,
    @Suppress("UNUSED_PARAMETER") clipWidthDp: Dp,
    sheetHorizontalInset: Dp = 10.dp,
    topInset: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette

    Canvas(modifier = modifier.fillMaxWidth()) {
        val rawRoll = rollAmountProvider().coerceIn(0f, 2f)
        if (rawRoll <= 0.50f) return@Canvas

        val c = collapseProvider().coerceIn(0f, 1f)
        val w = size.width
        val inset = sheetHorizontalInset.toPx()
        val left = inset
        val right = (w - inset).coerceAtLeast(left + 1f)
        val sheetW = right - left

        // Reveal behind the turning sheet during the second half of Flip 1 (0.54 -> 0.94)
        val firstRaw = ((rawRoll - 0.54f) / 0.40f).coerceIn(0f, 1f)
        val firstLayer = 1f - (1f - firstRaw) * (1f - firstRaw)
        if (firstLayer <= 0.005f) return@Canvas

        // Swell from tighter 1-page loop to larger-radius 2-page arch during Flip 2 (1.54 -> 1.94)
        val stackRaw = ((rawRoll - 1.54f) / 0.40f).coerceIn(0f, 1f)
        val stackDepth = 1f - (1f - stackRaw) * (1f - stackRaw)

        val foldBottomRestY = (topInset + 37.dp).toPx()
        val foldBottomCollapsedY = (topInset + 22.dp).toPx()
        val foldBottomY = foldBottomRestY + (foldBottomCollapsedY - foldBottomRestY) * c
        val foldTopY = 0f

        val activeBottomY = foldBottomY
        val activeTopY = foldBottomY - (foldBottomY - foldTopY) * firstLayer
        val rollH = (activeBottomY - activeTopY).coerceAtLeast(1f)

        // Larger 2-page arch stands higher off the board -> broader, deeper shadow cast below
        val castShadowAlpha = (if (pal.isDark) 0.44f else 0.24f) + (if (pal.isDark) 0.34f else 0.28f) * stackDepth
        val castShadowHeightDp = 10f + 14f * stackDepth
        val castH = castShadowHeightDp.dp.toPx() * (1f - 0.32f * c) * firstLayer
        if (castH > 0.5f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to pal.paperCurlShadow.copy(alpha = castShadowAlpha * firstLayer),
                        0.16f to pal.paperCurlShadow.copy(alpha = castShadowAlpha * (0.58f + 0.14f * stackDepth) * firstLayer),
                        0.52f to pal.paperCurlShadow.copy(alpha = castShadowAlpha * (0.18f + 0.12f * stackDepth) * firstLayer),
                        1.00f to Color.Transparent
                    ),
                    startY = activeBottomY - 0.5.dp.toPx(),
                    endY = activeBottomY + castH
                ),
                topLeft = Offset(left, activeBottomY - 0.5.dp.toPx()),
                size = Size(sheetW, castH + 0.5.dp.toPx())
            )
        }

        // Shift highlight crown & belly shadow to distinguish tight 1-sheet vs larger-radius 2-sheet curve
        val sheenPeakColor = lerp(
            pal.paperCurlHi,
            Color.White,
            if (pal.isDark) (0.10f + 0.06f * stackDepth) else (0.38f + 0.18f * stackDepth)
        )
        val topRimColor = lerp(pal.paperCurlMid, pal.paperCurlBack, 0.52f * stackDepth)
        val upperShoulderColor = lerp(pal.paperCurlHi, pal.paperCurlMid, 0.28f * stackDepth)
        val lowerBellyColor = lerp(pal.paperCurlHi, pal.paperCurlMid, 0.22f * stackDepth)
        val wrapMidColor = lerp(pal.paperCurlMid, pal.paperCurlBack, 0.35f + 0.45f * stackDepth)
        val deepUnderShade = lerp(
            pal.paperCurlBack,
            Color.Black,
            (if (pal.isDark) 0.20f else 0.08f) + (if (pal.isDark) 0.24f else 0.18f) * stackDepth
        )
        val bottomLipShade = lerp(
            pal.paperCurlBack,
            Color.Black,
            (if (pal.isDark) 0.28f else 0.13f) + (if (pal.isDark) 0.26f else 0.21f) * stackDepth
        )

        val upperStop = 0.11f + 0.06f * stackDepth
        val crownStop = 0.26f + 0.14f * stackDepth
        val bellyStop = 0.48f + 0.12f * stackDepth
        val wrapStop = 0.76f - 0.05f * stackDepth
        val tuckStop = 0.91f - 0.04f * stackDepth

        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to topRimColor,
                    upperStop to upperShoulderColor,
                    crownStop to sheenPeakColor,
                    bellyStop to lowerBellyColor,
                    wrapStop to wrapMidColor,
                    tuckStop to deepUnderShade,
                    1.00f to bottomLipShade
                ),
                startY = activeTopY,
                endY = activeBottomY
            ),
            topLeft = Offset(left, activeTopY),
            size = Size(sheetW, rollH)
        )

        // Stronger cylindrical flank wrap on the 2-page arch reinforces radial 3D volume
        val flankAlpha = (0.07f + 0.12f * stackDepth) * firstLayer
        drawRect(
            brush = Brush.horizontalGradient(
                colorStops = arrayOf(
                    0.00f to pal.paperCurlShadow.copy(alpha = flankAlpha),
                    0.08f to Color.Transparent,
                    0.92f to Color.Transparent,
                    1.00f to pal.paperCurlShadow.copy(alpha = flankAlpha)
                ),
                startX = left,
                endX = right
            ),
            topLeft = Offset(left, activeTopY),
            size = Size(sheetW, rollH)
        )

        val sideAlpha = ((if (pal.isDark) 0.42f else 0.55f) + 0.18f * stackDepth) * firstLayer
        val sideStroke = (0.75f + 0.65f * stackDepth).dp.toPx()
        drawLine(
            color = pal.paperCurlEdge.copy(alpha = sideAlpha),
            start = Offset(left, activeTopY),
            end = Offset(left, activeBottomY),
            strokeWidth = sideStroke
        )
        drawLine(
            color = pal.paperCurlEdge.copy(alpha = sideAlpha),
            start = Offset(right, activeTopY),
            end = Offset(right, activeBottomY),
            strokeWidth = sideStroke
        )
        drawLine(
            color = pal.paperCurlShadow.copy(
                alpha = ((if (pal.isDark) 0.48f else 0.28f) + 0.18f * stackDepth) * firstLayer
            ),
            start = Offset(left, activeBottomY),
            end = Offset(right, activeBottomY),
            strokeWidth = (0.9f + 0.45f * stackDepth).dp.toPx()
        )
    }
}
