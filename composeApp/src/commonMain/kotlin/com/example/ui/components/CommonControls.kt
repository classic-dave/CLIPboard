package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlateType
import com.example.data.WeightUnit
import com.example.data.fmtWeight
import com.example.data.toLb
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.MarkerFamily
import com.example.ui.theme.ClipboardTheme

/**
 * Controlled numeric field that avoids sticky leading zeros while allowing smooth
 * clearing and decimal editing before committing on blur or valid parse.
 */
@Composable
fun NumericField(
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    min: Double = 0.0,
    max: Double? = null,
    allowDecimal: Boolean = true,
    textStyle: TextStyle? = null,
    textAlign: TextAlign = TextAlign.Start,
    suffix: String? = null,
    showChrome: Boolean = true,
    enabled: Boolean = true,
    textModifier: Modifier = Modifier,
    selectAllOnFocus: Boolean = true,
    onFocusedChange: (Boolean) -> Unit = {}
) {
    val pal = ClipboardTheme.palette
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var draft by remember {
        val initial = fmtWeight(value)
        mutableStateOf(TextFieldValue(text = initial, selection = TextRange(initial.length)))
    }
    var pendingSelectAll by remember { mutableStateOf(false) }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()

    LaunchedEffect(value, focused) {
        if (!focused) {
            val formatted = fmtWeight(value)
            if (draft.text != formatted) {
                draft = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
            }
        }
    }

    LaunchedEffect(focused, pendingSelectAll) {
        if (selectAllOnFocus && focused && pendingSelectAll) {
            withFrameNanos { }
            if (focused && pendingSelectAll) {
                draft = draft.copy(selection = TextRange(0, draft.text.length))
                pendingSelectAll = false
            }
        }
    }

    fun clamp(n: Double): Double {
        var out = n.coerceAtLeast(min)
        if (max != null) out = out.coerceAtMost(max)
        return out
    }

    val baseStyle = textStyle ?: TextStyle(
        fontFamily = MarkerFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.5.sp,
        lineHeight = 25.sp
    )
    val inkColor = if (baseStyle.color != Color.Unspecified) baseStyle.color else pal.markerInk
    val effectiveStyle = baseStyle.copy(color = inkColor, textAlign = textAlign)

    val fieldShape = RoundedCornerShape(10.dp)
    val chromeModifier = if (showChrome) {
        Modifier
            .clip(fieldShape)
            .background(if (hovered && !focused) pal.surfaceSubtle.copy(alpha = 0.45f) else pal.surface)
            .border(
                width = if (focused) 1.5.dp else 1.dp,
                color = if (focused) pal.markerInk else if (hovered) pal.textMuted else pal.borderStrong,
                shape = fieldShape
            )
    } else {
        Modifier
    }

    val suffixColor = pal.textMuted
    val suffixSize = if (effectiveStyle.fontSize >= 24.sp) 14.sp else 12.sp

    val fieldCore: @Composable (Modifier) -> Unit = { fieldMod ->
        BasicTextField(
            value = draft,
            enabled = enabled,
            onValueChange = { incoming ->
                var cleaned = incoming.text.filter { ch ->
                    ch.isDigit() || (allowDecimal && ch == '.')
                }
                if (allowDecimal) {
                    val dotIdx = cleaned.indexOf('.')
                    if (dotIdx >= 0) {
                        cleaned = cleaned.substring(0, dotIdx + 1) +
                            cleaned.substring(dotIdx + 1).replace(".", "")
                    }
                }
                if (cleaned.length >= 2 && cleaned.startsWith('0') && cleaned[1].isDigit()) {
                    cleaned = cleaned.trimStart('0').ifEmpty { "0" }
                }

                if (selectAllOnFocus && pendingSelectAll && incoming.text == draft.text) {
                    draft = draft.copy(selection = TextRange(0, draft.text.length))
                    return@BasicTextField
                }
                if (incoming.text != draft.text) {
                    pendingSelectAll = false
                }

                val newSelection = if (cleaned == incoming.text) {
                    TextRange(
                        start = incoming.selection.start.coerceIn(0, cleaned.length),
                        end = incoming.selection.end.coerceIn(0, cleaned.length)
                    )
                } else {
                    TextRange(cleaned.length)
                }
                draft = TextFieldValue(text = cleaned, selection = newSelection)
                if (cleaned.isNotEmpty() && cleaned != ".") {
                    val parsed = cleaned.toDoubleOrNull()
                    if (parsed != null && !parsed.isNaN()) {
                        onValueChange(clamp(parsed))
                    }
                }
            },
            singleLine = true,
            textStyle = effectiveStyle,
            cursorBrush = SolidColor(inkColor),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() }
            ),
            modifier = fieldMod
                .focusRequester(focusRequester)
                .onFocusChanged { fs ->
                    val wasFocused = focused
                    focused = fs.isFocused
                    onFocusedChange(fs.isFocused)
                    if (!wasFocused && fs.isFocused) {
                        if (selectAllOnFocus) {
                            pendingSelectAll = true
                            draft = draft.copy(selection = TextRange(0, draft.text.length))
                        }
                    } else if (wasFocused && !fs.isFocused) {
                        pendingSelectAll = false
                        if (draft.text.isEmpty() || draft.text == ".") {
                            val fallback = maxOf(min, 0.0)
                            val formatted = fmtWeight(fallback)
                            draft = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
                            onValueChange(fallback)
                        } else {
                            val parsed = draft.text.toDoubleOrNull()
                            if (parsed == null) {
                                val formatted = fmtWeight(value)
                                draft = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
                            } else {
                                val c = clamp(parsed)
                                val formatted = fmtWeight(c)
                                draft = TextFieldValue(text = formatted, selection = TextRange(formatted.length))
                                onValueChange(c)
                            }
                        }
                    }
                }
        )
    }

    val horizontalPad = when {
        !showChrome -> 4.dp
        suffix == null && textAlign == TextAlign.Center -> 6.dp
        else -> 10.dp
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(chromeModifier)
            .hoverable(hoverSource)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusRequester.requestFocus() }
            .padding(
                horizontal = horizontalPad,
                vertical = if (showChrome) 7.dp else 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        if (suffix != null) {
            if (textAlign == TextAlign.Center) {
                val textMeasurer = rememberTextMeasurer()
                val density = LocalDensity.current
                val measureText = draft.text.ifEmpty { "0" }
                val measuredWidthDp = remember(measureText, effectiveStyle, density) {
                    val layout = textMeasurer.measure(
                        text = measureText,
                        style = effectiveStyle.copy(textAlign = TextAlign.Start),
                        softWrap = false,
                        maxLines = 1
                    )
                    val inkWidthPx = maxOf(
                        layout.size.width.toFloat(),
                        layout.getLineRight(0) - layout.getLineLeft(0),
                        layout.getLineRight(0)
                    )
                    with(density) { inkWidthPx.toDp() }
                }
                val cushionDp = if (effectiveStyle.fontSize >= 24.sp) 14.dp else 10.dp
                val minFieldWidthDp = if (effectiveStyle.fontSize >= 24.sp) 40.dp else 32.dp
                val desiredFieldWidth = (measuredWidthDp + cushionDp).coerceAtLeast(minFieldWidthDp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fieldCore(
                        Modifier
                            .weight(1f, fill = false)
                            .width(desiredFieldWidth)
                            .then(textModifier)
                    )
                    Text(
                        text = suffix,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = suffixSize,
                        color = suffixColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    fieldCore(textModifier.weight(1f))
                    Text(
                        text = suffix,
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = suffixSize,
                        color = suffixColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            fieldCore(textModifier.fillMaxWidth())
        }
    }
}

@Composable
fun IntField(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 0,
    max: Int? = null,
    textAlign: TextAlign = TextAlign.Center
) {
    NumericField(
        value = value.toDouble(),
        onValueChange = { onValueChange(it.toInt()) },
        modifier = modifier,
        min = min.toDouble(),
        max = max?.toDouble(),
        allowDecimal = false,
        textAlign = textAlign
    )
}

@Composable
fun PaperTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    textStyle: TextStyle? = null
) {
    val pal = ClipboardTheme.palette
    var focused by remember { mutableStateOf(false) }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val effectiveStyle = (textStyle ?: TextStyle(
        fontFamily = DmSansFamily,
        fontSize = 14.sp
    )).copy(color = pal.text)

    val fieldShape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(fieldShape)
            .background(if (hovered && !focused) pal.surfaceSubtle.copy(alpha = 0.45f) else pal.surface)
            .border(
                width = if (focused) 1.5.dp else 1.dp,
                color = if (focused) pal.accent else if (hovered) pal.textMuted else pal.borderStrong,
                shape = fieldShape
            )
            .hoverable(hoverSource)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = effectiveStyle.copy(color = pal.textSubtle)
            )
        }
        BasicTextField(
            value = value,
            enabled = enabled,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = effectiveStyle,
            cursorBrush = SolidColor(pal.accent),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
        )
    }
}

@Composable
fun SwatchSquare(
    type: PlateType,
    nativeWeight: Double,
    nativeUnit: WeightUnit,
    modifier: Modifier = Modifier
) {
    if (type == PlateType.MAGNETIC) {
        val magnetRed = Color(0xFFDC2626)
        val magnetBlue = Color(0xFF2563EB)
        val tipColor = Color(0xFFCBD5E1)
        Canvas(modifier = modifier.size(14.dp)) {
            val w = size.width
            val h = size.height
            val stroke = w * 0.24f
            val leftX = w * 0.22f
            val rightX = w * 0.78f
            val topY = h * 0.14f
            val arcTopY = h * 0.30f
            val arcH = h * 0.58f
            val arcSize = Size(rightX - leftX, arcH)
            drawLine(
                color = magnetRed,
                start = Offset(leftX, topY + stroke * 0.35f),
                end = Offset(leftX, arcTopY + arcH / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Butt
            )
            drawLine(
                color = magnetBlue,
                start = Offset(rightX, topY + stroke * 0.35f),
                end = Offset(rightX, arcTopY + arcH / 2f),
                strokeWidth = stroke,
                cap = StrokeCap.Butt
            )
            drawArc(
                color = magnetRed,
                startAngle = 90f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(leftX, arcTopY),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            drawArc(
                color = magnetBlue,
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(leftX, arcTopY),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            val tipH = h * 0.15f
            drawRect(
                color = tipColor,
                topLeft = Offset(leftX - stroke / 2f, topY),
                size = Size(stroke, tipH)
            )
            drawRect(
                color = tipColor,
                topLeft = Offset(rightX - stroke / 2f, topY),
                size = Size(stroke, tipH)
            )
        }
        return
    }
    val pal = getPlateVisualPalette(type, toLb(nativeWeight, nativeUnit), nativeWeight, nativeUnit)
    val shape = if (type == PlateType.CLIPON) CircleShape else RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .size(12.dp)
            .clip(shape)
            .background(pal.fill)
            .border(1.dp, pal.stroke, shape)
    )
}

@Immutable
data class SegmentedControlColors(
    val trackBg: Color,
    val trackBorder: Color,
    val divider: Color,
    val activeBg: Color,
    val activeFg: Color,
    val inactiveFg: Color,
    val hoverBg: Color,
    val focusRing: Color
)

object SegmentedControlDefaults {
    @Composable
    fun paperColors(): SegmentedControlColors {
        val pal = ClipboardTheme.palette
        return SegmentedControlColors(
            trackBg = pal.surfaceRecessed.copy(alpha = if (pal.isDark) 0.86f else 0.72f),
            trackBorder = pal.borderStrong.copy(alpha = if (pal.isDark) 0.85f else 0.90f),
            divider = pal.borderStrong.copy(alpha = 0.50f),
            activeBg = pal.accent,
            activeFg = pal.accentFg,
            inactiveFg = pal.textMuted,
            hoverBg = pal.surfaceSubtle.copy(alpha = 0.70f),
            focusRing = pal.accent
        )
    }

    @Composable
    fun woodBoardColors(): SegmentedControlColors {
        val pal = ClipboardTheme.palette
        val cream = Color(0xFFFAF5EA)
        return SegmentedControlColors(
            trackBg = Color.Black.copy(alpha = 0.22f),
            trackBorder = cream.copy(alpha = 0.28f),
            divider = cream.copy(alpha = 0.20f),
            activeBg = cream,
            activeFg = Color(0xFF241E18),
            inactiveFg = Color(0xFFE7DAC5),
            hoverBg = cream.copy(alpha = 0.12f),
            focusRing = pal.highlight
        )
    }
}

/**
 * Material 3 connected single-choice segmented pill (`40.dp` visual capsule inside a
 * `48.dp` accessible touch target) so active selections sit flush with crisp hairline
 * dividers and zero nested pill-in-pill radius artifacts.
 */
@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    icon: ((T) -> ImageVector)? = null,
    testTag: ((T) -> String)? = null,
    colors: SegmentedControlColors = SegmentedControlDefaults.paperColors(),
    textStyle: TextStyle? = null
) {
    val pal = ClipboardTheme.palette
    val visualHeight = 40.dp
    val cornerRadius = visualHeight / 2f

    Box(
        modifier = modifier.heightIn(min = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { idx, option ->
                val isFirst = idx == 0
                val isLast = idx == options.lastIndex
                val isActive = option == selected
                val isEnabled = enabled(option)
                val nextActive = idx < options.lastIndex && options[idx + 1] == selected
                val segShape = when {
                    isFirst && isLast -> CircleShape
                    isFirst -> RoundedCornerShape(topStart = cornerRadius, bottomStart = cornerRadius)
                    isLast -> RoundedCornerShape(topEnd = cornerRadius, bottomEnd = cornerRadius)
                    else -> RectangleShape
                }

                val interaction = remember(option) { MutableInteractionSource() }
                val hovered by interaction.collectIsHoveredAsState()
                val focused by interaction.collectIsFocusedAsState()

                val targetBg = when {
                    isActive -> colors.activeBg
                    hovered && isEnabled -> colors.hoverBg
                    else -> colors.trackBg
                }
                val segBg by animateColorAsState(
                    targetValue = targetBg,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "seg_bg_$idx"
                )
                val targetFg = when {
                    isActive -> colors.activeFg
                    isEnabled -> colors.inactiveFg
                    else -> colors.inactiveFg.copy(alpha = 0.45f)
                }
                val segFg by animateColorAsState(
                    targetValue = targetFg,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "seg_fg_$idx"
                )

                val rippleColor = if (isActive) colors.activeFg else colors.activeBg
                val cellModifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .focusable(enabled = isEnabled, interactionSource = interaction)
                    .hoverable(interactionSource = interaction, enabled = isEnabled)
                    .selectable(
                        selected = isActive,
                        enabled = isEnabled,
                        role = Role.Tab,
                        interactionSource = interaction,
                        indication = androidx.compose.material3.ripple(
                            bounded = false,
                            radius = 28.dp,
                            color = rippleColor
                        ),
                        onClick = { onSelect(option) }
                    )
                    .let { m ->
                        val tag = testTag?.invoke(option)
                        if (tag != null) m.testTag(tag) else m
                    }

                Box(
                    modifier = cellModifier,
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(visualHeight)
                            .clip(segShape)
                            .background(segBg)
                            .then(
                                if (focused && isEnabled) Modifier.border(1.5.dp, colors.focusRing, segShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            val itemIcon = icon?.invoke(option)
                            if (itemIcon != null) {
                                Icon(
                                    imageVector = itemIcon,
                                    contentDescription = null,
                                    tint = segFg,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = label(option),
                                style = (textStyle ?: TextStyle(
                                    fontFamily = DmSansFamily,
                                    fontSize = 13.sp
                                )).copy(
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                    color = segFg
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!isLast && !isActive && !nextActive) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .width(1.dp)
                                    .height(22.dp)
                                    .background(colors.divider)
                            )
                        }
                    }
                }
            }
        }

        // Single outer hairline frame aligned around the 40.dp pill bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(visualHeight)
                .border(1.dp, colors.trackBorder, CircleShape)
        )
    }
}

@Composable
fun UnitToggleChip(
    unit: WeightUnit,
    onToggle: (WeightUnit) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    SegmentedControl(
        options = WeightUnit.entries,
        selected = unit,
        label = { it.wire.uppercase() },
        onSelect = onToggle,
        enabled = { enabled },
        textStyle = TextStyle(
            fontFamily = DmSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp
        ),
        modifier = modifier.width(124.dp)
    )
}

@Composable
fun PaperCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val pal = ClipboardTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> pal.boardB
            checked -> pal.boardB.copy(alpha = 0.55f)
            else -> pal.surfaceRecessedDeep
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "paper_switch_track"
    )
    val trackBorderColor by animateColorAsState(
        targetValue = when {
            checked && enabled -> pal.boardEdge
            checked -> pal.boardEdge.copy(alpha = 0.45f)
            else -> pal.borderStrong
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "paper_switch_border"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 19.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "paper_switch_thumb_x"
    )
    val thumbColor = if (pal.isDark) pal.text else pal.surface

    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (hovered && enabled) pal.surfaceSubtle.copy(alpha = 0.6f) else Color.Transparent)
            .then(
                if (focused && enabled) Modifier.border(1.5.dp, pal.highlight, RoundedCornerShape(10.dp))
                else Modifier
            )
            .focusable(enabled = enabled, interactionSource = interaction)
            .hoverable(interactionSource = interaction, enabled = enabled)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(),
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (label.isNotEmpty()) 10.dp else 0.dp)
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(24.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, trackBorderColor, CircleShape),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(18.dp)
                    .shadow(
                        elevation = if (enabled) 1.5.dp else 0.dp,
                        shape = CircleShape,
                        clip = false
                    )
                    .clip(CircleShape)
                    .background(if (enabled) thumbColor else thumbColor.copy(alpha = 0.72f))
                    .then(
                        if (!checked) Modifier.border(0.75.dp, pal.borderStrong.copy(alpha = 0.6f), CircleShape)
                        else Modifier
                    )
            )
        }
        if (label.isNotEmpty()) {
            Text(
                text = label,
                fontFamily = DmSansFamily,
                fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal,
                fontSize = 14.sp,
                color = if (checked) pal.text else pal.textMuted
            )
        }
    }
}

/**
 * Soft stationery-styled selectable pill chip for multi-select options (e.g. allowed plate types).
 */
@Composable
fun PaperToggleChip(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val pal = ClipboardTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()

    val bgColor by animateColorAsState(
        targetValue = when {
            checked -> pal.boardA.copy(alpha = if (pal.isDark) 0.28f else 0.16f)
            hovered && enabled -> pal.surfaceSubtle
            else -> pal.surfaceRecessed
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "paper_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            focused && enabled -> pal.highlight
            checked -> pal.boardB
            else -> pal.border
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "paper_chip_border"
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> pal.textSubtle
            checked -> pal.text
            else -> pal.textMuted
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "paper_chip_fg"
    )
    val checkTint = if (pal.isDark) pal.highlight else pal.boardB

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .focusable(enabled = enabled, interactionSource = interaction)
            .hoverable(interactionSource = interaction, enabled = enabled)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                interactionSource = interaction,
                indication = androidx.compose.material3.ripple(bounded = false, radius = 24.dp),
                onValueChange = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = bgColor,
            border = BorderStroke(if (checked || focused) 1.25.dp else 1.dp, borderColor),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AnimatedVisibility(
                    visible = checked,
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = if (enabled) checkTint else pal.textSubtle,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    fontFamily = DmSansFamily,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 13.sp,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
fun AccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val pal = ClipboardTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    Surface(
        shape = CircleShape,
        color = when {
            !enabled -> pal.accent.copy(alpha = 0.45f)
            hovered -> pal.accent.copy(alpha = 0.88f)
            else -> pal.accent
        },
        border = if (focused) BorderStroke(2.dp, pal.highlight) else null,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .focusable(enabled = enabled, interactionSource = interaction)
            .hoverable(interactionSource = interaction, enabled = enabled)
            .clickable(enabled = enabled, interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = pal.accentFg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun OutlinedPaperButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null
) {
    val pal = ClipboardTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val focused by interaction.collectIsFocusedAsState()
    val borderColor = if (isDanger) pal.danger else if (focused) pal.accent else pal.borderStrong
    val bgColor = if (isDanger) {
        pal.dangerSoft
    } else if (hovered && enabled) {
        pal.surfaceSubtle
    } else {
        pal.surface
    }
    val fgColor = if (isDanger) pal.danger else pal.text
    Surface(
        shape = CircleShape,
        color = if (enabled) bgColor else bgColor.copy(alpha = 0.5f),
        border = BorderStroke(if (focused) 1.5.dp else 1.dp, if (enabled) borderColor else pal.border),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .focusable(enabled = enabled, interactionSource = interaction)
            .hoverable(interactionSource = interaction, enabled = enabled)
            .clickable(enabled = enabled, interactionSource = interaction, indication = androidx.compose.material3.ripple(), onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = if (enabled) fgColor else pal.textSubtle,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PaperDivider(modifier: Modifier = Modifier) {
    val pal = ClipboardTheme.palette
    HorizontalDivider(
        modifier = modifier,
        thickness = if (pal.isDark) 1.2.dp else 1.dp,
        color = if (pal.isDark) pal.borderStrong.copy(alpha = 0.85f) else pal.border
    )
}

/**
 * Full-bleed crisp double-ruled page section divider used inside the continuous
 * clipboard sheet to separate logical sections while preserving a single-sheet look.
 */
@Composable
fun SheetPageDivider(modifier: Modifier = Modifier) {
    val pal = ClipboardTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        HorizontalDivider(
            thickness = if (pal.isDark) 1.5.dp else 1.dp,
            color = if (pal.isDark) pal.borderStrong else pal.borderStrong.copy(alpha = 0.72f)
        )
        HorizontalDivider(
            thickness = if (pal.isDark) 1.dp else 0.75.dp,
            color = if (pal.isDark) pal.border else pal.border.copy(alpha = 0.7f)
        )
    }
}

/**
 * Vertical hairline rule separating side-by-side columns inside the continuous sheet.
 */
@Composable
fun SheetColumnDivider(modifier: Modifier = Modifier) {
    val pal = ClipboardTheme.palette
    VerticalDivider(
        modifier = modifier.fillMaxHeight(),
        thickness = if (pal.isDark) 1.2.dp else 1.dp,
        color = if (pal.isDark) pal.borderStrong.copy(alpha = 0.85f) else pal.borderStrong.copy(alpha = 0.55f)
    )
}

/**
 * Section container inside the continuous clipboard sheet (clean primary paper surface
 * separated by line dividers rather than darker recessed boxes).
 */
@Composable
fun RecessedSection(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") deep: Boolean = false,
    padding: Dp = 0.dp,
    spacing: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}
