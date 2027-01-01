import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeViewport
import com.example.data.AppView
import com.example.data.ColorMode
import com.example.data.StationConfig
import com.example.data.createDefaultState
import com.example.data.findFirstAvailableAssignment
import com.example.data.getFreePresetIdsForMode
import com.example.data.rulesForPreset
import com.example.data.solveAllStations
import com.example.ui.adaptive.rememberAdaptiveLayoutState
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
        val solved = remember(state) { solveAllStations(state) }

        ClipboardTheme(darkTheme = state.colorMode == ColorMode.DARK) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val adaptiveState = rememberAdaptiveLayoutState(maxWidth, maxHeight)

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        bottomBar = {
                            NavigationBar {
                                val navItems = listOf(
                                    Triple(AppView.CALCULATOR, "Calc", Icons.Rounded.Calculate),
                                    Triple(AppView.INVENTORY, "Plates", Icons.Rounded.Inventory2),
                                    Triple(AppView.EQUIPMENT, "Gear", Icons.Rounded.FitnessCenter)
                                )
                                navItems.forEach { (view, label, icon) ->
                                    NavigationBarItem(
                                        selected = activeView == view,
                                        onClick = {
                                            activeView = view
                                            editMode = false
                                            showAddSheet = false
                                        },
                                        icon = { Icon(icon, contentDescription = view.label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (activeView) {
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
                                    onNavigateView = { view ->
                                        activeView = view
                                        editMode = false
                                        showAddSheet = false
                                    }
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
                                    }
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
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
