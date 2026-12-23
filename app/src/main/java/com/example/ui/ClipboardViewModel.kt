package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppState
import com.example.data.AppView
import com.example.data.BarPreset
import com.example.data.CalculatorMode
import com.example.data.ColorMode
import com.example.data.DumbbellHandlePreset
import com.example.data.ModePreferences
import com.example.data.MultiStationSolveResult
import com.example.data.PlateItem
import com.example.data.SplitStrategy
import com.example.data.StateStorage
import com.example.data.StationConfig
import com.example.data.WeightStackPreset
import com.example.data.WeightUnit
import com.example.data.convertWeight
import com.example.data.convertedTo
import com.example.data.createDefaultState
import com.example.data.createEmptyState
import com.example.data.findFirstAvailableAssignment
import com.example.data.getFreePresetIdsForMode
import com.example.data.roundToDecimals
import com.example.data.rulesForPreset
import com.example.data.solveAllStations
import com.example.data.uid
import com.example.data.withUpdatedPresetRules
import com.example.multiplayer.DiscoveredSession
import com.example.multiplayer.LocalSessionCoordinator
import com.example.multiplayer.MultiplayerUiState
import com.example.multiplayer.SessionRole
import com.example.multiplayer.StationAccessLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ClipboardViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = StateStorage(application.applicationContext)

    private val stateLock = Any()

    @Volatile
    private var personalState: AppState = storage.load()
    private val _state = MutableStateFlow(personalState)
    val state: StateFlow<AppState> = _state.asStateFlow()

    val solved: StateFlow<MultiStationSolveResult> = _state
        .map { solveAllStations(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = solveAllStations(_state.value)
        )

    private val _activeView = MutableStateFlow(AppView.CALCULATOR)
    val activeView: StateFlow<AppView> = _activeView.asStateFlow()

    private val _settingsOpen = MutableStateFlow(false)
    val settingsOpen: StateFlow<Boolean> = _settingsOpen.asStateFlow()

    private val _selectedStationId = MutableStateFlow(_state.value.stations.firstOrNull()?.id)
    val selectedStationId: StateFlow<String?> = _selectedStationId.asStateFlow()

    private val _calculatorEditMode = MutableStateFlow(false)
    val calculatorEditMode: StateFlow<Boolean> = _calculatorEditMode.asStateFlow()

    private val _inventoryEditMode = MutableStateFlow(false)
    val inventoryEditMode: StateFlow<Boolean> = _inventoryEditMode.asStateFlow()

    private val _equipmentEditMode = MutableStateFlow(false)
    val equipmentEditMode: StateFlow<Boolean> = _equipmentEditMode.asStateFlow()

    private var calculatorEditSnapshot: List<StationConfig>? = null
    private var inventoryEditSnapshot: List<PlateItem>? = null
    private var equipmentEditSnapshot: EquipmentEditSnapshot? = null

    private data class EquipmentEditSnapshot(
        val bars: List<BarPreset>,
        val handles: List<DumbbellHandlePreset>,
        val stacks: List<WeightStackPreset>,
        val stations: List<StationConfig>,
        val modePrefs: Map<CalculatorMode, ModePreferences>
    )

    private val coordinator = LocalSessionCoordinator(
        context = application.applicationContext,
        storage = storage,
        getPersonalState = { personalState },
        applyHostMutation = { transform ->
            val next = synchronized(stateLock) {
                val updated = transform(personalState)
                personalState = updated
                _state.value = updated
                storage.save(updated)
                updated
            }
            if (_selectedStationId.value == null || next.stations.none { it.id == _selectedStationId.value }) {
                _selectedStationId.value = next.stations.firstOrNull()?.id
            }
            next
        },
        onGuestSnapshotReceived = { syncedState, assignedStationId ->
            val guestSafe = syncedState.copy(colorMode = personalState.colorMode)
            _state.value = guestSafe
            // Exit edit modes safely when connected as Guest since Host manages gear/stations
            _calculatorEditMode.value = false
            _inventoryEditMode.value = false
            _equipmentEditMode.value = false
            calculatorEditSnapshot = null
            inventoryEditSnapshot = null
            equipmentEditSnapshot = null
            if (assignedStationId != null && guestSafe.stations.any { it.id == assignedStationId }) {
                _selectedStationId.value = assignedStationId
            } else if (_selectedStationId.value == null || guestSafe.stations.none { it.id == _selectedStationId.value }) {
                _selectedStationId.value = guestSafe.stations.firstOrNull()?.id
            }
        },
        onRestoreSoloState = {
            val solo = synchronized(stateLock) { personalState }
            _state.value = solo
            _selectedStationId.value = solo.stations.firstOrNull()?.id
        },
        onCleanHostStations = { guestStationIds ->
            synchronized(stateLock) {
                val updatedStations = personalState.stations.filter { it.id !in guestStationIds }
                val next = personalState.copy(stations = updatedStations)
                personalState = next
                _state.value = next
                storage.save(next)
                if (_selectedStationId.value == null || next.stations.none { it.id == _selectedStationId.value }) {
                    _selectedStationId.value = next.stations.firstOrNull()?.id
                }
            }
        }
    )

    val multiplayer: StateFlow<MultiplayerUiState> = coordinator.uiState

    private val isGuestMode: Boolean
        get() = multiplayer.value.isGuestSide

    private fun update(transform: (AppState) -> AppState) {
        if (isGuestMode) return
        val next = synchronized(stateLock) {
            val updated = transform(personalState)
            personalState = updated
            _state.value = updated
            storage.save(updated)
            updated
        }
        if (_selectedStationId.value == null || next.stations.none { it.id == _selectedStationId.value }) {
            _selectedStationId.value = next.stations.firstOrNull()?.id
        }
        if (multiplayer.value.role == SessionRole.HOSTING) {
            coordinator.onHostStateMutated(next)
        }
    }

    fun selectView(view: AppView) {
        _activeView.value = view
    }

    fun setSettingsOpen(open: Boolean) {
        _settingsOpen.value = open
    }

    fun selectStation(stationId: String) {
        _selectedStationId.value = stationId
    }

    fun toggleCalculatorEditMode() {
        if (isGuestMode) return
        val entering = !_calculatorEditMode.value
        if (entering) {
            calculatorEditSnapshot = synchronized(stateLock) { personalState.stations }
        } else {
            calculatorEditSnapshot = null
        }
        _calculatorEditMode.value = entering
    }

    fun cancelCalculatorEditMode() {
        if (isGuestMode || !_calculatorEditMode.value) return
        val snapshot = calculatorEditSnapshot
        calculatorEditSnapshot = null
        _calculatorEditMode.value = false
        if (snapshot != null) {
            update { it.copy(stations = snapshot) }
        }
    }

    fun toggleInventoryEditMode() {
        if (isGuestMode) return
        val entering = !_inventoryEditMode.value
        if (entering) {
            inventoryEditSnapshot = synchronized(stateLock) { personalState.plates }
        } else {
            inventoryEditSnapshot = null
        }
        _inventoryEditMode.value = entering
    }

    fun cancelInventoryEditMode() {
        if (isGuestMode || !_inventoryEditMode.value) return
        val snapshot = inventoryEditSnapshot
        inventoryEditSnapshot = null
        _inventoryEditMode.value = false
        if (snapshot != null) {
            update { it.copy(plates = snapshot) }
        }
    }

    fun toggleEquipmentEditMode() {
        if (isGuestMode) return
        val entering = !_equipmentEditMode.value
        if (entering) {
            equipmentEditSnapshot = synchronized(stateLock) {
                EquipmentEditSnapshot(
                    bars = personalState.bars,
                    handles = personalState.handles,
                    stacks = personalState.stacks,
                    stations = personalState.stations,
                    modePrefs = personalState.modePrefs
                )
            }
        } else {
            equipmentEditSnapshot = null
        }
        _equipmentEditMode.value = entering
    }

    fun cancelEquipmentEditMode() {
        if (isGuestMode || !_equipmentEditMode.value) return
        val snapshot = equipmentEditSnapshot
        equipmentEditSnapshot = null
        _equipmentEditMode.value = false
        if (snapshot != null) {
            update {
                it.copy(
                    bars = snapshot.bars,
                    handles = snapshot.handles,
                    stacks = snapshot.stacks,
                    stations = snapshot.stations,
                    modePrefs = snapshot.modePrefs
                )
            }
        }
    }

    fun toggleUnit(nextUnit: WeightUnit) {
        if (isGuestMode) {
            val prev = _state.value
            if (prev.unit == nextUnit) return
            val convertedStations = prev.stations.map { st ->
                st.copy(
                    target = roundToDecimals(convertWeight(st.target, prev.unit, nextUnit), 2),
                    excludeAtOrAbove = st.excludeAtOrAbove?.let {
                        roundToDecimals(convertWeight(it, st.excludeUnit, nextUnit), 2)
                    },
                    excludeUnit = nextUnit
                )
            }
            val convertedPrefs = prev.modePrefs.mapValues { (_, p) ->
                p.copy(
                    lastTarget = roundToDecimals(convertWeight(p.lastTarget, prev.unit, nextUnit), 2),
                    increment = roundToDecimals(convertWeight(p.increment, p.incrementUnit, nextUnit), 2),
                    incrementUnit = nextUnit,
                    excludeAtOrAbove = p.excludeAtOrAbove?.let {
                        roundToDecimals(convertWeight(it, p.excludeUnit, nextUnit), 2)
                    },
                    excludeUnit = nextUnit
                )
            }
            _state.value = prev.copy(
                unit = nextUnit,
                bars = prev.bars.map { b -> b.copy(rules = b.rules?.convertedTo(nextUnit)) },
                handles = prev.handles.map { h -> h.copy(rules = h.rules?.convertedTo(nextUnit)) },
                stacks = prev.stacks.map { s -> s.copy(rules = s.rules?.convertedTo(nextUnit)) },
                stations = convertedStations,
                modePrefs = convertedPrefs
            )
            return
        }
        update { prev ->
            if (prev.unit == nextUnit) return@update prev
            val convertedStations = prev.stations.map { st ->
                st.copy(
                    target = roundToDecimals(convertWeight(st.target, prev.unit, nextUnit), 2),
                    excludeAtOrAbove = st.excludeAtOrAbove?.let {
                        roundToDecimals(convertWeight(it, st.excludeUnit, nextUnit), 2)
                    },
                    excludeUnit = nextUnit
                )
            }
            val convertedPrefs = prev.modePrefs.mapValues { (_, p) ->
                p.copy(
                    lastTarget = roundToDecimals(convertWeight(p.lastTarget, prev.unit, nextUnit), 2),
                    increment = roundToDecimals(convertWeight(p.increment, p.incrementUnit, nextUnit), 2),
                    incrementUnit = nextUnit,
                    excludeAtOrAbove = p.excludeAtOrAbove?.let {
                        roundToDecimals(convertWeight(it, p.excludeUnit, nextUnit), 2)
                    },
                    excludeUnit = nextUnit
                )
            }
            prev.copy(
                unit = nextUnit,
                bars = prev.bars.map { b -> b.copy(rules = b.rules?.convertedTo(nextUnit)) },
                handles = prev.handles.map { h -> h.copy(rules = h.rules?.convertedTo(nextUnit)) },
                stacks = prev.stacks.map { s -> s.copy(rules = s.rules?.convertedTo(nextUnit)) },
                stations = convertedStations,
                modePrefs = convertedPrefs
            )
        }
    }

    fun setColorMode(mode: ColorMode) {
        val nextPersonal = synchronized(stateLock) {
            val updated = personalState.copy(colorMode = mode)
            personalState = updated
            storage.save(updated)
            updated
        }
        _state.value = _state.value.copy(colorMode = mode)
        if (multiplayer.value.role == SessionRole.HOSTING) {
            coordinator.onHostStateMutated(nextPersonal)
        }
    }

    fun setSplitStrategy(strategy: SplitStrategy) {
        if (isGuestMode) return
        update { it.copy(splitStrategy = strategy) }
    }

    fun updateStation(stationId: String, transform: (StationConfig) -> StationConfig) {
        val mp = multiplayer.value
        if (mp.isGuestSide) {
            if (mp.accessForStation(stationId) != StationAccessLevel.OWNED_BY_ME) return
            val prev = _state.value
            val existing = prev.stations.firstOrNull { it.id == stationId } ?: return
            val updated = transform(existing)
            val freeIds = getFreePresetIdsForMode(prev, updated.mode, stationId)
            if (updated.presetId !in freeIds) return
            _state.value = prev.copy(
                stations = prev.stations.map { if (it.id == stationId) updated else it }
            )
            coordinator.sendGuestStationUpdate(updated)
            return
        }
        if (mp.role == SessionRole.HOSTING && mp.accessForStation(stationId) == StationAccessLevel.OCCUPIED_READ_ONLY) {
            return
        }
        update { prev ->
            var updatedStation: StationConfig? = null
            var switchedPreset = false
            val nextStations = prev.stations.map { s ->
                if (s.id == stationId) {
                    val u = transform(s)
                    val freeIds = getFreePresetIdsForMode(prev, u.mode, stationId)
                    if (u.presetId !in freeIds) {
                        return@update prev
                    }
                    val finalStation = if (u.presetId != s.presetId) {
                        switchedPreset = true
                        val presetRules = prev.rulesForPreset(u.mode, u.presetId)
                        u.copy(
                            skipBumpers = presetRules.skipBumpers,
                            enabledTypes = presetRules.enabledTypes.toMap(),
                            excludeAtOrAbove = presetRules.excludeAtOrAbove,
                            excludeUnit = presetRules.excludeUnit
                        )
                    } else {
                        u
                    }
                    updatedStation = finalStation
                    finalStation
                } else {
                    s
                }
            }
            val nextPrefs = prev.modePrefs.toMutableMap()
            val u = updatedStation
            var resultState = prev.copy(stations = nextStations, modePrefs = nextPrefs)
            if (u != null) {
                val p = nextPrefs.getValue(u.mode)
                nextPrefs[u.mode] = p.copy(
                    lastTarget = u.target,
                    skipBumpers = u.skipBumpers,
                    enabledTypes = u.enabledTypes,
                    excludeAtOrAbove = u.excludeAtOrAbove,
                    excludeUnit = u.excludeUnit,
                    activePresetId = u.presetId
                )
                resultState = resultState.copy(modePrefs = nextPrefs)
                if (!switchedPreset) {
                    val existingRules = prev.rulesForPreset(u.mode, u.presetId)
                    val ruleChanged = existingRules.skipBumpers != u.skipBumpers ||
                        existingRules.enabledTypes != u.enabledTypes ||
                        existingRules.excludeAtOrAbove != u.excludeAtOrAbove ||
                        existingRules.excludeUnit != u.excludeUnit
                    if (ruleChanged) {
                        resultState = resultState.withUpdatedPresetRules(
                            u.mode,
                            u.presetId,
                            existingRules.copy(
                                skipBumpers = u.skipBumpers,
                                enabledTypes = u.enabledTypes.toMap(),
                                excludeAtOrAbove = u.excludeAtOrAbove,
                                excludeUnit = u.excludeUnit
                            )
                        )
                    }
                }
            }
            resultState
        }
    }

    fun changeStationMode(stationId: String, mode: CalculatorMode) {
        val mp = multiplayer.value
        if (mp.isGuestSide) {
            if (mp.accessForStation(stationId) != StationAccessLevel.OWNED_BY_ME) return
            val prev = _state.value
            val freeIds = getFreePresetIdsForMode(prev, mode, stationId)
            if (freeIds.isEmpty()) return
            val pref = prev.modePrefs.getValue(mode)
            val chosenPresetId = if (pref.activePresetId in freeIds) pref.activePresetId else freeIds.first()
            val presetRules = prev.rulesForPreset(mode, chosenPresetId)
            val defaultStack = if (mode == CalculatorMode.STACK) {
                prev.stacks.firstOrNull { it.id == chosenPresetId }
            } else null
            _state.value = prev.copy(
                stations = prev.stations.map { s ->
                    if (s.id == stationId) {
                        s.copy(
                            mode = mode,
                            target = pref.lastTarget,
                            presetId = chosenPresetId,
                            skipBumpers = presetRules.skipBumpers,
                            enabledTypes = presetRules.enabledTypes.toMap(),
                            excludeAtOrAbove = presetRules.excludeAtOrAbove,
                            excludeUnit = presetRules.excludeUnit,
                            allowStackMicro = defaultStack?.allowStackMicro ?: true,
                            manualPlateCounts = emptyMap(),
                            manualPinIndex = null
                        )
                    } else s
                }
            )
            coordinator.sendGuestChangeMode(stationId, mode, chosenPresetId)
            return
        }
        if (mp.role == SessionRole.HOSTING && mp.accessForStation(stationId) == StationAccessLevel.OCCUPIED_READ_ONLY) {
            return
        }
        update { prev ->
            val freeIds = getFreePresetIdsForMode(prev, mode, stationId)
            if (freeIds.isEmpty()) return@update prev
            val pref = prev.modePrefs.getValue(mode)
            val chosenPresetId = if (pref.activePresetId in freeIds) pref.activePresetId else freeIds.first()
            val presetRules = prev.rulesForPreset(mode, chosenPresetId)
            val defaultStack = if (mode == CalculatorMode.STACK) {
                prev.stacks.firstOrNull { it.id == chosenPresetId }
            } else {
                null
            }
            val nextPrefs = prev.modePrefs.toMutableMap()
            nextPrefs[mode] = pref.copy(activePresetId = chosenPresetId)
            prev.copy(
                stations = prev.stations.map { s ->
                    if (s.id == stationId) {
                        s.copy(
                            mode = mode,
                            target = pref.lastTarget,
                            presetId = chosenPresetId,
                            skipBumpers = presetRules.skipBumpers,
                            enabledTypes = presetRules.enabledTypes.toMap(),
                            excludeAtOrAbove = presetRules.excludeAtOrAbove,
                            excludeUnit = presetRules.excludeUnit,
                            allowStackMicro = defaultStack?.allowStackMicro ?: true,
                            manualPlateCounts = emptyMap(),
                            manualPinIndex = null
                        )
                    } else {
                        s
                    }
                },
                modePrefs = nextPrefs
            )
        }
    }

    fun stepStation(stationId: String, direction: Int) {
        val mp = multiplayer.value
        if (mp.isGuestSide) {
            if (mp.accessForStation(stationId) != StationAccessLevel.OWNED_BY_ME) return
            val prev = _state.value
            val station = prev.stations.firstOrNull { it.id == stationId } ?: return
            val rules = prev.rulesForPreset(station.mode, station.presetId)
            val stepInDisplay = convertWeight(rules.increment, rules.incrementUnit, prev.unit)
            val nextTarget = maxOf(0.0, roundToDecimals(station.target + direction * stepInDisplay, 2))
            _state.value = prev.copy(
                stations = prev.stations.map { s ->
                    if (s.id == stationId) {
                        s.copy(
                            target = nextTarget,
                            manualPlateCounts = emptyMap(),
                            manualPinIndex = null
                        )
                    } else s
                }
            )
            coordinator.sendGuestStepStation(stationId, direction)
            return
        }
        if (mp.role == SessionRole.HOSTING && mp.accessForStation(stationId) == StationAccessLevel.OCCUPIED_READ_ONLY) {
            return
        }
        update { prev ->
            val station = prev.stations.firstOrNull { it.id == stationId } ?: return@update prev
            val pref = prev.modePrefs.getValue(station.mode)
            val rules = prev.rulesForPreset(station.mode, station.presetId)
            val stepInDisplay = convertWeight(rules.increment, rules.incrementUnit, prev.unit)
            val nextTarget = maxOf(0.0, roundToDecimals(station.target + direction * stepInDisplay, 2))
            val nextPrefs = prev.modePrefs.toMutableMap()
            nextPrefs[station.mode] = pref.copy(lastTarget = nextTarget)
            prev.copy(
                stations = prev.stations.map { s ->
                    if (s.id == stationId) {
                        s.copy(
                            target = nextTarget,
                            manualPlateCounts = emptyMap(),
                            manualPinIndex = null
                        )
                    } else s
                },
                modePrefs = nextPrefs
            )
        }
    }

    fun updateIncrement(mode: CalculatorMode, value: Double, unit: WeightUnit) {
        if (value <= 0.0 || isGuestMode) return
        update { prev ->
            val nextPrefs = prev.modePrefs.toMutableMap()
            nextPrefs[mode] = prev.modePrefs.getValue(mode).copy(
                increment = value,
                incrementUnit = unit
            )
            var updated = prev.copy(modePrefs = nextPrefs)
            val activeStation = prev.stations.firstOrNull { it.id == _selectedStationId.value && it.mode == mode }
                ?: prev.stations.firstOrNull { it.mode == mode }
            if (activeStation != null) {
                val rules = prev.rulesForPreset(mode, activeStation.presetId)
                updated = updated.withUpdatedPresetRules(
                    mode,
                    activeStation.presetId,
                    rules.copy(increment = value, incrementUnit = unit)
                )
            }
            updated
        }
    }

    fun updateModePref(mode: CalculatorMode, transform: (ModePreferences) -> ModePreferences) {
        if (isGuestMode) return
        update { prev ->
            val nextPref = transform(prev.modePrefs.getValue(mode))
            val nextPrefs = prev.modePrefs.toMutableMap()
            nextPrefs[mode] = nextPref
            val nextStations = prev.stations.map { s ->
                if (s.mode == mode) {
                    s.copy(
                        skipBumpers = nextPref.skipBumpers,
                        enabledTypes = nextPref.enabledTypes.toMap(),
                        excludeAtOrAbove = nextPref.excludeAtOrAbove,
                        excludeUnit = nextPref.excludeUnit
                    )
                } else {
                    s
                }
            }
            prev.copy(modePrefs = nextPrefs, stations = nextStations)
        }
    }

    fun addStation(preferredMode: CalculatorMode? = null) {
        if (isGuestMode) return
        update { prev ->
            val (mode, presetId) = findFirstAvailableAssignment(prev, preferredMode) ?: return@update prev
            val pref = prev.modePrefs.getValue(mode)
            val rules = prev.rulesForPreset(mode, presetId)
            val letter = ('A' + (prev.stations.size % 26))
            val newStation = StationConfig(
                id = uid("station"),
                label = "Station $letter",
                mode = mode,
                target = pref.lastTarget,
                presetId = presetId,
                skipBumpers = rules.skipBumpers,
                enabledTypes = rules.enabledTypes.toMap(),
                excludeAtOrAbove = rules.excludeAtOrAbove,
                excludeUnit = rules.excludeUnit,
                allowStackMicro = true,
                includeCollars = false,
                preferStackPins = true
            )
            prev.copy(stations = prev.stations + newStation)
        }
        _selectedStationId.value = _state.value.stations.lastOrNull()?.id
    }

    fun removeStation(stationId: String) {
        if (isGuestMode) return
        update { prev ->
            if (prev.stations.size <= 1) return@update prev
            prev.copy(stations = prev.stations.filterNot { it.id == stationId })
        }
    }

    fun moveStation(stationId: String, direction: Int) {
        if (isGuestMode) return
        update { prev ->
            val idx = prev.stations.indexOfFirst { it.id == stationId }
            if (idx < 0) return@update prev
            val targetIdx = (idx + direction).coerceIn(0, prev.stations.lastIndex)
            if (targetIdx == idx) return@update prev
            val list = prev.stations.toMutableList()
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            prev.copy(stations = list)
        }
    }

    fun moveStationToIndex(stationId: String, targetIndex: Int) {
        if (isGuestMode) return
        update { prev ->
            val idx = prev.stations.indexOfFirst { it.id == stationId }
            if (idx < 0) return@update prev
            val clamped = targetIndex.coerceIn(0, prev.stations.lastIndex)
            if (clamped == idx) return@update prev
            val list = prev.stations.toMutableList()
            val item = list.removeAt(idx)
            list.add(clamped, item)
            prev.copy(stations = list)
        }
    }

    fun updatePlates(plates: List<PlateItem>) {
        if (isGuestMode) return
        update { it.copy(plates = plates) }
    }

    fun clearPlates() {
        if (isGuestMode) return
        update { it.copy(plates = emptyList()) }
    }

    fun resetPlates() {
        if (isGuestMode) return
        val defPlates = createDefaultState().plates
        update { it.copy(plates = defPlates) }
    }

    fun updateBars(bars: List<BarPreset>) {
        if (isGuestMode) return
        update { prev ->
            val withNew = prev.copy(bars = bars)
            val reconciled = reconcileStations(withNew, CalculatorMode.BARBELL, bars.map { it.id }.toSet())
                .map { s ->
                    if (s.mode == CalculatorMode.BARBELL) {
                        val rules = withNew.rulesForPreset(CalculatorMode.BARBELL, s.presetId)
                        s.copy(
                            skipBumpers = rules.skipBumpers,
                            enabledTypes = rules.enabledTypes.toMap(),
                            excludeAtOrAbove = rules.excludeAtOrAbove,
                            excludeUnit = rules.excludeUnit
                        )
                    } else s
                }
            withNew.copy(
                stations = ensureStation(withNew, reconciled, CalculatorMode.BARBELL, bars.map { it.id })
            )
        }
    }

    fun updateHandles(handles: List<DumbbellHandlePreset>) {
        if (isGuestMode) return
        update { prev ->
            val withNew = prev.copy(handles = handles)
            val reconciled = reconcileStations(withNew, CalculatorMode.DUMBBELL, handles.map { it.id }.toSet())
                .map { s ->
                    if (s.mode == CalculatorMode.DUMBBELL) {
                        val rules = withNew.rulesForPreset(CalculatorMode.DUMBBELL, s.presetId)
                        s.copy(
                            skipBumpers = rules.skipBumpers,
                            enabledTypes = rules.enabledTypes.toMap(),
                            excludeAtOrAbove = rules.excludeAtOrAbove,
                            excludeUnit = rules.excludeUnit
                        )
                    } else s
                }
            withNew.copy(
                stations = ensureStation(withNew, reconciled, CalculatorMode.DUMBBELL, handles.map { it.id })
            )
        }
    }

    fun updateStacks(stacks: List<WeightStackPreset>) {
        if (isGuestMode) return
        update { prev ->
            val withNew = prev.copy(stacks = stacks)
            val reconciled = reconcileStations(withNew, CalculatorMode.STACK, stacks.map { it.id }.toSet())
                .map { s ->
                    if (s.mode == CalculatorMode.STACK) {
                        val rules = withNew.rulesForPreset(CalculatorMode.STACK, s.presetId)
                        s.copy(
                            skipBumpers = rules.skipBumpers,
                            enabledTypes = rules.enabledTypes.toMap(),
                            excludeAtOrAbove = rules.excludeAtOrAbove,
                            excludeUnit = rules.excludeUnit
                        )
                    } else s
                }
            withNew.copy(
                stations = ensureStation(withNew, reconciled, CalculatorMode.STACK, stacks.map { it.id })
            )
        }
    }

    fun exportJson(): String = storage.toJson(personalState)

    fun importJson(rawJson: String): Pair<Boolean, String> {
        if (isGuestMode) {
            return false to "Leave the hosted workout before importing a personal backup."
        }
        return try {
            val next = storage.mergeValidJson(rawJson)
            synchronized(stateLock) {
                personalState = next
                _state.value = next
                storage.save(next)
            }
            if (multiplayer.value.role == SessionRole.HOSTING) {
                coordinator.onHostStateMutated(next)
            }
            true to "Backup imported and saved."
        } catch (_: Exception) {
            false to "Could not read JSON file."
        }
    }

    fun clearAll() {
        if (isGuestMode) return
        update { prev -> createEmptyState(prev) }
    }

    // --- Multiplayer actions ---

    fun setLifterDisplayName(name: String) = coordinator.setDisplayName(name)

    fun refreshNearbyPermissions() = coordinator.refreshPermissionStatus()

    fun startHostingSession(sessionTitle: String? = null) {
        _calculatorEditMode.value = false
        calculatorEditSnapshot = null
        coordinator.startHosting(sessionTitle)
    }

    fun startNearbyDiscovery() = coordinator.startDiscovery()

    fun stopNearbyDiscovery() = coordinator.stopDiscovery()

    fun joinDiscoveredSession(session: DiscoveredSession) = coordinator.joinSession(session)

    fun leaveOrEndSession() = coordinator.leaveOrEndSession()

    fun claimStation(stationId: String) {
        coordinator.claimStation(stationId)
        _selectedStationId.value = stationId
    }

    fun assignStationOwnerByHost(stationId: String, peerId: String?) =
        coordinator.assignStationOwnerByHost(stationId, peerId)

    fun kickPeer(peerId: String) = coordinator.kickPeer(peerId)

    override fun onCleared() {
        coordinator.shutdown()
        super.onCleared()
    }

    private fun reconcileStations(
        prev: AppState,
        mode: CalculatorMode,
        validIds: Set<String>
    ): List<StationConfig> {
        val used = mutableSetOf<String>()
        val kept = mutableListOf<StationConfig>()
        for (s in prev.stations) {
            if (s.mode != mode) {
                kept.add(s)
                continue
            }
            if (s.presetId in validIds && used.add(s.presetId)) {
                kept.add(s)
                continue
            }
            val replacement = validIds.firstOrNull { it !in used }
            if (replacement != null) {
                used.add(replacement)
                kept.add(s.copy(presetId = replacement))
            }
        }
        return kept
    }

    private fun ensureStation(
        prev: AppState,
        reconciled: List<StationConfig>,
        mode: CalculatorMode,
        presetIds: List<String>
    ): List<StationConfig> {
        if (reconciled.isNotEmpty() || presetIds.isEmpty()) return reconciled
        val pref = prev.modePrefs.getValue(mode)
        val firstId = presetIds.first()
        val rules = prev.rulesForPreset(mode, firstId)
        return listOf(
            StationConfig(
                id = uid("station"),
                label = "Station A",
                mode = mode,
                target = pref.lastTarget,
                presetId = firstId,
                skipBumpers = rules.skipBumpers,
                enabledTypes = rules.enabledTypes.toMap(),
                excludeAtOrAbove = rules.excludeAtOrAbove,
                excludeUnit = rules.excludeUnit,
                allowStackMicro = true,
                includeCollars = false,
                preferStackPins = true
            )
        )
    }
}
