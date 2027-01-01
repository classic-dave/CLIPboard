import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeViewport
import androidx.compose.ui.zIndex
import com.example.data.AppState
import com.example.data.AppView
import com.example.data.ColorMode
import com.example.data.SplitStrategy
import com.example.data.StationConfig
import com.example.data.WeightUnit
import com.example.data.createDefaultState
import com.example.data.findFirstAvailableAssignment
import com.example.data.getFreePresetIdsForMode
import com.example.data.rulesForPreset
import com.example.data.solveAllStations
import com.example.ui.adaptive.rememberAdaptiveLayoutState
import com.example.ui.components.BoardFlip3DContainer
import com.example.ui.components.ClipboardBoardContainer
import com.example.ui.components.ClipboardPageFlipViewport
import com.example.ui.components.ClipboardSideRail
import com.example.ui.components.EditActionsOverlay
import com.example.ui.components.EditMenuAction
import com.example.ui.components.FloatingPaperBottomBar
import com.example.ui.components.LocalMinSheetHeight
import com.example.ui.components.LocalSheetBottomClearance
import com.example.ui.components.StationaryClipboardClip
import com.example.ui.components.rememberPageFlipState
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.theme.ClipboardTheme
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(document.body!!) {
        var state by remember { mutableStateOf(createDefaultState()) }
        var activeView by remember { mutableStateOf(AppView.CALCULATOR) }
        var selectedStationId by remember { mutableStateOf(state.stations.firstOrNull()?.id) }
        var editMode by remember { mutableStateOf(false) }
        var showAddSheet by remember { mutableStateOf(false) }
        var settingsOpen by remember { mutableStateOf(false) }
        var editMenuOpen by remember { mutableStateOf(false) }

        val calcScrollState = rememberScrollState()
        val invScrollState = rememberScrollState()
        val eqScrollState = rememberScrollState()
        val settingsScrollState = rememberScrollState()
        val pageFlipState = rememberPageFlipState(targetView = activeView)

        val solved = remember(state) { solveAllStations(state) }
        val systemDark = isSystemInDarkTheme()
        val darkTheme = when (state.colorMode) {
            ColorMode.DARK -> true
            ColorMode.LIGHT -> false
            ColorMode.AUTO -> systemDark
        }

        val navigateToView: (AppView) -> Unit = { view ->
            activeView = view
            editMode = false
            showAddSheet = false
            settingsOpen = false
            editMenuOpen = false
        }

        val openSettings: () -> Unit = {
            editMenuOpen = false
            settingsOpen = true
        }

        val canAddStation = remember(state) {
            findFirstAvailableAssignment(state, null) != null
        }

        val editActions = remember(activeView, editMode, canAddStation) {
            when (activeView) {
                AppView.CALCULATOR -> if (editMode) {
                    listOf(
                        EditMenuAction(
                            id = "done-edit-stations",
                            label = "Done editing stations",
                            icon = Icons.Rounded.Check,
                            active = true,
                            onClick = {
                                editMode = false
                                editMenuOpen = false
                            }
                        )
                    )
                } else {
                    listOf(
                        EditMenuAction(
                            id = "add-station",
                            label = if (canAddStation) "Add station" else "All equipment in use",
                            icon = Icons.Rounded.Add,
                            enabled = canAddStation,
                            onClick = {
                                val assignment = findFirstAvailableAssignment(state, null)
                                if (assignment != null) {
                                    val (mode, presetId) = assignment
                                    val rules = state.rulesForPreset(mode, presetId)
                                    var nextNum = state.stations.size + 1
                                    while (state.stations.any { it.id == "station-$nextNum" }) {
                                        nextNum++
                                    }
                                    val labelChar = ('A' + ((nextNum - 1) % 26))
                                    val newStation = StationConfig(
                                        id = "station-$nextNum",
                                        label = "Station $labelChar",
                                        mode = mode,
                                        target = state.modePrefs[mode]?.lastTarget ?: 0.0,
                                        presetId = presetId,
                                        skipBumpers = rules.skipBumpers,
                                        enabledTypes = rules.enabledTypes,
                                        excludeAtOrAbove = rules.excludeAtOrAbove,
                                        excludeUnit = rules.excludeUnit
                                    )
                                    state = state.copy(stations = state.stations + newStation)
                                    selectedStationId = newStation.id
                                }
                                editMenuOpen = false
                            }
                        ),
                        EditMenuAction(
                            id = "edit-stations",
                            label = "Edit stations",
                            icon = Icons.Rounded.Edit,
                            onClick = {
                                editMode = true
                                editMenuOpen = false
                            }
                        ),
                        EditMenuAction(
                            id = "settings",
                            label = "Settings",
                            icon = Icons.Rounded.Settings,
                            onClick = openSettings
                        )
                    )
                }

                AppView.INVENTORY -> listOf(
                    EditMenuAction(
                        id = "add-plate",
                        label = "Add plate",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            showAddSheet = true
                            editMenuOpen = false
                        }
                    ),
                    EditMenuAction(
                        id = "edit-plates",
                        label = if (editMode) "Done editing plates" else "Edit plates",
                        icon = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        active = editMode,
                        onClick = {
                            editMode = !editMode
                            editMenuOpen = false
                        }
                    ),
                    EditMenuAction(
                        id = "settings",
                        label = "Settings",
                        icon = Icons.Rounded.Settings,
                        onClick = openSettings
                    )
                )

                AppView.EQUIPMENT -> listOf(
                    EditMenuAction(
                        id = "add-equipment",
                        label = "Add equipment",
                        icon = Icons.Rounded.Add,
                        onClick = {
                            showAddSheet = true
                            editMenuOpen = false
                        }
                    ),
                    EditMenuAction(
                        id = "edit-equipment",
                        label = if (editMode) "Done editing gear" else "Edit gear",
                        icon = if (editMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                        active = editMode,
                        onClick = {
                            editMode = !editMode
                            editMenuOpen = false
                        }
                    ),
                    EditMenuAction(
                        id = "settings",
                        label = "Settings",
                        icon = Icons.Rounded.Settings,
                        onClick = openSettings
                    )
                )
            }
        }

        ClipboardTheme(darkTheme = darkTheme) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val adaptiveState = rememberAdaptiveLayoutState(maxWidth, maxHeight)
                    val useSideRail = adaptiveState.useSideNavigationRail
                    val showFloatingBottomBar = !useSideRail
                    val boardTopInset = 18.dp
                    val paperTopOffset = 4.dp
                    val boardBottomPadding = if (showFloatingBottomBar) 14.dp else 18.dp
                    val bottomContentSpacerHeight = if (showFloatingBottomBar) 0.dp else 20.dp
                    val sheetBottomClearance = if (showFloatingBottomBar) 80.dp else 20.dp
                    val boardMaxWidth = if (useSideRail) 1120.dp else 840.dp
                    val minSheetHeight = (maxHeight - boardTopInset - paperTopOffset - boardBottomPadding)
                        .coerceAtLeast(0.dp)
                    val rollAmount = pageFlipState.rollAmount

                    CompositionLocalProvider(LocalSheetBottomClearance provides sheetBottomClearance) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (useSideRail) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ClipboardSideRail(
                                            activeView = activeView,
                                            settingsOpen = settingsOpen,
                                            editActive = editMenuOpen,
                                            isEditing = editMode,
                                            isCompactHeight = this@BoxWithConstraints.maxHeight < 520.dp,
                                            onSelectView = navigateToView,
                                            onClickEdit = {
                                                if (settingsOpen) settingsOpen = false
                                                editMenuOpen = !editMenuOpen
                                            }
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    BoardFlip3DContainer(
                                        showBack = settingsOpen,
                                        flipVertically = useSideRail,
                                        modifier = Modifier.fillMaxSize(),
                                        backContent = {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(settingsScrollState),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                ClipboardBoardContainer(
                                                    topPadding = boardTopInset + paperTopOffset,
                                                    bottomPadding = boardBottomPadding,
                                                    horizontalPadding = 20.dp,
                                                    shape = RoundedCornerShape(22.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = this@BoxWithConstraints.maxHeight)
                                                ) {
                                                    CompositionLocalProvider(LocalMinSheetHeight provides minSheetHeight) {
                                                    WebSettingsPanel(
                                                        state = state,
                                                        onBack = { settingsOpen = false },
                                                        onToggleUnit = { newUnit ->
                                                            state = state.copy(unit = newUnit)
                                                        },
                                                        onChangeColorMode = { mode ->
                                                            state = state.copy(colorMode = mode)
                                                        },
                                                        onChangeSplitStrategy = { strategy ->
                                                            state = state.copy(splitStrategy = strategy)
                                                        },
                                                        onResetDefaultInventory = {
                                                            val defaults = createDefaultState()
                                                            state = state.copy(
                                                                plates = defaults.plates,
                                                                bars = defaults.bars,
                                                                handles = defaults.handles,
                                                                stacks = defaults.stacks
                                                            )
                                                        },
                                                        onClearAll = {
                                                            state = state.copy(
                                                                plates = emptyList(),
                                                                bars = emptyList(),
                                                                handles = emptyList(),
                                                                stacks = emptyList()
                                                            )
                                                        }
                                                    )
                                                    }
                                                }
                                                if (bottomContentSpacerHeight > 0.dp) {
                                                    Spacer(modifier = Modifier.height(bottomContentSpacerHeight))
                                                }
                                            }
                                            BackOfClipboardClip(
                                                clipWidth = 160.dp,
                                                modifier = Modifier
                                                    .align(Alignment.TopCenter)
                                                    .padding(top = boardTopInset)
                                            )
                                            }
                                        },
                                        frontContent = {
                                            ClipboardPageFlipViewport(
                                                flipState = pageFlipState,
                                                hingeTopOffset = boardTopInset + 37.dp,
                                                maxBoardWidth = androidx.compose.ui.unit.Dp.Unspecified,
                                                outerHorizontalPadding = 0.dp,
                                                boardHorizontalPadding = 20.dp,
                                                clipOverlay = {
                                                    StationaryClipboardClip(
                                                        rollAmountProvider = { rollAmount },
                                                        collapseProvider = { 0f },
                                                        clipScrollOffsetProvider = { calcScrollState.value.toFloat() },
                                                        rollScrollOffsetProvider = {
                                                            if (activeView == AppView.INVENTORY) invScrollState.value.toFloat()
                                                            else eqScrollState.value.toFloat()
                                                        },
                                                        maxBoardWidth = androidx.compose.ui.unit.Dp.Unspecified,
                                                        outerHorizontalPadding = 0.dp,
                                                        boardHorizontalPadding = 20.dp,
                                                        topInset = boardTopInset,
                                                        modifier = Modifier.align(Alignment.TopCenter)
                                                    )
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            ) { pageView ->
                                                val currentPageScroll = when (pageView) {
                                                    AppView.CALCULATOR -> calcScrollState
                                                    AppView.INVENTORY -> invScrollState
                                                    AppView.EQUIPMENT -> eqScrollState
                                                }
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .verticalScroll(currentPageScroll),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    ClipboardBoardContainer(
                                                        topPadding = boardTopInset + paperTopOffset,
                                                        bottomPadding = boardBottomPadding,
                                                        horizontalPadding = 20.dp,
                                                        shape = RoundedCornerShape(22.dp),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .heightIn(min = this@BoxWithConstraints.maxHeight)
                                                    ) {
                                                        CompositionLocalProvider(LocalMinSheetHeight provides minSheetHeight) {
                                                            when (pageView) {
                                                        AppView.CALCULATOR -> CalculatorScreen(
                                                            state = state,
                                                            solved = solved,
                                                            adaptiveState = adaptiveState,
                                                            selectedStationId = selectedStationId,
                                                            editMode = editMode,
                                                            onToggleEditMode = { editMode = !editMode },
                                                            onSelectStation = { selectedStationId = it },
                                                            onUpdateStation = { stationId, transform ->
                                                                state = state.copy(
                                                                    stations = state.stations.map {
                                                                        if (it.id == stationId) transform(it) else it
                                                                    }
                                                                )
                                                            },
                                                            onChangeStationMode = { stationId, newMode ->
                                                                val freePreset = getFreePresetIdsForMode(state, newMode, stationId).firstOrNull()
                                                                if (freePreset != null) {
                                                                    val rules = state.rulesForPreset(newMode, freePreset)
                                                                    state = state.copy(
                                                                        stations = state.stations.map {
                                                                            if (it.id == stationId) {
                                                                                it.copy(
                                                                                    mode = newMode,
                                                                                    presetId = freePreset,
                                                                                    skipBumpers = rules.skipBumpers,
                                                                                    enabledTypes = rules.enabledTypes,
                                                                                    excludeAtOrAbove = rules.excludeAtOrAbove,
                                                                                    excludeUnit = rules.excludeUnit,
                                                                                    manualPlateCounts = emptyMap(),
                                                                                    manualPinIndex = null
                                                                                )
                                                                            } else {
                                                                                it
                                                                            }
                                                                        }
                                                                    )
                                                                }
                                                            },
                                                            onStepStation = { stationId, direction ->
                                                                state = state.copy(
                                                                    stations = state.stations.map { st ->
                                                                        if (st.id == stationId) {
                                                                            val inc = state.modePrefs[st.mode]?.increment ?: 2.5
                                                                            val nextTarget = (st.target + direction * inc).coerceAtLeast(0.0)
                                                                            st.copy(
                                                                                target = nextTarget,
                                                                                manualPlateCounts = emptyMap(),
                                                                                manualPinIndex = null
                                                                            )
                                                                        } else {
                                                                            st
                                                                        }
                                                                    }
                                                                )
                                                            },
                                                            onUpdateIncrement = { mode, inc, unit ->
                                                                val existing = state.modePrefs[mode]
                                                                if (existing != null) {
                                                                    state = state.copy(
                                                                        modePrefs = state.modePrefs + (mode to existing.copy(
                                                                            increment = inc,
                                                                            incrementUnit = unit
                                                                        ))
                                                                    )
                                                                }
                                                            },
                                                            onAddStation = { preferredMode ->
                                                                val assignment = findFirstAvailableAssignment(state, preferredMode)
                                                                if (assignment != null) {
                                                                    val (mode, presetId) = assignment
                                                                    val rules = state.rulesForPreset(mode, presetId)
                                                                    var nextNum = state.stations.size + 1
                                                                    while (state.stations.any { it.id == "station-$nextNum" }) {
                                                                        nextNum++
                                                                    }
                                                                    val labelChar = ('A' + ((nextNum - 1) % 26))
                                                                    val newStation = StationConfig(
                                                                        id = "station-$nextNum",
                                                                        label = "Station $labelChar",
                                                                        mode = mode,
                                                                        target = state.modePrefs[mode]?.lastTarget ?: 0.0,
                                                                        presetId = presetId,
                                                                        skipBumpers = rules.skipBumpers,
                                                                        enabledTypes = rules.enabledTypes,
                                                                        excludeAtOrAbove = rules.excludeAtOrAbove,
                                                                        excludeUnit = rules.excludeUnit
                                                                    )
                                                                    state = state.copy(stations = state.stations + newStation)
                                                                    selectedStationId = newStation.id
                                                                }
                                                            },
                                                            onRemoveStation = { stationId ->
                                                                val nextStations = state.stations.filterNot { it.id == stationId }
                                                                state = state.copy(stations = nextStations)
                                                                if (selectedStationId == stationId) {
                                                                    selectedStationId = nextStations.firstOrNull()?.id
                                                                }
                                                            },
                                                            onMoveStation = { stationId, delta ->
                                                                val list = state.stations.toMutableList()
                                                                val idx = list.indexOfFirst { it.id == stationId }
                                                                val targetIdx = idx + delta
                                                                if (idx in list.indices && targetIdx in list.indices) {
                                                                    val item = list.removeAt(idx)
                                                                    list.add(targetIdx, item)
                                                                    state = state.copy(stations = list)
                                                                }
                                                            },
                                                            onMoveStationTo = { stationId, targetIndex ->
                                                                val list = state.stations.toMutableList()
                                                                val idx = list.indexOfFirst { it.id == stationId }
                                                                if (idx in list.indices && targetIndex in list.indices && idx != targetIndex) {
                                                                    val item = list.removeAt(idx)
                                                                    list.add(targetIndex, item)
                                                                    state = state.copy(stations = list)
                                                                }
                                                            },
                                                            onToggleUnit = { newUnit ->
                                                                state = state.copy(unit = newUnit)
                                                            },
                                                            onChangeSplitStrategy = { strategy ->
                                                                state = state.copy(splitStrategy = strategy)
                                                            },
                                                            onNavigateView = navigateToView,
                                                            onOpenSettings = openSettings
                                                        )

                                                        AppView.INVENTORY -> InventoryScreen(
                                                            state = state,
                                                            adaptiveState = adaptiveState,
                                                            editMode = editMode,
                                                            showAddSheet = showAddSheet,
                                                            onDismissAddSheet = { showAddSheet = false },
                                                            onToggleEditMode = { editMode = !editMode },
                                                            onUpdatePlates = { plates ->
                                                                state = state.copy(plates = plates)
                                                            },
                                                            onClearPlates = {
                                                                state = state.copy(plates = emptyList())
                                                            },
                                                            onResetPlates = {
                                                                state = state.copy(plates = createDefaultState().plates)
                                                            },
                                                            onOpenSettings = openSettings
                                                        )

                                                        AppView.EQUIPMENT -> EquipmentScreen(
                                                            state = state,
                                                            adaptiveState = adaptiveState,
                                                            editMode = editMode,
                                                            showAddSheet = showAddSheet,
                                                            onDismissAddSheet = { showAddSheet = false },
                                                            onToggleEditMode = { editMode = !editMode },
                                                            onUpdateBars = { bars ->
                                                                state = state.copy(bars = bars)
                                                            },
                                                            onUpdateHandles = { handles ->
                                                                state = state.copy(handles = handles)
                                                            },
                                                            onUpdateStacks = { stacks ->
                                                                state = state.copy(stacks = stacks)
                                                            },
                                                        )
                                                            }
                                                        }
                                                    }
                                                    if (bottomContentSpacerHeight > 0.dp) {
                                                        Spacer(modifier = Modifier.height(bottomContentSpacerHeight))
                                                    }
                                                }
                                            }
                                        }
                                    )


                                }
                            }

                            if (showFloatingBottomBar && !settingsOpen) {
                                FloatingPaperBottomBar(
                                    activeView = activeView,
                                    settingsOpen = settingsOpen,
                                    editActive = editMenuOpen,
                                    isEditing = editMode,
                                    onSelectView = navigateToView,
                                    onClickEdit = {
                                        if (settingsOpen) settingsOpen = false
                                        editMenuOpen = !editMenuOpen
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .zIndex(15f)
                                )
                            }

                            EditActionsOverlay(
                                visible = editMenuOpen,
                                title = "${activeView.label.uppercase()} ACTIONS",
                                actions = editActions,
                                onDismiss = { editMenuOpen = false },
                                useSideAnchor = useSideRail
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BackOfClipboardClip(
    clipWidth: Dp = 160.dp,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    Canvas(
        modifier = modifier
            .width(clipWidth)
            .height(34.dp)
    ) {
        val w = size.width
        val plateTop = 2.dp.toPx()
        val plateH = 26.dp.toPx()
        val plateBottom = plateTop + plateH
        val plateInset = 6.dp.toPx()
        val plateW = (w - plateInset * 2f).coerceAtLeast(60.dp.toPx())
        val corner = 6.dp.toPx()
        val highlightAlpha = if (pal.isDark) 0.22f else 0.55f

        // Soft cast shadow on the wood
        drawRoundRect(
            color = Color.Black.copy(alpha = if (pal.isDark) 0.44f else 0.24f),
            topLeft = Offset(plateInset, plateTop + 2.5.dp.toPx()),
            size = Size(plateW, plateH + 0.5.dp.toPx()),
            cornerRadius = CornerRadius(corner, corner)
        )

        // Flat backing plate
        drawRoundRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to pal.clipHi,
                    0.35f to pal.clipMid,
                    1.0f to pal.clipLo
                ),
                startY = plateTop,
                endY = plateBottom
            ),
            topLeft = Offset(plateInset, plateTop),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(corner, corner)
        )
        drawLine(
            color = Color.White.copy(alpha = highlightAlpha),
            start = Offset(plateInset + corner, plateTop + 1.dp.toPx()),
            end = Offset(plateInset + plateW - corner, plateTop + 1.dp.toPx()),
            strokeWidth = 0.85.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = pal.clipEdge,
            topLeft = Offset(plateInset, plateTop),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round)
        )

        // Twin simple rivets
        val midY = plateTop + plateH / 2f
        val rivetR = 2.8.dp.toPx()
        listOf(plateInset + 16.dp.toPx(), w - plateInset - 16.dp.toPx()).forEach { rx ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(pal.clipHi, pal.clipLo),
                    center = Offset(rx - 0.6.dp.toPx(), midY - 0.6.dp.toPx()),
                    radius = rivetR * 1.4f
                ),
                radius = rivetR,
                center = Offset(rx, midY)
            )
            drawCircle(
                color = pal.clipEdge,
                radius = rivetR,
                center = Offset(rx, midY),
                style = Stroke(width = 0.85.dp.toPx())
            )
        }
    }
}

@Composable
private fun WebSettingsPanel(
    state: AppState,
    onBack: () -> Unit,
    onToggleUnit: (WeightUnit) -> Unit,
    onChangeColorMode: (ColorMode) -> Unit,
    onChangeSplitStrategy: (SplitStrategy) -> Unit,
    onResetDefaultInventory: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 34.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = pal.text
                )
                Spacer(modifier = Modifier.padding(start = 6.dp))
                Text(
                    text = "Back",
                    color = pal.text,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "SETTINGS",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = pal.text
            )
            Spacer(modifier = Modifier.widthIn(min = 64.dp))
        }

        // Units
        Surface(
            shape = cardShape,
            color = pal.surface,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Units",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(WeightUnit.LB to "LB", WeightUnit.KG to "KG").forEach { (unit, label) ->
                        val selected = state.unit == unit
                        if (selected) {
                            Button(
                                onClick = { onToggleUnit(unit) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = pal.text,
                                    contentColor = pal.surface
                                )
                            ) {
                                Text(label, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onToggleUnit(unit) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, pal.border)
                            ) {
                                Text(label, color = pal.text)
                            }
                        }
                    }
                }
            }
        }

        // Appearance
        Surface(
            shape = cardShape,
            color = pal.surface,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Appearance",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ColorMode.AUTO to "AUTO",
                        ColorMode.LIGHT to "LIGHT",
                        ColorMode.DARK to "DARK"
                    ).forEach { (mode, label) ->
                        val selected = state.colorMode == mode
                        if (selected) {
                            Button(
                                onClick = { onChangeColorMode(mode) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = pal.text,
                                    contentColor = pal.surface
                                )
                            ) {
                                Text(label, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onChangeColorMode(mode) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, pal.border)
                            ) {
                                Text(label, color = pal.text)
                            }
                        }
                    }
                }
            }
        }

        // Split Strategy
        Surface(
            shape = cardShape,
            color = pal.surface,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Split Strategy",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SplitStrategy.BALANCED to "BALANCED",
                        SplitStrategy.PRIORITY to "PRIORITY"
                    ).forEach { (strategy, label) ->
                        val selected = state.splitStrategy == strategy
                        if (selected) {
                            Button(
                                onClick = { onChangeSplitStrategy(strategy) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = pal.text,
                                    contentColor = pal.surface
                                )
                            ) {
                                Text(label, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onChangeSplitStrategy(strategy) },
                                modifier = Modifier.weight(1f),
                                border = BorderStroke(1.dp, pal.border)
                            ) {
                                Text(label, color = pal.text)
                            }
                        }
                    }
                }
            }
        }

        // Data
        Surface(
            shape = cardShape,
            color = pal.surface,
            border = BorderStroke(1.dp, pal.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Data",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = pal.text
                )
                OutlinedButton(
                    onClick = onResetDefaultInventory,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, pal.border)
                ) {
                    Text(
                        text = "Reset to Default Inventory",
                        color = pal.text,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedButton(
                    onClick = onClearAll,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, pal.border)
                ) {
                    Text(
                        text = "Clear All",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
