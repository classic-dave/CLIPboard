package com.example.ui.components

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontFamily

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalculatorMode
import com.example.data.LoadedPlateEntry
import com.example.data.PlatePlacement
import com.example.data.PlateType
import com.example.data.StationResult
import com.example.data.WeightUnit
import com.example.data.fmtDisplay
import com.example.data.fmtWeight
import com.example.data.toLb
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ClipboardTheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class PlatePalette(
    val fill: Color,
    val stroke: Color,
    val text: Color
)

internal val StackPinAnimatedPositionKey = SemanticsPropertyKey<Float>("StackPinAnimatedPosition")

/**
 * Exact unit-aware standard competition colors (IWF kg & Rogue/IPF lb) matching Schematics.tsx.
 */
fun getPlateVisualPalette(
    type: PlateType,
    weightLb: Double,
    nativeWeight: Double? = null,
    nativeUnit: WeightUnit = WeightUnit.LB
): PlatePalette {
    if (type == PlateType.MAGNETIC) {
        return PlatePalette(Color(0xFFDC2626), Color(0xFF2563EB), Color.White) // Split red/blue magnet
    }
    val w = nativeWeight ?: weightLb
    if (nativeUnit == WeightUnit.KG) {
        return when {
            w >= 24.5 -> PlatePalette(Color(0xFFDC2626), Color(0xFF7F1D1D), Color.White) // 25 kg Red
            w >= 19.5 -> PlatePalette(Color(0xFF2563EB), Color(0xFF1E3A8A), Color.White) // 20 kg Blue
            w >= 14.5 -> PlatePalette(Color(0xFFEAB308), Color(0xFF854D0E), Color(0xFF111318)) // 15 kg Yellow
            w >= 9.5 -> PlatePalette(Color(0xFF16A34A), Color(0xFF14532D), Color.White) // 10 kg Green
            w >= 4.5 -> PlatePalette(Color(0xFFF3F4F6), Color(0xFF6B7280), Color(0xFF111318)) // 5 kg White
            w >= 2.25 -> PlatePalette(Color(0xFFDC2626), Color(0xFF7F1D1D), Color.White) // 2.5 kg Red
            w >= 1.75 -> PlatePalette(Color(0xFF2563EB), Color(0xFF1E3A8A), Color.White) // 2 kg Blue
            w >= 1.25 -> PlatePalette(Color(0xFFEAB308), Color(0xFF854D0E), Color(0xFF111318)) // 1.5 kg Yellow
            w >= 0.75 -> PlatePalette(Color(0xFF16A34A), Color(0xFF14532D), Color.White) // 1 kg Green
            w >= 0.4 -> PlatePalette(Color(0xFFF3F4F6), Color(0xFF6B7280), Color(0xFF111318)) // 0.5 kg White
            else -> PlatePalette(Color(0xFF64748B), Color(0xFF334155), Color.White) // 0.25 kg Steel
        }
    }

    return when {
        w >= 53.0 -> PlatePalette(Color(0xFFDC2626), Color(0xFF7F1D1D), Color.White) // 55 lb Red
        w >= 43.0 -> PlatePalette(Color(0xFF2563EB), Color(0xFF1E3A8A), Color.White) // 45 lb Blue
        w >= 33.0 -> PlatePalette(Color(0xFFEAB308), Color(0xFF854D0E), Color(0xFF111318)) // 35 lb Yellow
        w >= 22.0 -> PlatePalette(Color(0xFF16A34A), Color(0xFF14532D), Color.White) // 25 lb Green
        w >= 14.0 -> PlatePalette(Color(0xFF1F2937), Color(0xFF030712), Color.White) // 15 lb Black
        w >= 9.0 -> PlatePalette(Color(0xFFF3F4F6), Color(0xFF6B7280), Color(0xFF111318)) // 10 lb White
        w >= 4.5 -> PlatePalette(Color(0xFF2563EB), Color(0xFF1E3A8A), Color.White) // 5 lb Blue
        w >= 2.25 -> PlatePalette(Color(0xFF16A34A), Color(0xFF14532D), Color.White) // 2.5 lb Green
        w >= 0.9 -> PlatePalette(Color(0xFFDC2626), Color(0xFF7F1D1D), Color.White) // 1 lb Red
        w >= 0.4 -> PlatePalette(Color(0xFFF3F4F6), Color(0xFF6B7280), Color(0xFF111318)) // 0.5 lb White
        else -> PlatePalette(Color(0xFF475569), Color(0xFF1E293B), Color.White) // 0.25 lb Slate
    }
}

private data class PlateDims(val h: Float, val w: Float)

private fun getPlateDims(type: PlateType, weightLb: Double, scale: Float): PlateDims {
    val (h, w) = when (type) {
        PlateType.BUMPER -> when {
            weightLb >= 44.0 -> 98f to 22f
            weightLb >= 33.0 -> 96f to 18f
            weightLb >= 22.0 -> 94f to 15f
            weightLb >= 14.0 -> 90f to 12f
            else -> 84f to 10f
        }
        PlateType.IRON -> when {
            weightLb >= 44.0 -> 88f to 13f
            weightLb >= 24.0 -> 74f to 11f
            weightLb >= 9.0 -> 56f to 10f
            weightLb >= 4.5 -> 44f to 9f
            else -> 34f to 8f
        }
        PlateType.MAGNETIC -> 26f to 9f
        PlateType.CLIPON -> 22f to 7f
    }
    return PlateDims((h * scale).roundToInt().toFloat(), (w * scale).roundToInt().toFloat())
}

private data class VisualPlate(
    val label: String,
    val weightLb: Double,
    val type: PlateType,
    val unit: WeightUnit,
    val nativeWeight: Double
)

private fun expandEntries(entries: List<LoadedPlateEntry>, placement: PlatePlacement): List<VisualPlate> {
    val list = mutableListOf<VisualPlate>()
    for (e in entries) {
        if (e.placement != placement) continue
        repeat(e.countPerUnit) {
            list.add(
                VisualPlate(
                    label = fmtWeight(e.plate.weight),
                    weightLb = e.weightLbEach,
                    type = e.plate.type,
                    unit = e.plate.unit,
                    nativeWeight = e.plate.weight
                )
            )
        }
    }
    return list
}

@Composable
fun EquipmentSchematic(
    result: StationResult,
    unit: WeightUnit,
    compact: Boolean = false,
    onSelectPin: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    when (result.station.mode) {
        CalculatorMode.BARBELL -> BarbellSchematic(result, unit, compact, modifier)
        CalculatorMode.DUMBBELL -> DumbbellSchematic(result, unit, compact, modifier)
        CalculatorMode.STACK -> WeightStackSchematic(result, unit, compact, onSelectPin, modifier)
    }
}

@Composable
private fun BarbellSchematic(
    result: StationResult,
    unit: WeightUnit,
    compact: Boolean,
    modifier: Modifier
) {
    val sidePlates = expandEntries(result.entries, PlatePlacement.SIDE)
    val groupedSideEntries = result.entries.filter { it.placement == PlatePlacement.SIDE }
    val desc = "One side of barbell loaded to ${fmtDisplay(result.achievedLb, unit)} ${unit.wire} total"

    SingleSideBarSchematic(
        sidePlates = sidePlates,
        groupedEntries = groupedSideEntries,
        unit = unit,
        compact = compact,
        isDumbbell = false,
        viewLabel = "1 SIDE SHOWN",
        baseLabel = "Bar · ${fmtDisplay(result.baseWeightLb, unit)} ${unit.wire}",
        emptyLabel = "Empty bar",
        countSummary = null,
        contentDesc = desc,
        modifier = modifier
    )
}

@Composable
private fun DumbbellSchematic(
    result: StationResult,
    unit: WeightUnit,
    compact: Boolean,
    modifier: Modifier
) {
    val sidePlates = expandEntries(result.entries, PlatePlacement.SIDE)
    val groupedSideEntries = result.entries.filter { it.placement == PlatePlacement.SIDE }
    val desc = "One side of dumbbell loaded to ${fmtDisplay(result.achievedLb, unit)} ${unit.wire} each"

    SingleSideBarSchematic(
        sidePlates = sidePlates,
        groupedEntries = groupedSideEntries,
        unit = unit,
        compact = compact,
        isDumbbell = true,
        viewLabel = "1 SIDE · EACH DB",
        baseLabel = "Handle · ${fmtDisplay(result.baseWeightLb, unit)} ${unit.wire}",
        emptyLabel = "Empty handle",
        countSummary = null,
        contentDesc = desc,
        modifier = modifier
    )
}

@Composable
private fun SingleSideBarSchematic(
    sidePlates: List<VisualPlate>,
    groupedEntries: List<LoadedPlateEntry>,
    unit: WeightUnit,
    compact: Boolean,
    isDumbbell: Boolean,
    viewLabel: String,
    baseLabel: String,
    emptyLabel: String,
    countSummary: String?,
    contentDesc: String,
    modifier: Modifier = Modifier
) {
    val pal = ClipboardTheme.palette
    val isDark = pal.isDark
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val canvasHeight = if (compact) 160.dp else 214.dp
    val canvasHeightPx = with(density) { canvasHeight.toPx() }
    val hasClipOn = sidePlates.any { it.type == PlateType.CLIPON }

    val rowGapPx = with(density) { 12.dp.toPx() }
    val plateGapPx = with(density) { 3.5.dp.toPx() }
    val leftShaftPx = with(density) { (if (compact) 18.dp else 20.dp).toPx() }
    val stopWidthPx = with(density) { 8.dp.toPx() }
    val prePlateGapPx = with(density) { 3.5.dp.toPx() }
    val rightCutSleevePx = with(density) { (if (sidePlates.isEmpty()) 26.dp else 16.dp).toPx() }
    val edgePadPx = with(density) { 4.dp.toPx() }
    val minPlateWidthPx = with(density) { 8.dp.toPx() }
    val minScaledPlateWidthPx = with(density) { 6.dp.toPx() }
    val fixedWidthPx = edgePadPx + leftShaftPx + stopWidthPx + prePlateGapPx + rightCutSleevePx + edgePadPx

    fun computeIdealCanvasWidthPx(totalWidthPx: Float): Float {
        val wideThresholdPx = with(density) { 340.dp.toPx() }
        val minInfoWidthPx = with(density) { (if (totalWidthPx >= wideThresholdPx) 132.dp else 112.dp).toPx() }
        val minCanvasFallbackPx = min(totalWidthPx * 0.52f, with(density) { 140.dp.toPx() })
        val maxCanvasWidthPx = (totalWidthPx - minInfoWidthPx - rowGapPx)
            .coerceAtLeast(minCanvasFallbackPx)
            .coerceAtMost(totalWidthPx)

        val maxPlateHeightPx = canvasHeightPx * (if (hasClipOn) 0.80f else 0.86f)
        val zoomScale = maxPlateHeightPx / 98f
        val maxPlatesBudgetPx = (maxCanvasWidthPx - fixedWidthPx)
            .coerceAtLeast(min(maxCanvasWidthPx, with(density) { 72.dp.toPx() }))

        val rawPlateWidthsPx = sidePlates.map { p ->
            max(minPlateWidthPx, getPlateDims(p.type, p.weightLb, zoomScale).w)
        }
        val rawPlatesTotalPx = if (rawPlateWidthsPx.isEmpty()) {
            0f
        } else {
            rawPlateWidthsPx.sum() + plateGapPx * (rawPlateWidthsPx.size - 1)
        }
        val fitFactor = if (rawPlatesTotalPx > maxPlatesBudgetPx && rawPlatesTotalPx > 0f) {
            maxPlatesBudgetPx / rawPlatesTotalPx
        } else {
            1f
        }
        val actualPlatesTotalPx = if (rawPlateWidthsPx.isEmpty()) {
            0f
        } else {
            rawPlateWidthsPx.sumOf { max(minScaledPlateWidthPx, it * fitFactor).toDouble() }.toFloat() +
                plateGapPx * fitFactor * (rawPlateWidthsPx.size - 1)
        }
        return (fixedWidthPx + actualPlatesTotalPx).coerceAtMost(maxCanvasWidthPx)
    }

    Layout(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = contentDesc },
        content = {
            Canvas(modifier = Modifier) {
                val dpPx = 1.dp.toPx()
                val maxPlateHeightPx = size.height * (if (hasClipOn) 0.80f else 0.86f)
                val zoomScale = maxPlateHeightPx / 98f
                val platesBudgetPx = (size.width - fixedWidthPx).coerceAtLeast(0f)

                val rawPlateWidthsPx = sidePlates.map { p ->
                    max(minPlateWidthPx, getPlateDims(p.type, p.weightLb, zoomScale).w)
                }
                val rawPlatesTotalPx = if (rawPlateWidthsPx.isEmpty()) {
                    0f
                } else {
                    rawPlateWidthsPx.sum() + plateGapPx * (rawPlateWidthsPx.size - 1)
                }
                val fitFactor = if (rawPlatesTotalPx > platesBudgetPx && rawPlatesTotalPx > 0f) {
                    platesBudgetPx / rawPlatesTotalPx
                } else {
                    1f
                }
                val actualPlatesTotalPx = if (rawPlateWidthsPx.isEmpty()) {
                    0f
                } else {
                    rawPlateWidthsPx.sumOf { max(minScaledPlateWidthPx, it * fitFactor).toDouble() }.toFloat() +
                        plateGapPx * fitFactor * (rawPlateWidthsPx.size - 1)
                }

                val cy = size.height / 2f + (if (hasClipOn) 4f * dpPx else 0f)
                val metalBar = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                val metalSleeve = if (isDark) Color(0xFFCBD5E1) else Color(0xFF8C96A5)
                val stopColor = if (isDark) Color(0xFF475569) else Color(0xFF334155)

                val shaftStartX = edgePadPx
                val stopX = shaftStartX + leftShaftPx
                val sleeveStartX = stopX + stopWidthPx
                val platesStartX = sleeveStartX + prePlateGapPx
                val sleeveEndX = (platesStartX + actualPlatesTotalPx + rightCutSleevePx)
                    .coerceAtMost(size.width - edgePadPx)

                // Short grip shaft stub on left (thin 28mm bar shaft)
                val shaftHalfH = (if (isDumbbell) 4.5f else 4f) * dpPx
                drawLeftCutawayBar(
                    leftX = shaftStartX,
                    rightX = stopX + 1.dp.toPx(),
                    cy = cy,
                    halfHeight = shaftHalfH,
                    fillColor = metalBar,
                    cutStrokeColor = stopColor.copy(alpha = 0.78f),
                    amp = 2.5f * dpPx,
                    dpPx = dpPx
                )

                // Subtle knurling mark on the short shaft stub
                val knurlW = (leftShaftPx - 7.dp.toPx()).coerceAtLeast(4.dp.toPx())
                val knurlEffect = PathEffect.dashPathEffect(floatArrayOf(2f * dpPx, 2f * dpPx))
                drawRect(
                    color = stopColor.copy(alpha = 0.48f),
                    topLeft = Offset(shaftStartX + 4.dp.toPx(), cy - shaftHalfH + 0.5f * dpPx),
                    size = Size(knurlW, shaftHalfH * 2f - 1f * dpPx),
                    style = Stroke(width = 1f * dpPx, pathEffect = knurlEffect)
                )

                // Right sleeve (thick 50mm Olympic sleeve, clearly thicker than 28mm shaft)
                val sleeveHalfH = (if (isDumbbell) 9.5f else 9f) * dpPx
                drawRightCutawayBar(
                    leftX = sleeveStartX - 1.dp.toPx(),
                    rightX = sleeveEndX,
                    cy = cy,
                    halfHeight = sleeveHalfH,
                    fillColor = metalSleeve,
                    cutStrokeColor = stopColor.copy(alpha = 0.78f),
                    amp = 3f * dpPx,
                    dpPx = dpPx
                )

                // Shoulder stop collar (50mm+ stop)
                val collarHalfH = (if (isDumbbell) 14.5f else 15f) * dpPx
                drawRoundRect(
                    color = stopColor,
                    topLeft = Offset(stopX, cy - collarHalfH),
                    size = Size(stopWidthPx, collarHalfH * 2f),
                    cornerRadius = CornerRadius(2.5f * dpPx, 2.5f * dpPx)
                )

                // Tall zoomed-in plates stacked from stop collar outward
                var cursor = platesStartX
                val scaledGap = plateGapPx * fitFactor
                for ((idx, p) in sidePlates.withIndex()) {
                    val dims = getPlateDims(p.type, p.weightLb, zoomScale)
                    val pw = max(minScaledPlateWidthPx, rawPlateWidthsPx[idx] * fitFactor)
                    val ph = dims.h.coerceAtMost(maxPlateHeightPx)
                    val py = cy - ph / 2f
                    val pPal = getPlateVisualPalette(p.type, p.weightLb, p.nativeWeight, p.unit)

                    drawPlateRect(textMeasurer = textMeasurer, 
                        x = cursor,
                        y = py,
                        w = pw,
                        h = ph,
                        type = p.type,
                        pPal = pPal,
                        dpPx = dpPx,
                        showRotatedLabel = pw >= 10.dp.toPx() && ph >= 24.dp.toPx(),
                        label = p.label
                    )
                    cursor += pw + scaledGap
                }
            }

            // Text / breakdown info occupying the space freed on the right
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = viewLabel,
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = pal.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = baseLabel,
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (groupedEntries.isEmpty()) {
                    Text(
                        text = emptyLabel,
                        fontFamily = DmSansFamily,
                        fontSize = 12.5.sp,
                        color = pal.textMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        groupedEntries.take(4).forEach { entry ->
                            val platePal = getPlateVisualPalette(
                                type = entry.plate.type,
                                weightLb = entry.weightLbEach,
                                nativeWeight = entry.plate.weight,
                                nativeUnit = entry.plate.unit
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (entry.plate.type == PlateType.MAGNETIC) {
                                    Canvas(modifier = Modifier.size(9.dp)) {
                                        val r = size.minDimension / 2f
                                        val tl = Offset(size.width / 2f - r, size.height / 2f - r)
                                        val sz = Size(r * 2f, r * 2f)
                                        drawArc(
                                            color = Color(0xFFDC2626),
                                            startAngle = 90f,
                                            sweepAngle = 180f,
                                            useCenter = true,
                                            topLeft = tl,
                                            size = sz
                                        )
                                        drawArc(
                                            color = Color(0xFF2563EB),
                                            startAngle = -90f,
                                            sweepAngle = 180f,
                                            useCenter = true,
                                            topLeft = tl,
                                            size = sz
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(platePal.fill)
                                    )
                                }
                                Text(
                                    text = "${entry.countPerUnit}× ${fmtWeight(entry.plate.weight)} ${entry.plate.unit.wire}",
                                    style = TextStyle(
                                        fontFamily = DmSansFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        fontFeatureSettings = "tnum, lnum"
                                    ),
                                    color = pal.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (groupedEntries.size > 4) {
                            Text(
                                text = "+${groupedEntries.size - 4} more sizes",
                                fontFamily = DmSansFamily,
                                fontSize = 11.5.sp,
                                color = pal.textMuted
                            )
                        }
                    }

                    if (countSummary != null) {
                        Text(
                            text = countSummary,
                            fontFamily = DmSansFamily,
                            fontSize = 11.5.sp,
                            color = pal.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        },
        measurePolicy = object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>,
                constraints: Constraints
            ): MeasureResult {
                val fallbackTotalW = 360.dp.toPx()
                val totalW = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) {
                    constraints.maxWidth.toFloat()
                } else {
                    fallbackTotalW
                }
                val gapPx = rowGapPx.roundToInt()
                val idealCanvasW = computeIdealCanvasWidthPx(totalW).roundToInt()
                    .coerceIn(0, if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE)
                val infoW = if (constraints.hasBoundedWidth) {
                    (constraints.maxWidth - idealCanvasW - gapPx).coerceAtLeast(0)
                } else {
                    140.dp.roundToPx()
                }
                val canvasH = canvasHeightPx.roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
                val canvasPlaceable = measurables[0].measure(Constraints.fixed(idealCanvasW, canvasH))
                val infoPlaceable = measurables[1].measure(
                    Constraints(
                        minWidth = infoW,
                        maxWidth = infoW,
                        minHeight = 0,
                        maxHeight = constraints.maxHeight
                    )
                )
                val layoutW = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    (canvasPlaceable.width + gapPx + infoPlaceable.width)
                        .coerceIn(constraints.minWidth, constraints.maxWidth)
                }
                val layoutH = max(canvasPlaceable.height, infoPlaceable.height)
                    .coerceIn(constraints.minHeight, constraints.maxHeight)
                return layout(layoutW, layoutH) {
                    canvasPlaceable.placeRelative(0, (layoutH - canvasPlaceable.height) / 2)
                    infoPlaceable.placeRelative(
                        canvasPlaceable.width + gapPx,
                        (layoutH - infoPlaceable.height) / 2
                    )
                }
            }

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ): Int {
                val fallbackTotalW = 360.dp.toPx()
                val totalW = if (width > 0 && width != Constraints.Infinity) width.toFloat() else fallbackTotalW
                val idealCanvasW = computeIdealCanvasWidthPx(totalW)
                val infoW = (totalW - idealCanvasW - rowGapPx).roundToInt().coerceAtLeast(1)
                val infoH = measurables[1].minIntrinsicHeight(infoW)
                return max(canvasHeightPx.roundToInt(), infoH)
            }

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ): Int {
                val fallbackTotalW = 360.dp.toPx()
                val totalW = if (width > 0 && width != Constraints.Infinity) width.toFloat() else fallbackTotalW
                val idealCanvasW = computeIdealCanvasWidthPx(totalW)
                val infoW = (totalW - idealCanvasW - rowGapPx).roundToInt().coerceAtLeast(1)
                val infoH = measurables[1].maxIntrinsicHeight(infoW)
                return max(canvasHeightPx.roundToInt(), infoH)
            }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ): Int {
                val infoMinW = measurables[1].minIntrinsicWidth(height)
                return (fixedWidthPx + rowGapPx).roundToInt() + infoMinW
            }

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ): Int {
                val infoMaxW = measurables[1].maxIntrinsicWidth(height)
                val idealCanvasW = computeIdealCanvasWidthPx(360.dp.toPx())
                return (idealCanvasW + rowGapPx).roundToInt() + infoMaxW
            }
        }
    )
}

@Composable
private fun WeightStackSchematic(
    result: StationResult,
    unit: WeightUnit,
    compact: Boolean,
    onSelectPin: ((Int) -> Unit)?,
    modifier: Modifier
) {
    val stackInfo = result.stackInfo ?: return
    val pal = ClipboardTheme.palette
    val isDark = pal.isDark
    val haptics = LocalHapticFeedback.current
    val preset = stackInfo.preset
    val pinIndex = stackInfo.pinIndex
    val hornCount = stackInfo.hornCount

    val hornPlates = expandEntries(result.entries, PlatePlacement.HORN)
    val microPlates = expandEntries(result.entries, PlatePlacement.TOP)

    val totalLayers = max(1, preset.stackPlateCount)
    val maxPin = max(0, preset.stackPlateCount)
    val canExpandStack = totalLayers > 8
    var expandedStack by remember(preset.id) { mutableStateOf(false) }

    // Smoothly slide the stack pin between non-zero positions (matching 360ms app slide timing);
    // snap silently when emerging from no pin (0) and fade alpha in/out cleanly.
    var lastSeenPin by remember(preset.id) { mutableIntStateOf(pinIndex) }
    var lastNonZeroPin by remember(preset.id) { mutableIntStateOf(pinIndex.coerceAtLeast(1)) }
    val insertingFromZero = pinIndex > 0 && lastSeenPin <= 0
    val targetPinPos = if (pinIndex > 0) pinIndex.toFloat() else lastNonZeroPin.toFloat()
    val animatedPinPos by animateFloatAsState(
        targetValue = targetPinPos,
        animationSpec = if (insertingFromZero) snap() else tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "stack_pin_slide"
    )
    val pinAlpha by animateFloatAsState(
        targetValue = if (pinIndex > 0) 1f else 0f,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "stack_pin_alpha"
    )
    SideEffect {
        lastSeenPin = pinIndex
        if (pinIndex > 0) lastNonZeroPin = pinIndex
    }

    // Show the full stack immediately for standard stacks (<= 8 plates) or when expanded;
    // keep tall custom stacks compactly zoomed until expanded in one tap.
    val targetVisibleLayers = if (!canExpandStack || expandedStack) {
        totalLayers
    } else {
        (pinIndex + 2).coerceIn(min(totalLayers, 6), totalLayers)
    }
    val animatedVisibleLayers by animateFloatAsState(
        targetValue = targetVisibleLayers.toFloat(),
        animationSpec = tween(durationMillis = 220),
        label = "stack_zoom_layers"
    )

    val hasHorns = hornCount > 0 && hornPlates.isNotEmpty()
    val showHalfStack = false
    val vbW = if (showHalfStack) 168f else if (hasHorns) 304f else 220f
    val topY = when {
        hasHorns -> 32f
        else -> 22f
    }
    val topH = if (compact) 26f else 32f
    val bottomMargin = 10f
    val stackStartY = topY + topH + 3.5f

    val baseVbH = if (compact) 184f else 240f
    val targetVbH = if (canExpandStack && expandedStack) {
        max(baseVbH, (stackStartY + bottomMargin + totalLayers * 14.5f).coerceAtMost(420f))
    } else {
        baseVbH
    }
    val vbH by animateFloatAsState(
        targetValue = targetVbH,
        animationSpec = tween(durationMillis = 220),
        label = "stack_vb_h"
    )
    val canvasHeight = vbH.dp
    val desc = if (pinIndex == 0) {
        "Weight stack with no pin, top block ${fmtDisplay(result.achievedLb, unit)} ${unit.wire}"
    } else {
        "Weight stack at pin $pinIndex with ${fmtDisplay(result.achievedLb, unit)} ${unit.wire}"
    }

    val availH = (vbH - stackStartY - bottomMargin).coerceAtLeast(48f)

    val visibleCountFloat = animatedVisibleLayers.coerceIn(1f, totalLayers.toFloat())
    val textMeasurer = rememberTextMeasurer()
    val layerStep = (availH / visibleCountFloat).coerceIn(7f, 28f)
    val layerGap = (layerStep * 0.16f).coerceIn(1.5f, 3.4f)
    val layerH = (layerStep - layerGap).coerceAtLeast(5f)
    val maxRenderableBottomY = stackStartY + availH + 2f

    val drawnCount = ((maxRenderableBottomY - stackStartY) / layerStep).toInt().coerceIn(0, totalLayers)
    val hiddenBelow = (totalLayers - drawnCount).coerceAtLeast(0)

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHalfStack) {
            Text(
                text = "1 SIDE SHOWN",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.textMuted,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight)
                .semantics { contentDescription = desc },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Canvas(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight()
                .testTag("stack_pin_canvas_${result.stationId}")
                .semantics { this[StackPinAnimatedPositionKey] = if (pinAlpha > 0.001f) animatedPinPos else 0f }
                .then(
                    if (onSelectPin != null) {
                        Modifier.pointerInput(
                            onSelectPin,
                            pinIndex,
                            maxPin,
                            drawnCount,
                            hiddenBelow,
                            topY,
                            topH,
                            stackStartY,
                            layerStep,
                            vbW,
                            vbH,
                            expandedStack
                        ) {
                            detectTapGestures { offset ->
                                val canvasW = size.width.toFloat()
                                val canvasH = size.height.toFloat()
                                if (canvasW <= 0f || canvasH <= 0f) return@detectTapGestures
                                val s = min(canvasW / vbW, canvasH / vbH)
                                val ox = (canvasW - vbW * s) / 2f
                                val oy = (canvasH - vbH * s) / 2f
                                val vbTapY = (offset.y - oy) / s
                                val newPin = when {
                                    maxPin == 0 -> 0
                                    vbTapY <= topY + topH + 1.75f -> 0
                                    else -> {
                                        val layerIdx = ((vbTapY - stackStartY) / layerStep).toInt()
                                        when {
                                            layerIdx < 0 -> 0
                                            layerIdx < drawnCount -> (layerIdx + 1).coerceIn(1, maxPin)
                                            hiddenBelow > 0 -> max(pinIndex + 1, drawnCount + 1).coerceAtMost(maxPin)
                                            else -> drawnCount.coerceIn(1, maxPin)
                                        }
                                    }
                                }
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPin(newPin)
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            val sx = size.width / vbW
            val sy = size.height / vbH
            val s = min(sx, sy)
            val ox = (size.width - vbW * s) / 2f
            val oy = (size.height - vbH * s) / 2f

            val cutX = 14f
            val cx = if (showHalfStack) cutX else vbW / 2f - 6f
            val railColor = if (isDark) Color(0xFF68707D) else Color(0xFF8D95A1)
            val inactiveFill = if (isDark) Color(0xFF2A251E) else Color(0xFFEAE1C7)
            val inactiveStroke = if (isDark) Color(0xFF463E32) else Color(0xFFC7B892)
            val activeFill = if (isDark) Color(0xFF584E3E) else Color(0xFF40352A)
            val activeStroke = if (isDark) Color(0xFF786B57) else Color(0xFF261F18)
            val topBlockFill = if (isDark) Color(0xFF4F4639) else Color(0xFF332A21)
            val pinColor = Color(0xFFEAB308)

            val stackW = if (hasHorns) 140f else 156f
            val stackLeft = if (showHalfStack) cutX else cx - stackW / 2f
            val stackRight = cx + stackW / 2f
            val drawnStackW = if (showHalfStack) stackRight - cutX else stackW

            val lastDrawnBottomY = stackStartY + (drawnCount * layerStep).coerceAtMost(availH)

            val rodBottomY = (if (hiddenBelow > 0) lastDrawnBottomY + 8f else lastDrawnBottomY + 6f)
                .coerceAtMost(vbH - 4f)
            val rodBrush = if (hiddenBelow > 0) {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to railColor,
                        0.82f to railColor,
                        1.0f to Color.Transparent
                    ),
                    startY = oy + (topY - 10f) * s,
                    endY = oy + rodBottomY * s
                )
            } else {
                null
            }
            val rodHeight = (rodBottomY - (topY - 10f)).coerceAtLeast(10f)

            // Pre-build jagged cutaway path so half-stack geometry is truly clipped along this edge
            val cutPx = ox + cutX * s
            val cutStrokeTop = oy + (topY - 12f) * s
            val cutStrokeBottom = oy + rodBottomY * s
            val amp = 4.2f * s
            val segH = 18f * s
            val cutEdgePath = Path()
            val cutClipPath = Path()
            if (showHalfStack) {
                val clipTop = oy + (topY - 18f) * s
                val clipBottom = oy + (vbH + 4f) * s
                cutEdgePath.moveTo(cutPx, cutStrokeTop)
                cutClipPath.moveTo(cutPx, clipTop)
                cutClipPath.lineTo(cutPx, cutStrokeTop)
                var y = cutStrokeTop
                var dir = 1f
                while (y < cutStrokeBottom - segH * 0.5f) {
                    val nextY = min(y + segH, cutStrokeBottom)
                    val peakX = cutPx + amp * dir
                    val midY = (y + nextY) / 2f
                    cutEdgePath.lineTo(peakX, midY)
                    cutEdgePath.lineTo(cutPx, nextY)
                    cutClipPath.lineTo(peakX, midY)
                    cutClipPath.lineTo(cutPx, nextY)
                    y = nextY
                    dir = -dir
                }
                cutEdgePath.lineTo(cutPx, cutStrokeBottom)
                cutClipPath.lineTo(cutPx, cutStrokeBottom)
                cutClipPath.lineTo(cutPx, clipBottom)
                cutClipPath.lineTo(size.width + 100f, clipBottom)
                cutClipPath.lineTo(size.width + 100f, clipTop)
                cutClipPath.close()
            }

            if (rodBrush != null) {
                if (!showHalfStack) {
                    drawRoundRect(
                        brush = rodBrush,
                        topLeft = Offset(ox + (cx - 46f) * s, oy + (topY - 10f) * s),
                        size = Size(4f * s, rodHeight * s),
                        cornerRadius = CornerRadius(1f * s, 1f * s)
                    )
                }
                drawRoundRect(
                    brush = rodBrush,
                    topLeft = Offset(ox + (cx + 42f) * s, oy + (topY - 10f) * s),
                    size = Size(4f * s, rodHeight * s),
                    cornerRadius = CornerRadius(1f * s, 1f * s)
                )
            } else {
                if (!showHalfStack) {
                    drawRoundRect(
                        color = railColor,
                        topLeft = Offset(ox + (cx - 46f) * s, oy + (topY - 10f) * s),
                        size = Size(4f * s, rodHeight * s),
                        cornerRadius = CornerRadius(1f * s, 1f * s)
                    )
                }
                drawRoundRect(
                    color = railColor,
                    topLeft = Offset(ox + (cx + 42f) * s, oy + (topY - 10f) * s),
                    size = Size(4f * s, rodHeight * s),
                    cornerRadius = CornerRadius(1f * s, 1f * s)
                )
            }

            // 20-degree upward-angled chrome weight horns mounted to top block sides (Mikolo F7 style)
            val hornsToDraw = hornCount.coerceIn(0, 2)
            val hornY = topY + topH * 0.56f
            val hornRodLen = 58f
            val hornAngleDeg = 20f
            val bracketFill = if (isDark) Color(0xFF3E3830) else Color(0xFF2B241E)
            val bumperFill = if (isDark) Color(0xFF1F1D1A) else Color(0xFF181614)
            val sleeveHi = if (isDark) Color(0xFFB7C0CC) else Color(0xFFD5DCE4)
            val sleeveLo = if (isDark) Color(0xFF5D6673) else Color(0xFF7B8594)
            if (hasHorns && hornsToDraw >= 1) {
                fun drawAngledHorn(isRight: Boolean) {
                    val anchorX = ox + (if (isRight) stackRight else stackLeft) * s
                    val anchorY = oy + hornY * s
                    val dir = if (isRight) 1f else -1f

                    // Bolted steel side bracket on the top block
                    val brW = 7f * s
                    val brH = (topH * 0.78f) * s
                    drawRoundRect(
                        color = bracketFill,
                        topLeft = Offset(if (isRight) anchorX - 2f * s else anchorX - brW + 2f * s, anchorY - brH / 2f),
                        size = Size(brW, brH),
                        cornerRadius = CornerRadius(1.5f * s, 1.5f * s)
                    )
                    // Subtle bolt heads on side bracket
                    listOf(-brH * 0.28f, brH * 0.28f).forEach { dy ->
                        drawCircle(
                            color = sleeveHi.copy(alpha = 0.65f),
                            radius = 1.3f * s,
                            center = Offset(anchorX + dir * 1.5f * s, anchorY + dy)
                        )
                    }

                    rotate(degrees = if (isRight) -hornAngleDeg else hornAngleDeg, pivot = Offset(anchorX, anchorY)) {
                        val rodStart = if (isRight) anchorX + 3f * s else anchorX - (hornRodLen + 3f) * s
                        val rodW = hornRodLen * s
                        val rodH = 8.5f * s
                        // Angled chrome sleeve
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(sleeveHi, sleeveLo),
                                startY = anchorY - rodH / 2f,
                                endY = anchorY + rodH / 2f
                            ),
                            topLeft = Offset(rodStart, anchorY - rodH / 2f),
                            size = Size(rodW, rodH),
                            cornerRadius = CornerRadius(2.5f * s, 2.5f * s)
                        )
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.25f),
                            topLeft = Offset(rodStart, anchorY - rodH / 2f),
                            size = Size(rodW, rodH),
                            cornerRadius = CornerRadius(2.5f * s, 2.5f * s),
                            style = Stroke(width = 0.9f * s)
                        )
                        // Base flange / rubber stopper ring so plates sit flush off the carriage
                        val stopW = 5f * s
                        val stopH = 16f * s
                        val stopX = if (isRight) anchorX + 3f * s else anchorX - 3f * s - stopW
                        drawRoundRect(
                            color = bumperFill,
                            topLeft = Offset(stopX, anchorY - stopH / 2f),
                            size = Size(stopW, stopH),
                            cornerRadius = CornerRadius(1.5f * s, 1.5f * s)
                        )
                        // Protective dark end cap at the tip
                        val capW = 4.5f * s
                        val capX = if (isRight) rodStart + rodW - capW else rodStart
                        drawRoundRect(
                            color = bumperFill,
                            topLeft = Offset(capX, anchorY - rodH / 2f - 0.6f * s),
                            size = Size(capW, rodH + 1.2f * s),
                            cornerRadius = CornerRadius(2f * s, 2f * s)
                        )

                        // Plates seated perpendicular to the 20-degree horn
                        var dist = 9f
                        for (hp in hornPlates) {
                            val dims = getPlateDims(hp.type, hp.weightLb, if (compact) 0.50f else 0.60f)
                            val pw = dims.w.coerceIn(5f, 13f)
                            val ph = dims.h.coerceIn(18f, 50f)
                            val px = if (isRight) anchorX + dist * s else anchorX - (dist + pw) * s
                            val py = anchorY - ph * s / 2f
                            val pPal = getPlateVisualPalette(hp.type, hp.weightLb, hp.nativeWeight, hp.unit)
                            drawPlateRect(textMeasurer = textMeasurer, px, py, pw * s, ph * s, hp.type, pPal, s, false, hp.label)
                            dist += pw + 2f
                        }
                    }
                }

                drawAngledHorn(isRight = true)
                if (hornsToDraw >= 2 && !showHalfStack) {
                    drawAngledHorn(isRight = false)
                }
            }

            // Draw stack stem, top block, lower plates, and inactive holes (truly clipped on half-stack)
            val topCenterY = topY + topH / 2f
            fun drawStackBody() {
                if (pinAlpha > 0.01f && animatedPinPos > 0f) {
                    val stemEndY = (stackStartY + (animatedPinPos - 1f) * layerStep + layerH / 2f + 3f)
                        .coerceAtMost(lastDrawnBottomY + 2f)
                    drawRoundRect(
                        color = pinColor.copy(alpha = 0.55f * pinAlpha),
                        topLeft = Offset(ox + (cx - 3f) * s, oy + (topY - 14f) * s),
                        size = Size(6f * s, (stemEndY - (topY - 14f)).coerceAtLeast(8f) * s),
                        cornerRadius = CornerRadius(1f * s, 1f * s)
                    )
                }

                // Top block extended slightly past cutX when clipped so zigzag slices cleanly through it
                val blockLeftX = if (showHalfStack) cutX - 10f else stackLeft
                val blockDrawW = stackRight - blockLeftX
                drawRoundRect(
                    color = topBlockFill,
                    topLeft = Offset(ox + blockLeftX * s, oy + topY * s),
                    size = Size(blockDrawW * s, topH * s),
                    cornerRadius = CornerRadius(3f * s, 3f * s)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = min(3.4f, topH / 5f) * s,
                    center = Offset(ox + cx * s, oy + topCenterY * s)
                )

                // Lower visible plates scaled smoothly by pin zoom level
                for (idx in 0 until drawnCount) {
                    val plateHighlight = (animatedPinPos - idx).coerceIn(0f, 1f) * pinAlpha
                    val ly = stackStartY + idx * layerStep
                    val rowAlpha = if (hiddenBelow > 0 && idx == drawnCount - 1) 0.55f else 1f
                    val rowCy = ly + layerH / 2f
                    val plateLeftX = if (showHalfStack) cutX - 10f else stackLeft + 4f
                    val plateDrawW = (stackRight - 4f) - plateLeftX

                    drawRoundRect(
                        color = lerp(inactiveFill, activeFill, plateHighlight).copy(alpha = rowAlpha),
                        topLeft = Offset(ox + plateLeftX * s, oy + ly * s),
                        size = Size(plateDrawW * s, layerH * s),
                        cornerRadius = CornerRadius(2f * s, 2f * s)
                    )
                    drawRoundRect(
                        color = lerp(inactiveStroke, activeStroke, plateHighlight).copy(alpha = rowAlpha),
                        topLeft = Offset(ox + plateLeftX * s, oy + ly * s),
                        size = Size(plateDrawW * s, layerH * s),
                        cornerRadius = CornerRadius(2f * s, 2f * s),
                        style = Stroke(width = 1f * s)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.24f * rowAlpha),
                        radius = min(3f, layerH / 3f) * s,
                        center = Offset(ox + cx * s, oy + rowCy * s)
                    )
                }
            }

            if (showHalfStack) {
                clipPath(cutClipPath) {
                    drawStackBody()
                }
                drawPath(
                    path = cutEdgePath,
                    color = railColor,
                    style = Stroke(width = 1.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawStackBody()
            }

            // Micro-weights mounted on front center of the top horn block
            if (microPlates.isNotEmpty()) {
                val discD = (topH * 0.84f).coerceIn(21f, 27f)
                val gap = 4f
                val totalW = microPlates.size * discD + (microPlates.size - 1) * gap
                microPlates.forEachIndexed { idx, mp ->
                    val mcx = ox + (cx - totalW / 2f + discD / 2f + idx * (discD + gap)) * s
                    val mcy = oy + topCenterY * s
                    val r = (discD / 2f) * s
                    val topLeft = Offset(mcx - r, mcy - r)
                    val discSize = Size(r * 2f, r * 2f)
                    if (mp.type == PlateType.MAGNETIC) {
                        drawArc(
                            color = Color(0xFFDC2626),
                            startAngle = 90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = discSize
                        )
                        drawArc(
                            color = Color(0xFF2563EB),
                            startAngle = -90f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = topLeft,
                            size = discSize
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.25f),
                            radius = r,
                            center = Offset(mcx, mcy),
                            style = Stroke(width = 1f * s)
                        )
                        drawCenteredText(
                            textMeasurer = textMeasurer,
                            text = mp.label,
                            cx = mcx,
                            cy = mcy,
                            color = Color.White,
                            sizePx = (if (mp.label.length >= 4) 7.4f else 8.6f) * s
                        )
                    } else {
                        val pPal = getPlateVisualPalette(mp.type, mp.weightLb, mp.nativeWeight, mp.unit)
                        val mw = 28f
                        val mh = 11f
                        drawRoundRect(
                            color = pPal.fill,
                            topLeft = Offset(mcx - (mw / 2f) * s, mcy - (mh / 2f) * s),
                            size = Size(mw * s, mh * s),
                            cornerRadius = CornerRadius(2f * s, 2f * s)
                        )
                        drawRoundRect(
                            color = pPal.stroke,
                            topLeft = Offset(mcx - (mw / 2f) * s, mcy - (mh / 2f) * s),
                            size = Size(mw * s, mh * s),
                            cornerRadius = CornerRadius(2f * s, 2f * s),
                            style = Stroke(width = 1f * s)
                        )
                        drawCenteredText(
                            textMeasurer = textMeasurer,
                            text = mp.label,
                            cx = mcx,
                            cy = mcy,
                            color = pPal.text,
                            sizePx = 7.5f * s
                        )
                    }
                }
            }

            // Front-facing yellow selector pin slides smoothly between slots and fades on 0
            val activePinVisible = pinAlpha > 0.01f && drawnCount > 0 && animatedPinPos in 0.5f..(drawnCount + 0.45f)
            if (activePinVisible) {
                val clampedPinPos = animatedPinPos.coerceIn(1f, drawnCount.toFloat())
                val activePinCy = stackStartY + (clampedPinPos - 1f) * layerStep + layerH / 2f
                val pinR = min(7.8f, layerH * 0.48f).coerceAtLeast(5.6f) * s
                val pinCenter = Offset(ox + cx * s, oy + activePinCy * s)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f * pinAlpha),
                    radius = pinR + 1.1f * s,
                    center = pinCenter.copy(y = pinCenter.y + 1f * s)
                )
                drawCircle(
                    color = pinColor.copy(alpha = pinAlpha),
                    radius = pinR,
                    center = pinCenter
                )
                drawCircle(
                    color = Color(0xFF4B3702).copy(alpha = 0.65f * pinAlpha),
                    radius = pinR,
                    center = pinCenter,
                    style = Stroke(width = 1.3f * s)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.48f * pinAlpha),
                    radius = pinR * 0.28f,
                    center = Offset(pinCenter.x - pinR * 0.28f, pinCenter.y - pinR * 0.28f)
                )
            }
        }

        // Info column showing only what is currently in use
        Column(
            modifier = Modifier.weight(0.42f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (pinIndex == 0) "NO PIN" else "PIN #$pinIndex",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 18.sp else 20.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = if (pinIndex == 0) pal.textMuted else pal.accent,
                maxLines = 1
            )
            Text(
                text = "Top · ${fmtDisplay(stackInfo.topLayerLb, unit)} ${unit.wire}",
                style = TextStyle(
                    fontFamily = DmSansFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum, lnum"
                ),
                color = pal.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (pinIndex > 0) {
                Text(
                    text = "$pinIndex × ${fmtDisplay(stackInfo.stackPlateLb, unit)} ${unit.wire} plates",
                    style = TextStyle(
                        fontFamily = DmSansFamily,
                        fontSize = 12.5.sp,
                        fontFeatureSettings = "tnum, lnum"
                    ),
                    color = pal.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onSelectPin != null) {
                Text(
                    text = if (pinIndex == 0) "Tap stack to set pin" else "Tap stack to move pin",
                    fontFamily = DmSansFamily,
                    fontSize = 11.5.sp,
                    color = pal.textMuted,
                    maxLines = 2,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            if (canExpandStack) {
                PaperCheckbox(
                    checked = expandedStack,
                    onCheckedChange = { expandedStack = it },
                    label = "All $totalLayers",
                    modifier = Modifier.testTag("stack_expand_toggle_${result.stationId}")
                )
            }
        }
        }
    }
}

private fun DrawScope.drawLeftCutawayBar(
    leftX: Float,
    rightX: Float,
    cy: Float,
    halfHeight: Float,
    fillColor: Color,
    cutStrokeColor: Color,
    amp: Float,
    dpPx: Float
) {
    val top = cy - halfHeight
    val bottom = cy + halfHeight
    val h = bottom - top
    val fillPath = Path().apply {
        moveTo(leftX, top)
        lineTo(rightX, top)
        lineTo(rightX, bottom)
        lineTo(leftX, bottom)
        lineTo(leftX - amp, top + h * 0.68f)
        lineTo(leftX + amp, top + h * 0.34f)
        close()
    }
    drawPath(path = fillPath, color = fillColor)

    val cutEdge = Path().apply {
        moveTo(leftX, top - 2f * dpPx)
        lineTo(leftX + amp, top + h * 0.34f)
        lineTo(leftX - amp, top + h * 0.68f)
        lineTo(leftX, bottom + 2f * dpPx)
    }
    drawPath(
        path = cutEdge,
        color = cutStrokeColor,
        style = Stroke(width = 1.4f * dpPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawRightCutawayBar(
    leftX: Float,
    rightX: Float,
    cy: Float,
    halfHeight: Float,
    fillColor: Color,
    cutStrokeColor: Color,
    amp: Float,
    dpPx: Float
) {
    val top = cy - halfHeight
    val bottom = cy + halfHeight
    val h = bottom - top
    val fillPath = Path().apply {
        moveTo(leftX, top)
        lineTo(rightX, top)
        lineTo(rightX - amp, top + h * 0.34f)
        lineTo(rightX + amp, top + h * 0.68f)
        lineTo(rightX, bottom)
        lineTo(leftX, bottom)
        close()
    }
    drawPath(path = fillPath, color = fillColor)

    val cutEdge = Path().apply {
        moveTo(rightX, top - 2f * dpPx)
        lineTo(rightX - amp, top + h * 0.34f)
        lineTo(rightX + amp, top + h * 0.68f)
        lineTo(rightX, bottom + 2f * dpPx)
    }
    drawPath(
        path = cutEdge,
        color = cutStrokeColor,
        style = Stroke(width = 1.4f * dpPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawPlateRect(textMeasurer: TextMeasurer, 
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    type: PlateType,
    pPal: PlatePalette,
    dpPx: Float,
    showRotatedLabel: Boolean,
    label: String
) {
    val radius = if (type == PlateType.BUMPER) 4f * dpPx else 2f * dpPx
    if (type == PlateType.MAGNETIC) {
        drawRoundRect(
            color = Color(0xFFDC2626),
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius)
        )
        clipRect(left = x, top = y + h / 2f, right = x + w, bottom = y + h) {
            drawRoundRect(
                color = Color(0xFF2563EB),
                topLeft = Offset(x, y),
                size = Size(w, h),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
    } else {
        drawRoundRect(
            color = pPal.fill,
            topLeft = Offset(x, y),
            size = Size(w, h),
            cornerRadius = CornerRadius(radius, radius)
        )
    }

    val dash = if (type == PlateType.MAGNETIC) {
        PathEffect.dashPathEffect(floatArrayOf(3.5f * dpPx, 1.8f * dpPx))
    } else {
        null
    }
    drawRoundRect(
        color = if (type == PlateType.MAGNETIC) Color(0xFF1E293B) else pPal.stroke,
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = 1.4f * dpPx, pathEffect = dash)
    )

    // Clip-on top tab cue
    if (type == PlateType.CLIPON) {
        val tabW = max(3f * dpPx, w - 2f * dpPx)
        val tabH = 6f * dpPx
        drawRoundRect(
            color = pPal.fill,
            topLeft = Offset(x + 1f * dpPx, y - tabH),
            size = Size(tabW, tabH),
            cornerRadius = CornerRadius(1.5f * dpPx, 1.5f * dpPx)
        )
        drawRoundRect(
            color = pPal.stroke,
            topLeft = Offset(x + 1f * dpPx, y - tabH),
            size = Size(tabW, tabH),
            cornerRadius = CornerRadius(1.5f * dpPx, 1.5f * dpPx),
            style = Stroke(width = 1f * dpPx)
        )
    }

    if (showRotatedLabel) {
        val maxFontFromWidth = w * (if (label.length > 2) 0.50f else 0.60f)
        val maxFontFromHeight = h * 0.24f
        val fontSizePx = min(maxFontFromWidth, maxFontFromHeight).coerceIn(8.dp.toPx(), 13.5.dp.toPx())
        val style = TextStyle(color = pPal.text, fontSize = fontSizePx.toSp(), fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
        val layout = textMeasurer.measure(label, style)
        val cx = x + w / 2f
        val cy = y + h / 2f
        rotate(degrees = -90f, pivot = Offset(cx, cy)) {
            drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f))
        }
    }
}

private fun DrawScope.drawCenteredText(textMeasurer: TextMeasurer, 
    text: String,
    cx: Float,
    cy: Float,
    color: Color,
    sizePx: Float,
    mono: Boolean = false
) {
    val style = TextStyle(color = color, fontSize = sizePx.toSp(), fontWeight = if (mono) FontWeight.Normal else FontWeight.Bold, fontFamily = FontFamily.SansSerif)
    val layout = textMeasurer.measure(text, style)
    drawText(layout, topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f))
}

private fun DrawScope.drawLeftText(textMeasurer: TextMeasurer, 
    text: String,
    x: Float,
    cy: Float,
    color: Color,
    sizePx: Float
) {
    val style = TextStyle(color = color, fontSize = sizePx.toSp(), fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)
    val layout = textMeasurer.measure(text, style)
    drawText(layout, topLeft = Offset(x, cy - layout.size.height / 2f))
}
