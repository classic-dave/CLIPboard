package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.max

/**
 * Persists AppState as JSON matching the backup schema so exported
 * backups stay interoperable between platforms.
 */
class StateStorage(private val context: Context) {
    private val file = File(context.filesDir, "clipboard_state_v2.json")

    fun load(): AppState {
        return try {
            val candidateFile = if (file.exists()) {
                file
            } else {
                context.filesDir.listFiles()?.firstOrNull { it.name.endsWith("_state_v2.json") } ?: file
            }
            if (!candidateFile.exists()) return createDefaultState()
            val raw = candidateFile.readText()
            if (raw.isBlank()) return createDefaultState()
            mergeValidJson(raw)
        } catch (_: Exception) {
            createDefaultState()
        }
    }

    fun save(state: AppState) {
        try {
            file.writeText(toJson(state))
        } catch (_: Exception) {
            // Best-effort local persistence
        }
    }

    fun toJson(state: AppState): String {
        val root = JSONObject()
        root.put("version", STATE_VERSION)
        root.put("unit", state.unit.wire)
        root.put("design", "party")
        root.put("colorMode", state.colorMode.wire)
        root.put("splitStrategy", state.splitStrategy.wire)

        val platesArr = JSONArray()
        for (p in state.plates) {
            platesArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("weight", p.weight)
                    put("unit", p.unit.wire)
                    put("type", p.type.wire)
                    put("quantity", p.quantity)
                    put("enabled", p.enabled)
                    if (!p.label.isNullOrBlank()) put("label", p.label)
                }
            )
        }
        root.put("plates", platesArr)

        val barsArr = JSONArray()
        for (b in state.bars) {
            barsArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("weight", b.weight)
                    put("unit", b.unit.wire)
                    put("collarWeight", b.collarWeight)
                    b.rules?.let { put("rules", encodeEquipmentRules(it)) }
                }
            )
        }
        root.put("bars", barsArr)

        val handlesArr = JSONArray()
        for (h in state.handles) {
            handlesArr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("weight", h.weight)
                    put("unit", h.unit.wire)
                    put("collarWeight", h.collarWeight)
                    h.rules?.let { put("rules", encodeEquipmentRules(it)) }
                }
            )
        }
        root.put("handles", handlesArr)

        val stacksArr = JSONArray()
        for (s in state.stacks) {
            stacksArr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("topLayerWeight", s.topLayerWeight)
                    put("stackPlateWeight", s.stackPlateWeight)
                    put("stackPlateCount", s.stackPlateCount)
                    put("hornCount", s.hornCount)
                    put("unit", s.unit.wire)
                    put("allowStackMicro", s.allowStackMicro)
                    s.rules?.let { put("rules", encodeEquipmentRules(it)) }
                }
            )
        }
        root.put("stacks", stacksArr)

        val prefsObj = JSONObject()
        for ((mode, pref) in state.modePrefs) {
            prefsObj.put(
                mode.wire,
                JSONObject().apply {
                    put("increment", pref.increment)
                    put("incrementUnit", pref.incrementUnit.wire)
                    put("lastTarget", pref.lastTarget)
                    put("skipBumpers", pref.skipBumpers)
                    put("enabledTypes", encodeEnabledTypes(pref.enabledTypes))
                    if (pref.excludeAtOrAbove != null) {
                        put("excludeAtOrAbove", pref.excludeAtOrAbove)
                    } else {
                        put("excludeAtOrAbove", JSONObject.NULL)
                    }
                    put("excludeUnit", pref.excludeUnit.wire)
                    put("activePresetId", pref.activePresetId)
                }
            )
        }
        root.put("modePrefs", prefsObj)

        val stationsArr = JSONArray()
        for (st in state.stations) {
            stationsArr.put(stationToJson(st))
        }
        root.put("stations", stationsArr)

        return root.toString(2)
    }

    fun stationToJson(st: StationConfig): JSONObject = JSONObject().apply {
        put("id", st.id)
        put("label", st.label)
        put("mode", st.mode.wire)
        put("target", st.target)
        put("presetId", st.presetId)
        put("skipBumpers", st.skipBumpers)
        put("enabledTypes", encodeEnabledTypes(st.enabledTypes))
        if (st.excludeAtOrAbove != null) {
            put("excludeAtOrAbove", st.excludeAtOrAbove)
        } else {
            put("excludeAtOrAbove", JSONObject.NULL)
        }
        put("excludeUnit", st.excludeUnit.wire)
        put("allowStackMicro", st.allowStackMicro)
        put("includeCollars", st.includeCollars)
        put("preferStackPins", st.preferStackPins)
    }

    fun jsonToStation(o: JSONObject, fallbackUnit: WeightUnit): StationConfig? {
        val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: return null
        val mode = CalculatorMode.fromWire(o.optString("mode")) ?: return null
        val presetId = o.optString("presetId", "")
        val targetVal = o.optDouble("target", Double.NaN).takeIf { !it.isNaN() } ?: 0.0
        val defaultTypes = PlateType.entries.associateWith { true }
        return StationConfig(
            id = id,
            label = o.optString("label", "Station"),
            mode = mode,
            target = max(0.0, targetVal),
            presetId = presetId,
            skipBumpers = o.optBoolean("skipBumpers", false),
            enabledTypes = decodeEnabledTypes(o.optJSONObject("enabledTypes"), defaultTypes),
            excludeAtOrAbove = when {
                !o.has("excludeAtOrAbove") || o.isNull("excludeAtOrAbove") -> null
                else -> o.optDouble("excludeAtOrAbove", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            },
            excludeUnit = WeightUnit.fromWire(o.optString("excludeUnit", fallbackUnit.wire)),
            allowStackMicro = o.optBoolean("allowStackMicro", true),
            includeCollars = o.optBoolean("includeCollars", false),
            preferStackPins = o.optBoolean("preferStackPins", true)
        )
    }

    fun mergeValidJson(rawJson: String): AppState {
        val parsed = JSONObject(rawJson)
        val def = createDefaultState()

        val unit = WeightUnit.fromWire(parsed.optString("unit", "lb"))
        val rawDesign = parsed.optString("design", "party")
        val colorMode = ColorMode.fromWire(parsed.optString("colorMode", ""))
            ?: if (rawDesign == "gymfloor") ColorMode.DARK else ColorMode.LIGHT
        val splitStrategy = SplitStrategy.fromWire(parsed.optString("splitStrategy", "balanced"))

        val plates = if (parsed.has("plates") && parsed.optJSONArray("plates") != null) {
            val arr = parsed.getJSONArray("plates")
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                    val w = o.optDouble("weight", Double.NaN)
                    val q = o.optInt("quantity", -1)
                    val type = PlateType.fromWire(o.optString("type")) ?: continue
                    val pUnitWire = o.optString("unit", "")
                    if (pUnitWire != "lb" && pUnitWire != "kg") continue
                    if (w.isNaN() || w <= 0.0 || q < 0) continue
                    val label = if (o.isNull("label")) null else o.optString("label").takeIf { it.isNotBlank() }
                    add(
                        PlateItem(
                            id = id,
                            weight = w,
                            unit = WeightUnit.fromWire(pUnitWire),
                            type = type,
                            quantity = q,
                            enabled = o.optBoolean("enabled", true),
                            label = label
                        )
                    )
                }
            }
        } else {
            def.plates
        }

        val parsedPrefs = parsed.optJSONObject("modePrefs")
        val modePrefs = CalculatorMode.entries.associateWith { mode ->
            val basePref = def.modePrefs.getValue(mode)
            val o = parsedPrefs?.optJSONObject(mode.wire) ?: return@associateWith basePref
            ModePreferences(
                increment = o.optDouble("increment", basePref.increment).takeIf { !it.isNaN() && it > 0.0 } ?: basePref.increment,
                incrementUnit = WeightUnit.fromWire(o.optString("incrementUnit", basePref.incrementUnit.wire)),
                lastTarget = max(0.0, o.optDouble("lastTarget", basePref.lastTarget).takeIf { !it.isNaN() } ?: basePref.lastTarget),
                skipBumpers = o.optBoolean("skipBumpers", basePref.skipBumpers),
                enabledTypes = decodeEnabledTypes(o.optJSONObject("enabledTypes"), basePref.enabledTypes),
                excludeAtOrAbove = when {
                    !o.has("excludeAtOrAbove") -> basePref.excludeAtOrAbove
                    o.isNull("excludeAtOrAbove") -> null
                    else -> o.optDouble("excludeAtOrAbove", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
                },
                excludeUnit = WeightUnit.fromWire(o.optString("excludeUnit", basePref.excludeUnit.wire)),
                activePresetId = o.optString("activePresetId", basePref.activePresetId)
            )
        }

        val bars = if (parsed.has("bars") && parsed.optJSONArray("bars") != null) {
            val arr = parsed.getJSONArray("bars")
            val fallback = modePrefs.getValue(CalculatorMode.BARBELL).toEquipmentRules()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                    val w = o.optDouble("weight", Double.NaN)
                    if (w.isNaN() || w < 0.0) continue
                    add(
                        BarPreset(
                            id = id,
                            name = o.optString("name", "Custom Bar"),
                            weight = w,
                            unit = WeightUnit.fromWire(o.optString("unit", "lb")),
                            collarWeight = max(0.0, o.optDouble("collarWeight", 0.0).takeIf { !it.isNaN() } ?: 0.0),
                            rules = decodeEquipmentRules(o.optJSONObject("rules"), fallback)
                        )
                    )
                }
            }
        } else {
            def.bars
        }

        val handles = if (parsed.has("handles") && parsed.optJSONArray("handles") != null) {
            val arr = parsed.getJSONArray("handles")
            val fallback = modePrefs.getValue(CalculatorMode.DUMBBELL).toEquipmentRules()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                    val w = o.optDouble("weight", Double.NaN)
                    if (w.isNaN() || w < 0.0) continue
                    add(
                        DumbbellHandlePreset(
                            id = id,
                            name = o.optString("name", "DB Handle"),
                            weight = w,
                            unit = WeightUnit.fromWire(o.optString("unit", "lb")),
                            collarWeight = max(0.0, o.optDouble("collarWeight", 0.0).takeIf { !it.isNaN() } ?: 0.0),
                            rules = decodeEquipmentRules(o.optJSONObject("rules"), fallback)
                        )
                    )
                }
            }
        } else {
            def.handles
        }

        val stacks = if (parsed.has("stacks") && parsed.optJSONArray("stacks") != null) {
            val arr = parsed.getJSONArray("stacks")
            val fallback = modePrefs.getValue(CalculatorMode.STACK).toEquipmentRules()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                    val top = o.optDouble("topLayerWeight", Double.NaN)
                    val step = o.optDouble("stackPlateWeight", Double.NaN)
                    if (top.isNaN() || step.isNaN()) continue
                    add(
                        WeightStackPreset(
                            id = id,
                            name = o.optString("name", "Weight Stack"),
                            topLayerWeight = max(0.0, top),
                            stackPlateWeight = max(0.5, step),
                            stackPlateCount = max(1, o.optInt("stackPlateCount", 15)),
                            hornCount = o.optInt("hornCount", 0).coerceIn(0, 2),
                            unit = WeightUnit.fromWire(o.optString("unit", "lb")),
                            allowStackMicro = o.optBoolean("allowStackMicro", true),
                            rules = decodeEquipmentRules(o.optJSONObject("rules"), fallback)
                        )
                    )
                }
            }
        } else {
            def.stacks
        }

        val seenEquip = mutableSetOf<String>()
        val stations = if (parsed.has("stations") && parsed.optJSONArray("stations") != null) {
            val arr = parsed.getJSONArray("stations")
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").takeIf { it.isNotBlank() } ?: continue
                    val mode = CalculatorMode.fromWire(o.optString("mode")) ?: continue
                    val presetId = o.optString("presetId", "")
                    val key = "${mode.wire}:$presetId"
                    if (!seenEquip.add(key)) continue
                    val mp = modePrefs.getValue(mode)
                    add(
                        StationConfig(
                            id = id,
                            label = o.optString("label", "Station ${('A' + i)}"),
                            mode = mode,
                            target = max(0.0, o.optDouble("target", mp.lastTarget).takeIf { !it.isNaN() } ?: mp.lastTarget),
                            presetId = presetId,
                            skipBumpers = o.optBoolean("skipBumpers", mp.skipBumpers),
                            enabledTypes = decodeEnabledTypes(o.optJSONObject("enabledTypes"), mp.enabledTypes),
                            excludeAtOrAbove = when {
                                !o.has("excludeAtOrAbove") -> mp.excludeAtOrAbove
                                o.isNull("excludeAtOrAbove") -> null
                                else -> o.optDouble("excludeAtOrAbove", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
                            },
                            excludeUnit = WeightUnit.fromWire(o.optString("excludeUnit", mp.excludeUnit.wire)),
                            allowStackMicro = o.optBoolean("allowStackMicro", true),
                            includeCollars = o.optBoolean("includeCollars", false),
                            preferStackPins = o.optBoolean("preferStackPins", true)
                        )
                    )
                }
            }
        } else {
            def.stations
        }

        return AppState(
            version = STATE_VERSION,
            unit = unit,
            colorMode = colorMode,
            splitStrategy = splitStrategy,
            plates = plates,
            bars = bars,
            handles = handles,
            stacks = stacks,
            modePrefs = modePrefs,
            stations = stations
        )
    }

    private fun encodeEnabledTypes(map: Map<PlateType, Boolean>): JSONObject = JSONObject().apply {
        for (t in PlateType.entries) {
            put(t.wire, map[t] == true)
        }
    }

    private fun decodeEnabledTypes(obj: JSONObject?, fallback: Map<PlateType, Boolean>): Map<PlateType, Boolean> {
        if (obj == null) return fallback
        return PlateType.entries.associateWith { t -> obj.optBoolean(t.wire, fallback[t] == true) }
    }

    private fun encodeEquipmentRules(rules: EquipmentRules): JSONObject = JSONObject().apply {
        put("increment", rules.increment)
        put("incrementUnit", rules.incrementUnit.wire)
        put("skipBumpers", rules.skipBumpers)
        put("enabledTypes", encodeEnabledTypes(rules.enabledTypes))
        if (rules.excludeAtOrAbove != null) {
            put("excludeAtOrAbove", rules.excludeAtOrAbove)
        } else {
            put("excludeAtOrAbove", JSONObject.NULL)
        }
        put("excludeUnit", rules.excludeUnit.wire)
    }

    private fun decodeEquipmentRules(obj: JSONObject?, fallback: EquipmentRules): EquipmentRules? {
        if (obj == null) return null
        return EquipmentRules(
            increment = obj.optDouble("increment", fallback.increment).takeIf { !it.isNaN() && it > 0.0 } ?: fallback.increment,
            incrementUnit = WeightUnit.fromWire(obj.optString("incrementUnit", fallback.incrementUnit.wire)),
            skipBumpers = obj.optBoolean("skipBumpers", fallback.skipBumpers),
            enabledTypes = decodeEnabledTypes(obj.optJSONObject("enabledTypes"), fallback.enabledTypes),
            excludeAtOrAbove = when {
                !obj.has("excludeAtOrAbove") -> fallback.excludeAtOrAbove
                obj.isNull("excludeAtOrAbove") -> null
                else -> obj.optDouble("excludeAtOrAbove", Double.NaN).takeIf { !it.isNaN() && it > 0.0 }
            },
            excludeUnit = WeightUnit.fromWire(obj.optString("excludeUnit", fallback.excludeUnit.wire))
        )
    }
}
