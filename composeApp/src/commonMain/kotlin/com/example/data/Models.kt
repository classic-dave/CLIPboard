package com.example.data

enum class WeightUnit(val wire: String) {
    LB("lb"),
    KG("kg");

    companion object {
        fun fromWire(value: String?): WeightUnit =
            if (value.equals("kg", ignoreCase = true)) KG else LB
    }
}

enum class PlateType(
    val wire: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val placementRank: Int,
    val penalty: Double
) {
    BUMPER("bumper", "Bumper", "Bumper", "Full-diameter rubber plates for barbells & deadlifts", 0, 0.0),
    IRON("iron", "Iron", "Iron", "Slim cast-iron or steel plates for bars, DBs & horns", 1, 0.02),
    MAGNETIC("magnetic", "Magnetic", "Mag", "PlateMate-style magnetic fractional weights", 2, 0.22),
    CLIPON("clipon", "Clip-on", "Clip", "Micro Gainz-style spring clip-on micro weights", 3, 0.35);

    companion object {
        fun fromWire(value: String?): PlateType? =
            entries.firstOrNull { it.wire == value }
    }
}

enum class CalculatorMode(
    val wire: String,
    val label: String,
    val shortLabel: String,
    val unitHint: String
) {
    BARBELL("barbell", "Barbell", "Bar", "Total bar + plates"),
    DUMBBELL("dumbbell", "Loadable Dumbbell", "Dumbbell", "Per dumbbell (4× plates)"),
    STACK("stack", "Weight Stack", "Stack", "Top + pins + horns");

    companion object {
        fun fromWire(value: String?): CalculatorMode? =
            entries.firstOrNull { it.wire == value }
    }
}

enum class ColorMode(val wire: String, val label: String) {
    AUTO("auto", "Auto"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromWire(value: String?): ColorMode? =
            entries.firstOrNull { it.wire == value }
    }
}

enum class AppView(val label: String) {
    CALCULATOR("Calculator"),
    INVENTORY("Inventory"),
    EQUIPMENT("Equipment")
}

enum class SplitStrategy(val wire: String) {
    PRIORITY("priority"),
    BALANCED("balanced");

    companion object {
        fun fromWire(value: String?): SplitStrategy =
            if (value == "priority") PRIORITY else BALANCED
    }
}

enum class PlatePlacement {
    SIDE,
    HORN,
    TOP
}

data class PlateItem(
    val id: String,
    val weight: Double,
    val unit: WeightUnit,
    val type: PlateType,
    val quantity: Int,
    val enabled: Boolean = true,
    val label: String? = null
)

data class EquipmentRules(
    val increment: Double,
    val incrementUnit: WeightUnit,
    val skipBumpers: Boolean,
    val enabledTypes: Map<PlateType, Boolean>,
    val excludeAtOrAbove: Double?,
    val excludeUnit: WeightUnit
)

data class BarPreset(
    val id: String,
    val name: String,
    val weight: Double,
    val unit: WeightUnit,
    val collarWeight: Double = 0.0,
    val rules: EquipmentRules? = null
)

data class DumbbellHandlePreset(
    val id: String,
    val name: String,
    val weight: Double,
    val unit: WeightUnit,
    val collarWeight: Double = 0.0,
    val rules: EquipmentRules? = null
)

data class WeightStackPreset(
    val id: String,
    val name: String,
    val topLayerWeight: Double,
    val stackPlateWeight: Double,
    val stackPlateCount: Int,
    val hornCount: Int,
    val unit: WeightUnit,
    val allowStackMicro: Boolean = true,
    val rules: EquipmentRules? = null
)

data class ModePreferences(
    val increment: Double,
    val incrementUnit: WeightUnit,
    val lastTarget: Double,
    val skipBumpers: Boolean,
    val enabledTypes: Map<PlateType, Boolean>,
    val excludeAtOrAbove: Double?,
    val excludeUnit: WeightUnit,
    val activePresetId: String
)

data class StationConfig(
    val id: String,
    val label: String,
    val mode: CalculatorMode,
    val target: Double,
    val presetId: String,
    val skipBumpers: Boolean,
    val enabledTypes: Map<PlateType, Boolean>,
    val excludeAtOrAbove: Double?,
    val excludeUnit: WeightUnit,
    val allowStackMicro: Boolean = true,
    val includeCollars: Boolean = false,
    val preferStackPins: Boolean = true,
    val manualPlateCounts: Map<String, Int> = emptyMap(),
    val manualPinIndex: Int? = null
)

data class AppState(
    val version: Int = STATE_VERSION,
    val unit: WeightUnit = WeightUnit.LB,
    val colorMode: ColorMode = ColorMode.LIGHT,
    val splitStrategy: SplitStrategy = SplitStrategy.BALANCED,
    val plates: List<PlateItem>,
    val bars: List<BarPreset>,
    val handles: List<DumbbellHandlePreset>,
    val stacks: List<WeightStackPreset>,
    val modePrefs: Map<CalculatorMode, ModePreferences>,
    val stations: List<StationConfig>
)

data class LoadedPlateEntry(
    val plateId: String,
    val plate: PlateItem,
    val countPerUnit: Int,
    val multiplier: Int,
    val totalCount: Int,
    val placement: PlatePlacement,
    val weightLbEach: Double,
    val totalWeightLb: Double
)

data class StackBreakdown(
    val preset: WeightStackPreset,
    val pinIndex: Int,
    val topLayerLb: Double,
    val stackPlateLb: Double,
    val stackSubtotalLb: Double,
    val hornCount: Int,
    val hornSubtotalLb: Double,
    val microSubtotalLb: Double
)

data class StationResult(
    val stationId: String,
    val station: StationConfig,
    val targetLb: Double,
    val baseWeightLb: Double,
    val achievedLb: Double,
    val deltaLb: Double,
    val exact: Boolean,
    val underBase: Boolean,
    val multiplier: Int,
    val baseLabel: String,
    val entries: List<LoadedPlateEntry>,
    val usedByPlateId: Map<String, Int>,
    val stackInfo: StackBreakdown? = null,
    val nearbyLowerLb: Double? = null,
    val nearbyHigherLb: Double? = null,
    val isManual: Boolean = false
)

data class InventoryLedgerRow(
    val plate: PlateItem,
    val owned: Int,
    val assignedByStation: Map<String, Int>,
    val totalUsed: Int,
    val remaining: Int
)

data class MultiStationSolveResult(
    val results: List<StationResult>,
    val resultMap: Map<String, StationResult>,
    val ledger: List<InventoryLedgerRow>,
    val totalErrorLb: Double,
    val allExact: Boolean,
    val usedAlternativeSplit: Boolean
)
