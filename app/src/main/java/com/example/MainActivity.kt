package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppView
import com.example.data.ColorMode
import com.example.data.findFirstAvailableAssignment
import com.example.multiplayer.hasNearbyPermissions
import com.example.multiplayer.requiredNearbyPermissions
import com.example.ui.ClipboardViewModel
import com.example.ui.adaptive.FoldablePosture
import com.example.ui.adaptive.WidthTier
import com.example.ui.adaptive.rememberAdaptiveLayoutState
import com.example.ui.components.BoardFlip3DContainer
import com.example.ui.components.BoardTopRestOffset
import com.example.ui.components.ClipboardBoardContainer
import com.example.ui.components.ClipboardPageFlipViewport
import com.example.ui.components.ClipboardSideRail
import com.example.ui.components.EditActionsOverlay
import com.example.ui.components.EditMenuAction
import com.example.ui.components.FloatingBottomBarClearance
import com.example.ui.components.FloatingPaperBottomBar
import com.example.ui.components.LocalMinSheetHeight
import com.example.ui.components.LocalSessionDialog
import com.example.ui.components.LocalSheetBottomClearance
import com.example.ui.components.StationaryClipboardClip
import com.example.ui.components.rememberPageFlipState
import com.example.ui.screens.CalculatorBookLayout
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CalculatorTabletopLayout
import com.example.ui.screens.EquipmentBookLayout
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.EquipmentTabletopLayout
import com.example.ui.screens.InventoryBookLayout
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.InventoryTabletopLayout
import com.example.ui.screens.SettingsBoardBackContent
import com.example.ui.theme.ClipboardTheme
import com.example.ui.theme.overrideClipboardFonts

private const val NEARBY_LAUNCH_PREFS = "clipboard_permissions"
private const val KEY_NEARBY_PROMPTED_ON_LAUNCH = "nearby_prompted_on_launch"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
overrideClipboardFonts(
    dmSans = FontFamily(
        Font(R.font.dm_sans, FontWeight.Normal),
        Font(R.font.dm_sans, FontWeight.Medium),
        Font(R.font.dm_sans, FontWeight.SemiBold),
        Font(R.font.dm_sans, FontWeight.Bold)
    ),
    marker = FontFamily(
        Font(R.font.sriracha, FontWeight.Normal)
    ),
    mono = FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal),
        Font(R.font.jetbrains_mono, FontWeight.Medium),
        Font(R.font.jetbrains_mono, FontWeight.SemiBold),
        Font(R.font.jetbrains_mono, FontWeight.Bold)
    )
)
        enableEdgeToEdge()
        applyImmersiveMode()
        setContent {
            val vm: ClipboardViewModel = viewModel()
            ClipboardApp(vm = vm, activity = this)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveMode()
        }
    }

    fun applyImmersiveMode() {
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        insetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController.hide(WindowInsetsCompat.Type.statusBars())
    }
}

@Composable
private fun ClipboardApp(
    vm: ClipboardViewModel,
    activity: ComponentActivity
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val solved by vm.solved.collectAsStateWithLifecycle()
    val multiplayer by vm.multiplayer.collectAsStateWithLifecycle()
    val activeView by vm.activeView.collectAsStateWithLifecycle()
    val settingsOpen by vm.settingsOpen.collectAsStateWithLifecycle()
    val selectedStationId by vm.selectedStationId.collectAsStateWithLifecycle()
    val calculatorEditMode by vm.calculatorEditMode.collectAsStateWithLifecycle()
    val inventoryEditMode by vm.inventoryEditMode.collectAsStateWithLifecycle()
    val equipmentEditMode by vm.equipmentEditMode.collectAsStateWithLifecycle()

    val launchPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        vm.refreshNearbyPermissions()
    }
    LaunchedEffect(Unit) {
        if (!hasNearbyPermissions(activity)) {
            val prefs = activity.getSharedPreferences(NEARBY_LAUNCH_PREFS, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_NEARBY_PROMPTED_ON_LAUNCH, false)) {
                prefs.edit().putBoolean(KEY_NEARBY_PROMPTED_ON_LAUNCH, true).apply()
                launchPermissionLauncher.launch(requiredNearbyPermissions().toTypedArray())
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshNearbyPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.colorMode) {
        ColorMode.AUTO -> systemDark
        ColorMode.LIGHT -> false
        ColorMode.DARK -> true
    }

    // Keep status bar icons legible over wood or light flipped paper at the top edge
    val lightPaperAtTop = !isDark && !settingsOpen && activeView != AppView.CALCULATOR
    SideEffect {
        val transparent = Color.Transparent.toArgb()
        activity.enableEdgeToEdge(
            statusBarStyle = if (lightPaperAtTop) {
                SystemBarStyle.light(transparent, transparent)
            } else {
                SystemBarStyle.dark(transparent)
            },
            navigationBarStyle = SystemBarStyle.dark(transparent)
        )
        (activity as? MainActivity)?.applyImmersiveMode()
    }

    var showAddPlateSheet by rememberSaveable { mutableStateOf(false) }
    var showAddEquipmentSheet by rememberSaveable { mutableStateOf(false) }
    var editMenuOpen by rememberSaveable { mutableStateOf(false) }
    var sessionSheetOpen by rememberSaveable { mutableStateOf(false) }
    val flipState = rememberPageFlipState(targetView = activeView)
    val calcScrollState = rememberScrollState()
    val invScrollState = rememberScrollState()
    val eqScrollState = rememberScrollState()
    val navScope = rememberCoroutineScope()
    var navJob by remember { mutableStateOf<Job?>(null) }

    fun scrollFor(view: AppView) = when (view) {
        AppView.CALCULATOR -> calcScrollState
        AppView.INVENTORY -> invScrollState
        AppView.EQUIPMENT -> eqScrollState
    }

    val navigateToTab: (AppView) -> Unit = { view ->
        editMenuOpen = false
        if (settingsOpen) {
            vm.setSettingsOpen(false)
        }
        navJob?.cancel()
        if (view == activeView) {
            val activeScroll = scrollFor(view)
            if (activeScroll.value > 0) {
                navJob = navScope.launch {
                    val dur = (150 + (activeScroll.value / 12f).toInt()).coerceIn(150, 260)
                    activeScroll.animateScrollTo(0, tween(dur, easing = FastOutSlowInEasing))
                }
            }
        } else {
            val outgoingScroll = scrollFor(activeView)
            val incomingScroll = scrollFor(view)
            vm.selectView(view)
            navJob = navScope.launch {
                if (incomingScroll.value > 0) {
                    incomingScroll.scrollTo(0)
                }
                if (outgoingScroll.value > 0) {
                    delay(480L)
                    outgoingScroll.scrollTo(0)
                }
            }
        }
    }

    val openSessionDialog: () -> Unit = {
        editMenuOpen = false
        sessionSheetOpen = true
    }

    // Back navigation unwinds dialogs, edit menu, flips Settings back to front, then returns tabs to Calculator
    BackHandler(
        enabled = sessionSheetOpen || editMenuOpen || settingsOpen || (activeView != AppView.CALCULATOR && !showAddPlateSheet && !showAddEquipmentSheet)
    ) {
        when {
            sessionSheetOpen -> sessionSheetOpen = false
            editMenuOpen -> editMenuOpen = false
            settingsOpen -> vm.setSettingsOpen(false)
            activeView != AppView.CALCULATOR -> navigateToTab(AppView.CALCULATOR)
        }
    }

    ClipboardTheme(darkTheme = isDark) {
        val pal = ClipboardTheme.palette
        val canAddStation = findFirstAvailableAssignment(state) != null && !multiplayer.isGuestSide
        val isEditingCurrentTab = !multiplayer.isGuestSide && (
            (activeView == AppView.CALCULATOR && calculatorEditMode) ||
            (activeView == AppView.INVENTORY && inventoryEditMode) ||
            (activeView == AppView.EQUIPMENT && equipmentEditMode)
        )
        val isEditActive = editMenuOpen || isEditingCurrentTab

        val editActions = if (multiplayer.isGuestSide) {
            listOf(
                EditMenuAction(
                    id = "session-manage",
                    label = "Link & switch station",
                    icon = Icons.Rounded.Group,
                    onClick = { sessionSheetOpen = true }
                ),
                EditMenuAction(
                    id = "settings",
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    onClick = {
                        editMenuOpen = false
                        vm.setSettingsOpen(true)
                    }
                )
            )
        } else {
            when (activeView) {
                AppView.CALCULATOR -> if (calculatorEditMode) {
                    listOf(
                        EditMenuAction(
                            id = "edit-stations",
                            label = "Done editing stations",
                            icon = Icons.Rounded.Check,
                            active = true,
                            onClick = vm::toggleCalculatorEditMode
                        ),
                        EditMenuAction(
                            id = "cancel-editing",
                            label = "Cancel editing",
                            icon = Icons.Rounded.Close,
                            isDanger = true,
                            onClick = vm::cancelCalculatorEditMode
                        )
                    )
                } else {
                    listOf(
                        EditMenuAction(
                            id = "add-station",
                            label = if (canAddStation) "Add station" else "All equipment in use",
                            icon = Icons.Rounded.Add,
                            enabled = canAddStation,
                            onClick = { vm.addStation(null) }
                        ),
                        EditMenuAction(
                            id = "edit-stations",
                            label = "Edit stations",
                            icon = Icons.Rounded.Edit,
                            onClick = vm::toggleCalculatorEditMode
                        )
                    )
                }
                AppView.INVENTORY -> if (inventoryEditMode) {
                    listOf(
                        EditMenuAction(
                            id = "edit-plates",
                            label = "Done editing plates",
                            icon = Icons.Rounded.Check,
                            active = true,
                            onClick = vm::toggleInventoryEditMode
                        ),
                        EditMenuAction(
                            id = "cancel-editing",
                            label = "Cancel editing",
                            icon = Icons.Rounded.Close,
                            isDanger = true,
                            onClick = vm::cancelInventoryEditMode
                        )
                    )
                } else {
                    listOf(
                        EditMenuAction(
                            id = "add-plate",
                            label = "Add plate",
                            icon = Icons.Rounded.Add,
                            onClick = { showAddPlateSheet = true }
                        ),
                        EditMenuAction(
                            id = "edit-plates",
                            label = "Edit plates",
                            icon = Icons.Rounded.Edit,
                            onClick = vm::toggleInventoryEditMode
                        )
                    )
                }
                AppView.EQUIPMENT -> if (equipmentEditMode) {
                    listOf(
                        EditMenuAction(
                            id = "edit-equipment",
                            label = "Done editing equipment",
                            icon = Icons.Rounded.Check,
                            active = true,
                            onClick = vm::toggleEquipmentEditMode
                        ),
                        EditMenuAction(
                            id = "cancel-editing",
                            label = "Cancel editing",
                            icon = Icons.Rounded.Close,
                            isDanger = true,
                            onClick = vm::cancelEquipmentEditMode
                        )
                    )
                } else {
                    listOf(
                        EditMenuAction(
                            id = "add-equipment",
                            label = "Add equipment",
                            icon = Icons.Rounded.Add,
                            onClick = { showAddEquipmentSheet = true }
                        ),
                        EditMenuAction(
                            id = "edit-equipment",
                            label = "Edit equipment",
                            icon = Icons.Rounded.Edit,
                            onClick = vm::toggleEquipmentEditMode
                        )
                    )
                }
            } + listOf(
                EditMenuAction(
                    id = "session-link",
                    label = "Link",
                    icon = Icons.Rounded.Group,
                    onClick = openSessionDialog
                ),
                EditMenuAction(
                    id = "settings",
                    label = "Settings",
                    icon = Icons.Rounded.Settings,
                    onClick = {
                        editMenuOpen = false
                        vm.setSettingsOpen(true)
                    }
                )
            )
        }

        val focusManager = LocalFocusManager.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(pal.bg)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { focusManager.clearFocus() })
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val mod = keyEvent.isCtrlPressed || keyEvent.isAltPressed
                    when {
                        keyEvent.key == Key.Escape -> {
                            when {
                                sessionSheetOpen -> {
                                    sessionSheetOpen = false
                                    true
                                }
                                editMenuOpen -> {
                                    editMenuOpen = false
                                    true
                                }
                                settingsOpen -> {
                                    vm.setSettingsOpen(false)
                                    true
                                }
                                showAddPlateSheet -> {
                                    showAddPlateSheet = false
                                    true
                                }
                                showAddEquipmentSheet -> {
                                    showAddEquipmentSheet = false
                                    true
                                }
                                activeView == AppView.CALCULATOR && calculatorEditMode -> {
                                    vm.toggleCalculatorEditMode()
                                    true
                                }
                                activeView == AppView.INVENTORY && inventoryEditMode -> {
                                    vm.toggleInventoryEditMode()
                                    true
                                }
                                activeView == AppView.EQUIPMENT && equipmentEditMode -> {
                                    vm.toggleEquipmentEditMode()
                                    true
                                }
                                else -> false
                            }
                        }
                        mod && keyEvent.key == Key.One -> {
                            navigateToTab(AppView.CALCULATOR)
                            true
                        }
                        mod && keyEvent.key == Key.Two -> {
                            navigateToTab(AppView.INVENTORY)
                            true
                        }
                        mod && keyEvent.key == Key.Three -> {
                            navigateToTab(AppView.EQUIPMENT)
                            true
                        }
                        keyEvent.isCtrlPressed && keyEvent.key == Key.Comma -> {
                            editMenuOpen = false
                            vm.setSettingsOpen(!settingsOpen)
                            true
                        }
                        else -> false
                    }
                }
        ) {
            val adaptiveState = rememberAdaptiveLayoutState(
                activity = activity,
                containerWidthDp = maxWidth,
                containerHeightDp = maxHeight
            )
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val clipScrollOffset: () -> Float = { calcScrollState.value.toFloat() }
            val rollScrollOffset: () -> Float = {
                val pos = flipState.position.value.coerceIn(0f, 2f)
                when {
                    pos <= 1f -> invScrollState.value.toFloat()
                    else -> {
                        val frac = (pos - 1f).coerceIn(0f, 1f)
                        invScrollState.value + (eqScrollState.value - invScrollState.value) * frac
                    }
                }
            }
            val boardTopInset = if (statusBarTopDp > 0.dp) {
                (statusBarTopDp - 10.dp).coerceAtLeast(18.dp)
            } else {
                18.dp
            }
            val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val isLandscape = maxWidth > maxHeight
            val showFloatingBottomBar = !adaptiveState.useSideNavigationRail
            val sheetBottomClearance = if (showFloatingBottomBar) {
                (68.dp + navBarBottomDp).coerceAtLeast(80.dp)
            } else {
                20.dp
            }
            val boardBottomPadding = if (showFloatingBottomBar) 14.dp else 18.dp
            val bottomContentSpacerHeight = if (showFloatingBottomBar) 0.dp else 20.dp
            val paperTopOffset = 4.dp
            val screenHeight = maxHeight
            val minSheetHeight = (screenHeight - boardTopInset - paperTopOffset - boardBottomPadding).coerceAtLeast(0.dp)

            CompositionLocalProvider(LocalSheetBottomClearance provides sheetBottomClearance) {
            BoardFlip3DContainer(
                showBack = settingsOpen,
                flipVertically = isLandscape,
                frontContent = {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        when {
                    // 1. Foldable Tabletop Posture (horizontal half-open hinge)
                    adaptiveState.posture == FoldablePosture.TABLETOP -> {
                        val hinge = adaptiveState.hingeBoundsDp
                        val hingeHeightDp = hinge?.let { (it.bottom - it.top).coerceAtLeast(14.dp) } ?: 18.dp
                        val maxTopStage = (adaptiveState.containerHeightDp - statusBarTopDp) * 0.54f
                        val topStageHeight = if (hinge != null) {
                            ((hinge.top - statusBarTopDp) - BoardTopRestOffset)
                                .coerceIn(170.dp, maxOf(170.dp, maxTopStage))
                        } else {
                            ((adaptiveState.containerHeightDp - statusBarTopDp) * 0.44f - BoardTopRestOffset).coerceAtLeast(170.dp)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        Spacer(modifier = Modifier.height(BoardTopRestOffset))
                                        ClipboardPageFlipViewport(
                                            flipState = flipState,
                                            hingeTopOffset = 43.dp,
                                            maxBoardWidth = 840.dp,
                                            outerHorizontalPadding = 10.dp,
                                            boardHorizontalPadding = 10.dp,
                                            clipOverlay = {
                                                StationaryClipboardClip(
                                                    rollAmountProvider = { flipState.rollAmount },
                                                    collapseProvider = { 0f },
                                                    maxBoardWidth = 840.dp,
                                                    outerHorizontalPadding = 10.dp,
                                                    boardHorizontalPadding = 10.dp,
                                                    modifier = Modifier.align(Alignment.TopCenter)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) { pageView ->
                                            when (pageView) {
                                                AppView.CALCULATOR -> CalculatorTabletopLayout(
                                                    state = state,
                                                    solved = solved,
                                                    topPaneMaxHeight = topStageHeight,
                                                    hingeHeight = hingeHeightDp,
                                                    selectedStationId = selectedStationId,
                                                    editMode = calculatorEditMode,
                                                    onToggleEditMode = vm::toggleCalculatorEditMode,
                                                    onSelectStation = vm::selectStation,
                                                    onUpdateStation = vm::updateStation,
                                                    onChangeStationMode = vm::changeStationMode,
                                                    onStepStation = vm::stepStation,
                                                    onUpdateIncrement = vm::updateIncrement,
                                                    onAddStation = vm::addStation,
                                                    onRemoveStation = vm::removeStation,
                                                    onMoveStation = vm::moveStation,
                                                    onMoveStationTo = vm::moveStationToIndex,
                                                    onToggleUnit = vm::toggleUnit,
                                                    onChangeSplitStrategy = vm::setSplitStrategy,
                                                    onNavigateView = navigateToTab,
                                                    onOpenSettings = {
                                                        editMenuOpen = false
                                                        vm.setSettingsOpen(true)
                                                    },
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog,
                                                    onClaimStation = vm::claimStation
                                                )
                                                AppView.INVENTORY -> InventoryTabletopLayout(
                                                    state = state,
                                                    topPaneMaxHeight = topStageHeight,
                                                    hingeHeight = hingeHeightDp,
                                                    editMode = inventoryEditMode,
                                                    showAddSheet = showAddPlateSheet,
                                                    onDismissAddSheet = { showAddPlateSheet = false },
                                                    onToggleEditMode = vm::toggleInventoryEditMode,
                                                    onUpdatePlates = vm::updatePlates,
                                                    onClearPlates = vm::clearPlates,
                                                    onResetPlates = vm::resetPlates,
                                                    onOpenSettings = {
                                                        editMenuOpen = false
                                                        vm.setSettingsOpen(true)
                                                    },
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog
                                                )
                                                AppView.EQUIPMENT -> EquipmentTabletopLayout(
                                                    state = state,
                                                    topPaneMaxHeight = topStageHeight,
                                                    hingeHeight = hingeHeightDp,
                                                    editMode = equipmentEditMode,
                                                    showAddSheet = showAddEquipmentSheet,
                                                    onDismissAddSheet = { showAddEquipmentSheet = false },
                                                    onToggleEditMode = vm::toggleEquipmentEditMode,
                                                    onUpdateBars = vm::updateBars,
                                                    onUpdateHandles = vm::updateHandles,
                                                    onUpdateStacks = vm::updateStacks,
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog
                                                )
                                            }
                                        }
                                    }
                        }
                    }

                    // 2. Foldable Book Posture (vertical separating hinge)
                    adaptiveState.posture == FoldablePosture.BOOK -> {
                        val hingeWidthDp = adaptiveState.hingeBoundsDp?.let {
                            (it.right - it.left).coerceAtLeast(16.dp)
                        } ?: 20.dp

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .statusBarsPadding()
                        ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp)
                                    ) {
                                        Spacer(modifier = Modifier.height(BoardTopRestOffset))
                                        ClipboardPageFlipViewport(
                                            flipState = flipState,
                                            hingeTopOffset = 43.dp,
                                            maxBoardWidth = 840.dp,
                                            outerHorizontalPadding = 0.dp,
                                            boardHorizontalPadding = 4.dp,
                                            clipOverlay = {
                                                StationaryClipboardClip(
                                                    rollAmountProvider = { flipState.rollAmount },
                                                    collapseProvider = { 0f },
                                                    maxBoardWidth = 840.dp,
                                                    modifier = Modifier.align(Alignment.TopCenter)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) { pageView ->
                                            when (pageView) {
                                                AppView.CALCULATOR -> CalculatorBookLayout(
                                                    state = state,
                                                    solved = solved,
                                                    hingeWidth = hingeWidthDp,
                                                    selectedStationId = selectedStationId,
                                                    editMode = calculatorEditMode,
                                                    onToggleEditMode = vm::toggleCalculatorEditMode,
                                                    onSelectStation = vm::selectStation,
                                                    onUpdateStation = vm::updateStation,
                                                    onChangeStationMode = vm::changeStationMode,
                                                    onStepStation = vm::stepStation,
                                                    onUpdateIncrement = vm::updateIncrement,
                                                    onAddStation = vm::addStation,
                                                    onRemoveStation = vm::removeStation,
                                                    onMoveStation = vm::moveStation,
                                                    onMoveStationTo = vm::moveStationToIndex,
                                                    onToggleUnit = vm::toggleUnit,
                                                    onChangeSplitStrategy = vm::setSplitStrategy,
                                                    onNavigateView = navigateToTab,
                                                    onOpenSettings = {
                                                        editMenuOpen = false
                                                        vm.setSettingsOpen(true)
                                                    },
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog,
                                                    onClaimStation = vm::claimStation
                                                )
                                                AppView.INVENTORY -> InventoryBookLayout(
                                                    state = state,
                                                    hingeWidth = hingeWidthDp,
                                                    editMode = inventoryEditMode,
                                                    showAddSheet = showAddPlateSheet,
                                                    onDismissAddSheet = { showAddPlateSheet = false },
                                                    onToggleEditMode = vm::toggleInventoryEditMode,
                                                    onUpdatePlates = vm::updatePlates,
                                                    onClearPlates = vm::clearPlates,
                                                    onResetPlates = vm::resetPlates,
                                                    onOpenSettings = {
                                                        editMenuOpen = false
                                                        vm.setSettingsOpen(true)
                                                    },
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog
                                                )
                                                AppView.EQUIPMENT -> EquipmentBookLayout(
                                                    state = state,
                                                    hingeWidth = hingeWidthDp,
                                                    editMode = equipmentEditMode,
                                                    showAddSheet = showAddEquipmentSheet,
                                                    onDismissAddSheet = { showAddEquipmentSheet = false },
                                                    onToggleEditMode = vm::toggleEquipmentEditMode,
                                                    onUpdateBars = vm::updateBars,
                                                    onUpdateHandles = vm::updateHandles,
                                                    onUpdateStacks = vm::updateStacks,
                                                    multiplayer = multiplayer,
                                                    onOpenSession = openSessionDialog
                                                )
                                            }
                                        }
                                    }
                        }
                    }

                    // 3. Expanded / Large / Desktop / 4:3 Unfolded Foldable -> Canonical Side Navigation Rail
                    adaptiveState.useSideNavigationRail -> {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                        ) {
                            ClipboardSideRail(
                                activeView = activeView,
                                settingsOpen = settingsOpen,
                                editActive = isEditActive,
                                isEditing = isEditingCurrentTab,
                                onSelectView = navigateToTab,
                                onClickEdit = {
                                    if (settingsOpen) vm.setSettingsOpen(false)
                                    editMenuOpen = !editMenuOpen
                                },
                                isCompactHeight = adaptiveState.isCompactHeight,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .navigationBarsPadding()
                                    .padding(vertical = 12.dp)
                            )

                            Spacer(modifier = Modifier.width(14.dp))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                        ClipboardPageFlipViewport(
                                            flipState = flipState,
                                            hingeTopOffset = boardTopInset + 37.dp,
                                            maxBoardWidth = 1120.dp,
                                            outerHorizontalPadding = 0.dp,
                                            boardHorizontalPadding = 20.dp,
                                            clipOverlay = {
                                                StationaryClipboardClip(
                                                    rollAmountProvider = { flipState.rollAmount },
                                                    collapseProvider = { 0f },
                                                    clipScrollOffsetProvider = clipScrollOffset,
                                                    rollScrollOffsetProvider = rollScrollOffset,
                                                    maxBoardWidth = 1120.dp,
                                                    outerHorizontalPadding = 0.dp,
                                                    boardHorizontalPadding = 20.dp,
                                                    topInset = boardTopInset,
                                                    modifier = Modifier.align(Alignment.TopCenter)
                                                )
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        ) { pageView ->
                                            val pageScroll = when (pageView) {
                                                AppView.CALCULATOR -> calcScrollState
                                                AppView.INVENTORY -> invScrollState
                                                AppView.EQUIPMENT -> eqScrollState
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(pageScroll),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                ClipboardBoardContainer(
                                                    topPadding = boardTopInset + paperTopOffset,
                                                    bottomPadding = boardBottomPadding,
                                                    horizontalPadding = 20.dp,
                                                    shape = RoundedCornerShape(22.dp),
                                                    modifier = Modifier
                                                        .widthIn(max = 1120.dp)
                                                        .heightIn(min = screenHeight)
                                                ) {
                                                    CompositionLocalProvider(LocalMinSheetHeight provides minSheetHeight) {
                                                    when (pageView) {
                                                        AppView.CALCULATOR -> CalculatorScreen(
                                                            state = state,
                                                            solved = solved,
                                                            adaptiveState = adaptiveState,
                                                            selectedStationId = selectedStationId,
                                                            editMode = calculatorEditMode,
                                                            onToggleEditMode = vm::toggleCalculatorEditMode,
                                                            onSelectStation = vm::selectStation,
                                                            onUpdateStation = vm::updateStation,
                                                            onChangeStationMode = vm::changeStationMode,
                                                            onStepStation = vm::stepStation,
                                                            onUpdateIncrement = vm::updateIncrement,
                                                            onAddStation = vm::addStation,
                                                            onRemoveStation = vm::removeStation,
                                                            onMoveStation = vm::moveStation,
                                                            onMoveStationTo = vm::moveStationToIndex,
                                                            onToggleUnit = vm::toggleUnit,
                                                            onChangeSplitStrategy = vm::setSplitStrategy,
                                                            onNavigateView = navigateToTab,
                                                            onOpenSettings = {
                                                                editMenuOpen = false
                                                                vm.setSettingsOpen(true)
                                                            },
                                                            multiplayer = multiplayer,
                                                            onOpenSession = openSessionDialog,
                                                            onClaimStation = vm::claimStation
                                                        )
                                                        AppView.INVENTORY -> InventoryScreen(
                                                            state = state,
                                                            adaptiveState = adaptiveState,
                                                            editMode = inventoryEditMode,
                                                            showAddSheet = showAddPlateSheet,
                                                            onDismissAddSheet = { showAddPlateSheet = false },
                                                            onToggleEditMode = vm::toggleInventoryEditMode,
                                                            onUpdatePlates = vm::updatePlates,
                                                            onClearPlates = vm::clearPlates,
                                                            onResetPlates = vm::resetPlates,
                                                            onOpenSettings = {
                                                                editMenuOpen = false
                                                                vm.setSettingsOpen(true)
                                                            },
                                                            multiplayer = multiplayer,
                                                            onOpenSession = openSessionDialog
                                                        )
                                                        AppView.EQUIPMENT -> EquipmentScreen(
                                                            state = state,
                                                            adaptiveState = adaptiveState,
                                                            editMode = equipmentEditMode,
                                                            showAddSheet = showAddEquipmentSheet,
                                                            onDismissAddSheet = { showAddEquipmentSheet = false },
                                                            onToggleEditMode = vm::toggleEquipmentEditMode,
                                                            onUpdateBars = vm::updateBars,
                                                            onUpdateHandles = vm::updateHandles,
                                                            onUpdateStacks = vm::updateStacks,
                                                            multiplayer = multiplayer,
                                                            onOpenSession = openSessionDialog
                                                        )
                                                    }
                                                    }
                                                }
                                                Spacer(
                                                    modifier = Modifier.height(bottomContentSpacerHeight)
                                                )
                                            }
                                        }
                            }
                        }
                    }

                    // 4. Standard Handheld / Square & 4:3 Unfolded Foldables / Tablets / Narrow Compact-Height
                    else -> {
                        val boardMaxWidth = when (adaptiveState.widthTier) {
                            WidthTier.LARGE, WidthTier.EXPANDED -> 1120.dp
                            WidthTier.MEDIUM -> 840.dp
                            WidthTier.COMPACT -> 720.dp
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                                    ClipboardPageFlipViewport(
                                        flipState = flipState,
                                        hingeTopOffset = boardTopInset + 37.dp,
                                        maxBoardWidth = boardMaxWidth,
                                        outerHorizontalPadding = 0.dp,
                                        boardHorizontalPadding = 20.dp,
                                        clipOverlay = {
                                            StationaryClipboardClip(
                                                rollAmountProvider = { flipState.rollAmount },
                                                collapseProvider = { 0f },
                                                clipScrollOffsetProvider = clipScrollOffset,
                                                rollScrollOffsetProvider = rollScrollOffset,
                                                maxBoardWidth = boardMaxWidth,
                                                outerHorizontalPadding = 0.dp,
                                                boardHorizontalPadding = 20.dp,
                                                topInset = boardTopInset,
                                                modifier = Modifier.align(Alignment.TopCenter)
                                            )
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    ) { pageView ->
                                        val pageScroll = when (pageView) {
                                            AppView.CALCULATOR -> calcScrollState
                                            AppView.INVENTORY -> invScrollState
                                            AppView.EQUIPMENT -> eqScrollState
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(pageScroll),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            ClipboardBoardContainer(
                                                topPadding = boardTopInset + paperTopOffset,
                                                bottomPadding = boardBottomPadding,
                                                horizontalPadding = 20.dp,
                                                shape = RoundedCornerShape(22.dp),
                                                modifier = Modifier
                                                    .widthIn(max = boardMaxWidth)
                                                    .fillMaxWidth()
                                                    .heightIn(min = screenHeight)
                                            ) {
                                                CompositionLocalProvider(LocalMinSheetHeight provides minSheetHeight) {
                                                when (pageView) {
                                                    AppView.CALCULATOR -> CalculatorScreen(
                                                        state = state,
                                                        solved = solved,
                                                        adaptiveState = adaptiveState,
                                                        selectedStationId = selectedStationId,
                                                        editMode = calculatorEditMode,
                                                        onToggleEditMode = vm::toggleCalculatorEditMode,
                                                        onSelectStation = vm::selectStation,
                                                        onUpdateStation = vm::updateStation,
                                                        onChangeStationMode = vm::changeStationMode,
                                                        onStepStation = vm::stepStation,
                                                        onUpdateIncrement = vm::updateIncrement,
                                                        onAddStation = vm::addStation,
                                                        onRemoveStation = vm::removeStation,
                                                        onMoveStation = vm::moveStation,
                                                        onMoveStationTo = vm::moveStationToIndex,
                                                        onToggleUnit = vm::toggleUnit,
                                                        onChangeSplitStrategy = vm::setSplitStrategy,
                                                        onNavigateView = navigateToTab,
                                                        onOpenSettings = {
                                                            editMenuOpen = false
                                                            vm.setSettingsOpen(true)
                                                        },
                                                        multiplayer = multiplayer,
                                                        onOpenSession = openSessionDialog,
                                                        onClaimStation = vm::claimStation
                                                    )
                                                    AppView.INVENTORY -> InventoryScreen(
                                                        state = state,
                                                        adaptiveState = adaptiveState,
                                                        editMode = inventoryEditMode,
                                                        showAddSheet = showAddPlateSheet,
                                                        onDismissAddSheet = { showAddPlateSheet = false },
                                                        onToggleEditMode = vm::toggleInventoryEditMode,
                                                        onUpdatePlates = vm::updatePlates,
                                                        onClearPlates = vm::clearPlates,
                                                        onResetPlates = vm::resetPlates,
                                                        onOpenSettings = {
                                                            editMenuOpen = false
                                                            vm.setSettingsOpen(true)
                                                        },
                                                        multiplayer = multiplayer,
                                                        onOpenSession = openSessionDialog
                                                    )
                                                    AppView.EQUIPMENT -> EquipmentScreen(
                                                        state = state,
                                                        adaptiveState = adaptiveState,
                                                        editMode = equipmentEditMode,
                                                        showAddSheet = showAddEquipmentSheet,
                                                        onDismissAddSheet = { showAddEquipmentSheet = false },
                                                        onToggleEditMode = vm::toggleEquipmentEditMode,
                                                        onUpdateBars = vm::updateBars,
                                                        onUpdateHandles = vm::updateHandles,
                                                        onUpdateStacks = vm::updateStacks,
                                                        multiplayer = multiplayer,
                                                        onOpenSession = openSessionDialog
                                                    )
                                                }
                                                }
                                            }
                                            Spacer(
                                                modifier = Modifier.height(bottomContentSpacerHeight)
                                            )
                                        }
                                    }
                        }
                    }
                }
            }
        },
        backContent = {
            SettingsBoardBackContent(
                state = state,
                onFlipBack = { vm.setSettingsOpen(false) },
                onToggleUnit = vm::toggleUnit,
                onChangeColorMode = vm::setColorMode,
                onExportJson = vm::exportJson,
                onImportJson = vm::importJson,
                onClearAll = vm::clearAll,
                nearbyPermissionsGranted = multiplayer.nearbyPermissionsGranted,
                onNearbyPermissionsUpdated = vm::refreshNearbyPermissions,
                isGuestMode = multiplayer.isGuestSide,
                topInset = boardTopInset,
                bottomPadding = 24.dp,
                modifier = Modifier.fillMaxSize()
            )
        },
        modifier = Modifier.fillMaxSize()
    )
            }

            if (showFloatingBottomBar && !settingsOpen) {
                FloatingPaperBottomBar(
                    activeView = activeView,
                    settingsOpen = settingsOpen,
                    editActive = isEditActive,
                    isEditing = isEditingCurrentTab,
                    onSelectView = navigateToTab,
                    onClickEdit = {
                        if (settingsOpen) vm.setSettingsOpen(false)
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
                useSideAnchor = adaptiveState.useSideNavigationRail
            )

            if (sessionSheetOpen) {
                LocalSessionDialog(
                    multiplayer = multiplayer,
                    appState = state,
                    onDismiss = { sessionSheetOpen = false },
                    onSetDisplayName = vm::setLifterDisplayName,
                    onStartHosting = vm::startHostingSession,
                    onStartDiscovery = vm::startNearbyDiscovery,
                    onStopDiscovery = vm::stopNearbyDiscovery,
                    onJoinSession = vm::joinDiscoveredSession,
                    onLeaveOrEndSession = vm::leaveOrEndSession,
                    onClaimStation = vm::claimStation,
                    onAssignStationOwner = vm::assignStationOwnerByHost,
                    onKickPeer = vm::kickPeer,
                    onPermissionsUpdated = vm::refreshNearbyPermissions
                )
            }
        }
    }
}
