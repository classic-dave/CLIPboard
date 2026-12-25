package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppState
import com.example.data.BarPreset
import com.example.data.CalculatorMode
import com.example.data.ColorMode
import com.example.data.DEFAULT_ENABLED_TYPES
import com.example.data.DumbbellHandlePreset
import com.example.data.EquipmentRules
import com.example.data.ModePreferences
import com.example.data.createDefaultState
import com.example.data.PlateItem
import com.example.data.PlateType
import com.example.data.SplitStrategy
import com.example.data.STATE_VERSION
import com.example.data.StateStorage
import com.example.data.StationConfig
import com.example.data.WeightStackPreset
import com.example.data.WeightUnit
import com.example.data.getFreePresetIdsForMode
import com.example.data.rulesForPreset
import com.example.data.solveAllStations
import com.example.multiplayer.DiscoveredSession
import com.example.multiplayer.LocalSessionCoordinator
import com.example.multiplayer.MultiplayerUiState
import com.example.multiplayer.PeerInfo
import com.example.multiplayer.SessionRole
import com.example.multiplayer.TransportKind
import com.example.ui.adaptive.AdaptiveLayoutState
import com.example.ui.adaptive.FoldablePosture
import com.example.ui.adaptive.WidthTier
import com.example.ui.screens.CalculatorBookLayout
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CalculatorTabletopLayout
import com.example.ui.screens.EquipmentScreen
import com.example.ui.screens.SettingsBoardBackContent
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.ClipboardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipboardRegressionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun twoBarOneDbOneStackState(): AppState = AppState(
        version = STATE_VERSION,
        unit = WeightUnit.LB,
        colorMode = ColorMode.LIGHT,
        splitStrategy = SplitStrategy.BALANCED,
        plates = listOf(
            PlateItem("bmp-45", 45.0, WeightUnit.LB, PlateType.BUMPER, 4, true),
            PlateItem("irn-10", 10.0, WeightUnit.LB, PlateType.IRON, 4, true),
            PlateItem("irn-5", 5.0, WeightUnit.LB, PlateType.IRON, 4, true),
            PlateItem("irn-2.5", 2.5, WeightUnit.LB, PlateType.IRON, 4, true)
        ),
        bars = listOf(
            BarPreset("bar-1", "Bar 1", 45.0, WeightUnit.LB, 0.0),
            BarPreset("bar-2", "Bar 2", 35.0, WeightUnit.LB, 0.0)
        ),
        handles = listOf(
            DumbbellHandlePreset("db-1", "DB Handle", 5.0, WeightUnit.LB, 0.0)
        ),
        stacks = listOf(
            WeightStackPreset("stk-1", "Cable Stack", 10.0, 10.0, 15, 1, WeightUnit.LB, true)
        ),
        modePrefs = mapOf(
            CalculatorMode.BARBELL to ModePreferences(
                increment = 5.0,
                incrementUnit = WeightUnit.LB,
                lastTarget = 135.0,
                skipBumpers = false,
                enabledTypes = DEFAULT_ENABLED_TYPES,
                excludeAtOrAbove = null,
                excludeUnit = WeightUnit.LB,
                activePresetId = "bar-1"
            ),
            CalculatorMode.DUMBBELL to ModePreferences(
                increment = 5.0,
                incrementUnit = WeightUnit.LB,
                lastTarget = 35.0,
                skipBumpers = true,
                enabledTypes = DEFAULT_ENABLED_TYPES + (PlateType.BUMPER to false),
                excludeAtOrAbove = 25.0,
                excludeUnit = WeightUnit.LB,
                activePresetId = "db-1"
            ),
            CalculatorMode.STACK to ModePreferences(
                increment = 10.0,
                incrementUnit = WeightUnit.LB,
                lastTarget = 60.0,
                skipBumpers = true,
                enabledTypes = DEFAULT_ENABLED_TYPES + (PlateType.BUMPER to false),
                excludeAtOrAbove = 25.0,
                excludeUnit = WeightUnit.LB,
                activePresetId = "stk-1"
            )
        ),
        stations = listOf(
            StationConfig(
                id = "st-host",
                label = "Station A",
                mode = CalculatorMode.BARBELL,
                target = 135.0,
                presetId = "bar-1",
                skipBumpers = false,
                enabledTypes = DEFAULT_ENABLED_TYPES,
                excludeAtOrAbove = null,
                excludeUnit = WeightUnit.LB
            ),
            StationConfig(
                id = "st-guest",
                label = "Station B",
                mode = CalculatorMode.STACK,
                target = 60.0,
                presetId = "stk-1",
                skipBumpers = true,
                enabledTypes = DEFAULT_ENABLED_TYPES + (PlateType.BUMPER to false),
                excludeAtOrAbove = 25.0,
                excludeUnit = WeightUnit.LB
            )
        )
    )

    @Test
    fun unfoldedWideScreenCalculatorComposesBarbellAndDumbbellWithoutIntrinsicCrash() {
        val base = twoBarOneDbOneStackState().copy(
            stations = listOf(
                twoBarOneDbOneStackState().stations.first(),
                twoBarOneDbOneStackState().stations.first().copy(
                    id = "st-db",
                    label = "Station B",
                    mode = CalculatorMode.DUMBBELL,
                    target = 35.0,
                    presetId = "db-1"
                )
            )
        )
        val solved = solveAllStations(base)
        val unfoldedState = AdaptiveLayoutState(
            widthTier = WidthTier.MEDIUM,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 720.dp,
            containerHeightDp = 820.dp
        )

        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                CalculatorScreen(
                    state = base,
                    solved = solved,
                    adaptiveState = unfoldedState,
                    selectedStationId = "st-host",
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mode_tab_st-host_barbell").assertExists()
        composeRule.onNodeWithTag("preset_selector_st-host").assertExists()
        composeRule.onNodeWithTag("mode_tab_st-db_dumbbell").assertExists()
        composeRule.onNodeWithTag("preset_selector_st-db").assertDoesNotExist()
    }

    @Test
    fun unfoldedBookAndTabletopLayoutsComposeWithoutCrash() {
        val base = twoBarOneDbOneStackState()
        val solved = solveAllStations(base)

        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                CalculatorBookLayout(
                    state = base,
                    solved = solved,
                    hingeWidth = 12.dp,
                    selectedStationId = "st-host",
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
                CalculatorTabletopLayout(
                    state = base,
                    solved = solved,
                    topPaneMaxHeight = 180.dp,
                    hingeHeight = 16.dp,
                    selectedStationId = "st-host",
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun switchingBetweenTwoBarsAndDumbbellWorksWhenOtherStationUsesOnlyStack() {
        val stateHolder = mutableStateOf(twoBarOneDbOneStackState())
        val hostPeer = PeerInfo("peer-host", "Host", isHost = true, transport = TransportKind.WIFI_LAN)
        val guestPeer = PeerInfo("peer-guest", "Guest", isHost = false, transport = TransportKind.WIFI_LAN)
        val mpState = MultiplayerUiState(
            role = SessionRole.HOSTING,
            localPeerId = "peer-host",
            displayName = "Host",
            sessionId = "sess-1",
            connectedPeers = listOf(hostPeer, guestPeer),
            stationOwners = mapOf("st-host" to hostPeer, "st-guest" to guestPeer)
        )

        val compactAdaptive = AdaptiveLayoutState(
            widthTier = WidthTier.COMPACT,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 412.dp,
            containerHeightDp = 915.dp
        )

        composeRule.setContent {
            val currentState = stateHolder.value
            val solved = remember(currentState) { solveAllStations(currentState) }
            ClipboardTheme(darkTheme = false) {
                CalculatorScreen(
                    state = currentState,
                    solved = solved,
                    adaptiveState = compactAdaptive,
                    selectedStationId = "st-host",
                    onSelectStation = {},
                    onUpdateStation = { sid, tf ->
                        val prev = stateHolder.value
                        val existing = prev.stations.first { it.id == sid }
                        val updated = tf(existing)
                        if (updated.presetId in getFreePresetIdsForMode(prev, updated.mode, sid)) {
                            stateHolder.value = prev.copy(
                                stations = prev.stations.map { if (it.id == sid) updated else it }
                            )
                        }
                    },
                    onChangeStationMode = { sid, mode ->
                        val prev = stateHolder.value
                        val free = getFreePresetIdsForMode(prev, mode, sid)
                        if (free.isNotEmpty()) {
                            stateHolder.value = prev.copy(
                                stations = prev.stations.map {
                                    if (it.id == sid) it.copy(mode = mode, presetId = free.first()) else it
                                }
                            )
                        }
                    },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {},
                    multiplayer = mpState
                )
            }
        }
        composeRule.waitForIdle()

        // Stack tab should be blocked because st-guest uses the only stack; Bar and Dumbbell tabs are free
        composeRule.onNodeWithTag("mode_tab_st-host_stack").assertIsNotEnabled()
        composeRule.onNodeWithTag("mode_tab_st-host_dumbbell").assertIsEnabled()

        // Switch Bar 1 -> Bar 2 inline via StationPresetDropdown
        composeRule.onNodeWithTag("preset_selector_st-host").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("preset_option_st-host_bar-2").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals("bar-2", stateHolder.value.stations.first { it.id == "st-host" }.presetId)

        // Switch Bar -> Dumbbell
        composeRule.onNodeWithTag("mode_tab_st-host_dumbbell").performClick()
        composeRule.waitForIdle()
        assertEquals(CalculatorMode.DUMBBELL, stateHolder.value.stations.first { it.id == "st-host" }.mode)
        assertEquals("db-1", stateHolder.value.stations.first { it.id == "st-host" }.presetId)

        // Switch Dumbbell -> Barbell again
        composeRule.onNodeWithTag("mode_tab_st-host_barbell").assertIsEnabled().performClick()
        composeRule.waitForIdle()
        assertEquals(CalculatorMode.BARBELL, stateHolder.value.stations.first { it.id == "st-host" }.mode)
    }

    @Test
    fun lanCoordinatorAllowsGuestAndHostToSwitchBarsAndDumbbellOverTcp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = StateStorage(ctx)
        var hostState = twoBarOneDbOneStackState().copy(
            // Start Host on stack and Guest on bar-1
            stations = listOf(
                twoBarOneDbOneStackState().stations[1].copy(id = "st-host", label = "Host Stack"),
                twoBarOneDbOneStackState().stations[0].copy(id = "st-guest", label = "Guest Bar")
            )
        )
        var guestObservedState: AppState? = null
        var guestAssignedId: String? = null

        val hostCoord = LocalSessionCoordinator(
            context = ctx,
            storage = storage,
            getPersonalState = { hostState },
            applyHostMutation = { tf ->
                hostState = tf(hostState)
                hostState
            },
            onGuestSnapshotReceived = { _, _ -> },
            onRestoreSoloState = {},
            peerIdOverride = "peer-test-host"
        )
        val guestCoord = LocalSessionCoordinator(
            context = ctx,
            storage = storage,
            getPersonalState = { twoBarOneDbOneStackState() },
            applyHostMutation = { tf -> tf(twoBarOneDbOneStackState()) },
            onGuestSnapshotReceived = { st, aid ->
                guestObservedState = st
                guestAssignedId = aid
            },
            onRestoreSoloState = {},
            peerIdOverride = "peer-test-guest"
        )

        try {
            hostCoord.startHosting("Garage")
            // Wait briefly for ServerSocket bind on IO dispatcher and extract active port via reflection
            val lanField = LocalSessionCoordinator::class.java.getDeclaredField("lan").apply { isAccessible = true }
            val lanTransport = lanField.get(hostCoord)
            val portField = lanTransport.javaClass.getDeclaredField("hostPort").apply { isAccessible = true }
            var boundPort = 0
            val deadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < deadline && boundPort == 0) {
                boundPort = portField.getInt(lanTransport)
                if (boundPort == 0) Thread.sleep(20)
            }
            assertTrue("Expected LAN server socket port > 0", boundPort > 0)

            // Wait for server accept loop to be ready
            shadowOf(android.os.Looper.getMainLooper()).idle()

            // Assign st-guest to the joining guest and connect via localhost TCP
            val sid = hostCoord.uiState.value.sessionId!!
            guestCoord.joinSession(
                DiscoveredSession(
                    sessionId = sid,
                    sessionTitle = "Garage",
                    hostName = "Host",
                    peerCount = 1,
                    openStationCount = 1,
                    lanHost = "127.0.0.1",
                    lanPort = boundPort
                ),
                preferredStationId = "st-guest"
            )

            val joinDeadline = System.currentTimeMillis() + 4000L
            while (System.currentTimeMillis() < joinDeadline &&
                guestCoord.uiState.value.role != SessionRole.CONNECTED_GUEST
            ) {
                Thread.sleep(25)
            }
            assertEquals(SessionRole.CONNECTED_GUEST, guestCoord.uiState.value.role)
            assertEquals("st-guest", guestAssignedId)

            // Guest switches from Bar 1 -> Bar 2 while Host is on Stack
            val stBar2 = guestObservedState!!.stations.first { it.id == "st-guest" }.copy(presetId = "bar-2")
            assertTrue(guestCoord.sendGuestStationUpdate(stBar2))

            val bar2Deadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < bar2Deadline &&
                hostState.stations.first { it.id == "st-guest" }.presetId != "bar-2"
            ) {
                Thread.sleep(25)
            }
            assertEquals("bar-2", hostState.stations.first { it.id == "st-guest" }.presetId)

            // Guest switches Bar 2 -> Dumbbell
            assertTrue(guestCoord.sendGuestChangeMode("st-guest", CalculatorMode.DUMBBELL, "db-1"))
            val dbDeadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < dbDeadline &&
                hostState.stations.first { it.id == "st-guest" }.mode != CalculatorMode.DUMBBELL
            ) {
                Thread.sleep(25)
            }
            assertEquals(CalculatorMode.DUMBBELL, hostState.stations.first { it.id == "st-guest" }.mode)
            assertEquals("db-1", hostState.stations.first { it.id == "st-guest" }.presetId)

            // Guest tries to switch to Host's occupied Stack -> must be rejected cleanly without disconnecting
            assertTrue(guestCoord.sendGuestChangeMode("st-guest", CalculatorMode.STACK, "stk-1"))
            val rejectDeadline = System.currentTimeMillis() + 2000L
            while (System.currentTimeMillis() < rejectDeadline &&
                guestCoord.uiState.value.errorBanner == null
            ) {
                Thread.sleep(25)
            }
            assertEquals(SessionRole.CONNECTED_GUEST, guestCoord.uiState.value.role)
            assertEquals(CalculatorMode.DUMBBELL, hostState.stations.first { it.id == "st-guest" }.mode)

            // Now reverse: Host moves from Stack to Bar 1 and verifies Guest receives it
            hostState = hostState.copy(
                stations = hostState.stations.map {
                    if (it.id == "st-host") it.copy(mode = CalculatorMode.BARBELL, presetId = "bar-1") else it
                }
            )
            hostCoord.onHostStateMutated(hostState)
            val syncDeadline = System.currentTimeMillis() + 3000L
            while (System.currentTimeMillis() < syncDeadline &&
                guestObservedState.let { st -> st == null || st.stations.firstOrNull { it.id == "st-host" }?.mode != CalculatorMode.BARBELL }
            ) {
                Thread.sleep(25)
            }
            assertEquals(
                CalculatorMode.BARBELL,
                guestObservedState?.stations?.firstOrNull { it.id == "st-host" }?.mode
            )
            assertFalse(guestCoord.uiState.value.role != SessionRole.CONNECTED_GUEST)
        } finally {
            guestCoord.shutdown()
            hostCoord.shutdown()
        }
    }

    @Test
    fun defaultStateMatchesAttachedBackupJson() {
        val def = createDefaultState()
        assertEquals(ColorMode.AUTO, def.colorMode)
        assertEquals(WeightUnit.LB, def.unit)
        assertEquals(11, def.plates.size)
        assertEquals(listOf("Straight Bar", "EZ Curl Bar"), def.bars.map { it.name })
        assertEquals(listOf("Adaptabells"), def.handles.map { it.name })
        assertEquals(1.0, def.handles.first().weight, 0.001)
        assertEquals(listOf("Cable Stack"), def.stacks.map { it.name })
        assertEquals(6, def.stacks.first().stackPlateCount)
        assertEquals(2, def.stacks.first().hornCount)
        assertTrue(def.rulesForPreset(CalculatorMode.BARBELL, "bar-33.5").skipBumpers)
        assertEquals(10.0, def.rulesForPreset(CalculatorMode.DUMBBELL, "db-mxv1btey-j6o1").excludeAtOrAbove ?: -1.0, 0.001)
        assertEquals(25.0, def.rulesForPreset(CalculatorMode.STACK, "stk-dual-horn").excludeAtOrAbove ?: -1.0, 0.001)
        assertEquals(1.25, def.rulesForPreset(CalculatorMode.STACK, "stk-dual-horn").increment, 0.001)
        assertEquals(136.0, def.modePrefs.getValue(CalculatorMode.BARBELL).lastTarget, 0.001)
        assertEquals(41.0, def.modePrefs.getValue(CalculatorMode.DUMBBELL).lastTarget, 0.001)
        assertEquals(80.0, def.modePrefs.getValue(CalculatorMode.STACK).lastTarget, 0.001)
        assertEquals(25.0, def.modePrefs.getValue(CalculatorMode.STACK).excludeAtOrAbove ?: -1.0, 0.001)
        assertEquals(1, def.stations.size)
        assertEquals("Station A", def.stations[0].label)
        assertEquals(CalculatorMode.DUMBBELL, def.stations[0].mode)
        assertEquals("db-mxv1btey-j6o1", def.stations[0].presetId)
        assertEquals(41.0, def.stations[0].target, 0.001)
        assertEquals(10.0, def.stations[0].excludeAtOrAbove ?: -1.0, 0.001)
    }

    @Test
    fun nearbyWeightsOffersAchievedOnePoundOffInsteadOfJumpingToNext() {
        val base = createDefaultState().copy(
            stations = listOf(
                StationConfig(
                    id = "st-bar",
                    label = "Station A",
                    mode = CalculatorMode.BARBELL,
                    target = 135.0,
                    presetId = "bar-33.5",
                    skipBumpers = false,
                    enabledTypes = DEFAULT_ENABLED_TYPES,
                    excludeAtOrAbove = null,
                    excludeUnit = WeightUnit.LB
                )
            )
        )
        val res = solveAllStations(base).resultMap.getValue("st-bar")
        assertFalse(res.exact)
        assertEquals(136.0, res.achievedLb, 0.01)
        assertEquals(133.5, res.nearbyLowerLb ?: -1.0, 0.01)
        assertEquals(136.0, res.nearbyHigherLb ?: -1.0, 0.01)
    }

    @Test
    fun settingsBoardBackRendersDirectlyWithoutBackOfBoardChrome() {
        val def = createDefaultState()
        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                SettingsBoardBackContent(
                    state = def,
                    onFlipBack = {},
                    onToggleUnit = {},
                    onChangeColorMode = {},
                    onExportJson = { "{}" },
                    onImportJson = { true to "ok" },
                    onClearAll = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_board_back").assertExists()
        composeRule.onNodeWithTag("settings_flip_back_button").assertExists()
        composeRule.onNodeWithText("Auto").assertExists()
        composeRule.onNodeWithText("Light").assertExists()
        composeRule.onNodeWithText("Dark").assertExists()
    }

    @Test
    fun equipmentScreenHidesRulesButtonShowsPropertiesAndRulesInEditModeAndUnifiedAddSheet() {
        val def = createDefaultState()
        val editModeState = mutableStateOf(false)
        val addSheetState = mutableStateOf(false)
        val barsState = mutableStateOf(def.bars)
        val handlesState = mutableStateOf(def.handles)
        val stacksState = mutableStateOf(def.stacks)
        val compactAdaptive = AdaptiveLayoutState(
            widthTier = WidthTier.COMPACT,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 412.dp,
            containerHeightDp = 915.dp
        )
        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                EquipmentScreen(
                    state = def.copy(
                        bars = barsState.value,
                        handles = handlesState.value,
                        stacks = stacksState.value
                    ),
                    adaptiveState = compactAdaptive,
                    editMode = editModeState.value,
                    showAddSheet = addSheetState.value,
                    onDismissAddSheet = { addSheetState.value = false },
                    onToggleEditMode = { editModeState.value = !editModeState.value },
                    onUpdateBars = { barsState.value = it },
                    onUpdateHandles = { handlesState.value = it },
                    onUpdateStacks = { stacksState.value = it }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Loadable dumbbell handles").assertExists()
        composeRule.onNodeWithText("Custom bars").assertExists()
        composeRule.onNodeWithText("Weight stacks").assertExists()
        composeRule.onNodeWithText("Weight stack machines").assertDoesNotExist()
        composeRule.onNodeWithText("Set the top carriage weight separately", substring = true).assertDoesNotExist()
        // Persistent Rules button is removed
        composeRule.onNodeWithTag("equipment_rules_button").assertDoesNotExist()
        composeRule.onNodeWithText("PROPERTIES").assertDoesNotExist()
        composeRule.onNodeWithText("RULES").assertDoesNotExist()

        // Entering Edit equipment mode immediately displays Properties & Rules subsections without a redundant Done button
        editModeState.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("equipment_done_editing_button").assertDoesNotExist()
        composeRule.onNodeWithText("Done editing").assertDoesNotExist()
        assertEquals(4, composeRule.onAllNodesWithText("PROPERTIES").fetchSemanticsNodes().size)
        assertEquals(4, composeRule.onAllNodesWithText("RULES").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("equipment_edit_card_bar-33.5").assertExists()
        composeRule.onNodeWithTag("equipment_edit_card_bar-14").assertExists()
        composeRule.onNodeWithTag("equipment_edit_card_db-mxv1btey-j6o1").assertExists()
        composeRule.onNodeWithTag("equipment_edit_card_stk-dual-horn").assertExists()

        // Opening unified Add Equipment sheet shows split pill and switches fields dynamically
        editModeState.value = false
        addSheetState.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_equipment_type_handle").assertIsDisplayed()
        composeRule.onNodeWithTag("add_equipment_type_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("add_equipment_type_stack").assertIsDisplayed()
        composeRule.onNodeWithText("Collars per DB (lb)").assertExists()

        composeRule.onNodeWithTag("add_equipment_type_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Collar pair (lb)").assertExists()

        composeRule.onNodeWithTag("add_equipment_type_stack").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Top layer (lb)").assertExists()
        composeRule.onNodeWithText("Each layer (lb)").assertExists()
        composeRule.onNodeWithText("Horns").assertExists()

        composeRule.onNodeWithTag("confirm_add_equipment_button").performClick()
        composeRule.waitForIdle()
        assertEquals(2, stacksState.value.size)
        assertFalse(addSheetState.value)
    }

    @Test
    fun perEquipmentRulesPersistIndependentlyAcrossJsonRoundTrip() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val storage = StateStorage(ctx)
        val customRules = EquipmentRules(
            increment = 10.0,
            incrementUnit = WeightUnit.LB,
            skipBumpers = true,
            enabledTypes = DEFAULT_ENABLED_TYPES + (PlateType.BUMPER to false),
            excludeAtOrAbove = 25.0,
            excludeUnit = WeightUnit.LB
        )
        val base = createDefaultState()
        val modified = base.copy(
            bars = base.bars.map { if (it.id == "bar-14") it.copy(rules = customRules) else it }
        )

        val restored = storage.mergeValidJson(storage.toJson(modified))
        val ezRules = restored.rulesForPreset(CalculatorMode.BARBELL, "bar-14")
        val straightRules = restored.rulesForPreset(CalculatorMode.BARBELL, "bar-33.5")

        assertEquals(10.0, ezRules.increment, 0.001)
        assertTrue(ezRules.skipBumpers)
        assertEquals(25.0, ezRules.excludeAtOrAbove ?: -1.0, 0.001)

        // Straight Bar keeps its independent rule from the default backup
        assertEquals(2.5, straightRules.increment, 0.001)
        assertTrue(straightRules.skipBumpers)
        assertEquals(null, straightRules.excludeAtOrAbove)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1200dp")
    fun targetWeightNumericFieldDisplaysFullTextAndPlateSteppersAlignUniformly() {
        val def = createDefaultState()
        val stateHolder = mutableStateOf(
            def.copy(
                stations = listOf(
                    def.stations.first().copy(
                        mode = CalculatorMode.BARBELL,
                        presetId = "bar-33.5",
                        target = 136.0,
                        skipBumpers = false,
                        enabledTypes = DEFAULT_ENABLED_TYPES,
                        excludeAtOrAbove = null
                    )
                )
            )
        )
        val compactAdaptive = AdaptiveLayoutState(
            widthTier = WidthTier.COMPACT,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 412.dp,
            containerHeightDp = 1200.dp
        )
        composeRule.setContent {
            val st = stateHolder.value
            val solved = remember(st) { solveAllStations(st) }
            ClipboardTheme(darkTheme = true) {
                CalculatorScreen(
                    state = st,
                    solved = solved,
                    adaptiveState = compactAdaptive,
                    selectedStationId = st.stations.first().id,
                    onSelectStation = {},
                    onUpdateStation = { sid, tf ->
                        stateHolder.value = stateHolder.value.copy(
                            stations = stateHolder.value.stations.map { if (it.id == sid) tf(it) else it }
                        )
                    },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()

        val stationId = stateHolder.value.stations.first().id

        fun assertTargetTextFitsWithoutOverflow(expected: String) {
            val textNode = composeRule.onNode(
                hasSetTextAction() and hasAnyAncestor(hasTestTag("target_input_$stationId")),
                useUnmergedTree = true
            )
            textNode.assertExists()
            val sem = textNode.fetchSemanticsNode()
            val editable = sem.config[SemanticsProperties.EditableText].text
            assertEquals(expected, editable)
            val layouts = mutableListOf<TextLayoutResult>()
            sem.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
            assertTrue("Expected text layout result for '$expected'", layouts.isNotEmpty())
            val layout = layouts.first()
            assertFalse("Text '$expected' overflowed horizontally", layout.didOverflowWidth)
            assertTrue(
                "TextField node width (${sem.boundsInRoot.width}px) must exceed text width (${layout.size.width}px, lineRight=${layout.getLineRight(0)}px)",
                sem.boundsInRoot.width >= layout.size.width && sem.boundsInRoot.width >= layout.getLineRight(0)
            )
        }

        // Initial 136 lb default target must render fully without vanishing or clipping
        assertTargetTextFitsWithoutOverflow("136")

        // Verify all plate breakdown steppers share the exact same horizontal alignment despite 90 lb / 10 lb / 2.5 lb widths
        val initialEntries = solveAllStations(stateHolder.value).resultMap.getValue(stationId).entries
        assertTrue("Expected at least 3 plate rows for 136 lb", initialEntries.size >= 3)
        val decLefts = initialEntries.map { entry ->
            composeRule.onNodeWithTag("plate_dec_${stationId}_${entry.plateId}", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot.left
        }
        val incRights = initialEntries.map { entry ->
            composeRule.onNodeWithTag("plate_inc_${stationId}_${entry.plateId}", useUnmergedTree = true)
                .fetchSemanticsNode()
                .boundsInRoot.right
        }
        decLefts.forEach { left ->
            assertTrue("Plate '-' buttons must share horizontal alignment: $decLefts", abs(left - decLefts.first()) < 2f)
        }
        incRights.forEach { right ->
            assertTrue("Plate '+' buttons must share horizontal alignment: $incRights", abs(right - incRights.first()) < 2f)
        }
        val inputBounds = composeRule.onNodeWithTag("target_input_$stationId", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val stepperCenterX = (decLefts.first() + incRights.first()) / 2f
        val containerCenterX = (inputBounds.left + inputBounds.right) / 2f
        assertTrue(
            "Stepper center ($stepperCenterX) should sit near horizontal center ($containerCenterX)",
            abs(stepperCenterX - containerCenterX) < 4f
        )

        // Transition target to 138.5 lb (5 chars with decimal) and verify zero clipping
        val existingStation = stateHolder.value.stations.first()
        stateHolder.value = stateHolder.value.copy(
            stations = listOf(existingStation.copy(target = 138.5))
        )
        composeRule.waitForIdle()
        assertTargetTextFitsWithoutOverflow("138.5")

        // Transition back to 136 lb and ensure it stays visible and unclipped
        stateHolder.value = stateHolder.value.copy(
            stations = listOf(existingStation.copy(target = 136.0))
        )
        composeRule.waitForIdle()
        assertTargetTextFitsWithoutOverflow("136")
    }

    @Test
    fun maxPlateLimitIncludesEqualWeightAndExcludesHeavierPlates() {
        val state = twoBarOneDbOneStackState().copy(
            plates = listOf(
                PlateItem("irn-45", 45.0, WeightUnit.LB, PlateType.IRON, 2, true),
                PlateItem("irn-25", 25.0, WeightUnit.LB, PlateType.IRON, 2, true),
                PlateItem("irn-5", 5.0, WeightUnit.LB, PlateType.IRON, 8, true)
            ),
            stations = listOf(
                StationConfig(
                    id = "st-max",
                    label = "Station A",
                    mode = CalculatorMode.BARBELL,
                    target = 95.0,
                    presetId = "bar-1",
                    skipBumpers = false,
                    enabledTypes = DEFAULT_ENABLED_TYPES,
                    excludeAtOrAbove = 25.0,
                    excludeUnit = WeightUnit.LB
                )
            )
        )

        // 45 lb bar + 25 lb plate per side = 95 lb: 25 lb plate MUST be allowed when Max plate = 25 lb
        val match25 = solveAllStations(state).resultMap.getValue("st-max")
        assertTrue(match25.exact)
        assertTrue("Expected 25 lb plate to be used when max plate is 25 lb", match25.usedByPlateId.containsKey("irn-25"))

        // 135 lb target with Max plate = 25 lb MUST NOT use the 45 lb plate
        val heavierState = state.copy(
            stations = listOf(state.stations.first().copy(target = 135.0))
        )
        val match135 = solveAllStations(heavierState).resultMap.getValue("st-max")
        assertFalse("Expected 45 lb plate to be excluded when max plate is 25 lb", match135.usedByPlateId.containsKey("irn-45"))
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1200dp")
    fun stackSchematicTapMovesPinAndReplacesPinChartDrawer() {
        val base = createDefaultState()
        val stackStation = StationConfig(
            id = "st-stack",
            label = "Cable Station",
            mode = CalculatorMode.STACK,
            target = 10.0,
            presetId = base.stacks.first().id,
            skipBumpers = true,
            enabledTypes = DEFAULT_ENABLED_TYPES + (PlateType.BUMPER to false),
            excludeAtOrAbove = 25.0,
            excludeUnit = WeightUnit.LB,
            allowStackMicro = true,
            includeCollars = false,
            preferStackPins = true
        )
        val stateHolder = mutableStateOf(base.copy(stations = listOf(stackStation)))
        val compactAdaptive = AdaptiveLayoutState(
            widthTier = WidthTier.COMPACT,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 412.dp,
            containerHeightDp = 1200.dp
        )

        composeRule.setContent {
            val st = stateHolder.value
            val solved = remember(st) { solveAllStations(st) }
            ClipboardTheme(darkTheme = false) {
                CalculatorScreen(
                    state = st,
                    solved = solved,
                    adaptiveState = compactAdaptive,
                    selectedStationId = "st-stack",
                    onSelectStation = {},
                    onUpdateStation = { sid, tf ->
                        stateHolder.value = stateHolder.value.copy(
                            stations = stateHolder.value.stations.map { if (it.id == sid) tf(it) else it }
                        )
                    },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Stack pin chart", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("NO PIN").assertExists()
        composeRule.onNodeWithText("PIN #0").assertDoesNotExist()
        composeRule.onNodeWithText("Stack pin #0", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("No extra plates needed").assertDoesNotExist()
        composeRule.onNodeWithText("Tap stack to set pin").assertExists()
        // Default 6-plate stack renders completely on first load with no expand toggle needed
        composeRule.onNodeWithTag("stack_expand_toggle_st-stack", useUnmergedTree = true).assertDoesNotExist()

        // Tap near the bottom of the 6-plate stack canvas to select the bottom plates in one tap
        composeRule.onNodeWithTag("stack_pin_canvas_st-stack", useUnmergedTree = true).performTouchInput {
            click(Offset(center.x, bottom - height * 0.10f))
        }
        composeRule.waitForIdle()
        val updated = stateHolder.value.stations.first()
        assertTrue("Expected direct bottom pin >= 5 on 6-plate stack, was ${updated.manualPinIndex}", (updated.manualPinIndex ?: 0) >= 5)
        assertTrue("Expected target > 10 lb after moving pin down", updated.target > 10.0)
        composeRule.onNodeWithText("NO PIN").assertDoesNotExist()
        composeRule.onNodeWithText("Stack pin #${updated.manualPinIndex}", substring = true).assertExists()
        composeRule.onNodeWithText("Tap stack to move pin").assertExists()

        // Tap top block region to remove pin (pin #0)
        composeRule.onNodeWithTag("stack_pin_canvas_st-stack", useUnmergedTree = true).performTouchInput {
            click(Offset(center.x, top + height * 0.14f))
        }
        composeRule.waitForIdle()
        val reset = stateHolder.value.stations.first()
        assertEquals(0, reset.manualPinIndex)
        assertEquals(10.0, reset.target, 0.01)
        composeRule.onNodeWithText("NO PIN").assertExists()
        composeRule.onNodeWithText("Stack pin #0", substring = true).assertDoesNotExist()
    }

    @Test
    fun cancelEditingRevertsUnsavedChangesAcrossTabs() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val vm = com.example.ui.ClipboardViewModel(app)
        val initialPlates = vm.state.value.plates
        val initialBars = vm.state.value.bars
        val initialStations = vm.state.value.stations

        // Inventory cancel restores plates
        vm.toggleInventoryEditMode()
        vm.updatePlates(initialPlates.drop(1))
        assertEquals(initialPlates.size - 1, vm.state.value.plates.size)
        vm.cancelInventoryEditMode()
        assertFalse(vm.inventoryEditMode.value)
        assertEquals(initialPlates.size, vm.state.value.plates.size)

        // Equipment cancel restores bars
        vm.toggleEquipmentEditMode()
        vm.updateBars(initialBars.mapIndexed { idx, b -> if (idx == 0) b.copy(name = "Temp Bar") else b })
        assertEquals("Temp Bar", vm.state.value.bars.first().name)
        vm.cancelEquipmentEditMode()
        assertFalse(vm.equipmentEditMode.value)
        assertEquals(initialBars.first().name, vm.state.value.bars.first().name)

        // Calculator cancel restores stations
        vm.toggleCalculatorEditMode()
        vm.updateStation(initialStations.first().id) { it.copy(label = "Renamed Station") }
        assertEquals("Renamed Station", vm.state.value.stations.first().label)
        vm.cancelCalculatorEditMode()
        assertFalse(vm.calculatorEditMode.value)
        assertEquals(initialStations.first().label, vm.state.value.stations.first().label)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h1200dp")
    fun tallStackShowsExpandArrowToRevealAllPlatesInOneTap() {
        val base = twoBarOneDbOneStackState()
        val tallStation = base.stations.first { it.id == "st-guest" }.copy(
            id = "st-tall",
            target = 10.0,
            manualPinIndex = 0
        )
        val stateHolder = mutableStateOf(base.copy(stations = listOf(tallStation)))
        val compactAdaptive = AdaptiveLayoutState(
            widthTier = WidthTier.COMPACT,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 412.dp,
            containerHeightDp = 1200.dp
        )

        composeRule.setContent {
            val st = stateHolder.value
            val solved = remember(st) { solveAllStations(st) }
            ClipboardTheme(darkTheme = false) {
                CalculatorScreen(
                    state = st,
                    solved = solved,
                    adaptiveState = compactAdaptive,
                    selectedStationId = "st-tall",
                    onSelectStation = {},
                    onUpdateStation = { sid, tf ->
                        stateHolder.value = stateHolder.value.copy(
                            stations = stateHolder.value.stations.map { if (it.id == sid) tf(it) else it }
                        )
                    },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Tall 15-plate stack offers a sliding toggle switch instead of a dropdown-style pill
        composeRule.onNodeWithTag("stack_expand_toggle_st-tall", useUnmergedTree = true)
            .assertIsDisplayed()
            .assertIsOff()
        composeRule.onNodeWithText("All 15").assertExists()
        composeRule.onNodeWithText("Show all 15").assertDoesNotExist()

        // Toggling on expands all 15 plates in one tap
        composeRule.onNodeWithTag("stack_expand_toggle_st-tall", useUnmergedTree = true).performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("stack_expand_toggle_st-tall", useUnmergedTree = true).assertIsOn()

        // Tapping near bottom of expanded stack selects bottom plate (#13-#15) immediately
        composeRule.onNodeWithTag("stack_pin_canvas_st-tall", useUnmergedTree = true).performTouchInput {
            click(Offset(center.x, bottom - height * 0.08f))
        }
        composeRule.waitForIdle()
        val selectedPin = stateHolder.value.stations.first().manualPinIndex ?: 0
        assertTrue("Expected bottom pin >= 13 after expanding 15-plate stack, was $selectedPin", selectedPin >= 13)
    }

    @Test
    fun settingsShowsNearbyP2pControlsWhenDeclinedAndStatusWhenEnabled() {
        val def = createDefaultState()
        val grantedState = mutableStateOf(false)
        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                SettingsBoardBackContent(
                    state = def,
                    onFlipBack = {},
                    onToggleUnit = {},
                    onChangeColorMode = {},
                    onExportJson = { "{}" },
                    onImportJson = { true to "ok" },
                    onClearAll = {},
                    nearbyPermissionsGranted = grantedState.value
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Nearby P2P sharing").assertExists()
        composeRule.onNodeWithTag("settings_enable_nearby_button").assertExists()
        composeRule.onNodeWithTag("settings_app_settings_button").assertExists()

        grantedState.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_nearby_status").assertExists()
        composeRule.onNodeWithTag("settings_enable_nearby_button").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w840dp-h412dp")
    fun sideRailMatchesMoreButtonWidthAndPreventsLabelClipping() {
        composeRule.setContent {
            ClipboardTheme(darkTheme = true) {
                com.example.ui.components.ClipboardSideRail(
                    activeView = com.example.data.AppView.EQUIPMENT,
                    settingsOpen = false,
                    editActive = false,
                    isEditing = false,
                    isCompactHeight = true,
                    onSelectView = {},
                    onClickEdit = {}
                )
            }
        }
        composeRule.waitForIdle()

        val invNode = composeRule.onNodeWithTag("nav_rail_inventory", useUnmergedTree = true).fetchSemanticsNode()
        val eqNode = composeRule.onNodeWithTag("nav_rail_equipment", useUnmergedTree = true).fetchSemanticsNode()
        val moreNode = composeRule.onNodeWithTag("nav_rail_edit", useUnmergedTree = true).fetchSemanticsNode()
        val eqTextNode = composeRule.onNodeWithText("Equipment", useUnmergedTree = true).fetchSemanticsNode()

        // More circle must match the outer width of the pill container (inner tab width + 2*5dp padding)
        val density = composeRule.density.density
        val expectedRailOuterW = eqNode.boundsInRoot.width + (10f * density)
        assertTrue(
            "More circle width (${moreNode.boundsInRoot.width}px) should match pill width (${expectedRailOuterW}px)",
            abs(moreNode.boundsInRoot.width - expectedRailOuterW) < 2f
        )
        assertTrue(
            "More circle must be square (w=${moreNode.boundsInRoot.width}, h=${moreNode.boundsInRoot.height})",
            abs(moreNode.boundsInRoot.width - moreNode.boundsInRoot.height) < 2f
        )
        // Compact side rail items must be taller-than-wide vertical pills matching portrait bar spacing (5dp pad, 2dp gap, 10dp to More)
        assertTrue("Equipment item width too narrow: ${eqNode.boundsInRoot.width}", eqNode.boundsInRoot.width >= 70f * density)
        assertTrue("Equipment item should be taller than wide: w=${eqNode.boundsInRoot.width}, h=${eqNode.boundsInRoot.height}", eqNode.boundsInRoot.height > eqNode.boundsInRoot.width)
        val itemGap = eqNode.boundsInRoot.top - invNode.boundsInRoot.bottom
        assertTrue("Item gap should match portrait 2dp: $itemGap", abs(itemGap - 2f * density) < 2f)
        val pillToMoreGap = moreNode.boundsInRoot.top - (eqNode.boundsInRoot.bottom + 5f * density)
        assertTrue("Pill-to-More gap should match portrait 10dp: $pillToMoreGap", abs(pillToMoreGap - 10f * density) < 2f)
        // Equipment label must sit cleanly inside the inner pill bounds (note: Robolectric stubs text height to 34px)
        val padLeft = eqTextNode.boundsInRoot.left - eqNode.boundsInRoot.left
        val padRight = eqNode.boundsInRoot.right - eqTextNode.boundsInRoot.right
        val padTop = eqTextNode.boundsInRoot.top - eqNode.boundsInRoot.top
        val padBottom = eqNode.boundsInRoot.bottom - eqTextNode.boundsInRoot.bottom
        assertTrue("Equipment left margin too tight: $padLeft", padLeft >= 4f * density)
        assertTrue("Equipment right margin too tight: $padRight", padRight >= 4f * density)
        assertTrue("Equipment top margin too tight: $padTop", padTop >= 4f * density)
        assertTrue("Equipment bottom margin too tight: $padBottom", padBottom >= 4f * density)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w960dp-h720dp")
    fun foldableWideSideRailUsesTallerConcentricVerticalPills() {
        composeRule.setContent {
            ClipboardTheme(darkTheme = true) {
                com.example.ui.components.ClipboardSideRail(
                    activeView = com.example.data.AppView.CALCULATOR,
                    settingsOpen = false,
                    editActive = false,
                    isEditing = false,
                    isCompactHeight = false,
                    onSelectView = {},
                    onClickEdit = {}
                )
            }
        }
        composeRule.waitForIdle()

        val calcNode = composeRule.onNodeWithTag("nav_rail_calculator", useUnmergedTree = true).fetchSemanticsNode()
        val moreNode = composeRule.onNodeWithTag("nav_rail_edit", useUnmergedTree = true).fetchSemanticsNode()
        val density = composeRule.density.density

        assertTrue("Regular rail item width should be 74dp: ${calcNode.boundsInRoot.width}", abs(calcNode.boundsInRoot.width - 74f * density) < 2f)
        assertTrue("Regular rail item height should be 84dp: ${calcNode.boundsInRoot.height}", abs(calcNode.boundsInRoot.height - 84f * density) < 2f)
        assertTrue("More circle should match 84dp outer rail width: ${moreNode.boundsInRoot.width}", abs(moreNode.boundsInRoot.width - 84f * density) < 2f)
    }

    @Test
    fun fourByThreeFoldableUsesBottomBarWhileCompactLandscapeUsesSideRail() {
        val foldable4x3 = AdaptiveLayoutState(
            widthTier = WidthTier.EXPANDED,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 960.dp,
            containerHeightDp = 720.dp
        )
        assertFalse("4:3 unfolded foldable should use the floating bottom bar", foldable4x3.useSideNavigationRail)

        val tabletLandscape = foldable4x3.copy(widthTier = WidthTier.LARGE, containerWidthDp = 1280.dp, containerHeightDp = 800.dp)
        assertFalse("Tall wide tablet should use the floating bottom bar", tabletLandscape.useSideNavigationRail)

        val landscapePhone = foldable4x3.copy(isCompactHeight = true, containerWidthDp = 840.dp, containerHeightDp = 412.dp)
        assertTrue("Compact-height landscape phone should use the vertical side rail", landscapePhone.useSideNavigationRail)

        val narrowSplit = landscapePhone.copy(widthTier = WidthTier.COMPACT, containerWidthDp = 480.dp, containerHeightDp = 412.dp)
        assertFalse("Narrow compact-height split should keep the bottom bar", narrowSplit.useSideNavigationRail)

        val zFoldStackedSplit = foldable4x3.copy(widthTier = WidthTier.MEDIUM, containerWidthDp = 750.dp, containerHeightDp = 440.dp)
        assertTrue("Z Fold stacked split screen should use the vertical side rail", zFoldStackedSplit.useSideNavigationRail)

        val shortWideMultiCol = AdaptiveLayoutState(
            widthTier = WidthTier.MEDIUM,
            isCompactHeight = false,
            posture = FoldablePosture.STANDARD,
            isSeparatingHinge = false,
            hingeBoundsDp = null,
            containerWidthDp = 750.dp,
            containerHeightDp = 500.dp
        )
        assertTrue("480-559dp tall wide split screen should still use vertical side rail", shortWideMultiCol.useSideNavigationRail)
        assertTrue("480-559dp tall wide split screen should keep 2-column capability", shortWideMultiCol.isMultiColumnCapable)

        // Two-column mode triggers at 4:3 and stays on for anything wider, regardless of height.
        assertTrue("Exact 4:3 (960x720) should use 2 columns", foldable4x3.isMultiColumnCapable)
        assertTrue("Wider tablet (1280x800) should use 2 columns", tabletLandscape.isMultiColumnCapable)
        assertTrue("Landscape phone (840x412) should use 2 columns", landscapePhone.isMultiColumnCapable)
        assertTrue("Reduced-height split screen (750x440) should stay in 2 columns", zFoldStackedSplit.isMultiColumnCapable)
        assertTrue(
            "Very short split screen (750x300) should stay in 2 columns",
            zFoldStackedSplit.copy(containerHeightDp = 300.dp).isMultiColumnCapable
        )
        assertTrue(
            "Compact-width 4:3 window (480x360) should use 2 columns",
            narrowSplit.copy(containerWidthDp = 480.dp, containerHeightDp = 360.dp).isMultiColumnCapable
        )
        assertFalse(
            "Slightly narrower than 4:3 (480x412) should use 1 column",
            narrowSplit.isMultiColumnCapable
        )
        assertFalse(
            "Square inner screen (720x720) should use 1 column",
            shortWideMultiCol.copy(containerWidthDp = 720.dp, containerHeightDp = 720.dp).isMultiColumnCapable
        )
        assertFalse(
            "Portrait phone (412x892) should use 1 column",
            narrowSplit.copy(containerWidthDp = 412.dp, containerHeightDp = 892.dp).isMultiColumnCapable
        )
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp")
    fun modeTabsSlideSmoothlyBetweenDumbbellBarAndStack() {
        val state = createDefaultState()
        val solved = solveAllStations(state)
        val currentMode = mutableStateOf(CalculatorMode.BARBELL)
        val selectedStation = state.stations.first()

        composeRule.setContent {
            ClipboardTheme(darkTheme = true) {
                CalculatorScreen(
                    state = state.copy(stations = listOf(selectedStation.copy(mode = currentMode.value))),
                    solved = solved,
                    adaptiveState = AdaptiveLayoutState(
                        widthTier = WidthTier.COMPACT,
                        isCompactHeight = false,
                        posture = FoldablePosture.STANDARD,
                        isSeparatingHinge = false,
                        hingeBoundsDp = null,
                        containerWidthDp = 412.dp,
                        containerHeightDp = 892.dp
                    ),
                    selectedStationId = selectedStation.id,
                    editMode = false,
                    onToggleEditMode = {},
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, m -> currentMode.value = m },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onMoveStationTo = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {},
                    onOpenSettings = {},
                    multiplayer = MultiplayerUiState(),
                    onOpenSession = {},
                    onClaimStation = {}
                )
            }
        }
        composeRule.waitForIdle()

        val initialFraction = composeRule.onNodeWithTag("mode_tab_sliding_indicator_${selectedStation.id}", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.screens.ModeTabIndicatorFractionKey]
        assertEquals("Barbell mode should start at tab index 1", 1f, initialFraction, 0.01f)

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("mode_tab_${selectedStation.id}_stack").performClick()
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()
        val midFraction = composeRule.onNodeWithTag("mode_tab_sliding_indicator_${selectedStation.id}", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.screens.ModeTabIndicatorFractionKey]
        assertTrue("Mode underline should be sliding between Barbell (1f) and Stack (2f), got $midFraction", midFraction > 1.05f && midFraction < 1.95f)

        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val finalFraction = composeRule.onNodeWithTag("mode_tab_sliding_indicator_${selectedStation.id}", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.screens.ModeTabIndicatorFractionKey]
        assertEquals("Stack mode should finish at tab index 2", 2f, finalFraction, 0.01f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp")
    fun bottomBarAndSideRailIndicatorsSlideSmoothlyBetweenTabs() {
        val activeView = mutableStateOf(com.example.data.AppView.CALCULATOR)
        composeRule.setContent {
            ClipboardTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.FloatingPaperBottomBar(
                        activeView = activeView.value,
                        settingsOpen = false,
                        editActive = false,
                        onSelectView = { activeView.value = it },
                        onClickEdit = {}
                    )
                    com.example.ui.components.ClipboardSideRail(
                        activeView = activeView.value,
                        settingsOpen = false,
                        editActive = false,
                        isCompactHeight = true,
                        onSelectView = { activeView.value = it },
                        onClickEdit = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val initialBottomLeft = composeRule.onNodeWithTag("nav_bottom_active_pill", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val initialRailTop = composeRule.onNodeWithTag("nav_rail_active_pill", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

        composeRule.onNodeWithTag("nav_tab_equipment").performClick()
        composeRule.waitForIdle()

        val eqTabLeft = composeRule.onNodeWithTag("nav_tab_equipment", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val eqRailTop = composeRule.onNodeWithTag("nav_rail_equipment", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top
        val finalBottomLeft = composeRule.onNodeWithTag("nav_bottom_active_pill", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        val finalRailTop = composeRule.onNodeWithTag("nav_rail_active_pill", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top

        assertTrue("Bottom pill should slide right from $initialBottomLeft to $eqTabLeft (got $finalBottomLeft)", finalBottomLeft > initialBottomLeft && abs(finalBottomLeft - eqTabLeft) < 2f)
        assertTrue("Rail pill should slide down from $initialRailTop to $eqRailTop (got $finalRailTop)", finalRailTop > initialRailTop && abs(finalRailTop - eqRailTop) < 2f)
    }

    @Test
    fun mainActivityLaunchesInImmersiveModeAndHidesStatusBar() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        activity.applyImmersiveMode()
        val insetsController = androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        assertEquals(
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE,
            insetsController.systemBarsBehavior
        )
        controller.pause().stop().destroy()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp")
    fun stackPinSlidesSmoothlyBetweenPlatesAndFadesWhenRemoved() {
        val state = createDefaultState()
        val stackPreset = state.stacks.first()
        val pinState = mutableStateOf(2)

        val baseStation = state.stations.first()
        composeRule.setContent {
            val result = com.example.data.StationResult(
                stationId = "stack-slide-test",
                station = baseStation.copy(
                    id = "stack-slide-test",
                    label = "Cable Stack",
                    mode = CalculatorMode.STACK,
                    presetId = stackPreset.id,
                    target = 0.0
                ),
                targetLb = 0.0,
                baseWeightLb = 0.0,
                achievedLb = 0.0,
                deltaLb = 0.0,
                exact = true,
                underBase = false,
                multiplier = 1,
                baseLabel = "Top block",
                entries = emptyList(),
                usedByPlateId = emptyMap(),
                stackInfo = com.example.data.StackBreakdown(
                    preset = stackPreset,
                    pinIndex = pinState.value,
                    topLayerLb = 10.0,
                    stackPlateLb = 10.0,
                    stackSubtotalLb = 10.0 + pinState.value * 10.0,
                    hornCount = stackPreset.hornCount,
                    hornSubtotalLb = 0.0,
                    microSubtotalLb = 0.0
                )
            )
            ClipboardTheme(darkTheme = true) {
                com.example.ui.components.EquipmentSchematic(
                    result = result,
                    unit = WeightUnit.LB,
                    compact = false,
                    onSelectPin = { pinState.value = it }
                )
            }
        }
        composeRule.waitForIdle()

        val initialPos = composeRule.onNodeWithTag("stack_pin_canvas_stack-slide-test", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.components.StackPinAnimatedPositionKey]
        assertEquals("Pin should start at slot 2", 2f, initialPos, 0.01f)

        composeRule.mainClock.autoAdvance = false
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { pinState.value = 6 }
        composeRule.mainClock.advanceTimeBy(180L)
        composeRule.waitForIdle()
        val midNode = composeRule.onNodeWithTag("stack_pin_canvas_stack-slide-test", useUnmergedTree = true).fetchSemanticsNode()
        val midPos = midNode.config[com.example.ui.components.StackPinAnimatedPositionKey]
        assertTrue("Pin should slide smoothly between 2 and 6, got $midPos", midPos > 2.2f && midPos < 5.8f)

        composeRule.mainClock.advanceTimeBy(320L)
        composeRule.waitForIdle()
        val finalPos = composeRule.onNodeWithTag("stack_pin_canvas_stack-slide-test", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.components.StackPinAnimatedPositionKey]
        assertEquals("Pin should land at slot 6", 6f, finalPos, 0.01f)

        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { pinState.value = 0 }
        composeRule.mainClock.advanceTimeBy(400L)
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val clearedPos = composeRule.onNodeWithTag("stack_pin_canvas_stack-slide-test", useUnmergedTree = true)
            .fetchSemanticsNode().config[com.example.ui.components.StackPinAnimatedPositionKey]
        assertEquals("Pin should fade out to 0 when removed", 0f, clearedPos, 0.01f)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w700dp-h520dp")
    fun plateOptionsAutoExpandsInTwoColumnAndCollapsesInSingleColumnWithoutClipping() {
        val def = createDefaultState()
        val stackStation = def.stations.first().copy(
            mode = CalculatorMode.STACK,
            presetId = "stk-dual-horn",
            target = 80.0,
            excludeAtOrAbove = 25.0
        )
        val state = def.copy(stations = listOf(stackStation))
        val solved = solveAllStations(state)
        val isTwoCol = mutableStateOf(true)

        composeRule.setContent {
            val adaptive = AdaptiveLayoutState(
                widthTier = if (isTwoCol.value) WidthTier.MEDIUM else WidthTier.COMPACT,
                isCompactHeight = false,
                posture = FoldablePosture.STANDARD,
                isSeparatingHinge = false,
                hingeBoundsDp = null,
                containerWidthDp = if (isTwoCol.value) 720.dp else 412.dp,
                containerHeightDp = 520.dp
            )
            ClipboardTheme(darkTheme = true) {
                CalculatorScreen(
                    state = state,
                    solved = solved,
                    adaptiveState = adaptive,
                    selectedStationId = stackStation.id,
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Two-column mode auto-expands Plate Options and never clips the bottom stack option.
        val rowBounds = composeRule.onNodeWithTag("station_two_col_row_${stackStation.id}", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val preferPinsBounds = composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Prefer stack pins checkbox (${preferPinsBounds.bottom}) must stay inside two-column row (${rowBounds.bottom})",
            preferPinsBounds.bottom <= rowBounds.bottom + 1f
        )

        // Switching to single-column collapses Plate Options regardless of previous state.
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { isTwoCol.value = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertDoesNotExist()

        // Manually expand in single-column, then verify switching back to two-column auto-expands,
        // and returning to single-column always collapses again.
        composeRule.onNodeWithTag("plate_options_toggle_${stackStation.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertExists()

        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { isTwoCol.value = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertExists()
        // Collapse manually in two-column, then switch to single-column and back to two-column.
        composeRule.onNodeWithTag("plate_options_toggle_${stackStation.id}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertDoesNotExist()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { isTwoCol.value = false }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertDoesNotExist()
        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { isTwoCol.value = true }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("plate_options_prefer_stack_pins_${stackStation.id}", useUnmergedTree = true)
            .assertExists()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w412dp-h892dp")
    fun weightInputSelectsAllTextWhenFocused() {
        val state = createDefaultState()
        val solved = solveAllStations(state)
        val stationId = state.stations.first().id

        composeRule.setContent {
            ClipboardTheme(darkTheme = false) {
                CalculatorScreen(
                    state = state,
                    solved = solved,
                    adaptiveState = AdaptiveLayoutState(
                        widthTier = WidthTier.COMPACT,
                        isCompactHeight = false,
                        posture = FoldablePosture.STANDARD,
                        isSeparatingHinge = false,
                        hingeBoundsDp = null,
                        containerWidthDp = 412.dp,
                        containerHeightDp = 892.dp
                    ),
                    selectedStationId = stationId,
                    onSelectStation = {},
                    onUpdateStation = { _, _ -> },
                    onChangeStationMode = { _, _ -> },
                    onStepStation = { _, _ -> },
                    onUpdateIncrement = { _, _, _ -> },
                    onAddStation = {},
                    onRemoveStation = {},
                    onMoveStation = { _, _ -> },
                    onToggleUnit = {},
                    onChangeSplitStrategy = {},
                    onNavigateView = {}
                )
            }
        }
        composeRule.waitForIdle()

        val textNode = composeRule.onNode(
            hasSetTextAction() and hasAnyAncestor(hasTestTag("target_input_$stationId")),
            useUnmergedTree = true
        )
        textNode.performClick()
        composeRule.waitForIdle()

        val sem = textNode.fetchSemanticsNode()
        val editable = sem.config[SemanticsProperties.EditableText].text
        val selection = sem.config[SemanticsProperties.TextSelectionRange]
        assertTrue("Expected non-empty weight text", editable.isNotEmpty())
        assertEquals(
            "Focusing the weight input should select the entire text '$editable'",
            TextRange(0, editable.length),
            selection
        )
    }
}
