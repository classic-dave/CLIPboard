package com.example.data

const val STATE_VERSION = 2

val DEFAULT_ENABLED_TYPES: Map<PlateType, Boolean> = mapOf(
    PlateType.BUMPER to true,
    PlateType.IRON to true,
    PlateType.MAGNETIC to true,
    PlateType.CLIPON to true
)

private val DEFAULT_NO_BUMPER_TYPES: Map<PlateType, Boolean> = mapOf(
    PlateType.BUMPER to false,
    PlateType.IRON to true,
    PlateType.MAGNETIC to true,
    PlateType.CLIPON to true
)

fun createDefaultState(): AppState = AppState(
    version = STATE_VERSION,
    unit = WeightUnit.LB,
    colorMode = ColorMode.AUTO,
    splitStrategy = SplitStrategy.BALANCED,
    plates = listOf(
        PlateItem("bmp-45", 45.0, WeightUnit.LB, PlateType.BUMPER, 2, true),
        PlateItem("bmp-25", 25.0, WeightUnit.LB, PlateType.IRON, 4, true),
        PlateItem("bmp-15", 15.0, WeightUnit.LB, PlateType.BUMPER, 2, true),
        PlateItem("bmp-10", 10.0, WeightUnit.LB, PlateType.IRON, 8, true),
        PlateItem("irn-5", 5.0, WeightUnit.LB, PlateType.IRON, 8, true),
        PlateItem("irn-2.5", 2.5, WeightUnit.LB, PlateType.IRON, 6, true),
        PlateItem("mag-2.5", 2.5, WeightUnit.LB, PlateType.MAGNETIC, 2, true),
        PlateItem("mag-1.25", 1.25, WeightUnit.LB, PlateType.MAGNETIC, 4, true),
        PlateItem("plate-mxv0vd3b-kdp", 1.25, WeightUnit.LB, PlateType.CLIPON, 2, true),
        PlateItem("plate-mxv0vjdu-fkw0", 45.0, WeightUnit.LB, PlateType.IRON, 2, true),
        PlateItem("plate-mxv1os0v-dcvl", 1.25, WeightUnit.LB, PlateType.IRON, 2, true)
    ),
    bars = listOf(
        BarPreset(
            id = "bar-33.5",
            name = "Straight Bar",
            weight = 33.5,
            unit = WeightUnit.LB,
            collarWeight = 0.0,
            rules = EquipmentRules(
                increment = 2.5,
                incrementUnit = WeightUnit.LB,
                skipBumpers = true,
                enabledTypes = DEFAULT_NO_BUMPER_TYPES,
                excludeAtOrAbove = null,
                excludeUnit = WeightUnit.LB
            )
        ),
        BarPreset("bar-14", "EZ Curl Bar", 14.0, WeightUnit.LB, 0.0)
    ),
    handles = listOf(
        DumbbellHandlePreset(
            id = "db-mxv1btey-j6o1",
            name = "Adaptabells",
            weight = 1.0,
            unit = WeightUnit.LB,
            collarWeight = 0.0,
            rules = EquipmentRules(
                increment = 2.5,
                incrementUnit = WeightUnit.LB,
                skipBumpers = true,
                enabledTypes = DEFAULT_NO_BUMPER_TYPES,
                excludeAtOrAbove = 10.0,
                excludeUnit = WeightUnit.LB
            )
        )
    ),
    stacks = listOf(
        WeightStackPreset(
            id = "stk-dual-horn",
            name = "Cable Stack",
            topLayerWeight = 10.0,
            stackPlateWeight = 12.5,
            stackPlateCount = 6,
            hornCount = 2,
            unit = WeightUnit.LB,
            allowStackMicro = true,
            rules = EquipmentRules(
                increment = 1.25,
                incrementUnit = WeightUnit.LB,
                skipBumpers = true,
                enabledTypes = DEFAULT_NO_BUMPER_TYPES,
                excludeAtOrAbove = 25.0,
                excludeUnit = WeightUnit.LB
            )
        )
    ),
    modePrefs = mapOf(
        CalculatorMode.BARBELL to ModePreferences(
            increment = 2.5,
            incrementUnit = WeightUnit.LB,
            lastTarget = 136.0,
            skipBumpers = true,
            enabledTypes = DEFAULT_NO_BUMPER_TYPES,
            excludeAtOrAbove = null,
            excludeUnit = WeightUnit.LB,
            activePresetId = "bar-33.5"
        ),
        CalculatorMode.DUMBBELL to ModePreferences(
            increment = 2.5,
            incrementUnit = WeightUnit.LB,
            lastTarget = 41.0,
            skipBumpers = true,
            enabledTypes = DEFAULT_NO_BUMPER_TYPES,
            excludeAtOrAbove = 10.0,
            excludeUnit = WeightUnit.LB,
            activePresetId = "db-mxv1btey-j6o1"
        ),
        CalculatorMode.STACK to ModePreferences(
            increment = 1.25,
            incrementUnit = WeightUnit.LB,
            lastTarget = 80.0,
            skipBumpers = true,
            enabledTypes = DEFAULT_NO_BUMPER_TYPES,
            excludeAtOrAbove = 25.0,
            excludeUnit = WeightUnit.LB,
            activePresetId = "stk-dual-horn"
        )
    ),
    stations = listOf(
        StationConfig(
            id = "station-1",
            label = "Station A",
            mode = CalculatorMode.DUMBBELL,
            target = 41.0,
            presetId = "db-mxv1btey-j6o1",
            skipBumpers = true,
            enabledTypes = DEFAULT_NO_BUMPER_TYPES,
            excludeAtOrAbove = 10.0,
            excludeUnit = WeightUnit.LB,
            allowStackMicro = true,
            includeCollars = false,
            preferStackPins = true
        )
    )
)

fun createEmptyState(base: AppState? = null): AppState {
    val def = createDefaultState()
    return AppState(
        version = STATE_VERSION,
        unit = base?.unit ?: def.unit,
        colorMode = base?.colorMode ?: def.colorMode,
        splitStrategy = base?.splitStrategy ?: def.splitStrategy,
        plates = emptyList(),
        bars = emptyList(),
        handles = emptyList(),
        stacks = emptyList(),
        modePrefs = def.modePrefs.mapValues { (_, p) -> p.copy(lastTarget = 0.0, activePresetId = "") },
        stations = emptyList()
    )
}

fun getPresetIdsForMode(state: AppState, mode: CalculatorMode): List<String> = when (mode) {
    CalculatorMode.BARBELL -> state.bars.map { it.id }
    CalculatorMode.DUMBBELL -> state.handles.map { it.id }
    CalculatorMode.STACK -> state.stacks.map { it.id }
}

fun getUsedPresetIds(state: AppState, excludeStationId: String? = null): Set<String> {
    val used = mutableSetOf<String>()
    for (s in state.stations) {
        if (excludeStationId != null && s.id == excludeStationId) continue
        used.add("${s.mode.wire}:${s.presetId}")
    }
    return used
}

fun getFreePresetIdsForMode(
    state: AppState,
    mode: CalculatorMode,
    excludeStationId: String? = null
): List<String> {
    val used = getUsedPresetIds(state, excludeStationId)
    return getPresetIdsForMode(state, mode).filter { "${mode.wire}:$it" !in used }
}

fun getTotalEquipmentCount(state: AppState): Int =
    state.bars.size + state.handles.size + state.stacks.size

fun findFirstAvailableAssignment(
    state: AppState,
    preferredMode: CalculatorMode? = null
): Pair<CalculatorMode, String>? {
    val order = if (preferredMode != null) {
        listOf(preferredMode) + CalculatorMode.entries.filter { it != preferredMode }
    } else {
        listOf(CalculatorMode.DUMBBELL, CalculatorMode.STACK, CalculatorMode.BARBELL)
    }
    for (m in order) {
        val free = getFreePresetIdsForMode(state, m)
        if (free.isNotEmpty()) {
            return m to free.first()
        }
    }
    return null
}

fun ModePreferences.toEquipmentRules(): EquipmentRules = EquipmentRules(
    increment = increment,
    incrementUnit = incrementUnit,
    skipBumpers = skipBumpers,
    enabledTypes = enabledTypes.toMap(),
    excludeAtOrAbove = excludeAtOrAbove,
    excludeUnit = excludeUnit
)

fun EquipmentRules.convertedTo(targetUnit: WeightUnit): EquipmentRules = copy(
    increment = roundToDecimals(convertWeight(increment, incrementUnit, targetUnit), 2),
    incrementUnit = targetUnit,
    excludeAtOrAbove = excludeAtOrAbove?.let {
        roundToDecimals(convertWeight(it, excludeUnit, targetUnit), 2)
    },
    excludeUnit = targetUnit
)

fun AppState.rulesForPreset(mode: CalculatorMode, presetId: String): EquipmentRules {
    val presetRules = when (mode) {
        CalculatorMode.BARBELL -> bars.firstOrNull { it.id == presetId }?.rules
        CalculatorMode.DUMBBELL -> handles.firstOrNull { it.id == presetId }?.rules
        CalculatorMode.STACK -> stacks.firstOrNull { it.id == presetId }?.rules
    }
    return presetRules ?: modePrefs.getValue(mode).toEquipmentRules()
}

fun AppState.withUpdatedPresetRules(
    mode: CalculatorMode,
    presetId: String,
    rules: EquipmentRules
): AppState = when (mode) {
    CalculatorMode.BARBELL -> copy(
        bars = bars.map { if (it.id == presetId) it.copy(rules = rules) else it }
    )
    CalculatorMode.DUMBBELL -> copy(
        handles = handles.map { if (it.id == presetId) it.copy(rules = rules) else it }
    )
    CalculatorMode.STACK -> copy(
        stacks = stacks.map { if (it.id == presetId) it.copy(rules = rules) else it }
    )
}
