package com.example.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

const val KG_TO_LB = 2.20462262185
const val EPS = 0.015

fun toLb(value: Double, unit: WeightUnit): Double =
    if (unit == WeightUnit.KG) value * KG_TO_LB else value

fun fromLb(valueLb: Double, unit: WeightUnit): Double =
    if (unit == WeightUnit.KG) valueLb / KG_TO_LB else valueLb

fun convertWeight(value: Double, from: WeightUnit, to: WeightUnit): Double = when {
    from == to -> value
    from == WeightUnit.KG -> value * KG_TO_LB
    else -> value / KG_TO_LB
}

fun roundToDecimals(value: Double, decimals: Int = 2): Double {
    if (value.isNaN() || value.isInfinite()) return 0.0
    val safe = if (abs(value) < 0.0005) 0.0 else value
    return BigDecimal.valueOf(safe).setScale(decimals, RoundingMode.HALF_UP).toDouble()
}

fun fmtWeight(value: Double, maxDecimals: Int = 2): String {
    val safe = if (abs(value) < 0.0005) 0.0 else value
    val bd = BigDecimal.valueOf(safe).setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
    val plain = bd.toPlainString()
    return if (plain == "-0") "0" else plain
}

fun fmtDisplay(valueLb: Double, unit: WeightUnit): String {
    return fmtWeight(fromLb(valueLb, unit), 2)
}

fun uid(prefix: String): String {
    val time = System.currentTimeMillis().toString(36)
    val rand = Random.nextInt(1000, 999999).toString(36).take(4)
    return String.format(Locale.US, "%s-%s-%s", prefix, time, rand)
}

private data class CandidateGroup(
    val plate: PlateItem,
    val weightLb: Double,
    val maxCount: Int,
    val multiplier: Int,
    val weightMultiplier: Int,
    val placement: PlatePlacement
)

private data class ComboResult(
    val sumLb: Double,
    val counts: IntArray,
    val totalPlates: Int,
    val totalSteps: Int,
    val penalty: Double
)

private class TimeGuard(var nodes: Int = 0, val limit: Int = 18000)

private fun buildCandidates(
    plates: List<PlateItem>,
    pool: Map<String, Int>,
    multiplier: Int,
    allowedTypes: Map<PlateType, Boolean>,
    skipBumpers: Boolean,
    placement: PlatePlacement,
    excludeAtOrAboveLb: Double? = null,
    weightMultiplier: Int = multiplier
): List<CandidateGroup> {
    if (multiplier <= 0) return emptyList()
    val items = mutableListOf<CandidateGroup>()
    for (p in plates) {
        if (!p.enabled) continue
        if (allowedTypes[p.type] != true) continue
        if (skipBumpers && p.type == PlateType.BUMPER) continue
        val wLb = toLb(p.weight, p.unit)
        if (excludeAtOrAboveLb != null && excludeAtOrAboveLb > 0.0 && wLb > excludeAtOrAboveLb + EPS) {
            continue
        }
        val avail = pool[p.id] ?: 0
        val maxCount = avail / multiplier
        if (maxCount <= 0) continue
        items.add(CandidateGroup(p, wLb, maxCount, multiplier, weightMultiplier, placement))
    }
    items.sortWith { a, b ->
        val diff = b.weightLb - a.weightLb
        when {
            abs(diff) > 0.001 -> if (diff > 0) 1 else -1
            else -> a.plate.type.placementRank - b.plate.type.placementRank
        }
    }
    return items
}

private fun scoreCombo(
    targetDeltaAbs: Double,
    totalSteps: Int,
    penalty: Double,
    preferLowerOnTie: Boolean = true
): Double = targetDeltaAbs * 10000.0 + totalSteps * 2.0 + penalty + (if (preferLowerOnTie) 0.0 else 0.01)

private fun solveSubset(
    candidates: List<CandidateGroup>,
    neededTotalLb: Double,
    keepTop: Int = 1,
    timeGuard: TimeGuard = TimeGuard()
): List<ComboResult> {
    val n = candidates.size
    val zeroCombo = ComboResult(0.0, IntArray(n), 0, 0, 0.0)
    if (neededTotalLb <= EPS || n == 0) {
        return listOf(zeroCombo)
    }

    val unitWeight = DoubleArray(n) { candidates[it].weightLb * candidates[it].weightMultiplier }
    val suffixMax = DoubleArray(n + 1)
    for (i in n - 1 downTo 0) {
        suffixMax[i] = suffixMax[i + 1] + unitWeight[i] * candidates[i].maxCount
    }

    val bestList = mutableListOf<Pair<Double, ComboResult>>()
    val seenKeys = mutableSetOf<String>()

    fun pushResult(counts: IntArray, sumLb: Double, totalSteps: Int, penalty: Double) {
        val err = abs(sumLb - neededTotalLb)
        val sc = scoreCombo(err, totalSteps, penalty)
        if (bestList.size >= keepTop && sc >= bestList.last().first) return
        val key = counts.joinToString(",")
        if (!seenKeys.add(key)) return

        var totalPlates = 0
        for (i in 0 until n) {
            totalPlates += counts[i] * candidates[i].multiplier
        }
        val entry = sc to ComboResult(sumLb, counts.copyOf(), totalPlates, totalSteps, penalty)
        bestList.add(entry)
        bestList.sortBy { it.first }
        if (bestList.size > keepTop) {
            val removed = bestList.removeAt(bestList.lastIndex)
            seenKeys.remove(removed.second.counts.joinToString(","))
        }
    }

    pushResult(zeroCombo.counts, 0.0, 0, 0.0)

    // Greedy seed for tight initial pruning bound
    run {
        val gc = IntArray(n)
        var rem = neededTotalLb
        var steps = 0
        var pen = 0.0
        var sum = 0.0
        for (i in 0 until n) {
            val uw = unitWeight[i]
            if (uw <= 0.0) continue
            val take = min(candidates[i].maxCount, max(0, floor((rem + EPS) / uw).toInt()))
            if (take > 0) {
                gc[i] = take
                rem -= take * uw
                sum += take * uw
                steps += take
                pen += take * candidates[i].plate.type.penalty
            }
        }
        pushResult(gc, sum, steps, pen)
    }

    val maxAllowedOverLb = max(5.0, neededTotalLb * 0.25)
    val currentCounts = IntArray(n)

    fun dfs(idx: Int, sumLb: Double, totalSteps: Int, penalty: Double) {
        timeGuard.nodes++
        if (timeGuard.nodes > timeGuard.limit) return

        val worstScore = if (bestList.size >= keepTop) bestList.last().first else Double.POSITIVE_INFINITY
        val worstErr = if (worstScore.isInfinite()) Double.POSITIVE_INFINITY else floor(worstScore / 10000.0)

        if (keepTop == 1 && worstErr == 0.0 && sumLb > neededTotalLb + EPS) return

        if (idx == n) {
            pushResult(currentCounts, sumLb, totalSteps, penalty)
            return
        }

        val remNeeded = neededTotalLb - sumLb
        if (remNeeded > 0.0 && sumLb + suffixMax[idx] < neededTotalLb - max(worstErr, EPS) - 0.5) {
            pushResult(currentCounts, sumLb, totalSteps, penalty)
            return
        }
        if (sumLb >= neededTotalLb + EPS) {
            pushResult(currentCounts, sumLb, totalSteps, penalty)
            return
        }

        val c = candidates[idx]
        val uw = unitWeight[idx]
        val naturalMax = if (uw > 0.0) min(c.maxCount, max(0, ceil((remNeeded + EPS) / uw).toInt())) else 0

        for (take in naturalMax downTo 0) {
            val nextSum = sumLb + take * uw
            if (nextSum > neededTotalLb + maxAllowedOverLb && take > 0) continue

            val nextSteps = totalSteps + take
            val nextPen = penalty + take * c.plate.type.penalty

            if (keepTop == 1 && bestList.size == 1 && bestList[0].first < 10000.0) {
                val minPossibleSc = scoreCombo(0.0, nextSteps, nextPen)
                if (minPossibleSc >= bestList[0].first) continue
            }

            currentCounts[idx] = take
            dfs(idx + 1, nextSum, nextSteps, nextPen)
        }
        currentCounts[idx] = 0
    }

    dfs(0, 0.0, 0, 0.0)
    return bestList.map { it.second }
}

private data class StationBase(
    val baseLb: Double,
    val baseLabel: String,
    val multiplier: Int,
    val weightMultiplier: Int = multiplier,
    val stackPreset: WeightStackPreset? = null
)

private fun getStationBase(station: StationConfig, state: AppState): StationBase = when (station.mode) {
    CalculatorMode.BARBELL -> {
        val bar = state.bars.firstOrNull { it.id == station.presetId } ?: state.bars.firstOrNull()
        if (bar == null) {
            StationBase(0.0, "No bar set", 2, 2)
        } else {
            val barLb = toLb(bar.weight, bar.unit)
            val collarLb = if (station.includeCollars) toLb(bar.collarWeight, bar.unit) else 0.0
            val label = if (station.includeCollars && bar.collarWeight > 0.0) {
                "${bar.name} + collars (${fmtWeight(bar.collarWeight)} ${bar.unit})"
            } else {
                bar.name
            }
            StationBase(barLb + collarLb, label, 2, 2)
        }
    }
    CalculatorMode.DUMBBELL -> {
        val handle = state.handles.firstOrNull { it.id == station.presetId } ?: state.handles.firstOrNull()
        if (handle == null) {
            StationBase(0.0, "No handle set", 4, 2)
        } else {
            val hLb = toLb(handle.weight, handle.unit)
            val collarLb = if (station.includeCollars) toLb(handle.collarWeight, handle.unit) else 0.0
            val label = if (station.includeCollars && handle.collarWeight > 0.0) {
                "${handle.name} + collars (${fmtWeight(handle.collarWeight)} ${handle.unit})"
            } else {
                handle.name
            }
            StationBase(hLb + collarLb, label, 4, 2)
        }
    }
    CalculatorMode.STACK -> {
        val stack = state.stacks.firstOrNull { it.id == station.presetId } ?: state.stacks.firstOrNull()
        if (stack == null) {
            StationBase(0.0, "No stack set", 0, 0)
        } else {
            val m = max(0, stack.hornCount)
            StationBase(
                toLb(stack.topLayerWeight, stack.unit),
                stack.name,
                m,
                m,
                stack
            )
        }
    }
}

private fun buildEntries(candidates: List<CandidateGroup>, combo: ComboResult): List<LoadedPlateEntry> {
    val entries = mutableListOf<LoadedPlateEntry>()
    for (i in candidates.indices) {
        val cnt = combo.counts[i]
        if (cnt <= 0) continue
        val c = candidates[i]
        val totalCount = cnt * c.multiplier
        entries.add(
            LoadedPlateEntry(
                plateId = c.plate.id,
                plate = c.plate,
                countPerUnit = cnt,
                multiplier = c.multiplier,
                totalCount = totalCount,
                placement = c.placement,
                weightLbEach = c.weightLb,
                totalWeightLb = c.weightLb * totalCount
            )
        )
    }
    return entries
}

private fun sortEntriesForDisplay(entries: List<LoadedPlateEntry>): List<LoadedPlateEntry> {
    return entries.sortedWith { a, b ->
        val pDiff = a.placement.ordinal - b.placement.ordinal
        if (pDiff != 0) return@sortedWith pDiff
        val rDiff = a.plate.type.placementRank - b.plate.type.placementRank
        if (rDiff != 0) return@sortedWith rDiff
        val wDiff = b.weightLbEach - a.weightLbEach
        when {
            wDiff > 0 -> 1
            wDiff < 0 -> -1
            else -> 0
        }
    }
}

private fun entriesToUsageMap(entries: List<LoadedPlateEntry>): Map<String, Int> {
    val map = mutableMapOf<String, Int>()
    for (e in entries) {
        map[e.plateId] = (map[e.plateId] ?: 0) + e.totalCount
    }
    return map
}

private fun subtractPool(pool: Map<String, Int>, used: Map<String, Int>): MutableMap<String, Int> {
    val next = pool.toMutableMap()
    for ((id, qty) in used) {
        next[id] = max(0, (next[id] ?: 0) - qty)
    }
    return next
}

private fun solveManualStation(
    station: StationConfig,
    state: AppState,
    pool: Map<String, Int>
): StationResult {
    val targetLb = toLb(max(0.0, station.target), state.unit)
    val base = getStationBase(station, state)

    if (station.mode == CalculatorMode.STACK && base.stackPreset != null) {
        val stack = base.stackPreset
        val topLayerLb = toLb(stack.topLayerWeight, stack.unit)
        val stackPlateLb = toLb(stack.stackPlateWeight, stack.unit)
        val pinIndex = (station.manualPinIndex ?: 0).coerceIn(0, max(0, stack.stackPlateCount))
        val stackSubtotalLb = topLayerLb + pinIndex * stackPlateLb
        val hornCount = max(0, stack.hornCount)

        val entries = mutableListOf<LoadedPlateEntry>()
        for ((plateId, requestedCount) in station.manualPlateCounts) {
            if (requestedCount <= 0) continue
            val plate = state.plates.firstOrNull { it.id == plateId } ?: continue
            val isMicro = plate.type == PlateType.MAGNETIC || plate.type == PlateType.CLIPON
            val placement = if (isMicro && station.allowStackMicro) {
                PlatePlacement.TOP
            } else if (hornCount > 0) {
                PlatePlacement.HORN
            } else if (station.allowStackMicro) {
                PlatePlacement.TOP
            } else {
                continue
            }
            val multiplier = if (placement == PlatePlacement.HORN) hornCount else 1
            val avail = pool[plate.id] ?: plate.quantity
            val maxPerUnit = if (multiplier > 0) max(0, avail / multiplier) else 0
            val actualCount = requestedCount.coerceAtMost(maxPerUnit)
            if (actualCount <= 0) continue
            val wLb = toLb(plate.weight, plate.unit)
            val totalCount = actualCount * multiplier
            entries.add(
                LoadedPlateEntry(
                    plateId = plate.id,
                    plate = plate,
                    countPerUnit = actualCount,
                    multiplier = multiplier,
                    totalCount = totalCount,
                    placement = placement,
                    weightLbEach = wLb,
                    totalWeightLb = wLb * totalCount
                )
            )
        }

        val sorted = sortEntriesForDisplay(entries)
        val hornSubtotalLb = sorted.filter { it.placement == PlatePlacement.HORN }.sumOf { it.totalWeightLb }
        val microSubtotalLb = sorted.filter { it.placement == PlatePlacement.TOP }.sumOf { it.totalWeightLb }
        val achievedLb = stackSubtotalLb + hornSubtotalLb + microSubtotalLb
        val deltaLb = achievedLb - targetLb

        return StationResult(
            stationId = station.id,
            station = station,
            targetLb = targetLb,
            baseWeightLb = topLayerLb,
            achievedLb = achievedLb,
            deltaLb = deltaLb,
            exact = abs(deltaLb) <= EPS && targetLb >= topLayerLb - EPS,
            underBase = targetLb < topLayerLb - EPS,
            multiplier = hornCount,
            baseLabel = stack.name,
            entries = sorted,
            usedByPlateId = entriesToUsageMap(sorted),
            stackInfo = StackBreakdown(
                preset = stack,
                pinIndex = pinIndex,
                topLayerLb = topLayerLb,
                stackPlateLb = stackPlateLb,
                stackSubtotalLb = stackSubtotalLb,
                hornCount = hornCount,
                hornSubtotalLb = hornSubtotalLb,
                microSubtotalLb = microSubtotalLb
            ),
            isManual = true
        )
    }

    val entries = mutableListOf<LoadedPlateEntry>()
    for ((plateId, requestedCount) in station.manualPlateCounts) {
        if (requestedCount <= 0) continue
        val plate = state.plates.firstOrNull { it.id == plateId } ?: continue
        val avail = pool[plate.id] ?: plate.quantity
        val maxPerUnit = if (base.multiplier > 0) max(0, avail / base.multiplier) else 0
        val actualCount = requestedCount.coerceAtMost(maxPerUnit)
        if (actualCount <= 0) continue
        val wLb = toLb(plate.weight, plate.unit)
        val totalCount = actualCount * base.multiplier
        entries.add(
            LoadedPlateEntry(
                plateId = plate.id,
                plate = plate,
                countPerUnit = actualCount,
                multiplier = base.multiplier,
                totalCount = totalCount,
                placement = PlatePlacement.SIDE,
                weightLbEach = wLb,
                totalWeightLb = wLb * totalCount
            )
        )
    }

    val sorted = sortEntriesForDisplay(entries)
    val sumLb = sorted.sumOf { it.weightLbEach * it.countPerUnit * base.weightMultiplier }
    val achievedLb = base.baseLb + sumLb
    val deltaLb = achievedLb - targetLb

    return StationResult(
        stationId = station.id,
        station = station,
        targetLb = targetLb,
        baseWeightLb = base.baseLb,
        achievedLb = achievedLb,
        deltaLb = deltaLb,
        exact = abs(deltaLb) <= EPS && targetLb >= base.baseLb - EPS,
        underBase = targetLb < base.baseLb - EPS,
        multiplier = base.multiplier,
        baseLabel = base.baseLabel,
        entries = sorted,
        usedByPlateId = entriesToUsageMap(sorted),
        isManual = true
    )
}

private fun solveStackCandidates(
    station: StationConfig,
    stack: WeightStackPreset,
    plates: List<PlateItem>,
    pool: Map<String, Int>,
    targetLb: Double,
    keepTop: Int = 1
): List<StationResult> {
    val topLayerLb = toLb(stack.topLayerWeight, stack.unit)
    val stackPlateLb = toLb(stack.stackPlateWeight, stack.unit)
    val maxPins = max(0, stack.stackPlateCount)
    val hornCount = max(0, stack.hornCount)

    val excludeLb = station.excludeAtOrAbove?.takeIf { it > 0.0 }?.let { toLb(it, station.excludeUnit) }

    val hornCandidates = if (hornCount > 0) {
        buildCandidates(
            plates,
            pool,
            hornCount,
            station.enabledTypes,
            station.skipBumpers,
            PlatePlacement.HORN,
            excludeLb
        )
    } else {
        emptyList()
    }

    val microOnlyTypes = mapOf(
        PlateType.BUMPER to false,
        PlateType.IRON to false,
        PlateType.MAGNETIC to (station.enabledTypes[PlateType.MAGNETIC] == true),
        PlateType.CLIPON to (station.enabledTypes[PlateType.CLIPON] == true)
    )

    val options = mutableListOf<Pair<Double, StationResult>>()
    val seenKeys = mutableSetOf<String>()

    for (pin in 0..maxPins) {
        val stackSubtotalLb = topLayerLb + pin * stackPlateLb
        val remLb = targetLb - stackSubtotalLb

        if (remLb < -EPS) {
            val err = abs(stackSubtotalLb - targetLb)
            val key = "p$pin:none"
            if (seenKeys.add(key)) {
                options.add(
                    (err * 10000.0 + if (station.preferStackPins) 0.0 else 1.0) to StationResult(
                        stationId = station.id,
                        station = station,
                        targetLb = targetLb,
                        baseWeightLb = topLayerLb,
                        achievedLb = stackSubtotalLb,
                        deltaLb = stackSubtotalLb - targetLb,
                        exact = err <= EPS,
                        underBase = targetLb < topLayerLb - EPS,
                        multiplier = hornCount,
                        baseLabel = stack.name,
                        entries = emptyList(),
                        usedByPlateId = emptyMap(),
                        stackInfo = StackBreakdown(
                            preset = stack,
                            pinIndex = pin,
                            topLayerLb = topLayerLb,
                            stackPlateLb = stackPlateLb,
                            stackSubtotalLb = stackSubtotalLb,
                            hornCount = hornCount,
                            hornSubtotalLb = 0.0,
                            microSubtotalLb = 0.0
                        )
                    )
                )
            }
            break
        }

        val hornCombos = if (hornCandidates.isNotEmpty() && remLb > EPS) {
            solveSubset(hornCandidates, remLb, if (keepTop > 1) 2 else 1, TimeGuard(limit = 7000))
        } else {
            listOf(ComboResult(0.0, IntArray(hornCandidates.size), 0, 0, 0.0))
        }

        for (hCombo in hornCombos) {
            val hornEntries = buildEntries(hornCandidates, hCombo)
            val hornUsage = entriesToUsageMap(hornEntries)
            val remAfterHornLb = remLb - hCombo.sumLb

            var microEntries = emptyList<LoadedPlateEntry>()
            var microSubtotalLb = 0.0

            if (station.allowStackMicro && remAfterHornLb > EPS) {
                val poolAfterHorn = subtractPool(pool, hornUsage)
                val microCandidates = buildCandidates(
                    plates,
                    poolAfterHorn,
                    1,
                    microOnlyTypes,
                    skipBumpers = true,
                    placement = PlatePlacement.TOP,
                    excludeAtOrAboveLb = excludeLb
                )
                if (microCandidates.isNotEmpty()) {
                    val mBest = solveSubset(microCandidates, remAfterHornLb, 1, TimeGuard(limit = 4000)).first()
                    if (abs(remAfterHornLb - mBest.sumLb) < abs(remAfterHornLb) - 0.01) {
                        microEntries = buildEntries(microCandidates, mBest)
                        microSubtotalLb = mBest.sumLb
                    }
                }
            }

            val combinedEntries = sortEntriesForDisplay(hornEntries + microEntries)
            val combinedUsage = entriesToUsageMap(combinedEntries)
            val achievedLb = stackSubtotalLb + hCombo.sumLb + microSubtotalLb
            val err = abs(achievedLb - targetLb)
            val hornPlatesCount = hornEntries.sumOf { it.totalCount }
            val microPlatesCount = microEntries.sumOf { it.totalCount }

            val pinPrefBonus = if (station.preferStackPins) -pin * 0.05 else pin * 0.05
            val score = err * 10000.0 +
                hornPlatesCount * 8.0 +
                microPlatesCount * 3.0 +
                hCombo.penalty * 1.5 +
                pinPrefBonus

            val key = "p$pin:" + combinedEntries.joinToString("|") { "${it.plateId}=${it.totalCount}" }
            if (!seenKeys.add(key)) continue

            options.add(
                score to StationResult(
                    stationId = station.id,
                    station = station,
                    targetLb = targetLb,
                    baseWeightLb = topLayerLb,
                    achievedLb = achievedLb,
                    deltaLb = achievedLb - targetLb,
                    exact = err <= EPS,
                    underBase = targetLb < topLayerLb - EPS,
                    multiplier = hornCount,
                    baseLabel = stack.name,
                    entries = combinedEntries,
                    usedByPlateId = combinedUsage,
                    stackInfo = StackBreakdown(
                        preset = stack,
                        pinIndex = pin,
                        topLayerLb = topLayerLb,
                        stackPlateLb = stackPlateLb,
                        stackSubtotalLb = stackSubtotalLb,
                        hornCount = hornCount,
                        hornSubtotalLb = hCombo.sumLb,
                        microSubtotalLb = microSubtotalLb
                    )
                )
            )
        }
    }

    options.sortBy { it.first }
    return options.take(keepTop).map { it.second }
}

private fun solveStationCandidates(
    station: StationConfig,
    state: AppState,
    pool: Map<String, Int>,
    keepTop: Int = 1
): List<StationResult> {
    if (station.manualPlateCounts.isNotEmpty() || station.manualPinIndex != null) {
        return listOf(solveManualStation(station, state, pool))
    }

    val targetLb = toLb(max(0.0, station.target), state.unit)
    val base = getStationBase(station, state)

    if (station.mode == CalculatorMode.STACK && base.stackPreset != null) {
        return solveStackCandidates(station, base.stackPreset, state.plates, pool, targetLb, keepTop)
    }

    val neededLb = max(0.0, targetLb - base.baseLb)
    val excludeLb = station.excludeAtOrAbove?.takeIf { it > 0.0 }?.let { toLb(it, station.excludeUnit) }
    val candidates = buildCandidates(
        state.plates,
        pool,
        base.multiplier,
        station.enabledTypes,
        station.skipBumpers,
        PlatePlacement.SIDE,
        excludeLb,
        base.weightMultiplier
    )

    val combos = solveSubset(candidates, neededLb, keepTop)
    return combos.map { combo ->
        val entries = sortEntriesForDisplay(buildEntries(candidates, combo))
        val achievedLb = base.baseLb + combo.sumLb
        val deltaLb = achievedLb - targetLb
        StationResult(
            stationId = station.id,
            station = station,
            targetLb = targetLb,
            baseWeightLb = base.baseLb,
            achievedLb = achievedLb,
            deltaLb = deltaLb,
            exact = abs(deltaLb) <= EPS && targetLb >= base.baseLb - EPS,
            underBase = targetLb < base.baseLb - EPS,
            multiplier = base.multiplier,
            baseLabel = base.baseLabel,
            entries = entries,
            usedByPlateId = entriesToUsageMap(entries)
        )
    }
}

private fun computeNearbyWeights(
    result: StationResult,
    state: AppState,
    poolForStation: Map<String, Int>
): Pair<Double?, Double?> {
    val station = result.station
    val achievedLb = result.achievedLb
    val targetLb = result.targetLb
    val baseWeightLb = result.baseWeightLb

    val maxProbeLb = if (station.mode == CalculatorMode.STACK && result.stackInfo != null) {
        result.stackInfo.topLayerLb +
            result.stackInfo.preset.stackPlateCount * result.stackInfo.stackPlateLb +
            200.0
    } else {
        800.0
    }

    fun testPoint(candTargetLb: Double): Double? {
        val clamped = candTargetLb.coerceIn(baseWeightLb, maxProbeLb)
        val res = solveStationCandidates(
            station.copy(target = fromLb(clamped, state.unit)),
            state,
            poolForStation,
            1
        ).firstOrNull()
        return res?.achievedLb
    }

    // Search strictly around targetLb when inexact so an achieved weight slightly above/below target
    // (such as 136 lb when target is 135 lb) is surfaced directly instead of being skipped.
    val lowCeilingLb = if (result.exact) achievedLb else targetLb
    var lower: Double? = if (!result.exact && achievedLb < targetLb - EPS) achievedLb else null
    if (lower == null && lowCeilingLb > baseWeightLb + EPS) {
        val probeDeltas = doubleArrayOf(0.5, 1.0, 1.5, 2.5, 5.0, 10.0, 15.0, 25.0, 50.0)
        for (d in probeDeltas) {
            val probe = lowCeilingLb - d
            if (probe < baseWeightLb - EPS) {
                lower = baseWeightLb
                break
            }
            val found = testPoint(probe)
            if (found != null && found < lowCeilingLb - EPS) {
                lower = found
                break
            }
        }
        if (lower == null) {
            lower = baseWeightLb
        }
    }
    if (lower != null) {
        repeat(4) {
            val currentLow = lower!!
            val mid = (lowCeilingLb + currentLow) / 2.0 - 0.01
            if (mid <= currentLow + EPS || mid >= lowCeilingLb - EPS) return@repeat
            val found = testPoint(mid)
            if (found != null && found > currentLow + EPS && found < lowCeilingLb - EPS) {
                lower = found
            } else {
                return@repeat
            }
        }
    }

    val highFloorLb = if (result.exact) achievedLb else targetLb
    var higher: Double? = if (!result.exact && achievedLb > targetLb + EPS) achievedLb else null
    if (higher == null && highFloorLb < maxProbeLb - EPS) {
        val probeDeltas = doubleArrayOf(0.5, 1.0, 1.5, 2.5, 5.0, 10.0, 15.0, 25.0, 50.0)
        for (d in probeDeltas) {
            val probe = highFloorLb + d
            if (probe > maxProbeLb) break
            val found = testPoint(probe)
            if (found != null && found > highFloorLb + EPS) {
                higher = found
                break
            }
        }
    }
    if (higher != null) {
        repeat(4) {
            val currentHigh = higher!!
            val mid = (highFloorLb + currentHigh) / 2.0 + 0.01
            if (mid <= highFloorLb + EPS || mid >= currentHigh - EPS) return@repeat
            val found = testPoint(mid)
            if (found != null && found > highFloorLb + EPS && found < currentHigh - EPS) {
                higher = found
            } else {
                return@repeat
            }
        }
    }

    return lower to higher
}

private fun <T> getPermutations(items: List<T>): List<List<T>> {
    if (items.size <= 1) return listOf(items)
    if (items.size > 3) return listOf(items, items.reversed())
    val out = mutableListOf<List<T>>()
    for (i in items.indices) {
        val rest = items.subList(0, i) + items.subList(i + 1, items.size)
        for (p in getPermutations(rest)) {
            out.add(listOf(items[i]) + p)
        }
    }
    return out
}

private data class SequenceResult(
    val resultsById: Map<String, StationResult>,
    val totalError: Double,
    val inexactCount: Int
)

fun solveAllStations(state: AppState): MultiStationSolveResult {
    val initialPool = mutableMapOf<String, Int>()
    for (p in state.plates) {
        initialPool[p.id] = if (p.enabled) max(0, p.quantity) else 0
    }

    fun runSequence(order: List<StationConfig>, allowAltForFirst: Boolean): SequenceResult {
        if (allowAltForFirst && order.size >= 2) {
            val first = order.first()
            val firstAlts = solveStationCandidates(first, state, initialPool, 4)
            var bestPack: SequenceResult? = null

            for (alt in firstAlts) {
                if (abs(alt.deltaLb) > abs(firstAlts[0].deltaLb) + EPS) continue
                var testPool = subtractPool(initialPool, alt.usedByPlateId)
                val pack = mutableMapOf(first.id to alt)
                var err = abs(alt.deltaLb)
                var inexact = if (alt.exact) 0 else 1

                for (i in 1 until order.size) {
                    val st = order[i]
                    val res = solveStationCandidates(st, state, testPool, 1).first()
                    pack[st.id] = res
                    testPool = subtractPool(testPool, res.usedByPlateId)
                    err += abs(res.deltaLb)
                    if (!res.exact) inexact++
                }

                if (
                    bestPack == null ||
                    inexact < bestPack.inexactCount ||
                    (inexact == bestPack.inexactCount && err < bestPack.totalError - 0.01)
                ) {
                    bestPack = SequenceResult(pack, err, inexact)
                }
                if (inexact == 0) break
            }

            if (bestPack != null) return bestPack
        }

        var runPool = initialPool.toMutableMap()
        val resultsById = mutableMapOf<String, StationResult>()
        var totalError = 0.0
        var inexactCount = 0
        for (st in order) {
            val res = solveStationCandidates(st, state, runPool, 1).first()
            resultsById[st.id] = res
            runPool = subtractPool(runPool, res.usedByPlateId)
            totalError += abs(res.deltaLb)
            if (!res.exact) inexactCount++
        }
        return SequenceResult(resultsById, totalError, inexactCount)
    }

    var chosen = runSequence(state.stations, allowAltForFirst = false)
    var usedAlternativeSplit = false

    if (
        state.splitStrategy == SplitStrategy.BALANCED &&
        state.stations.size >= 2 &&
        chosen.inexactCount > 0
    ) {
        val altTry = runSequence(state.stations, allowAltForFirst = true)
        if (
            altTry.inexactCount < chosen.inexactCount ||
            (altTry.inexactCount == chosen.inexactCount && altTry.totalError < chosen.totalError - 0.02)
        ) {
            chosen = altTry
            usedAlternativeSplit = true
        }

        if (chosen.inexactCount > 0) {
            for (perm in getPermutations(state.stations)) {
                val cand = runSequence(perm, allowAltForFirst = true)
                if (
                    cand.inexactCount < chosen.inexactCount ||
                    (cand.inexactCount == chosen.inexactCount && cand.totalError < chosen.totalError - 0.02)
                ) {
                    chosen = cand
                    usedAlternativeSplit = true
                }
                if (chosen.inexactCount == 0) break
            }
        }
    }

    val results = mutableListOf<StationResult>()
    val resultMap = mutableMapOf<String, StationResult>()
    for (st in state.stations) {
        val res = chosen.resultsById[st.id] ?: continue
        val usedByOthers = mutableMapOf<String, Int>()
        for (other in state.stations) {
            if (other.id == st.id) continue
            val oRes = chosen.resultsById[other.id] ?: continue
            for ((pid, qty) in oRes.usedByPlateId) {
                usedByOthers[pid] = (usedByOthers[pid] ?: 0) + qty
            }
        }
        val poolForStation = subtractPool(initialPool, usedByOthers)
        val (lower, higher) = computeNearbyWeights(res, state, poolForStation)
        val enriched = res.copy(nearbyLowerLb = lower, nearbyHigherLb = higher)
        results.add(enriched)
        resultMap[st.id] = enriched
    }

    val ledger = state.plates.map { plate ->
        val assigned = mutableMapOf<String, Int>()
        var totalUsed = 0
        for (st in state.stations) {
            val qty = resultMap[st.id]?.usedByPlateId?.get(plate.id) ?: 0
            if (qty > 0) {
                assigned[st.id] = qty
                totalUsed += qty
            }
        }
        InventoryLedgerRow(
            plate = plate,
            owned = plate.quantity,
            assignedByStation = assigned,
            totalUsed = totalUsed,
            remaining = max(0, plate.quantity - totalUsed)
        )
    }

    return MultiStationSolveResult(
        results = results,
        resultMap = resultMap,
        ledger = ledger,
        totalErrorLb = chosen.totalError,
        allExact = chosen.inexactCount == 0,
        usedAlternativeSplit = usedAlternativeSplit
    )
}
