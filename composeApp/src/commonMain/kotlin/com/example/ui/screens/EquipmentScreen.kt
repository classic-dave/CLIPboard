package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AppState
import com.example.data.BarPreset
import com.example.data.CalculatorMode
import com.example.data.DumbbellHandlePreset
import com.example.data.EquipmentRules
import com.example.data.PlateType
import com.example.data.WeightStackPreset
import com.example.data.WeightUnit
import com.example.data.convertWeight
import com.example.data.fmtDisplay
import com.example.data.fmtWeight
import com.example.data.roundToDecimals
import com.example.data.rulesForPreset
import com.example.data.toLb
import com.example.data.uid
import com.example.multiplayer.MultiplayerUiState
import com.example.ui.adaptive.AdaptiveLayoutState
import com.example.ui.components.AccentButton
import com.example.ui.components.BookFoldClipboardBoard
import com.example.ui.components.ClipboardBoardContainer
import com.example.ui.components.ClipboardPaper
import com.example.ui.components.ContinuousClipboardSheet
import com.example.ui.components.GuestReadOnlyBanner
import com.example.ui.components.IntField
import com.example.ui.components.NumericField
import com.example.ui.components.OutlinedPaperButton
import com.example.ui.components.PaperCheckbox
import com.example.ui.components.PaperDivider
import com.example.ui.components.PaperTextField
import com.example.ui.components.PaperToggleChip
import com.example.ui.components.RecessedSection
import com.example.ui.components.SegmentedControl
import com.example.ui.components.SheetColumnDivider
import com.example.ui.components.SheetTopClipClearance
import com.example.ui.theme.DmSansFamily
import com.example.ui.theme.ClipboardTheme

private enum class EquipmentKind(val label: String) {
    HANDLE("Handle"),
    BAR("Bar"),
    STACK("Stack")
}

@Composable
fun EquipmentScreen(
    state: AppState,
    adaptiveState: AdaptiveLayoutState,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdateBars: (List<BarPreset>) -> Unit,
    onUpdateHandles: (List<DumbbellHandlePreset>) -> Unit,
    onUpdateStacks: (List<WeightStackPreset>) -> Unit,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val sheetTopPadding = SheetTopClipClearance + 14.dp
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    ContinuousClipboardSheet(
        topPadding = sheetTopPadding,
        sectionSpacing = 36.dp
    ) {
        EquipmentHeaderSection(state = state)

        if (readOnlyGuest) {
            GuestReadOnlyBanner(
                hostName = multiplayer.hostName ?: "Host",
                subject = "equipment & rules",
                onOpenSession = onOpenSession
            )
        }

        if (adaptiveState.isMultiColumnCapable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    DumbbellHandlesSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateHandles = onUpdateHandles
                    )
                    CustomBarsSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateBars = onUpdateBars
                    )
                }

                SheetColumnDivider()

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(36.dp)
                ) {
                    WeightStacksSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateStacks = onUpdateStacks
                    )
                }
            }
        } else {
            DumbbellHandlesSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateHandles = onUpdateHandles
            )

            CustomBarsSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateBars = onUpdateBars
            )

            WeightStacksSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateStacks = onUpdateStacks
            )
        }
    }

    if (showAddSheet && !readOnlyGuest) {
        AddEquipmentDialog(
            state = state,
            onDismiss = onDismissAddSheet,
            onUpdateBars = onUpdateBars,
            onUpdateHandles = onUpdateHandles,
            onUpdateStacks = onUpdateStacks
        )
    }
}

@Composable
fun EquipmentBookLayout(
    state: AppState,
    hingeWidth: Dp,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdateBars: (List<BarPreset>) -> Unit,
    onUpdateHandles: (List<DumbbellHandlePreset>) -> Unit,
    onUpdateStacks: (List<WeightStackPreset>) -> Unit,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    BookFoldClipboardBoard(
        hingeWidth = hingeWidth,
        sectionSpacing = 36.dp,
        leftContent = {
            EquipmentHeaderSection(state = state)
            if (readOnlyGuest) {
                GuestReadOnlyBanner(
                    hostName = multiplayer.hostName ?: "Host",
                    subject = "equipment & rules",
                    onOpenSession = onOpenSession
                )
            }
            DumbbellHandlesSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateHandles = onUpdateHandles
            )
        },
        rightContent = {
            CustomBarsSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateBars = onUpdateBars
            )
            WeightStacksSection(
                state = state,
                editMode = effectiveEditMode,
                onUpdateStacks = onUpdateStacks
            )
        }
    )

    if (showAddSheet && !readOnlyGuest) {
        AddEquipmentDialog(
            state = state,
            onDismiss = onDismissAddSheet,
            onUpdateBars = onUpdateBars,
            onUpdateHandles = onUpdateHandles,
            onUpdateStacks = onUpdateStacks
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EquipmentTabletopLayout(
    state: AppState,
    topPaneMaxHeight: Dp,
    hingeHeight: Dp,
    editMode: Boolean,
    showAddSheet: Boolean,
    onDismissAddSheet: () -> Unit,
    onToggleEditMode: () -> Unit,
    onUpdateBars: (List<BarPreset>) -> Unit,
    onUpdateHandles: (List<DumbbellHandlePreset>) -> Unit,
    onUpdateStacks: (List<WeightStackPreset>) -> Unit,
    multiplayer: MultiplayerUiState = MultiplayerUiState(),
    onOpenSession: () -> Unit = {}
) {
    val readOnlyGuest = multiplayer.isGuestSide
    val effectiveEditMode = editMode && !readOnlyGuest

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(topPaneMaxHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 8.dp, bottomPadding = 10.dp) {
                ContinuousClipboardSheet(
                    topPadding = SheetTopClipClearance + 14.dp,
                    bottomPadding = 16.dp,
                    sectionSpacing = 22.dp
                ) {
                    EquipmentHeaderSection(state = state)
                    if (readOnlyGuest) {
                        GuestReadOnlyBanner(
                            hostName = multiplayer.hostName ?: "Host",
                            subject = "equipment & rules",
                            onOpenSession = onOpenSession
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EquipmentStatPill("${state.handles.size} handles")
                        EquipmentStatPill("${state.bars.size} bars")
                        EquipmentStatPill("${state.stacks.size} stacks")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(hingeHeight.coerceAtLeast(12.dp)))

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ClipboardBoardContainer(topPadding = 10.dp) {
                ContinuousClipboardSheet(topPadding = 18.dp, sectionSpacing = 36.dp) {
                    DumbbellHandlesSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateHandles = onUpdateHandles
                    )
                    CustomBarsSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateBars = onUpdateBars
                    )
                    WeightStacksSection(
                        state = state,
                        editMode = effectiveEditMode,
                        onUpdateStacks = onUpdateStacks
                    )
                }
            }
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(88.dp)
            )
        }
    }

    if (showAddSheet && !readOnlyGuest) {
        AddEquipmentDialog(
            state = state,
            onDismiss = onDismissAddSheet,
            onUpdateBars = onUpdateBars,
            onUpdateHandles = onUpdateHandles,
            onUpdateStacks = onUpdateStacks
        )
    }
}

@Composable
private fun EquipmentStatPill(text: String) {
    val pal = ClipboardTheme.palette
    Surface(
        shape = CircleShape,
        color = pal.surfaceSubtle,
        border = BorderStroke(1.dp, pal.borderStrong)
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = DmSansFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum, lnum"
            ),
            color = pal.text,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun EquipmentHeaderSection(state: AppState) {
    val pal = ClipboardTheme.palette
    val handleWord = if (state.handles.size == 1) "handle" else "handles"
    val barWord = if (state.bars.size == 1) "bar" else "bars"
    val stackWord = if (state.stacks.size == 1) "stack" else "stacks"

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Equipment",
            fontFamily = DmSansFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            color = pal.text
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "${state.handles.size} $handleWord · ${state.bars.size} $barWord · ${state.stacks.size} $stackWord",
            style = TextStyle(
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum, lnum"
            ),
            color = pal.textMuted
        )
    }
}

@Composable
private fun EquipmentSectionTitle(
    title: String,
    subtitle: String? = null
) {
    val pal = ClipboardTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = pal.text
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    fontFamily = DmSansFamily,
                    fontSize = 13.sp,
                    color = pal.textMuted
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pal.borderStrong)
        )
    }
}

@Composable
private fun EquipmentSubsectionLabel(text: String) {
    val pal = ClipboardTheme.palette
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = TextStyle(
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.7.sp
            ),
            color = pal.textMuted
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(pal.border)
        )
    }
}

@Composable
private fun DumbbellHandlesSection(
    state: AppState,
    editMode: Boolean,
    onUpdateHandles: (List<DumbbellHandlePreset>) -> Unit
) {
    val pal = ClipboardTheme.palette
    val displayUnit = state.unit
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EquipmentSectionTitle(title = "Loadable dumbbell handles")
        if (state.handles.isEmpty()) {
            Text("No dumbbell handles added yet.", fontSize = 14.sp, color = pal.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.handles.forEach { h ->
                    if (editMode) {
                        val displayWeight = roundToDecimals(convertWeight(h.weight, h.unit, displayUnit), 2)
                        val displayCollar = roundToDecimals(convertWeight(h.collarWeight, h.unit, displayUnit), 2)
                        val currentRules = state.rulesForPreset(CalculatorMode.DUMBBELL, h.id)
                        EquipmentEditCard(
                            title = h.name.ifBlank { "Dumbbell handle" },
                            deleteContentDescription = "Delete ${h.name}",
                            testTag = "equipment_edit_card_${h.id}",
                            onDelete = { onUpdateHandles(state.handles.filterNot { it.id == h.id }) },
                            propertiesContent = {
                                PaperTextField(
                                    value = h.name,
                                    onValueChange = { nextName ->
                                        onUpdateHandles(state.handles.map {
                                            if (it.id == h.id) it.copy(name = nextName) else it
                                        })
                                    },
                                    placeholder = "Loadable Handle",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Column {
                                    Text("Weight each (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    NumericField(
                                        value = displayWeight,
                                        onValueChange = { nextW ->
                                            onUpdateHandles(state.handles.map {
                                                if (it.id == h.id) {
                                                    it.copy(
                                                        weight = nextW,
                                                        collarWeight = displayCollar,
                                                        unit = displayUnit
                                                    )
                                                } else it
                                            })
                                        },
                                        min = 0.0,
                                        suffix = displayUnit.wire,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Column {
                                    Text("Collars per DB (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    NumericField(
                                        value = displayCollar,
                                        onValueChange = { nextC ->
                                            onUpdateHandles(state.handles.map {
                                                if (it.id == h.id) {
                                                    it.copy(
                                                        weight = displayWeight,
                                                        collarWeight = nextC,
                                                        unit = displayUnit
                                                    )
                                                } else it
                                            })
                                        },
                                        min = 0.0,
                                        suffix = displayUnit.wire,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            rulesContent = {
                                EquipmentRulesEditor(
                                    mode = CalculatorMode.DUMBBELL,
                                    rules = currentRules,
                                    displayUnit = displayUnit,
                                    onRulesChange = { nextRules ->
                                        onUpdateHandles(state.handles.map {
                                            if (it.id == h.id) it.copy(rules = nextRules) else it
                                        })
                                    }
                                )
                            }
                        )
                    } else {
                        val wDisp = fmtDisplay(toLb(h.weight, h.unit), displayUnit)
                        val cDisp = fmtDisplay(toLb(h.collarWeight, h.unit), displayUnit)
                        EquipmentSummaryRow(
                            title = h.name,
                            subtitle = "$wDisp ${displayUnit.wire} each" + if (h.collarWeight > 0.0) {
                                " · $cDisp ${displayUnit.wire} collars/DB"
                            } else " · no collars"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomBarsSection(
    state: AppState,
    editMode: Boolean,
    onUpdateBars: (List<BarPreset>) -> Unit
) {
    val pal = ClipboardTheme.palette
    val displayUnit = state.unit
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EquipmentSectionTitle(title = "Custom bars")
        if (state.bars.isEmpty()) {
            Text("No bars added yet.", fontSize = 14.sp, color = pal.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.bars.forEach { b ->
                    if (editMode) {
                        val displayWeight = roundToDecimals(convertWeight(b.weight, b.unit, displayUnit), 2)
                        val displayCollar = roundToDecimals(convertWeight(b.collarWeight, b.unit, displayUnit), 2)
                        val currentRules = state.rulesForPreset(CalculatorMode.BARBELL, b.id)
                        EquipmentEditCard(
                            title = b.name.ifBlank { "Custom bar" },
                            deleteContentDescription = "Delete ${b.name}",
                            testTag = "equipment_edit_card_${b.id}",
                            onDelete = { onUpdateBars(state.bars.filterNot { it.id == b.id }) },
                            propertiesContent = {
                                PaperTextField(
                                    value = b.name,
                                    onValueChange = { nextName ->
                                        onUpdateBars(state.bars.map {
                                            if (it.id == b.id) it.copy(name = nextName) else it
                                        })
                                    },
                                    placeholder = "Olympic Bar",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Column {
                                    Text("Weight (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    NumericField(
                                        value = displayWeight,
                                        onValueChange = { nextW ->
                                            onUpdateBars(state.bars.map {
                                                if (it.id == b.id) {
                                                    it.copy(
                                                        weight = nextW,
                                                        collarWeight = displayCollar,
                                                        unit = displayUnit
                                                    )
                                                } else it
                                            })
                                        },
                                        min = 0.0,
                                        suffix = displayUnit.wire,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Column {
                                    Text("Collar pair (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    NumericField(
                                        value = displayCollar,
                                        onValueChange = { nextC ->
                                            onUpdateBars(state.bars.map {
                                                if (it.id == b.id) {
                                                    it.copy(
                                                        weight = displayWeight,
                                                        collarWeight = nextC,
                                                        unit = displayUnit
                                                    )
                                                } else it
                                            })
                                        },
                                        min = 0.0,
                                        suffix = displayUnit.wire,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            },
                            rulesContent = {
                                EquipmentRulesEditor(
                                    mode = CalculatorMode.BARBELL,
                                    rules = currentRules,
                                    displayUnit = displayUnit,
                                    onRulesChange = { nextRules ->
                                        onUpdateBars(state.bars.map {
                                            if (it.id == b.id) it.copy(rules = nextRules) else it
                                        })
                                    }
                                )
                            }
                        )
                    } else {
                        val wDisp = fmtDisplay(toLb(b.weight, b.unit), displayUnit)
                        val cDisp = fmtDisplay(toLb(b.collarWeight, b.unit), displayUnit)
                        EquipmentSummaryRow(
                            title = b.name,
                            subtitle = "$wDisp ${displayUnit.wire}" + if (b.collarWeight > 0.0) {
                                " · $cDisp ${displayUnit.wire} collars (pair)"
                            } else " · no collars"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightStacksSection(
    state: AppState,
    editMode: Boolean,
    onUpdateStacks: (List<WeightStackPreset>) -> Unit
) {
    val pal = ClipboardTheme.palette
    val displayUnit = state.unit
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        EquipmentSectionTitle(title = "Weight stacks")

        if (state.stacks.isEmpty()) {
            Text("No weight stacks added yet.", fontSize = 14.sp, color = pal.textMuted)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.stacks.forEach { s ->
                    if (editMode) {
                        val displayTop = roundToDecimals(convertWeight(s.topLayerWeight, s.unit, displayUnit), 2)
                        val displayStep = roundToDecimals(convertWeight(s.stackPlateWeight, s.unit, displayUnit), 2)
                        val currentRules = state.rulesForPreset(CalculatorMode.STACK, s.id)
                        EquipmentEditCard(
                            title = s.name.ifBlank { "Weight stack" },
                            deleteContentDescription = "Delete ${s.name}",
                            testTag = "equipment_edit_card_${s.id}",
                            onDelete = { onUpdateStacks(state.stacks.filterNot { it.id == s.id }) },
                            propertiesContent = {
                                PaperTextField(
                                    value = s.name,
                                    onValueChange = { nextName ->
                                        onUpdateStacks(state.stacks.map {
                                            if (it.id == s.id) it.copy(name = nextName) else it
                                        })
                                    },
                                    placeholder = "Cable Tower",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Top layer (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                        Spacer(Modifier.height(4.dp))
                                        NumericField(
                                            value = displayTop,
                                            onValueChange = { nextTop ->
                                                onUpdateStacks(state.stacks.map {
                                                    if (it.id == s.id) {
                                                        it.copy(
                                                            topLayerWeight = nextTop,
                                                            stackPlateWeight = displayStep,
                                                            unit = displayUnit
                                                        )
                                                    } else it
                                                })
                                            },
                                            min = 0.0,
                                            suffix = displayUnit.wire,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Each layer (${displayUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                        Spacer(Modifier.height(4.dp))
                                        NumericField(
                                            value = displayStep,
                                            onValueChange = { nextStep ->
                                                onUpdateStacks(state.stacks.map {
                                                    if (it.id == s.id) {
                                                        it.copy(
                                                            topLayerWeight = displayTop,
                                                            stackPlateWeight = maxOf(0.5, nextStep),
                                                            unit = displayUnit
                                                        )
                                                    } else it
                                                })
                                            },
                                            min = 0.5,
                                            suffix = displayUnit.wire,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                                Column {
                                    Text("Below top (${s.stackPlateCount + 1} total)", fontSize = 12.sp, color = pal.textMuted)
                                    Spacer(Modifier.height(4.dp))
                                    IntField(
                                        value = s.stackPlateCount,
                                        onValueChange = { nextCount ->
                                            onUpdateStacks(state.stacks.map {
                                                if (it.id == s.id) it.copy(stackPlateCount = maxOf(1, nextCount)) else it
                                            })
                                        },
                                        min = 1,
                                        max = 40,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                HornCountPicker(
                                    selected = s.hornCount,
                                    onSelect = { nextHorns ->
                                        onUpdateStacks(state.stacks.map {
                                            if (it.id == s.id) it.copy(hornCount = nextHorns.coerceIn(0, 2)) else it
                                        })
                                    }
                                )
                            },
                            rulesContent = {
                                EquipmentRulesEditor(
                                    mode = CalculatorMode.STACK,
                                    rules = currentRules,
                                    displayUnit = displayUnit,
                                    onRulesChange = { nextRules ->
                                        onUpdateStacks(state.stacks.map {
                                            if (it.id == s.id) it.copy(rules = nextRules) else it
                                        })
                                    }
                                )
                            }
                        )
                    } else {
                        val topDisp = fmtDisplay(toLb(s.topLayerWeight, s.unit), displayUnit)
                        val stepDisp = fmtDisplay(toLb(s.stackPlateWeight, s.unit), displayUnit)
                        EquipmentSummaryRow(
                            title = s.name,
                            subtitle = "$topDisp ${displayUnit.wire} top · $stepDisp ${displayUnit.wire} × ${s.stackPlateCount} below (${s.stackPlateCount + 1} total) · ${s.hornCount} ${if (s.hornCount == 1) "horn" else "horns"}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentSummaryRow(
    title: String,
    subtitle: String
) {
    val pal = ClipboardTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = title,
            fontFamily = DmSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            color = pal.text
        )
        Text(
            text = subtitle,
            style = TextStyle(
                fontFamily = DmSansFamily,
                fontSize = 12.5.sp,
                fontFeatureSettings = "tnum, lnum"
            ),
            color = pal.textMuted
        )
    }
}

@Composable
private fun EquipmentEditCard(
    title: String,
    deleteContentDescription: String,
    testTag: String,
    onDelete: () -> Unit,
    propertiesContent: @Composable () -> Unit,
    rulesContent: @Composable () -> Unit
) {
    val pal = ClipboardTheme.palette
    val shape = RoundedCornerShape(12.dp)
    RecessedSection(
        padding = 14.dp,
        spacing = 16.dp,
        modifier = Modifier
            .testTag(testTag)
            .clip(shape)
            .background(pal.surfaceSubtle.copy(alpha = if (pal.isDark) 0.25f else 0.35f))
            .border(1.dp, pal.borderStrong, shape)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = pal.text,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = deleteContentDescription,
                    tint = pal.danger
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EquipmentSubsectionLabel("Properties")
            propertiesContent()
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EquipmentSubsectionLabel("Rules")
            rulesContent()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquipmentRulesEditor(
    mode: CalculatorMode,
    rules: EquipmentRules,
    displayUnit: WeightUnit,
    onRulesChange: (EquipmentRules) -> Unit
) {
    val pal = ClipboardTheme.palette
    val displayIncrement = roundToDecimals(convertWeight(rules.increment, rules.incrementUnit, displayUnit), 2)
    val displayLimit = rules.excludeAtOrAbove?.let {
        roundToDecimals(convertWeight(it, rules.excludeUnit, displayUnit), 2)
    }
    val hasLimit = (displayLimit ?: 0.0) > 0.0
    val defaultMax = if (mode == CalculatorMode.STACK) {
        if (displayUnit == WeightUnit.KG) 5.0 else 10.0
    } else {
        if (displayUnit == WeightUnit.KG) 10.0 else 25.0
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Step increment (${displayUnit.wire})",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = pal.textMuted
            )
            Spacer(Modifier.height(4.dp))
            NumericField(
                value = displayIncrement,
                onValueChange = { v ->
                    onRulesChange(rules.copy(increment = v, incrementUnit = displayUnit))
                },
                min = 0.05,
                suffix = displayUnit.wire,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Allowed plate types",
                fontFamily = DmSansFamily,
                fontSize = 12.sp,
                color = pal.textMuted
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                PlateType.entries.forEach { t ->
                    val checked = if (t == PlateType.BUMPER) {
                        !rules.skipBumpers && rules.enabledTypes[t] == true
                    } else {
                        rules.enabledTypes[t] == true
                    }
                    PaperToggleChip(
                        checked = checked,
                        label = t.label,
                        onCheckedChange = { next ->
                            val nextRules = if (t == PlateType.BUMPER) {
                                rules.copy(
                                    skipBumpers = !next,
                                    enabledTypes = rules.enabledTypes + (t to next)
                                )
                            } else {
                                rules.copy(enabledTypes = rules.enabledTypes + (t to next))
                            }
                            onRulesChange(nextRules)
                        }
                    )
                }
            }
        }

        PaperCheckbox(
            checked = hasLimit,
            label = "Max plate size",
            onCheckedChange = { checked ->
                onRulesChange(
                    rules.copy(
                        excludeAtOrAbove = if (checked) defaultMax else null,
                        excludeUnit = displayUnit
                    )
                )
            }
        )
        if (hasLimit) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Use plates up to",
                    fontFamily = DmSansFamily,
                    fontSize = 13.sp,
                    color = pal.textMuted
                )
                NumericField(
                    value = displayLimit ?: defaultMax,
                    onValueChange = { v ->
                        onRulesChange(rules.copy(excludeAtOrAbove = v, excludeUnit = displayUnit))
                    },
                    min = 0.5,
                    suffix = displayUnit.wire,
                    modifier = Modifier.width(120.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun HornCountPicker(selected: Int, onSelect: (Int) -> Unit) {
    val pal = ClipboardTheme.palette
    Column {
        Text("Horns", fontSize = 12.sp, color = pal.textMuted)
        Spacer(Modifier.height(4.dp))
        SegmentedControl(
            options = listOf(0, 1, 2),
            selected = selected,
            label = { "$it" },
            onSelect = onSelect,
            textStyle = TextStyle(
                fontFamily = DmSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                fontFeatureSettings = "tnum, lnum"
            ),
            modifier = Modifier.width(168.dp)
        )
    }
}

@Composable
private fun AddEquipmentDialog(
    state: AppState,
    onDismiss: () -> Unit,
    onUpdateBars: (List<BarPreset>) -> Unit,
    onUpdateHandles: (List<DumbbellHandlePreset>) -> Unit,
    onUpdateStacks: (List<WeightStackPreset>) -> Unit
) {
    val pal = ClipboardTheme.palette
    val defaultUnit = state.unit
    var selectedKind by rememberSaveable { mutableStateOf(EquipmentKind.HANDLE) }

    var name by remember { mutableStateOf("") }
    var handleWeight by remember { mutableDoubleStateOf(5.0) }
    var handleCollar by remember { mutableDoubleStateOf(0.0) }
    var barWeight by remember { mutableDoubleStateOf(45.0) }
    var barCollar by remember { mutableDoubleStateOf(0.0) }
    var stackTop by remember { mutableDoubleStateOf(10.0) }
    var stackStep by remember { mutableDoubleStateOf(10.0) }
    var stackCount by remember { mutableIntStateOf(15) }
    var stackHorns by remember { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        ClipboardPaper(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add equipment",
                        fontFamily = DmSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                        color = pal.text
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close add equipment",
                            tint = pal.textMuted
                        )
                    }
                }

                SegmentedControl(
                    options = EquipmentKind.entries,
                    selected = selectedKind,
                    label = { it.label },
                    onSelect = { selectedKind = it },
                    testTag = { "add_equipment_type_${it.name.lowercase()}" },
                    modifier = Modifier.fillMaxWidth()
                )

                PaperDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                when (selectedKind) {
                    EquipmentKind.HANDLE -> {
                        Column {
                            Text("Name", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            PaperTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "Loadable Handle",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Weight (each) (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            NumericField(
                                value = handleWeight,
                                onValueChange = { handleWeight = it },
                                min = 0.0,
                                suffix = defaultUnit.wire,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Collars per DB (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            NumericField(
                                value = handleCollar,
                                onValueChange = { handleCollar = it },
                                min = 0.0,
                                suffix = defaultUnit.wire,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    EquipmentKind.BAR -> {
                        Column {
                            Text("Name", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            PaperTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "Olympic Bar",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Weight (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            NumericField(
                                value = barWeight,
                                onValueChange = { barWeight = it },
                                min = 0.0,
                                suffix = defaultUnit.wire,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column {
                            Text("Collar pair (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            NumericField(
                                value = barCollar,
                                onValueChange = { barCollar = it },
                                min = 0.0,
                                suffix = defaultUnit.wire,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    EquipmentKind.STACK -> {
                        Column {
                            Text("Stack name", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            PaperTextField(
                                value = name,
                                onValueChange = { name = it },
                                placeholder = "Cable Tower",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Top layer (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                Spacer(Modifier.height(4.dp))
                                NumericField(
                                    value = stackTop,
                                    onValueChange = { stackTop = it },
                                    min = 0.0,
                                    suffix = defaultUnit.wire,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Each layer (${defaultUnit.wire})", fontSize = 12.sp, color = pal.textMuted)
                                Spacer(Modifier.height(4.dp))
                                NumericField(
                                    value = stackStep,
                                    onValueChange = { stackStep = it },
                                    min = 0.5,
                                    suffix = defaultUnit.wire,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Column {
                            Text("Below top (${maxOf(1, stackCount) + 1} total)", fontSize = 12.sp, color = pal.textMuted)
                            Spacer(Modifier.height(4.dp))
                            IntField(
                                value = stackCount,
                                onValueChange = { stackCount = it },
                                min = 1,
                                max = 40,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        HornCountPicker(selected = stackHorns, onSelect = { stackHorns = it })
                    }
                }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedPaperButton(text = "Cancel", onClick = onDismiss)
                    Spacer(Modifier.width(8.dp))
                    AccentButton(
                        text = when (selectedKind) {
                            EquipmentKind.HANDLE -> "Add handle"
                            EquipmentKind.BAR -> "Add bar"
                            EquipmentKind.STACK -> "Add stack"
                        },
                        onClick = {
                            when (selectedKind) {
                                EquipmentKind.HANDLE -> {
                                    onUpdateHandles(
                                        state.handles + DumbbellHandlePreset(
                                            id = uid("db"),
                                            name = name.trim().ifEmpty {
                                                "DB Handle (${fmtWeight(handleWeight)} ${defaultUnit.wire})"
                                            },
                                            weight = handleWeight,
                                            unit = defaultUnit,
                                            collarWeight = handleCollar
                                        )
                                    )
                                }
                                EquipmentKind.BAR -> {
                                    onUpdateBars(
                                        state.bars + BarPreset(
                                            id = uid("bar"),
                                            name = name.trim().ifEmpty {
                                                "Custom ${fmtWeight(barWeight)} ${defaultUnit.wire} Bar"
                                            },
                                            weight = barWeight,
                                            unit = defaultUnit,
                                            collarWeight = barCollar
                                        )
                                    )
                                }
                                EquipmentKind.STACK -> {
                                    onUpdateStacks(
                                        state.stacks + WeightStackPreset(
                                            id = uid("stk"),
                                            name = name.trim().ifEmpty {
                                                "Stack (${fmtWeight(stackTop)} + ${fmtWeight(stackStep)} ${defaultUnit.wire})"
                                            },
                                            topLayerWeight = stackTop,
                                            stackPlateWeight = maxOf(0.5, stackStep),
                                            stackPlateCount = maxOf(1, stackCount),
                                            hornCount = stackHorns.coerceIn(0, 2),
                                            unit = defaultUnit,
                                            allowStackMicro = true
                                        )
                                    )
                                }
                            }
                            onDismiss()
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = null,
                                tint = pal.accentFg,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("confirm_add_equipment_button")
                    )
                }
            }
        }
    }
}
