package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.example.data.AppState
import com.example.data.AppView
import com.example.data.CalculatorMode
import com.example.data.EPS
import com.example.data.InventoryLedgerRow
import com.example.data.rulesForPreset
import com.example.data.LoadedPlateEntry
import com.example.data.MultiStationSolveResult
import com.example.data.PlatePlacement
import com.example.data.PlateType
import com.example.data.SplitStrategy
import com.example.data.StationConfig
import com.example.data.StationResult
import com.example.data.WeightUnit
import com.example.data.convertWeight
import com.example.data.findFirstAvailableAssignment
import com.example.data.fmtDisplay
import com.example.data.fmtWeight
import com.example.data.getFreePresetIdsForMode
import com.example.data.getTotalEquipmentCount
import com.example.data.toLb
import com.example.data.PlateItem
import com.example.data.fromLb
import com.example.data.roundToDecimals
import com.example.multiplayer.MultiplayerUiState
import com.example.multiplayer.PeerInfo
import com.example.multiplayer.SessionRole
import com.example.multiplayer.StationAccessLevel
import com.example.ui.adaptive.AdaptiveLayoutState
import com.example.ui.components.AccentButton
import com.example.ui.components.BookFoldClipboardBoard
import com.example.ui.components.ClipboardBoardContainer
import com.example.ui.components.ClipboardPaper
import com.example.ui.components.ContinuousClipboardSheet
import com.example.ui.components.EquipmentSchematic
import com.example.ui.components.NumericField
import com.example.ui.components.OutlinedPaperButton
import com.example.ui.components.PaperCheckbox
import com.example.ui.components.PaperToggleChip
import com.example.ui.components.PaperDivider
import com.example.ui.components.RecessedSection
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SheetColumnDivider
import com.example.ui.components.SheetTopClipClearance
import com.example.ui.components.SwatchSquare
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.MarkerFamily
import com.example.ui.theme.ClipboardTheme
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculatorScreen(
    state: AppState,
    solved: MultiStationSolveResult,
    adaptiveState: AdaptiveLayoutState,
    selectedStationId: String?,
    editMode: Boolean = false,
    onToggleEditMode: () -> Unit = {},
    onSelectStation: (String) -> Unit,
    onUpdateStation: (String, (StationConfig) -> StationConfig) -> Unit,
    onChangeStationMode: (String, CalculatorMode) -> Unit,
    onStepStation: (String, Int) -> Unit,
    onUpdateIncrement: (CalculatorMode, Double, WeightUnit) -> Unit,
    onAddStation: (CalculatorMode?) -> Unit,
    onRemoveStation: (String) -> Unit,
    onMoveStation: (String, Int) -> Unit,
    onMoveStationTo: (String, Int) -> Unit = { _, _ -> },
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeSplitStrategy: (SplitStrategy) -> Unit,
    onNavigateView: (AppView) -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {},
    onClaimStation: (String) -> Unit = {}
) {
    val canAddMore = findFirstAvailableAssignment(state) != null && !multiplayer.isGuestSide
    val canModifyGymStructure = !multiplayer.isGuestSide
    val effectiveEditMode = editMode && canModifyGymStructure
    val sheetTopPadding = SheetTopClipClearance

    if (state.stations.isEmpty()) {
        ContinuousClipboardSheet(topPadding = sheetTopPadding) {
            ClipboardSheetWordmark()
            EmptyStationsContent(
                canAddMore = canAddMore,
                isGuestMode = multiplayer.isGuestSide,
                multiplayer = multiplayer,
                onOpenSession = onOpenSession,
                onOpenSettings = onOpenSettings,
                onAddStation = onAddStation,
                onNavigateView = onNavigateView
            )
        }
        return
    }

    val isMulti = state.stations.size > 1
    val canDragReorder = isMulti && canModifyGymStructure
    val pal = ClipboardTheme.palette
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestStations by rememberUpdatedState(state.stations)
    val latestMoveStationTo by rememberUpdatedState(onMoveStationTo)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var anchorRootY by remember { mutableFloatStateOf(0f) }
    var pendingAnchorAdjust by remember { mutableStateOf(false) }
    val itemTops = remember { mutableStateMapOf<String, Float>() }
    val itemHeights = remember { mutableStateMapOf<String, Float>() }
    val itemRootYs = remember { mutableStateMapOf<String, Float>() }
    val fallbackGapPx = with(density) { 12.dp.toPx() }
    val isReorderMode = draggingId != null

    val startDrag: (String) -> Unit = { id ->
        if (canDragReorder && latestStations.size > 1) {
            anchorRootY = itemRootYs[id] ?: 0f
            pendingAnchorAdjust = true
            draggingId = id
            dragOffsetY = 0f
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    val onDragDelta: (String, Float) -> Unit = { id, dy ->
        if (draggingId == id) {
            dragOffsetY += dy
            val stationsNow = latestStations
            val curIdx = stationsNow.indexOfFirst { it.id == id }
            if (curIdx >= 0) {
                val curTop = itemTops[id]
                if (dragOffsetY > 0f && curIdx < stationsNow.lastIndex) {
                    val nextId = stationsNow[curIdx + 1].id
                    val nextH = itemHeights[nextId] ?: 0f
                    val nextTop = itemTops[nextId]
                    val stepDist = if (curTop != null && nextTop != null && nextTop > curTop) {
                        nextTop - curTop
                    } else {
                        nextH + fallbackGapPx
                    }
                    if (nextH > 0f && dragOffsetY > nextH * 0.48f) {
                        latestMoveStationTo(id, curIdx + 1)
                        dragOffsetY -= stepDist
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                } else if (dragOffsetY < 0f && curIdx > 0) {
                    val prevId = stationsNow[curIdx - 1].id
                    val prevH = itemHeights[prevId] ?: 0f
                    val prevTop = itemTops[prevId]
                    val stepDist = if (curTop != null && prevTop != null && curTop > prevTop) {
                        curTop - prevTop
                    } else {
                        prevH + fallbackGapPx
                    }
                    if (prevH > 0f && dragOffsetY < -prevH * 0.48f) {
                        latestMoveStationTo(id, curIdx - 1)
                        dragOffsetY += stepDist
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
        }
    }
    val endDrag: () -> Unit = {
        draggingId = null
        dragOffsetY = 0f
        pendingAnchorAdjust = false
    }

    ContinuousClipboardSheet(
        topPadding = sheetTopPadding,
        sectionSpacing = if (isReorderMode) 10.dp else 22.dp
    ) {
        if (!isReorderMode) {
            ClipboardSheetWordmark()
        }
        if (effectiveEditMode && !isReorderMode) {
            EditingStationsBanner()
        } else if (isReorderMode) {
            Text(
                text = "Drag to reorder stations",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = pal.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        val orderedStations = if (multiplayer.isGuestSide && !isReorderMode) {
            state.stations.sortedBy { st ->
                when (multiplayer.accessForStation(st.id)) {
                    StationAccessLevel.OWNED_BY_ME -> 0
                    StationAccessLevel.OPEN_TO_CLAIM -> 1
                    else -> 2
                }
            }
        } else {
            state.stations
        }

        // Full-width station recessed panels; shrink to compact reorder strips while dragging
        orderedStations.forEachIndexed { idx, station ->
            val result = solved.resultMap[station.id] ?: return@forEachIndexed
            if (idx > 0 && !isReorderMode) {
                PaperDivider()
            }
            key(station.id) {
                val isDragging = draggingId == station.id
                val dragScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.03f else 1f,
                    animationSpec = tween(durationMillis = 120),
                    label = "station_drag_scale"
                )
                val dragElevationPx = with(density) { 14.dp.toPx() }
                val compactSummary = if (isReorderMode) {
                    "${station.mode.shortLabel} · ${fmtDisplay(result.achievedLb, state.unit)} ${state.unit.wire}"
                } else {
                    null
                }

                val access = multiplayer.accessForStation(station.id)
                val owner = multiplayer.stationOwners[station.id]
                val isStationReadOnly = multiplayer.isSessionActive && access != StationAccessLevel.OWNED_BY_ME
                val isMineHighlight = multiplayer.isSessionActive && access == StationAccessLevel.OWNED_BY_ME

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            val newTop = coords.positionInParent().y
                            val newRootY = coords.positionInRoot().y
                            itemTops[station.id] = newTop
                            itemHeights[station.id] = coords.size.height.toFloat()
                            itemRootYs[station.id] = newRootY
                            if (isDragging && pendingAnchorAdjust) {
                                dragOffsetY += (anchorRootY - newRootY)
                                pendingAnchorAdjust = false
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    RecessedSection(
                        padding = when {
                            isReorderMode -> 12.dp
                            isDragging || isMineHighlight -> 14.dp
                            else -> 0.dp
                        },
                        spacing = if (isReorderMode) 0.dp else 26.dp,
                        modifier = Modifier
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffsetY else 0f
                                scaleX = dragScale
                                scaleY = dragScale
                                shadowElevation = if (isDragging) dragElevationPx else 0f
                                shape = RoundedCornerShape(8.dp)
                            }
                            .then(
                                if (isDragging) Modifier.background(pal.surface, RoundedCornerShape(8.dp))
                                else Modifier
                            )
                            .then(
                                when {
                                    isDragging -> Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(8.dp))
                                    isMineHighlight -> Modifier.border(1.5.dp, pal.highlight, RoundedCornerShape(8.dp))
                                    isReorderMode -> Modifier.border(1.dp, pal.borderStrong, RoundedCornerShape(8.dp))
                                    else -> Modifier
                                }
                            )
                    ) {
                        StationHeaderBar(
                            station = station,
                            index = idx,
                            total = state.stations.size,
                            isMulti = isMulti,
                            canAddMore = canAddMore,
                            editMode = effectiveEditMode && !isReorderMode,
                            isDragging = isDragging,
                            compactSummary = compactSummary,
                            multiplayer = multiplayer,
                            access = access,
                            owner = owner,
                            readOnly = isStationReadOnly,
                            onClaimStation = { onClaimStation(station.id) },
                            onOpenSession = if (idx == 0) onOpenSession else null,
                            onDragStart = if (canDragReorder) ({ startDrag(station.id) }) else null,
                            onDragDelta = if (canDragReorder) ({ dy -> onDragDelta(station.id, dy) }) else null,
                            onDragEnd = if (canDragReorder) endDrag else null,
                            onUpdateLabel = { next -> onUpdateStation(station.id) { it.copy(label = next) } },
                            onMoveStation = { dir -> onMoveStation(station.id, dir) },
                            onAddStation = { onAddStation(station.mode) },
                            onRemoveStation = { onRemoveStation(station.id) },
                            onOpenSettings = if (idx == 0) onOpenSettings else null
                        )

                        if (!isReorderMode) {
                            if (adaptiveState.isMultiColumnCapable) {
                                val dividerColor = if (pal.isDark) pal.borderStrong.copy(alpha = 0.85f) else pal.borderStrong.copy(alpha = 0.55f)
                                val dividerThickness = if (pal.isDark) 1.2.dp else 1.dp
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("station_two_col_row_${station.id}")
                                        .drawBehind {
                                            drawLine(
                                                color = dividerColor,
                                                start = Offset(size.width / 2f, 0f),
                                                end = Offset(size.width / 2f, size.height),
                                                strokeWidth = dividerThickness.toPx()
                                            )
                                        },
                                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        StationControlsBody(
                                            station = station,
                                            result = result,
                                            state = state,
                                            autoExpandPlateOptions = true,
                                            readOnly = isStationReadOnly,
                                            canEditIncrement = canModifyGymStructure,
                                            onUpdateStation = { transform -> onUpdateStation(station.id, transform) },
                                            onChangeMode = { mode -> onChangeStationMode(station.id, mode) },
                                            onStep = { dir -> onStepStation(station.id, dir) },
                                            onUpdateIncrement = onUpdateIncrement
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        StationBreakdownSection(
                                            availablePlates = state.plates,
                                            station = station,
                                            result = result,
                                            unit = state.unit,
                                            compactSchematic = false,
                                            readOnly = isStationReadOnly,
                                            onUpdateStation = { transform -> onUpdateStation(station.id, transform) }
                                        )
                                    }
                                }
                            } else {
                                StationControlsBody(
                                    station = station,
                                    result = result,
                                    state = state,
                                    autoExpandPlateOptions = false,
                                    readOnly = isStationReadOnly,
                                    canEditIncrement = canModifyGymStructure,
                                    onUpdateStation = { transform -> onUpdateStation(station.id, transform) },
                                    onChangeMode = { mode -> onChangeStationMode(station.id, mode) },
                                    onStep = { dir -> onStepStation(station.id, dir) },
                                    onUpdateIncrement = onUpdateIncrement
                                )
                                PaperDivider()
                                StationBreakdownSection(
                                availablePlates = state.plates,
                                    station = station,
                                    result = result,
                                    unit = state.unit,
                                    compactSchematic = isMulti,
                                    readOnly = isStationReadOnly,
                                    onUpdateStation = { transform -> onUpdateStation(station.id, transform) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isMulti && !isReorderMode) {
            PaperDivider()
            RecessedSection(padding = 0.dp, spacing = 14.dp) {
                SharedInventoryLedgerSection(
                    ledger = solved.ledger,
                    stations = state.stations,
                    unit = state.unit,
                    splitStrategy = state.splitStrategy,
                    usedAlternativeSplit = solved.usedAlternativeSplit,
                    allExact = solved.allExact,
                    isReadOnly = multiplayer.isGuestSide,
                    multiplayer = multiplayer,
                    onChangeStrategy = onChangeSplitStrategy
                )
            }
        }
    }
}

/**
 * Dual-page Book Posture Calculator:
 * Left clipboard page = Load sheet summary + station switcher + target/setup controls inside recessed well.
 * Right clipboard page = Loaded weight breakdown + canvas schematic + shared plate ledger inside recessed wells.
 */
@Composable
fun CalculatorBookLayout(
    state: AppState,
    solved: MultiStationSolveResult,
    hingeWidth: Dp,
    selectedStationId: String?,
    editMode: Boolean = false,
    onToggleEditMode: () -> Unit = {},
    onSelectStation: (String) -> Unit,
    onUpdateStation: (String, (StationConfig) -> StationConfig) -> Unit,
    onChangeStationMode: (String, CalculatorMode) -> Unit,
    onStepStation: (String, Int) -> Unit,
    onUpdateIncrement: (CalculatorMode, Double, WeightUnit) -> Unit,
    onAddStation: (CalculatorMode?) -> Unit,
    onRemoveStation: (String) -> Unit,
    onMoveStation: (String, Int) -> Unit,
    onMoveStationTo: (String, Int) -> Unit = { _, _ -> },
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeSplitStrategy: (SplitStrategy) -> Unit,
    onNavigateView: (AppView) -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {},
    onClaimStation: (String) -> Unit = {}
) {
    val canAddMore = findFirstAvailableAssignment(state) != null && !multiplayer.isGuestSide
    val canModifyGymStructure = !multiplayer.isGuestSide
    val effectiveEditMode = editMode && canModifyGymStructure
    val activeStation = state.stations.firstOrNull { it.id == selectedStationId } ?: state.stations.firstOrNull()
    val activeResult = activeStation?.let { solved.resultMap[it.id] }
    val isMulti = state.stations.size > 1
    val pal = ClipboardTheme.palette

    if (activeStation == null || activeResult == null) {
        BookFoldClipboardBoard(
            hingeWidth = hingeWidth,
            leftContent = {
                ClipboardSheetWordmark()
                EmptyStationsContent(
                    canAddMore = canAddMore,
                    isGuestMode = multiplayer.isGuestSide,
                    multiplayer = multiplayer,
                    onOpenSession = onOpenSession,
                    onOpenSettings = onOpenSettings,
                    onAddStation = onAddStation,
                    onNavigateView = onNavigateView
                )
            },
            rightContent = {
                EmptyStationsContent(
                    canAddMore = canAddMore,
                    isGuestMode = multiplayer.isGuestSide,
                    multiplayer = multiplayer,
                    onOpenSession = onOpenSession,
                    onOpenSettings = onOpenSettings,
                    onAddStation = onAddStation,
                    onNavigateView = onNavigateView
                )
            }
        )
        return
    }

    val access = multiplayer.accessForStation(activeStation.id)
    val owner = multiplayer.stationOwners[activeStation.id]
    val isStationReadOnly = multiplayer.isSessionActive && access != StationAccessLevel.OWNED_BY_ME
    val isMineHighlight = multiplayer.isSessionActive && access == StationAccessLevel.OWNED_BY_ME

    BookFoldClipboardBoard(
        hingeWidth = hingeWidth,
        sectionSpacing = 34.dp,
        leftContent = {
            ClipboardSheetWordmark()
            if (effectiveEditMode) {
                EditingStationsBanner()
            }
            if (isMulti) {
                StationSelectorStrip(
                    stations = state.stations,
                    selectedId = activeStation.id,
                    onSelect = onSelectStation,
                    multiplayer = multiplayer,
                    allowReorder = canModifyGymStructure,
                    onMoveStationTo = onMoveStationTo
                )
            }
            RecessedSection(
                padding = if (isMineHighlight) 14.dp else 0.dp,
                spacing = 24.dp,
                modifier = if (isMineHighlight) {
                    Modifier.border(1.5.dp, pal.highlight, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                }
            ) {
                StationHeaderBar(
                    station = activeStation,
                    index = state.stations.indexOf(activeStation),
                    total = state.stations.size,
                    isMulti = isMulti,
                    canAddMore = canAddMore,
                    editMode = effectiveEditMode,
                    multiplayer = multiplayer,
                    access = access,
                    owner = owner,
                    readOnly = isStationReadOnly,
                    onClaimStation = { onClaimStation(activeStation.id) },
                    onOpenSession = onOpenSession,
                    onUpdateLabel = { next -> onUpdateStation(activeStation.id) { it.copy(label = next) } },
                    onMoveStation = { dir -> onMoveStation(activeStation.id, dir) },
                    onAddStation = { onAddStation(activeStation.mode) },
                    onRemoveStation = { onRemoveStation(activeStation.id) },
                    onOpenSettings = onOpenSettings
                )
                StationControlsBody(
                    station = activeStation,
                    result = activeResult,
                    state = state,
                    autoExpandPlateOptions = true,
                    readOnly = isStationReadOnly,
                    canEditIncrement = canModifyGymStructure,
                    onUpdateStation = { transform -> onUpdateStation(activeStation.id, transform) },
                    onChangeMode = { mode -> onChangeStationMode(activeStation.id, mode) },
                    onStep = { dir -> onStepStation(activeStation.id, dir) },
                    onUpdateIncrement = onUpdateIncrement
                )
            }
        },
        rightContent = {
            RecessedSection(padding = 0.dp, spacing = 14.dp) {
                StationBreakdownSection(
                    availablePlates = state.plates,
                    station = activeStation,
                    result = activeResult,
                    unit = state.unit,
                    compactSchematic = false,
                    readOnly = isStationReadOnly,
                    onUpdateStation = { transform -> onUpdateStation(activeStation.id, transform) }
                )
            }
            if (isMulti) {
                RecessedSection(padding = 0.dp, spacing = 14.dp) {
                    SharedInventoryLedgerSection(
                        ledger = solved.ledger,
                        stations = state.stations,
                        unit = state.unit,
                        splitStrategy = state.splitStrategy,
                        usedAlternativeSplit = solved.usedAlternativeSplit,
                        allExact = solved.allExact,
                        isReadOnly = multiplayer.isGuestSide,
                        multiplayer = multiplayer,
                        onChangeStrategy = onChangeSplitStrategy
                    )
                }
            }
        }
    )
}

/**
 * Tabletop Posture Calculator:
 * Top raised display above the horizontal hinge shows live equipment schematic + loaded weights.
 * Bottom deck below the hinge holds comfortable lap/tabletop controls, steppers, and receipt.
 */
@Composable
fun CalculatorTabletopLayout(
    state: AppState,
    solved: MultiStationSolveResult,
    topPaneMaxHeight: Dp,
    hingeHeight: Dp,
    selectedStationId: String?,
    editMode: Boolean = false,
    onToggleEditMode: () -> Unit = {},
    onSelectStation: (String) -> Unit,
    onUpdateStation: (String, (StationConfig) -> StationConfig) -> Unit,
    onChangeStationMode: (String, CalculatorMode) -> Unit,
    onStepStation: (String, Int) -> Unit,
    onUpdateIncrement: (CalculatorMode, Double, WeightUnit) -> Unit,
    onAddStation: (CalculatorMode?) -> Unit,
    onRemoveStation: (String) -> Unit,
    onMoveStation: (String, Int) -> Unit,
    onMoveStationTo: (String, Int) -> Unit = { _, _ -> },
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeSplitStrategy: (SplitStrategy) -> Unit,
    onNavigateView: (AppView) -> Unit,
    onOpenSettings: () -> Unit = {},
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {},
    onClaimStation: (String) -> Unit = {}
) {
    val pal = ClipboardTheme.palette
    val canAddMore = findFirstAvailableAssignment(state) != null && !multiplayer.isGuestSide
    val canModifyGymStructure = !multiplayer.isGuestSide
    val effectiveEditMode = editMode && canModifyGymStructure
    val activeStation = state.stations.firstOrNull { it.id == selectedStationId } ?: state.stations.firstOrNull()
    val activeResult = activeStation?.let { solved.resultMap[it.id] }
    val isMulti = state.stations.size > 1

    if (activeStation == null || activeResult == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.height(topPaneMaxHeight))
            Spacer(modifier = Modifier.height(hingeHeight.coerceAtLeast(12.dp)))
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = 18.dp) {
                    EmptyStationsContent(
                        canAddMore = canAddMore,
                        isGuestMode = multiplayer.isGuestSide,
                        multiplayer = multiplayer,
                        onOpenSession = onOpenSession,
                        onOpenSettings = onOpenSettings,
                        onAddStation = onAddStation,
                        onNavigateView = onNavigateView
                    )
                }
            }
        }
        return
    }

    val access = multiplayer.accessForStation(activeStation.id)
    val owner = multiplayer.stationOwners[activeStation.id]
    val isStationReadOnly = multiplayer.isSessionActive && access != StationAccessLevel.OWNED_BY_ME
    val isMineHighlight = multiplayer.isSessionActive && access == StationAccessLevel.OWNED_BY_ME

    Column(modifier = Modifier.fillMaxSize()) {
        // Upper monitor stage (never overlaps horizontal fold crease)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(topPaneMaxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 8.dp, bottomPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = SheetTopClipClearance, bottomPadding = 16.dp, sectionSpacing = 20.dp) {
                    ClipboardSheetWordmark()
                    if (isMulti) {
                        StationSelectorStrip(
                            stations = state.stations,
                            selectedId = activeStation.id,
                            onSelect = onSelectStation,
                            multiplayer = multiplayer,
                            allowReorder = canModifyGymStructure,
                            onMoveStationTo = onMoveStationTo
                        )
                    }
                    RecessedSection(
                        padding = if (isMineHighlight) 12.dp else 0.dp,
                        spacing = 12.dp,
                        modifier = if (isMineHighlight) {
                            Modifier.border(1.5.dp, pal.highlight, RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeStation.label,
                                    fontFamily = DmSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp,
                                    color = pal.text
                                )
                                Text(
                                    text = "${activeStation.mode.label} · ${activeResult.baseLabel}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${fmtDisplay(activeResult.achievedLb, state.unit)} ${state.unit.wire}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.text
                                )
                                MatchStatusBadge(
                                    result = activeResult,
                                    unit = state.unit
                                )
                            }
                        }

                        EquipmentSchematic(
                            result = activeResult,
                            unit = state.unit,
                            compact = false,
                            onSelectPin = if (isStationReadOnly) {
                                null
                            } else {
                                { newPin ->
                                    onUpdateStation(activeStation.id) { st ->
                                        applyStackPinSelection(st, activeResult, state.unit, newPin)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(hingeHeight.coerceAtLeast(12.dp)))

        // Lower control deck
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = 18.dp, sectionSpacing = 36.dp) {
                    if (effectiveEditMode) {
                        EditingStationsBanner()
                    }
                    RecessedSection(
                        padding = if (isMineHighlight) 14.dp else 0.dp,
                        spacing = 24.dp,
                        modifier = if (isMineHighlight) {
                            Modifier.border(1.5.dp, pal.highlight, RoundedCornerShape(8.dp))
                        } else {
                            Modifier
                        }
                    ) {
                        StationHeaderBar(
                            station = activeStation,
                            index = state.stations.indexOf(activeStation),
                            total = state.stations.size,
                            isMulti = isMulti,
                            canAddMore = canAddMore,
                            editMode = effectiveEditMode,
                            multiplayer = multiplayer,
                            access = access,
                            owner = owner,
                            readOnly = isStationReadOnly,
                            onClaimStation = { onClaimStation(activeStation.id) },
                            onOpenSession = onOpenSession,
                            onUpdateLabel = { next -> onUpdateStation(activeStation.id) { it.copy(label = next) } },
                            onMoveStation = { dir -> onMoveStation(activeStation.id, dir) },
                            onAddStation = { onAddStation(activeStation.mode) },
                            onRemoveStation = { onRemoveStation(activeStation.id) },
                            onOpenSettings = onOpenSettings
                        )
                        StationControlsBody(
                            station = activeStation,
                            result = activeResult,
                            state = state,
                            autoExpandPlateOptions = false,
                            readOnly = isStationReadOnly,
                            canEditIncrement = canModifyGymStructure,
                            onUpdateStation = { transform -> onUpdateStation(activeStation.id, transform) },
                            onChangeMode = { mode -> onChangeStationMode(activeStation.id, mode) },
                            onStep = { dir -> onStepStation(activeStation.id, dir) },
                            onUpdateIncrement = onUpdateIncrement
                        )
                        PaperDivider()
                        StationBreakdownSection(
                    availablePlates = state.plates,
                            station = activeStation,
                            result = activeResult,
                            unit = state.unit,
                            compactSchematic = true,
                            readOnly = isStationReadOnly,
                            onUpdateStation = { transform -> onUpdateStation(activeStation.id, transform) }
                        )
                    }
                    if (isMulti) {
                        RecessedSection(padding = 0.dp, spacing = 14.dp) {
                            SharedInventoryLedgerSection(
                                ledger = solved.ledger,
                                stations = state.stations,
                                unit = state.unit,
                                splitStrategy = state.splitStrategy,
                                usedAlternativeSplit = solved.usedAlternativeSplit,
                                allExact = solved.allExact,
                                isReadOnly = multiplayer.isGuestSide,
                                multiplayer = multiplayer,
                                onChangeStrategy = onChangeSplitStrategy
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.navigationBarsPadding().height(88.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyStationsContent(
    canAddMore: Boolean,
    isGuestMode: Boolean = false,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onAddStation: (CalculatorMode?) -> Unit,
    onNavigateView: (AppView) -> Unit
) {
    val pal = ClipboardTheme.palette
    RecessedSection(padding = 8.dp, spacing = 14.dp) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = when {
                    isGuestMode -> "Waiting for Host station"
                    canAddMore -> "No active station"
                    else -> "Ready for your setup"
                },
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                color = pal.text,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    isGuestMode -> "The Host hasn't opened any stations yet. You can check session status or switch stations anytime."
                    canAddMore -> "Open a station to calculate plate combinations for your equipment."
                    else -> "Add your bars, dumbbell handles, or weight stacks in Equipment and your plates in Inventory to start calculating."
                },
                fontFamily = DmSansFamily,
                fontSize = 15.sp,
                color = pal.textMuted,
                textAlign = TextAlign.Center
            )
            if (isGuestMode) {
                OutlinedPaperButton(
                    text = "View local session",
                    onClick = onOpenSession
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canAddMore) {
                        AccentButton(
                            text = "Open station",
                            onClick = { onAddStation(null) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = pal.accentFg, modifier = Modifier.size(18.dp))
                            }
                        )
                    } else {
                        AccentButton(
                            text = "Add equipment",
                            onClick = { onNavigateView(AppView.EQUIPMENT) },
                            leadingIcon = {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = pal.accentFg, modifier = Modifier.size(18.dp))
                            }
                        )
                        OutlinedPaperButton(
                            text = "Add plates",
                            onClick = { onNavigateView(AppView.INVENTORY) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditingStationsBanner() {
    val pal = ClipboardTheme.palette
    Text(
        text = "Editing stations",
        fontFamily = DmSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        color = pal.text,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StationSelectorStrip(
    stations: List<StationConfig>,
    selectedId: String,
    onSelect: (String) -> Unit,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    allowReorder: Boolean = true,
    onMoveStationTo: (String, Int) -> Unit = { _, _ -> }
) {
    val pal = ClipboardTheme.palette
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestStations by rememberUpdatedState(stations)
    val latestMoveStationTo by rememberUpdatedState(onMoveStationTo)
    val latestAllowReorder by rememberUpdatedState(allowReorder)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val chipLefts = remember { mutableStateMapOf<String, Float>() }
    val chipWidths = remember { mutableStateMapOf<String, Float>() }
    val fallbackGapPx = with(density) { 8.dp.toPx() }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        stations.forEachIndexed { idx, st ->
            key(st.id) {
                val active = st.id == selectedId
                val isDragging = draggingId == st.id
                val access = multiplayer.accessForStation(st.id)
                val owner = multiplayer.stationOwners[st.id]
                val isMine = multiplayer.isSessionActive && access == StationAccessLevel.OWNED_BY_ME
                val interaction = remember(st.id) { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                val focused by interaction.collectIsFocusedAsState()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = when {
                        active -> pal.accent
                        isMine -> pal.highlightSoft
                        hovered -> pal.surfaceSubtle
                        else -> pal.surface
                    },
                    border = BorderStroke(
                        if (focused || isDragging || isMine) 1.5.dp else 1.dp,
                        when {
                            isDragging -> pal.highlight
                            focused -> pal.highlight
                            active -> pal.accent
                            isMine -> pal.highlight
                            else -> pal.borderStrong
                        }
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .zIndex(if (isDragging) 10f else 0f)
                        .onGloballyPositioned { coords ->
                            chipLefts[st.id] = coords.positionInParent().x
                            chipWidths[st.id] = coords.size.width.toFloat()
                        }
                        .graphicsLayer {
                            translationX = if (isDragging) dragOffsetX else 0f
                            scaleX = if (isDragging) 1.04f else 1f
                            scaleY = if (isDragging) 1.04f else 1f
                            shadowElevation = if (isDragging) with(density) { 8.dp.toPx() } else 0f
                        }
                        .focusable(interactionSource = interaction)
                        .hoverable(interactionSource = interaction)
                        .pointerInput(st.id, allowReorder) {
                            if (!latestAllowReorder) return@pointerInput
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    if (latestAllowReorder && latestStations.size > 1) {
                                        draggingId = st.id
                                        dragOffsetX = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                },
                                onDragEnd = {
                                    draggingId = null
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    draggingId = null
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    if (draggingId == st.id) {
                                        change.consume()
                                        dragOffsetX += dragAmount.x
                                        val listNow = latestStations
                                        val curIdx = listNow.indexOfFirst { it.id == st.id }
                                        if (curIdx >= 0) {
                                            val curLeft = chipLefts[st.id]
                                            if (dragOffsetX > 0f && curIdx < listNow.lastIndex) {
                                                val nextId = listNow[curIdx + 1].id
                                                val nextW = chipWidths[nextId] ?: 0f
                                                val nextLeft = chipLefts[nextId]
                                                val stepDist = if (curLeft != null && nextLeft != null && nextLeft > curLeft) {
                                                    nextLeft - curLeft
                                                } else {
                                                    nextW + fallbackGapPx
                                                }
                                                if (nextW > 0f && dragOffsetX > nextW * 0.5f) {
                                                    latestMoveStationTo(st.id, curIdx + 1)
                                                    dragOffsetX -= stepDist
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            } else if (dragOffsetX < 0f && curIdx > 0) {
                                                val prevId = listNow[curIdx - 1].id
                                                val prevW = chipWidths[prevId] ?: 0f
                                                val prevLeft = chipLefts[prevId]
                                                val stepDist = if (curLeft != null && prevLeft != null && curLeft > prevLeft) {
                                                    curLeft - prevLeft
                                                } else {
                                                    prevW + fallbackGapPx
                                                }
                                                if (prevW > 0f && dragOffsetX < -prevW * 0.5f) {
                                                    latestMoveStationTo(st.id, curIdx - 1)
                                                    dragOffsetX += stepDist
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                        .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple()) {
                            onSelect(st.id)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = (idx + 1).toString().padStart(2, '0'),
                            style = TextStyle(
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum, lnum"
                            ),
                            color = if (active) pal.accentFg.copy(alpha = 0.8f) else pal.textMuted
                        )
                        Text(
                            text = st.label,
                            fontFamily = DmSansFamily,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 14.sp,
                            color = if (active) pal.accentFg else pal.text,
                            maxLines = 1
                        )
                        if (multiplayer.isSessionActive) {
                            when (access) {
                                StationAccessLevel.OWNED_BY_ME -> {
                                    Text(
                                        text = "YOU",
                                        fontFamily = DmSansFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = if (active) pal.accentFg else pal.highlight
                                    )
                                }
                                StationAccessLevel.OCCUPIED_READ_ONLY -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Occupied by ${owner?.displayName ?: "teammate"}",
                                        tint = if (active) pal.accentFg.copy(alpha = 0.8f) else pal.textMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardSheetWordmark(modifier: Modifier = Modifier) {
    val pal = ClipboardTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .graphicsLayer { rotationZ = -0.6f }
            .testTag("calculator_brand_wordmark"),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "CLIPboard",
            fontFamily = MarkerFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            color = pal.text
        )
        Text(
            text = "Calculate Loads, Inventory Plates",
            fontFamily = MarkerFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 20.sp,
            color = pal.textMuted
        )
    }
}

@Composable
private fun StationHeaderBar(
    station: StationConfig,
    index: Int,
    total: Int,
    isMulti: Boolean,
    canAddMore: Boolean,
    editMode: Boolean,
    isDragging: Boolean = false,
    compactSummary: String? = null,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    access: StationAccessLevel = StationAccessLevel.FULL_LOCAL,
    owner: PeerInfo? = null,
    readOnly: Boolean = false,
    onClaimStation: () -> Unit = {},
    onOpenSession: (() -> Unit)? = null,
    onDragStart: (() -> Unit)? = null,
    onDragDelta: ((Float) -> Unit)? = null,
    onDragEnd: (() -> Unit)? = null,
    onUpdateLabel: (String) -> Unit,
    onMoveStation: (Int) -> Unit,
    onAddStation: () -> Unit,
    onRemoveStation: () -> Unit,
    onOpenSettings: (() -> Unit)? = null
) {
    val pal = ClipboardTheme.palette
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val hasDragHandle = isMulti && onDragStart != null && onDragDelta != null && onDragEnd != null
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (hasDragHandle) {
                        Modifier.pointerInput(station.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { latestOnDragStart?.invoke() },
                                onDragEnd = { latestOnDragEnd?.invoke() },
                                onDragCancel = { latestOnDragEnd?.invoke() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    latestOnDragDelta?.invoke(dragAmount.y)
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (hasDragHandle) {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(48.dp)
                        .testTag("station_drag_handle_$index")
                        .pointerInput(station.id) {
                            detectDragGestures(
                                onDragStart = { latestOnDragStart?.invoke() },
                                onDragEnd = { latestOnDragEnd?.invoke() },
                                onDragCancel = { latestOnDragEnd?.invoke() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    latestOnDragDelta?.invoke(dragAmount.y)
                                }
                            )
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag to reorder station",
                        tint = if (isDragging) pal.accent else pal.textMuted.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.CenterStart)
                    .padding(start = if (hasDragHandle) 26.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            Text(
                text = (index + 1).toString().padStart(2, '0'),
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.textMuted
            )
            BasicTextField(
                value = station.label,
                onValueChange = onUpdateLabel,
                enabled = compactSummary == null && !readOnly,
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compactSummary != null) 18.sp else 22.sp,
                    color = pal.text
                ),
                cursorBrush = SolidColor(pal.accent),
                modifier = Modifier.weight(1f)
            )
            if (compactSummary != null) {
                Text(
                    text = compactSummary,
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.textMuted,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (editMode) {
                if (isMulti) {
                    IconButton(
                        onClick = { onMoveStation(-1) },
                        enabled = index > 0
                    ) {
                        Icon(
                            Icons.Rounded.ArrowUpward,
                            contentDescription = "Move station up",
                            tint = if (index > 0) pal.textMuted else pal.textSubtle.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = { onMoveStation(1) },
                        enabled = index < total - 1
                    ) {
                        Icon(
                            Icons.Rounded.ArrowDownward,
                            contentDescription = "Move station down",
                            tint = if (index < total - 1) pal.textMuted else pal.textSubtle.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                if (total > 1) {
                    IconButton(
                        onClick = onRemoveStation,
                        modifier = Modifier.testTag("remove_station_button_$index")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove station",
                            tint = pal.danger,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
        }

        if (multiplayer.isSessionActive && compactSummary == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (access) {
                    StationAccessLevel.OWNED_BY_ME -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pal.highlightSoft,
                            border = BorderStroke(1.dp, pal.highlight.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "YOU · ${multiplayer.displayName}",
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = pal.highlight,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    StationAccessLevel.OPEN_TO_CLAIM -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pal.okSoft,
                            border = BorderStroke(1.dp, pal.ok.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onClaimStation)
                                .testTag("claim_station_${station.id}")
                        ) {
                            Text(
                                text = "Open slot · Tap to claim",
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = pal.ok,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    StationAccessLevel.OCCUPIED_READ_ONLY -> {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = pal.surfaceSubtle,
                            border = BorderStroke(1.dp, pal.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = pal.textMuted,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Controlled by ${owner?.displayName ?: "teammate"} · Read-only",
                                    fontFamily = DmSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.5.sp,
                                    color = pal.textMuted
                                )
                            }
                        }
                    }
                    StationAccessLevel.FULL_LOCAL -> Unit
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
internal val ModeTabIndicatorFractionKey = SemanticsPropertyKey<Float>("ModeTabIndicatorFraction")

@Composable
private fun StationControlsBody(
    station: StationConfig,
    result: StationResult,
    state: AppState,
    autoExpandPlateOptions: Boolean = false,
    readOnly: Boolean = false,
    canEditIncrement: Boolean = true,
    onUpdateStation: ((StationConfig) -> StationConfig) -> Unit,
    onChangeMode: (CalculatorMode) -> Unit,
    onStep: (Int) -> Unit,
    onUpdateIncrement: (CalculatorMode, Double, WeightUnit) -> Unit
) {
    val pal = ClipboardTheme.palette
    val unit = state.unit
    val incPref = state.rulesForPreset(station.mode, station.presetId)
    val stepInDisplay = fmtWeight(roundToDecimals(convertWeight(incPref.increment, incPref.incrementUnit, unit), 2))
    val limitSummary = remember(station, unit) { getLimitSummary(station, unit) }
    var showIncrementDialog by remember { mutableStateOf(false) }
    var targetFieldFocused by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        // Open borderless underline mode tabs directly on the paper (fixed height so two-column IntrinsicSize.Min never stretches them)
        val modeOptions = listOf(CalculatorMode.DUMBBELL, CalculatorMode.BARBELL, CalculatorMode.STACK)
        val selectedModeIndex = modeOptions.indexOf(station.mode).coerceAtLeast(0)
        val indicatorFraction by animateFloatAsState(
            targetValue = selectedModeIndex.toFloat(),
            animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            label = "mode_tab_indicator_${station.id}"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("mode_tab_sliding_indicator_${station.id}")
                .semantics { this[ModeTabIndicatorFractionKey] = indicatorFraction }
                .drawBehind {
                    // Baseline divider
                    drawLine(
                        color = pal.border,
                        start = Offset(0f, size.height - 0.5f),
                        end = Offset(size.width, size.height - 0.5f),
                        strokeWidth = 1.dp.toPx()
                    )
                    // Sliding active underline indicator
                    val tabWidth = size.width / modeOptions.size
                    val left = tabWidth * indicatorFraction
                    val h = 2.5.dp.toPx()
                    drawRoundRect(
                        color = pal.accent,
                        topLeft = Offset(left, size.height - h),
                        size = Size(tabWidth, h),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                modeOptions.forEach { modeOption ->
                    val isActive = modeOption == station.mode
                    val isEnabled = !readOnly && (modeOption == station.mode ||
                        getFreePresetIdsForMode(state, modeOption, station.id).isNotEmpty())
                    val interaction = remember(modeOption) { MutableInteractionSource() }
                    val hovered by interaction.collectIsHoveredAsState()
                    val focused by interaction.collectIsFocusedAsState()

                    val targetTextColor = when {
                        isActive -> pal.text
                        isEnabled -> pal.textMuted
                        else -> pal.textSubtle.copy(alpha = 0.45f)
                    }
                    val textColor by animateColorAsState(
                        targetValue = targetTextColor,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                        label = "mode_tab_text_color_${modeOption.name}"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(
                                if (focused) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(4.dp))
                                else Modifier
                            )
                            .background(if (hovered && isEnabled && !isActive) pal.surfaceSubtle.copy(alpha = 0.35f) else Color.Transparent)
                            .focusable(enabled = isEnabled, interactionSource = interaction)
                            .hoverable(interactionSource = interaction, enabled = isEnabled)
                            .clickable(
                                enabled = isEnabled,
                                interactionSource = interaction,
                                indication = null
                            ) {
                                onChangeMode(modeOption)
                            }
                            .semantics { selected = isActive }
                            .testTag("mode_tab_${station.id}_${modeOption.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = modeOption.shortLabel,
                            fontFamily = DmSansFamily,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Compact 1-tap equipment preset switcher (e.g., switching between Bar 1 and Bar 2)
        StationPresetDropdown(
            station = station,
            state = state,
            enabled = !readOnly,
            onUpdateStation = onUpdateStation
        )

        // Single merged target weight input + stepper control
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (station.mode == CalculatorMode.DUMBBELL) {
                        "TARGET PER DUMBBELL"
                    } else {
                        "TARGET TOTAL WEIGHT"
                    },
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = pal.highlight
                )
                if (station.mode == CalculatorMode.DUMBBELL) {
                    Text(
                        text = "PAIR: ${fmtDisplay(result.achievedLb * 2.0, unit)} ${unit.wire}",
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = pal.textMuted
                    )
                }
            }

            val stepperShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(stepperShape)
                    .background(pal.surfaceSubtle.copy(alpha = 0.40f))
                    .border(
                        width = if (targetFieldFocused) 1.5.dp else 1.dp,
                        color = if (targetFieldFocused) pal.accent else pal.borderStrong,
                        shape = stepperShape
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val downInteraction = remember(station.id) { MutableInteractionSource() }
                val downHovered by downInteraction.collectIsHoveredAsState()
                val downFocused by downInteraction.collectIsFocusedAsState()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(54.dp)
                        .fillMaxHeight()
                        .heightIn(min = 54.dp)
                        .background(if (downHovered && !readOnly) pal.surfaceSubtle else Color.Transparent)
                        .then(
                            if (downFocused && !readOnly) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp))
                            else Modifier
                        )
                        .testTag("step_down_${station.id}")
                        .focusable(enabled = !readOnly, interactionSource = downInteraction)
                        .hoverable(interactionSource = downInteraction, enabled = !readOnly)
                        .clickable(enabled = !readOnly, interactionSource = downInteraction, indication = androidx.compose.material3.ripple()) {
                            onStep(-1)
                        }
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = "Decrease by $stepInDisplay ${unit.wire}",
                        tint = if (readOnly) pal.textSubtle.copy(alpha = 0.5f) else pal.text,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 10.dp)
                        .background(pal.border)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                ) {
                    NumericField(
                        value = station.target,
                        onValueChange = { next -> onUpdateStation { it.copy(target = next, manualPlateCounts = emptyMap(), manualPinIndex = null) } },
                        min = 0.0,
                        textAlign = TextAlign.Center,
                        suffix = unit.wire,
                        showChrome = false,
                        enabled = !readOnly,
                        onFocusedChange = { targetFieldFocused = it },
                        textStyle = TextStyle(
                            fontFamily = MarkerFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 30.sp,
                            lineHeight = 42.sp
                        ),
                        textModifier = Modifier.graphicsLayer {
                            rotationZ = -0.6f
                            clip = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("target_input_${station.id}")
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .padding(vertical = 10.dp)
                        .background(pal.border)
                )

                val upInteraction = remember(station.id) { MutableInteractionSource() }
                val upHovered by upInteraction.collectIsHoveredAsState()
                val upFocused by upInteraction.collectIsFocusedAsState()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(54.dp)
                        .fillMaxHeight()
                        .heightIn(min = 54.dp)
                        .background(if (upHovered && !readOnly) pal.surfaceSubtle else Color.Transparent)
                        .then(
                            if (upFocused && !readOnly) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                            else Modifier
                        )
                        .testTag("step_up_${station.id}")
                        .focusable(enabled = !readOnly, interactionSource = upInteraction)
                        .hoverable(interactionSource = upInteraction, enabled = !readOnly)
                        .clickable(enabled = !readOnly, interactionSource = upInteraction, indication = androidx.compose.material3.ripple()) {
                            onStep(1)
                        }
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = "Increase by $stepInDisplay ${unit.wire}",
                        tint = if (readOnly) pal.textSubtle.copy(alpha = 0.5f) else pal.text,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MatchStatusBadge(
                            result = result,
                            unit = unit
                        )
                    }
                    Spacer(Modifier.width(10.dp))

                    // Subtle borderless tonal pill for step increment
                    val canEditStep = !readOnly && canEditIncrement
                    val stepInteraction = remember { MutableInteractionSource() }
                    val stepHovered by stepInteraction.collectIsHoveredAsState()
                    val stepFocused by stepInteraction.collectIsFocusedAsState()
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (stepHovered && canEditStep) pal.border.copy(alpha = 0.72f) else pal.surfaceSubtle)
                            .then(
                                if (stepFocused && canEditStep) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(999.dp))
                                else Modifier
                            )
                            .focusable(enabled = canEditStep, interactionSource = stepInteraction)
                            .hoverable(interactionSource = stepInteraction, enabled = canEditStep)
                            .clickable(enabled = canEditStep, interactionSource = stepInteraction, indication = androidx.compose.material3.ripple()) {
                                showIncrementDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("step_selector_${station.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "±$stepInDisplay ${unit.wire}",
                            style = TextStyle(
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                fontFeatureSettings = "tnum, lnum"
                            ),
                            color = if (canEditStep) pal.text else pal.textMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (canEditStep) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Edit step increment",
                                tint = pal.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Hide nearby suggestions cleanly whenever the target is an exact match
                AnimatedVisibility(
                    visible = !result.exact && (result.nearbyLowerLb != null || result.nearbyHigherLb != null)
                ) {
                    val focusManager = LocalFocusManager.current
                    val keyboardController = LocalSoftwareKeyboardController.current
                    NearbyWeightSuggestions(
                        result = result,
                        unit = unit,
                        stationId = station.id,
                        enabled = !readOnly,
                        onSelectWeight = { w ->
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            onUpdateStation { it.copy(target = w, manualPlateCounts = emptyMap(), manualPinIndex = null) }
                        }
                    )
                }
            }
        }

        StationSetupDrawer(
            station = station,
            state = state,
            limitSummary = limitSummary,
            autoExpand = autoExpandPlateOptions,
            readOnly = readOnly,
            onUpdateStation = onUpdateStation
        )
    }

    if (showIncrementDialog && !readOnly && canEditIncrement) {
        IncrementEditorDialog(
            mode = station.mode,
            currentValue = roundToDecimals(convertWeight(incPref.increment, incPref.incrementUnit, unit), 2),
            currentUnit = unit,
            onDismiss = { showIncrementDialog = false },
            onSave = { value ->
                onUpdateIncrement(station.mode, value, unit)
                showIncrementDialog = false
            }
        )
    }
}

@Composable
private fun StationBreakdownSection(
    availablePlates: List<PlateItem> = emptyList(),
    station: StationConfig,
    result: StationResult,
    unit: WeightUnit,
    compactSchematic: Boolean,
    readOnly: Boolean = false,
    onUpdateStation: ((StationConfig) -> StationConfig) -> Unit
) {
    val pal = ClipboardTheme.palette

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        val stackInfo = result.stackInfo
        var showAddPlateDialog by remember(station.id) { mutableStateOf(false) }
        fun adjustPlate(plate: PlateItem, delta: Int) {
            val nextCounts = result.entries.associate { it.plateId to it.countPerUnit }.toMutableMap()
            val nextQty = (nextCounts[plate.id] ?: 0) + delta
            if (nextQty <= 0) nextCounts.remove(plate.id) else nextCounts[plate.id] = nextQty
            val baseLb = stackInfo?.let { it.topLayerLb + it.pinIndex * it.stackPlateLb } ?: result.baseWeightLb
            val plateById = (availablePlates + result.entries.map { it.plate }).associateBy { it.id }
            val addedLb = nextCounts.entries.sumOf { (pid, cnt) ->
                val p = plateById[pid] ?: return@sumOf 0.0
                val mult = when (station.mode) {
                    CalculatorMode.BARBELL, CalculatorMode.DUMBBELL -> 2
                    CalculatorMode.STACK -> if (station.allowStackMicro && (p.type == PlateType.MAGNETIC || p.type == PlateType.CLIPON)) 1 else (stackInfo?.hornCount ?: 0)
                }
                toLb(p.weight, p.unit) * cnt * mult
            }
            val newTargetLb = baseLb + addedLb
            onUpdateStation { st ->
                st.copy(
                    target = roundToDecimals(fromLb(newTargetLb, unit), 2),
                    manualPlateCounts = nextCounts,
                    manualPinIndex = if (st.mode == CalculatorMode.STACK) (stackInfo?.pinIndex ?: 0) else null
                )
            }
        }

        // Receipt line items
        Column {
            if (stackInfo != null) {
                ReceiptRow(
                    label = "Top horn block",
                    value = "${fmtDisplay(stackInfo.topLayerLb, unit)} ${unit.wire}",
                    showDivider = false
                )
                if (stackInfo.pinIndex > 0) {
                    ReceiptRow(
                        label = "Stack pin #${stackInfo.pinIndex} (${stackInfo.pinIndex} × ${fmtDisplay(stackInfo.stackPlateLb, unit)} ${unit.wire})",
                        value = "${fmtDisplay(stackInfo.pinIndex * stackInfo.stackPlateLb, unit)} ${unit.wire}",
                        showDivider = false
                    )
                }
            } else {
                ReceiptRow(
                    label = if (station.mode == CalculatorMode.DUMBBELL) "Handle base (each)" else "Bar base",
                    value = "${fmtDisplay(result.baseWeightLb, unit)} ${unit.wire}",
                    showDivider = false
                )
            }

            if (result.entries.isNotEmpty()) {
                val isSingleHornStack = station.mode == CalculatorMode.STACK && (stackInfo?.hornCount ?: 0) == 1
                val allTop = result.entries.all { it.placement == PlatePlacement.TOP }
                val placementHeader = when {
                    allTop -> "ON TOP BLOCK"
                    isSingleHornStack -> "ON HORN"
                    else -> "PER SIDE"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = placementHeader,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp,
                        color = pal.textMuted
                    )
                }
                result.entries.forEach { entry ->
                    val detailSubtitle = when {
                        entry.placement == PlatePlacement.TOP && !allTop ->
                            if (readOnly) "${entry.plate.type.label} · ${entry.totalCount}× on top"
                            else "${entry.plate.type.label} · on top"
                        readOnly -> "${entry.plate.type.label} · ${entry.countPerUnit}×"
                        else -> entry.plate.type.label
                    }
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SwatchSquare(
                                    type = entry.plate.type,
                                    nativeWeight = entry.plate.weight,
                                    nativeUnit = entry.plate.unit
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${fmtWeight(entry.plate.weight)} ${entry.plate.unit.wire}",
                                        style = TextStyle(
                                            fontFamily = DmSansFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.5.sp,
                                            fontFeatureSettings = "tnum, lnum"
                                        ),
                                        color = pal.text,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = detailSubtitle,
                                        style = TextStyle(
                                            fontFamily = DmSansFamily,
                                            fontSize = 13.sp,
                                            fontFeatureSettings = "tnum, lnum"
                                        ),
                                        color = pal.textMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val shownLb = if (station.mode == CalculatorMode.DUMBBELL) {
                                entry.totalWeightLb / 2.0
                            } else {
                                entry.totalWeightLb
                            }
                            if (!readOnly) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .testTag("plate_dec_${station.id}_${entry.plateId}")
                                            .clickable { adjustPlate(entry.plate, -1) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Remove,
                                            contentDescription = "Remove one ${fmtWeight(entry.plate.weight)} ${entry.plate.unit.wire} plate",
                                            tint = pal.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "${entry.countPerUnit}",
                                        fontFamily = MarkerFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 15.5.sp,
                                        lineHeight = 22.sp,
                                        color = pal.markerInk,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.widthIn(min = 24.dp)
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .testTag("plate_inc_${station.id}_${entry.plateId}")
                                            .clickable { adjustPlate(entry.plate, +1) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add one ${fmtWeight(entry.plate.weight)} ${entry.plate.unit.wire} plate",
                                            tint = pal.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Text(
                                        text = "${fmtDisplay(shownLb, unit)} ${unit.wire}",
                                        style = TextStyle(
                                            fontFamily = DmSansFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 14.sp,
                                            fontFeatureSettings = "tnum, lnum"
                                        ),
                                        color = pal.text,
                                        textAlign = TextAlign.End,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            } else {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "${fmtDisplay(shownLb, unit)} ${unit.wire}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.text,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            if (station.mode == CalculatorMode.DUMBBELL) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Each dumbbell",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = pal.text
                    )
                    Text(
                        text = "${fmtDisplay(result.achievedLb, unit)} ${unit.wire}",
                        style = TextStyle(
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum, lnum"
                        ),
                        color = pal.text
                    )
                }
            }
        }

        if (!readOnly && availablePlates.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { showAddPlateDialog = true },
                    modifier = Modifier.testTag("add_plate_button_${station.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add plate")
                }
            }
        }
        if (showAddPlateDialog) {
            val hornCount = stackInfo?.hornCount ?: 0
            val excludeLb = station.excludeAtOrAbove?.takeIf { it > 0.0 }?.let { toLb(it, station.excludeUnit) }
            val choices = availablePlates
                .filter { p ->
                    if (!p.enabled) return@filter false
                    if (station.enabledTypes[p.type] != true) return@filter false
                    if (station.skipBumpers && p.type == PlateType.BUMPER) return@filter false
                    if (excludeLb != null && toLb(p.weight, p.unit) > excludeLb + EPS) return@filter false
                    when {
                        station.mode != CalculatorMode.STACK -> true
                        hornCount > 0 -> true
                        else -> station.allowStackMicro && (p.type == PlateType.MAGNETIC || p.type == PlateType.CLIPON)
                    }
                }
                .sortedByDescending { toLb(it.weight, it.unit) }
            Dialog(onDismissRequest = { showAddPlateDialog = false }) {
                ClipboardPaper(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Add plate",
                            fontFamily = DmSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = pal.text
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (choices.isEmpty()) {
                                Text(
                                    text = "No plates match your current plate options.",
                                    fontFamily = DmSansFamily,
                                    fontSize = 13.sp,
                                    color = pal.textMuted,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                            choices.forEach { plate ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("add_plate_option_${plate.id}")
                                        .clickable {
                                            adjustPlate(plate, +1)
                                            showAddPlateDialog = false
                                        }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SwatchSquare(
                                        type = plate.type,
                                        nativeWeight = plate.weight,
                                        nativeUnit = plate.unit
                                    )
                                    Column {
                                        Text(
                                            text = "${fmtWeight(plate.weight)} ${plate.unit.wire}",
                                            style = TextStyle(
                                                fontFamily = DmSansFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                fontFeatureSettings = "tnum, lnum"
                                            ),
                                            color = pal.text
                                        )
                                        val subtitle = listOfNotNull(plate.type.label, plate.label?.takeIf { it.isNotBlank() }).joinToString(" · ")
                                        Text(
                                            text = subtitle,
                                            fontFamily = DmSansFamily,
                                            fontSize = 12.sp,
                                            color = pal.textMuted
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedPaperButton(
                                text = "Close",
                                onClick = { showAddPlateDialog = false }
                            )
                        }
                    }
                }
            }
        }
        // Custom Canvas Plate Schematic (tap weight stack directly to move pin)
        EquipmentSchematic(
            result = result,
            unit = unit,
            compact = compactSchematic,
            onSelectPin = if (readOnly) {
                null
            } else {
                { newPin ->
                    onUpdateStation { st ->
                        applyStackPinSelection(st, result, unit, newPin)
                    }
                }
            }
        )
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, showDivider: Boolean) {
    val pal = ClipboardTheme.palette
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.text,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.text
            )
        }
        if (showDivider) PaperDivider()
    }
}

@Composable
private fun MatchStatusBadge(
    result: StationResult,
    unit: WeightUnit
) {
    val pal = ClipboardTheme.palette
    val deltaDisplay = fmtDisplay(abs(result.deltaLb), unit)
    val isOver = result.deltaLb > 0.0

    when {
        result.exact -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = pal.ok,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Exact match",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = pal.ok,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        result.underBase -> {
            Text(
                text = "Below base (${fmtDisplay(result.baseWeightLb, unit)} ${unit.wire})",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.danger,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        else -> {
            Text(
                text = "${if (isOver) "+" else "−"}$deltaDisplay ${unit.wire} from target",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.highlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NearbyWeightSuggestions(
    result: StationResult,
    unit: WeightUnit,
    stationId: String,
    enabled: Boolean = true,
    onSelectWeight: (Double) -> Unit
) {
    val pal = ClipboardTheme.palette

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Nearest",
            fontFamily = DmSansFamily,
            fontSize = 12.sp,
            color = pal.textMuted
        )

        FlowRow(
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            result.nearbyLowerLb?.let { lowLb ->
                val txt = fmtDisplay(lowLb, unit)
                NearbyWeightChip(
                    text = "$txt ${unit.wire}",
                    isHigher = false,
                    testTag = "nearby_lower_$stationId",
                    enabled = enabled,
                    onClick = { txt.toDoubleOrNull()?.let(onSelectWeight) },
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }

            result.nearbyHigherLb?.let { highLb ->
                val txt = fmtDisplay(highLb, unit)
                NearbyWeightChip(
                    text = "$txt ${unit.wire}",
                    isHigher = true,
                    testTag = "nearby_higher_$stationId",
                    enabled = enabled,
                    onClick = { txt.toDoubleOrNull()?.let(onSelectWeight) },
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}

@Composable
private fun NearbyWeightChip(
    text: String,
    isHigher: Boolean,
    testTag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val interaction = remember(testTag) { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(if (hovered && enabled) pal.border.copy(alpha = 0.72f) else pal.surfaceSubtle)
            .then(
                if (focused && enabled) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(999.dp))
                else Modifier
            )
            .focusable(enabled = enabled, interactionSource = interaction)
            .hoverable(interactionSource = interaction, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = if (isHigher) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
            contentDescription = if (isHigher) "Set next higher weight" else "Set next lower weight",
            tint = pal.textMuted,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = TextStyle(
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum, lnum"
            ),
            color = pal.text,
            maxLines = 1,
            softWrap = false
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StationSetupDrawer(
    station: StationConfig,
    state: AppState,
    limitSummary: String?,
    autoExpand: Boolean = false,
    readOnly: Boolean = false,
    onUpdateStation: ((StationConfig) -> StationConfig) -> Unit
) {
    val pal = ClipboardTheme.palette
    // Auto-expand when entering two-column mode; always collapse when entering single-column mode.
    var open by remember(autoExpand) { mutableStateOf(autoExpand) }
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val summary = buildList {
        if (station.includeCollars) add("+ collars")
        if (limitSummary != null) add(limitSummary)
    }.joinToString(" · ").ifEmpty { "Default" }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .background(if (hovered && !open) pal.surfaceSubtle.copy(alpha = 0.30f) else Color.Transparent)
                .then(
                    if (focused) Modifier.border(1.5.dp, pal.accent, RoundedCornerShape(6.dp))
                    else Modifier
                )
                .focusable(interactionSource = interaction)
                .hoverable(interactionSource = interaction)
                .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple()) {
                    open = !open
                }
                .testTag("plate_options_toggle_${station.id}")
                .padding(vertical = 12.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "PLATE OPTIONS",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 0.9.sp,
                    color = pal.highlight
                )
                Text(
                    text = summary,
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.5.sp,
                    color = pal.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (open) "Collapse plate options" else "Expand plate options",
                tint = pal.textMuted,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(visible = open) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 4.dp, bottom = 12.dp)
                    .then(if (readOnly) Modifier.alpha(0.78f) else Modifier)
            ) {
                PresetCollarToggle(
                    station = station,
                    state = state,
                    enabled = !readOnly,
                    onUpdateStation = onUpdateStation
                )

                Text(
                    text = "ALLOWED PLATES",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = pal.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlateType.entries.forEach { t ->
                        val checked = if (t == PlateType.BUMPER) {
                            !station.skipBumpers && station.enabledTypes[t] == true
                        } else {
                            station.enabledTypes[t] == true
                        }
                        PaperToggleChip(
                            checked = checked,
                            label = t.label,
                            enabled = !readOnly,
                            onCheckedChange = { next ->
                                onUpdateStation { s ->
                                    if (t == PlateType.BUMPER) {
                                        s.copy(
                                            skipBumpers = !next,
                                            enabledTypes = s.enabledTypes + (t to next)
                                        )
                                    } else {
                                        s.copy(enabledTypes = s.enabledTypes + (t to next))
                                    }
                                }
                            }
                        )
                    }
                }

                val hasLimit = (station.excludeAtOrAbove ?: 0.0) > 0.0
                val defaultMax = if (station.mode == CalculatorMode.STACK) {
                    if (state.unit == WeightUnit.KG) 5.0 else 10.0
                } else {
                    if (state.unit == WeightUnit.KG) 10.0 else 25.0
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaperCheckbox(
                        checked = hasLimit,
                        label = "Max plate size",
                        enabled = !readOnly,
                        onCheckedChange = { checked ->
                            onUpdateStation { s ->
                                s.copy(
                                    excludeAtOrAbove = if (checked) defaultMax else null,
                                    excludeUnit = state.unit
                                )
                            }
                        }
                    )
                    if (hasLimit) {
                        val displayLimit = station.excludeAtOrAbove?.let {
                            roundToDecimals(convertWeight(it, station.excludeUnit, state.unit), 2)
                        } ?: defaultMax
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Max",
                                fontFamily = DmSansFamily,
                                fontSize = 13.sp,
                                color = pal.textMuted
                            )
                            NumericField(
                                value = displayLimit,
                                onValueChange = { v ->
                                    onUpdateStation { it.copy(excludeAtOrAbove = v, excludeUnit = state.unit) }
                                },
                                min = 0.5,
                                suffix = state.unit.wire,
                                enabled = !readOnly,
                                modifier = Modifier.width(98.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Text(
                            text = "No max",
                            fontFamily = DmSansFamily,
                            fontSize = 13.sp,
                            color = pal.textSubtle
                        )
                    }
                }

                if (station.mode == CalculatorMode.STACK) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        PaperCheckbox(
                            checked = station.allowStackMicro,
                            label = "Top micro-weights (1× mag/clip)",
                            enabled = !readOnly,
                            onCheckedChange = { checked ->
                                onUpdateStation { it.copy(allowStackMicro = checked) }
                            }
                        )
                        PaperCheckbox(
                            checked = station.preferStackPins,
                            label = "Prefer stack pins over horns",
                            enabled = !readOnly,
                            onCheckedChange = { checked ->
                                onUpdateStation { it.copy(preferStackPins = checked) }
                            },
                            modifier = Modifier.testTag("plate_options_prefer_stack_pins_${station.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StationPresetDropdown(
    station: StationConfig,
    state: AppState,
    enabled: Boolean = true,
    onUpdateStation: ((StationConfig) -> StationConfig) -> Unit
) {
    val pal = ClipboardTheme.palette
    var menuOpen by remember { mutableStateOf(false) }

    val (selectedLabel, options) = when (station.mode) {
        CalculatorMode.BARBELL -> {
            val active = state.bars.firstOrNull { it.id == station.presetId } ?: state.bars.firstOrNull()
            val label = active?.let { formatPresetLabel(it.name, it.weight, it.unit, state.unit) } ?: "No bars added"
            val opts = state.bars.map { b ->
                val owner = state.stations.firstOrNull { it.id != station.id && it.mode == CalculatorMode.BARBELL && it.presetId == b.id }
                Triple(b.id, formatPresetLabel(b.name, b.weight, b.unit, state.unit) + (owner?.let { " · in use by ${it.label}" } ?: ""), owner == null)
            }
            label to opts
        }
        CalculatorMode.DUMBBELL -> {
            val active = state.handles.firstOrNull { it.id == station.presetId } ?: state.handles.firstOrNull()
            val label = active?.let { formatPresetLabel(it.name, it.weight, it.unit, state.unit, " each") } ?: "No handles added"
            val opts = state.handles.map { h ->
                val owner = state.stations.firstOrNull { it.id != station.id && it.mode == CalculatorMode.DUMBBELL && it.presetId == h.id }
                Triple(h.id, formatPresetLabel(h.name, h.weight, h.unit, state.unit, " each") + (owner?.let { " · in use by ${it.label}" } ?: ""), owner == null)
            }
            label to opts
        }
        CalculatorMode.STACK -> {
            val active = state.stacks.firstOrNull { it.id == station.presetId } ?: state.stacks.firstOrNull()
            val label = active?.let {
                val topStr = fmtDisplay(toLb(it.topLayerWeight, it.unit), state.unit)
                val stepStr = fmtDisplay(toLb(it.stackPlateWeight, it.unit), state.unit)
                "${it.name} ($topStr + $stepStr ${state.unit.wire}, ${it.hornCount} ${if (it.hornCount == 1) "horn" else "horns"})"
            } ?: "No stacks added"
            val opts = state.stacks.map { s ->
                val owner = state.stations.firstOrNull { it.id != station.id && it.mode == CalculatorMode.STACK && it.presetId == s.id }
                val topStr = fmtDisplay(toLb(s.topLayerWeight, s.unit), state.unit)
                val stepStr = fmtDisplay(toLb(s.stackPlateWeight, s.unit), state.unit)
                val text = "${s.name} ($topStr + $stepStr ${state.unit.wire}, ${s.hornCount} ${if (s.hornCount == 1) "horn" else "horns"})" + (owner?.let { " · in use by ${it.label}" } ?: "")
                Triple(s.id, text, owner == null)
            }
            label to opts
        }
    }

    if (options.size <= 1) return

    val canOpenMenu = enabled && options.isNotEmpty()
    Box {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = pal.surfaceSubtle.copy(alpha = 0.52f),
            border = BorderStroke(1.dp, if (enabled) pal.borderStrong else pal.border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(enabled = canOpenMenu) { menuOpen = true }
                .testTag("preset_selector_${station.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedLabel,
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = if (enabled) pal.text else pal.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (enabled) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose ${station.mode.shortLabel.lowercase()} equipment",
                        tint = pal.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuOpen && enabled,
            onDismissRequest = { menuOpen = false }
        ) {
            options.forEach { (id, text, optEnabled) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = text,
                            fontFamily = DmSansFamily,
                            fontSize = 14.sp,
                            color = if (optEnabled) pal.text else pal.textSubtle
                        )
                    },
                    enabled = optEnabled,
                    onClick = {
                        onUpdateStation { it.copy(presetId = id, manualPlateCounts = emptyMap(), manualPinIndex = null) }
                        menuOpen = false
                    },
                    modifier = Modifier.testTag("preset_option_${station.id}_$id")
                )
            }
        }
    }
}

@Composable
private fun PresetCollarToggle(
    station: StationConfig,
    state: AppState,
    enabled: Boolean = true,
    onUpdateStation: ((StationConfig) -> StationConfig) -> Unit
) {
    val (collarLabel, hasCollar) = when (station.mode) {
        CalculatorMode.BARBELL -> {
            val active = state.bars.firstOrNull { it.id == station.presetId } ?: state.bars.firstOrNull()
            active?.let { "+ collars (${fmtWeight(it.collarWeight)} ${it.unit.wire} pair)" } to
                ((active?.collarWeight ?: 0.0) > 0.0)
        }
        CalculatorMode.DUMBBELL -> {
            val active = state.handles.firstOrNull { it.id == station.presetId } ?: state.handles.firstOrNull()
            active?.let { "+ collars (${fmtWeight(it.collarWeight)} ${it.unit.wire}/DB)" } to
                ((active?.collarWeight ?: 0.0) > 0.0)
        }
        CalculatorMode.STACK -> null to false
    }

    if (hasCollar && collarLabel != null) {
        PaperCheckbox(
            checked = station.includeCollars,
            label = collarLabel,
            enabled = enabled,
            onCheckedChange = { checked ->
                onUpdateStation { it.copy(includeCollars = checked) }
            }
        )
    }
}

private fun applyStackPinSelection(
    station: StationConfig,
    result: StationResult,
    unit: WeightUnit,
    newPin: Int
): StationConfig {
    val stackInfo = result.stackInfo ?: return station
    val newStackSubtotalLb = stackInfo.topLayerLb + newPin * stackInfo.stackPlateLb
    val keepManualPlates = station.manualPlateCounts.isNotEmpty()
    val existingManualAddedLb = if (keepManualPlates) {
        result.entries.sumOf { it.totalWeightLb }
    } else {
        0.0
    }
    return station.copy(
        target = roundToDecimals(fromLb(newStackSubtotalLb + existingManualAddedLb, unit), 2),
        manualPlateCounts = if (keepManualPlates) station.manualPlateCounts else emptyMap(),
        manualPinIndex = newPin
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SharedInventoryLedgerSection(
    ledger: List<InventoryLedgerRow>,
    stations: List<StationConfig>,
    unit: WeightUnit,
    splitStrategy: SplitStrategy,
    usedAlternativeSplit: Boolean,
    allExact: Boolean,
    isReadOnly: Boolean = false,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onChangeStrategy: (SplitStrategy) -> Unit
) {
    val pal = ClipboardTheme.palette
    val activeRows = ledger.filter { it.plate.enabled }
    val usedRows = activeRows.filter { it.totalUsed > 0 }
    var showUnused by remember { mutableStateOf(false) }
    val rows = if (showUnused) activeRows else usedRows

    Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Shared inventory ledger",
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = pal.text
            )
            Text(
                text = buildString {
                    append(
                        if (allExact) {
                            "All ${stations.size} stations matched exactly from your plate pool."
                        } else {
                            "Some stations are short on plates — adjust order, toggle Smart Split, or check remaining counts."
                        }
                    )
                    if (usedAlternativeSplit) append(" Smart Split rebalanced plate assignments.")
                },
                fontFamily = DmSansFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = pal.textMuted
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentedControl(
                options = listOf(SplitStrategy.BALANCED, SplitStrategy.PRIORITY),
                selected = splitStrategy,
                label = { if (it == SplitStrategy.BALANCED) "Smart Split" else "Priority Order" },
                enabled = { !isReadOnly },
                onSelect = onChangeStrategy,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
            )
            if (isReadOnly) {
                Text(
                    text = "Host sets split priority",
                    fontFamily = DmSansFamily,
                    fontSize = 12.sp,
                    color = pal.textMuted,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
            if (activeRows.size > usedRows.size) {
                Text(
                    text = if (showUnused) "Used only" else "Show all (${activeRows.size})",
                    fontFamily = DmSansFamily,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    color = pal.textMuted,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { showUnused = !showUnused }
                        .padding(horizontal = 4.dp, vertical = 10.dp)
                )
            }
        }

        if (rows.isEmpty()) {
            Text(
                text = "No plates are currently pulled onto any station.",
                fontFamily = DmSansFamily,
                fontSize = 14.sp,
                color = pal.textMuted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Plate", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = pal.textMuted, modifier = Modifier.width(164.dp))
                    Text("Owned", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = pal.textMuted, textAlign = TextAlign.End, modifier = Modifier.width(62.dp))
                    stations.forEach { st ->
                        val owner = multiplayer.stationOwners[st.id]
                        val ownerTag = when {
                            !multiplayer.isSessionActive -> null
                            owner == null -> "Open"
                            owner.peerId == multiplayer.localPeerId -> "YOU"
                            else -> owner.displayName
                        }
                        Column(
                            modifier = Modifier.width(84.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                st.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (ownerTag == "YOU") pal.highlight else pal.textMuted,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ownerTag != null) {
                                Text(
                                    ownerTag,
                                    fontSize = 10.5.sp,
                                    fontFamily = DmSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (ownerTag == "YOU") pal.highlight else pal.textSubtle,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Text("Left", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = pal.textMuted, textAlign = TextAlign.End, modifier = Modifier.width(56.dp))
                }
                PaperDivider()
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.width(164.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SwatchSquare(row.plate.type, row.plate.weight, row.plate.unit)
                            Column {
                                Text(
                                    "${fmtWeight(row.plate.weight)} ${row.plate.unit.wire}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.text
                                )
                                Text(
                                    row.plate.type.label + if (row.plate.unit != unit) {
                                        " · ${fmtDisplay(toLb(row.plate.weight, row.plate.unit), unit)} ${unit.wire}"
                                    } else "",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.textMuted
                                )
                            }
                        }
                        Text(
                            "${row.owned}",
                            style = TextStyle(
                                fontFamily = DmSansFamily,
                                fontSize = 13.5.sp,
                                fontFeatureSettings = "tnum, lnum"
                            ),
                            color = pal.textMuted,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(62.dp)
                        )
                        stations.forEach { st ->
                            val qty = row.assignedByStation[st.id] ?: 0
                            Text(
                                if (qty > 0) "$qty" else "—",
                                style = TextStyle(
                                    fontFamily = DmSansFamily,
                                    fontSize = 13.5.sp,
                                    fontFeatureSettings = "tnum, lnum"
                                ),
                                color = if (qty > 0) pal.text else pal.textSubtle,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(84.dp)
                            )
                        }
                        Text(
                            "${row.remaining}",
                            style = TextStyle(
                                fontFamily = DmSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                fontFeatureSettings = "tnum, lnum"
                            ),
                            color = if (row.remaining == 0) pal.danger else pal.ok,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(56.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IncrementEditorDialog(
    mode: CalculatorMode,
    currentValue: Double,
    currentUnit: WeightUnit,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val pal = ClipboardTheme.palette
    var draftVal by remember { mutableDoubleStateOf(currentValue) }
    val presets = if (currentUnit == WeightUnit.LB) {
        listOf(0.5, 1.0, 2.0, 2.5, 5.0, 10.0, 12.5)
    } else {
        listOf(0.25, 0.5, 1.0, 1.25, 2.5, 5.0)
    }

    Dialog(onDismissRequest = onDismiss) {
        ClipboardPaper {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "${mode.label} step (${currentUnit.wire})",
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = pal.text
                )

                NumericField(
                    value = draftVal,
                    onValueChange = { draftVal = it },
                    min = 0.05,
                    suffix = currentUnit.wire,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    presets.forEach { p ->
                        val active = abs(draftVal - p) < 0.001
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { draftVal = p },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (active) pal.accent else pal.surfaceSubtle,
                                border = BorderStroke(1.dp, if (active) pal.accent else pal.borderStrong),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = fmtWeight(p),
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = if (active) pal.accentFg else pal.text,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedPaperButton(text = "Cancel", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    AccentButton(
                        text = "Save",
                        enabled = draftVal > 0.0,
                        onClick = { onSave(draftVal) }
                    )
                }
            }
        }
    }
}

private fun getLimitSummary(station: StationConfig, displayUnit: WeightUnit): String? {
    val parts = mutableListOf<String>()
    val enabledTypes = PlateType.entries.filter { t ->
        if (t == PlateType.BUMPER) !station.skipBumpers && station.enabledTypes[t] == true
        else station.enabledTypes[t] == true
    }
    val disabledTypes = PlateType.entries.filter { it !in enabledTypes }

    if (enabledTypes.isEmpty()) {
        parts.add("no plates")
    } else if (disabledTypes.isNotEmpty()) {
        if (enabledTypes.size <= 2) {
            parts.add("${enabledTypes.joinToString(" + ") { it.label }} only")
        } else {
            parts.add("no ${disabledTypes.joinToString(", ") { it.shortLabel.lowercase() }}")
        }
    }
    station.excludeAtOrAbove?.takeIf { it > 0.0 }?.let {
        parts.add("max ${fmtDisplay(toLb(it, station.excludeUnit), displayUnit)} ${displayUnit.wire}")
    }
    if (station.mode == CalculatorMode.STACK) {
        if (!station.allowStackMicro) parts.add("no top micro")
        if (!station.preferStackPins) parts.add("horns first")
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

private fun formatPresetLabel(
    name: String,
    weight: Double,
    unit: WeightUnit,
    displayUnit: WeightUnit,
    suffix: String = ""
): String {
    val shown = fmtDisplay(toLb(weight, unit), displayUnit)
    val alreadyHasWeight = name.lowercase().contains("$shown ${displayUnit.wire}".lowercase())
    return if (alreadyHasWeight) name else "$name — $shown ${displayUnit.wire}$suffix"
}
